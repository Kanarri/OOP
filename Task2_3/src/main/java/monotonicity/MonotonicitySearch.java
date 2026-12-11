package monotonicity;

import generator.BallotGenerator;
import generator.ImpartialCultureGenerator;
import method.VotingMethod;
import model.Ballot;
import model.Candidate;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Поиск нарушений монотонности на множестве случайных профилей.
 *
 * Профили независимы -> параллельно. Детерминизм: seed профиля = seed + p,
 * результат собирается в порядке p, первое найденное нарушение не зависит
 * от числа потоков.
 */
public final class MonotonicitySearch {

    private final VotingMethod method;
    private final BallotGenerator generator;

    public MonotonicitySearch(VotingMethod method) {
        this(method, new ImpartialCultureGenerator());
    }

    public MonotonicitySearch(VotingMethod method, BallotGenerator generator) {
        if (method == null) throw new IllegalArgumentException("method is null");
        if (generator == null) throw new IllegalArgumentException("generator is null");
        this.method = method;
        this.generator = generator;
    }

    /**
     * Прогоняет {@code profilesCount} случайных профилей по {@code ballotCount}
     * бюллетеней. Возвращает первое найденное нарушение или {@code null}.
     */
    public MonotonicityChecker.Violation search(
            List<Candidate> candidates,
            int ballotCount,
            int profilesCount,
            long seed,
            int threads
    ) {
        if (candidates == null || candidates.isEmpty())
            throw new IllegalArgumentException("candidates is null or empty");
        if (ballotCount < 1) throw new IllegalArgumentException("ballotCount < 1");
        if (profilesCount < 1) throw new IllegalArgumentException("profilesCount < 1");
        if (threads < 1) throw new IllegalArgumentException("threads < 1");

        List<Candidate> cs = List.copyOf(candidates);
        MonotonicityChecker checker = new MonotonicityChecker(method);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<MonotonicityChecker.Violation>> futures = new ArrayList<>(profilesCount);
            for (int p = 0; p < profilesCount; p++) {
                final long profileSeed = seed + p;
                futures.add(pool.submit(() -> {
                    Random rnd = new Random(profileSeed);
                    List<Ballot> profile = generator.generate(cs, ballotCount, rnd);
                    return checker.findViolation(cs, profile);
                }));
            }

            for (Future<MonotonicityChecker.Violation> f : futures) {
                try {
                    MonotonicityChecker.Violation v = f.get();
                    if (v != null) return v;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("поиск прерван", e);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    throw new RuntimeException("ошибка при проверке профиля", cause);
                }
            }
            return null;
        } finally {
            pool.shutdown();
        }
    }
}