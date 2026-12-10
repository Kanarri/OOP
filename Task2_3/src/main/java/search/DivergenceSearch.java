package search;

import generator.*;
import method.VotingMethod;
import model.*;
import result.*;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Поиск профилей (наборов бюллетеней), на которых методы голосования
 * максимально расходятся.
 *
 * Мера расхождения: число различных исходов, которые дали методы
 * на одном профиле. Исход это "id победителя", "НИЧЬЯ:{id,id,...}"
 * или "ЦИКЛ" (цикл Кондорсе).
 *
 * Поиск параллельный: каждый профиль считается в отдельной задаче,
 * один пул потоков на весь поиск, результат детерминирован по seed.
 */
public final class DivergenceSearch {

    /** Результат для одного профиля: сам профиль, мера расхождения и исходы по методам. */
    public record ProfileScore(
            List<Ballot> profile,
            int distinctOutcomes,
            Map<String, String> outcomesByMethod
    ) {
        public ProfileScore {
            profile = List.copyOf(profile);
            outcomesByMethod = Map.copyOf(outcomesByMethod);
        }
    }

    private final List<VotingMethod> methods;
    private final BallotGenerator generator;

    public DivergenceSearch(List<VotingMethod> methods) {
        this(methods, new ImpartialCultureGenerator());
    }

    public DivergenceSearch(List<VotingMethod> methods, BallotGenerator generator) {
        if (methods == null || methods.isEmpty()) {
            throw new IllegalArgumentException("methods is null or empty");
        }
        if (generator == null) {
            throw new IllegalArgumentException("generator is null");
        }
        for (VotingMethod m : methods) {
            if (m == null) throw new IllegalArgumentException("methods contains null");
        }
        this.methods = List.copyOf(methods);
        this.generator = generator;
    }

    /**
     * Случайная выборка {@code profilesCount} профилей; возвращает топ-{@code topN}
     * по числу различных исходов (по убыванию), с тай-брейком по хэшу профиля.
     *
     * @param candidates кандидаты округа (не пусто)
     * @param ballotCount число бюллетеней в профиле (>= 1)
     * @param profilesCount сколько профилей сгенерировать (>= 1)
     * @param topN сколько лучших вернуть (>= 1)
     * @param seed seed для воспроизводимости
     * @param threads число потоков (>= 1)
     */
    public List<ProfileScore> searchRandom(
            List<Candidate> candidates,
            int ballotCount,
            int profilesCount,
            int topN,
            long seed,
            int threads
    ) {
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalArgumentException("candidates is null or empty");
        }
        if (ballotCount < 1) throw new IllegalArgumentException("ballotCount < 1");
        if (profilesCount < 1) throw new IllegalArgumentException("profilesCount < 1");
        if (topN < 1) throw new IllegalArgumentException("topN < 1");
        if (threads < 1) throw new IllegalArgumentException("threads < 1");

        List<Candidate> cs = List.copyOf(candidates);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<ProfileScore>> futures = new ArrayList<>(profilesCount);
            for (int p = 0; p < profilesCount; p++) {
                final long profileSeed = seed + p;
                futures.add(pool.submit(() -> evaluateOne(cs, ballotCount, profileSeed)));
            }

            List<ProfileScore> all = new ArrayList<>(profilesCount);
            for (Future<ProfileScore> f : futures) {
                try {
                    all.add(f.get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("поиск прерван", e);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    throw new RuntimeException("ошибка при подсчёте профиля", cause);
                }
            }

            all.sort(Comparator
                    .comparingInt(ProfileScore::distinctOutcomes).reversed()
                    .thenComparingInt(ps -> ps.profile().hashCode()));

            int limit = Math.min(topN, all.size());
            return List.copyOf(all.subList(0, limit));
        } finally {
            pool.shutdown();
        }
    }

    /** Полный (исчерпывающий) перебор всех профилей для малых k и n. */
    public List<ProfileScore> searchExhaustive(
            List<Candidate> candidates,
            int ballotCount,
            int topN
    ) {
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalArgumentException("candidates is null or empty");
        }
        if (ballotCount < 1) throw new IllegalArgumentException("ballotCount < 1");
        if (topN < 1) throw new IllegalArgumentException("topN < 1");

        List<Candidate> cs = List.copyOf(candidates);
        List<List<Candidate>> permutations = permutations(cs);

        List<ProfileScore> all = new ArrayList<>();
        int[] idx = new int[ballotCount];
        long total = (long) Math.pow(permutations.size(), ballotCount);

        for (long c = 0; c < total; c++) {
            List<Ballot> profile = new ArrayList<>(ballotCount);
            for (int i = 0; i < ballotCount; i++) {
                profile.add(new Ballot(permutations.get(idx[i])));
            }
            all.add(evaluateProfile(cs, profile));

            int pos = 0;
            while (pos < ballotCount) {
                idx[pos]++;
                if (idx[pos] < permutations.size()) break;
                idx[pos] = 0;
                pos++;
            }
        }

        all.sort(Comparator
                .comparingInt(ProfileScore::distinctOutcomes).reversed()
                .thenComparingInt(ps -> ps.profile().hashCode()));

        int limit = Math.min(topN, all.size());
        return List.copyOf(all.subList(0, limit));
    }
    
    private ProfileScore evaluateOne(List<Candidate> candidates, int ballotCount, long profileSeed) {
        Random rnd = new Random(profileSeed);
        List<Ballot> profile = generator.generate(candidates, ballotCount, rnd);
        return evaluateProfile(candidates, profile);
    }

    private ProfileScore evaluateProfile(List<Candidate> candidates, List<Ballot> profile) {
        Election election = new Election(candidates, profile);

        Map<String, String> outcomes = new LinkedHashMap<>();
        Set<String> distinct = new HashSet<>();
        for (VotingMethod m : methods) {
            String key = outcomeKey(m.count(election));
            outcomes.put(m.name(), key);
            distinct.add(key);
        }

        return new ProfileScore(profile, distinct.size(), outcomes);
    }

    /** Строковый ключ исхода: "A", "НИЧЬЯ:{A,B}", "ЦИКЛ". */
    public static String outcomeKey(Result r) {
        if (r == null) throw new IllegalArgumentException("result is null");
        if (r.isCondorcetCycle()) return "ЦИКЛ";
        if (r.hasSingleWinner()) return r.singleWinner().id();
        List<String> ids = r.winners().stream().map(Candidate::id).sorted().toList();
        return "НИЧЬЯ:{" + String.join(",", ids) + "}";
    }

    private static List<List<Candidate>> permutations(List<Candidate> items) {
        List<List<Candidate>> out = new ArrayList<>();
        permute(new ArrayList<>(items), 0, out);
        return out;
    }

    private static void permute(List<Candidate> arr, int k, List<List<Candidate>> out) {
        if (k == arr.size()) {
            out.add(List.copyOf(arr));
            return;
        }
        for (int i = k; i < arr.size(); i++) {
            java.util.Collections.swap(arr, k, i);
            permute(arr, k + 1, out);
            java.util.Collections.swap(arr, k, i);
        }
    }
}