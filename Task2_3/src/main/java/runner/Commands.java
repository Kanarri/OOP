package runner;

import generator.*;
import io.*;
import method.*;
import model.*;
import monotonicity.*;
import search.*;
import tournament.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;

/**
 * Реализации команд CLI.
 */
public final class Commands {

    private Commands() {}

    public static void generate(CliOptions o) throws Exception {
        List<Candidate> cs = defaultCandidates();
        int n = o.getInt("n", 5);
        int seed = o.getInt("seed", 42);
        Path out = Path.of(o.get("out", "election.json"));

        BallotGenerator gen = pickGenerator(o, cs);
        Election election = new Election(cs, gen.generate(cs, n, new Random(seed)));

        new ElectionIO().save(election, out);
        System.out.println("Сгенерировано и сохранено в " + out.toAbsolutePath());
        System.out.println("кандидатов=" + election.candidateCount()
                + ", бюллетеней=" + election.ballotCount());
    }

    public static void load(CliOptions o) throws Exception {
        Path in = Path.of(o.get("in", "election.json"));
        Election election = new ElectionIO().load(in);

        System.out.println("Загружено из " + in.toAbsolutePath());
        System.out.println("кандидатов=" + election.candidateCount()
                + ", бюллетеней=" + election.ballotCount());

        ElectionRunner runner = new ElectionRunner(defaultMethods());
        runner.winnersSummary(election).forEach((m, w) -> System.out.println("  " + m + " -> " + w));
    }

    public static void jsonRoundTrip(CliOptions o) throws Exception {
        List<Candidate> cs = defaultCandidates();
        BallotGenerator gen = pickGenerator(o, cs);
        Election original = new Election(cs, gen.generate(cs, 3, new Random(42)));

        Path file = Path.of(o.get("out", "election.json"));
        ElectionIO io = new ElectionIO();
        io.save(original, file);

        Election loaded = io.load(file);
        System.out.println("Сохранено и загружено: " + file.toAbsolutePath());
        System.out.println("Исходный:    " + original.candidateCount() + " кандидатов, "
                + original.ballotCount() + " бюллетеней");
        System.out.println("Загруженный: " + loaded.candidateCount() + " кандидатов, "
                + loaded.ballotCount() + " бюллетеней");

        ElectionRunner runner = new ElectionRunner(defaultMethods());
        var r1 = runner.winnersSummary(original);
        var r2 = runner.winnersSummary(loaded);

        System.out.println("Исходный:    " + r1);
        System.out.println("Загруженный: " + r2);
        System.out.println("Совпало: " + r1.equals(r2));
    }

    public static void tournament(CliOptions o) {
        List<Candidate> cs = defaultCandidates();
        int n = o.getInt("n", 3);
        int profiles = o.getInt("profiles", 200);
        int seed = o.getInt("seed", 42);

        BallotGenerator gen = pickGenerator(o, cs);
        Tournament t = new Tournament(defaultMethods(), gen);
        Tournament.Report report = t.runRandom(cs, n, profiles, seed);
        System.out.println(report.toTable());
    }

    public static void divergence(CliOptions o) {
        List<Candidate> cs = defaultCandidates();
        int n = o.getInt("n", 5);
        int profiles = o.getInt("profiles", 20_000);
        int topN = o.getInt("top", 10);
        int seed = o.getInt("seed", 42);
        int threads = o.getInt("threads", 4);

        DivergenceSearch search = new DivergenceSearch(defaultMethods());
        List<DivergenceSearch.ProfileScore> top = search.searchRandom(
                cs, n, profiles, topN, seed, threads);

        System.out.println("Топ-" + topN + " профилей по расхождению:");
        for (var ps : top) {
            System.out.println("distinct=" + ps.distinctOutcomes() + " profile=" + ps.profile());
            ps.outcomesByMethod().forEach((m, o2) -> System.out.println("   " + m + " -> " + o2));
        }
    }

    public static void monotonicity(CliOptions o) {
        List<Candidate> cs = defaultCandidates();
        int n = o.getInt("n", 3);
        int profiles = o.getInt("profiles", 5000);
        int seed = o.getInt("seed", 42);
        int threads = o.getInt("threads", 4);

        for (VotingMethod m : defaultMethods()) {
            MonotonicitySearch search = new MonotonicitySearch(m);
            MonotonicityChecker.Violation v = search.search(cs, n, profiles, seed, threads);
            if (v == null) {
                System.out.println(m.name() + ": нарушений не найдено на " + profiles + " профилях");
            } else {
                System.out.println(m.name() + ": НАРУШЕНИЕ");
                System.out.println("  профиль: " + v.profile());
                System.out.println("  победитель: " + v.winner());
                System.out.println("  бюллетень #" + v.ballotIndex()
                        + ", поднят с " + v.fromPosition() + " на " + v.toPosition());
                System.out.println("  было: " + v.before().winners());
                System.out.println("  стало: " + v.after().winners());
            }
        }
    }

    public static void all(CliOptions o) throws Exception {
        System.out.println("1. Генерация и сохранение");
        generate(o);

        System.out.println("\n2. Загрузка (round-trip)");
        load(o);

        System.out.println("\n3. Турнир");
        tournament(o);

        System.out.println("\n4. Поиск расхождений");
        divergence(o);

        System.out.println("\n5. Монотонность");
        monotonicity(o);
    }

    public static List<Candidate> defaultCandidates() {
        return List.of(
                new Candidate("A", "Аня"),
                new Candidate("B", "Боря"),
                new Candidate("C", "Вера"));
    }

    public static List<VotingMethod> defaultMethods() {
        return List.of(new Plurality(), new TwoRounds(), new Borda(), new Condorcet(), new STV());
    }

    private static BallotGenerator pickGenerator(CliOptions o, List<Candidate> cs) {
        String kind = o.get("gen", "ic");
        return switch (kind) {
            case "ic" -> new ImpartialCultureGenerator();
            case "fixed" -> new FixedOrderGenerator(cs);
            case "peaked" -> new SinglePeakedGenerator();
            case "clustered" -> new ClusteredGenerator(
                    List.of(List.of(cs.get(0), cs.get(1), cs.get(2)),
                            List.of(cs.get(2), cs.get(1), cs.get(0))),
                    List.of(0.5, 0.5));
            default -> throw new IllegalArgumentException(
                    "неизвестный генератор: " + kind + " (ожидалось ic|fixed|peaked|clustered)");
        };
    }
}