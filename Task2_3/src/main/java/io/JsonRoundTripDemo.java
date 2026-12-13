package io;

import method.*;
import model.*;
import runner.ElectionRunner;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Демо round-trip: Election -> JSON -> файл -> Election -> прогон методов.
 * Показывает, что после сохранения и загрузки методы дают тот же результат.
 */
public class JsonRoundTripDemo {

    public static void main(String[] args) throws Exception {
        Candidate a = new Candidate("A", "Аня");
        Candidate b = new Candidate("B", "Боря");
        Candidate c = new Candidate("C", "Вера");
        List<Candidate> cs = List.of(a, b, c);

        List<Ballot> ballots = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b)));

        Election original = new Election(cs, ballots);

        Path file = Path.of("election.json");
        ElectionIO io = new ElectionIO();
        io.save(original, file);
        System.out.println("Сохранено в " + file.toAbsolutePath());
        System.out.println("JSON");
        System.out.println(Files.readString(file));

        Election loaded = io.load(file);
        System.out.println("Загружено: кандидатов=" + loaded.candidateCount()
                + ", бюллетеней=" + loaded.ballotCount());

        List<VotingMethod> methods = List.of(
                new Plurality(), new TwoRounds(), new Borda(), new Condorcet(), new STV());
        ElectionRunner runner = new ElectionRunner(methods);

        Map<String, String> r1 = runner.winnersSummary(original);
        Map<String, String> r2 = runner.winnersSummary(loaded);

        System.out.println("\nРезультаты на исходном:");
        r1.forEach((m, w) -> System.out.println("  " + m + " -> " + w));

        System.out.println("\nРезультаты на загруженном:");
        r2.forEach((m, w) -> System.out.println("  " + m + " -> " + w));

        System.out.println("\nСовпало: " + r1.equals(r2));
    }
}