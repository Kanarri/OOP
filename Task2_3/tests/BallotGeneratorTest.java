import generator.*;
import model.*;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class BallotGeneratorTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");
    private final List<Candidate> candidates = List.of(a, b, c);

    // общие проверки
    private void assertValidBallots(List<Ballot> ballots, List<Candidate> candidates, int expectedCount) {
        assertEquals(expectedCount, ballots.size(), "неверное количество бюллетеней");
        for (Ballot ballot : ballots) {
            assertEquals(candidates.size(), ballot.size(), "бюллетень неполный");
            assertEquals(candidates.size(), new HashSet<>(ballot.ranking()).size(),
                    "в бюллетене дубли");
            assertTrue(candidates.containsAll(ballot.ranking()),
                    "бюллетень содержит кандидата не из списка");
        }
    }

    @Test
    void impartialCulture_deterministicWithSameSeed() {
        BallotGenerator gen = new ImpartialCultureGenerator();
        List<Ballot> first = gen.generate(candidates, 50, new Random(42));
        List<Ballot> second = gen.generate(candidates, 50, new Random(42));
        assertEquals(first, second, "при одинаковом seed результаты должны совпадать");
    }

    @Test
    void impartialCulture_validBallots() {
        BallotGenerator gen = new ImpartialCultureGenerator();
        List<Ballot> ballots = gen.generate(candidates, 100, new Random(1));
        assertValidBallots(ballots, candidates, 100);
    }

    @Test
    void impartialCulture_producesDifferentOrders() {
        BallotGenerator gen = new ImpartialCultureGenerator();
        List<Ballot> ballots = gen.generate(candidates, 200, new Random(7));
        long distinct = ballots.stream().distinct().count();
        assertTrue(distinct > 1, "равномерный генератор должен давать разные порядки");
    }

    @Test
    void impartialCulture_electionAcceptsBallots() {
        BallotGenerator gen = new ImpartialCultureGenerator();
        List<Ballot> ballots = gen.generate(candidates, 10, new Random(3));
        assertDoesNotThrow(() -> new Election(candidates, ballots));
    }

    @Test
    void fixedOrder_allBallotsSame() {
        List<Candidate> order = List.of(c, a, b);
        BallotGenerator gen = new FixedOrderGenerator(order);
        List<Ballot> ballots = gen.generate(candidates, 30, new Random(5));
        assertValidBallots(ballots, candidates, 30);
        for (Ballot ballot : ballots) {
            assertEquals(order, ballot.ranking(), "все бюллетени должны быть одинаковые");
        }
    }

    @Test
    void fixedOrder_ignoresRandom() {
        List<Candidate> order = List.of(b, c, a);
        BallotGenerator gen = new FixedOrderGenerator(order);
        List<Ballot> r1 = gen.generate(candidates, 10, new Random(1));
        List<Ballot> r2 = gen.generate(candidates, 10, new Random(999));
        assertEquals(r1, r2, "фиксированный генератор не должен зависеть от Random");
    }

    @Test
    void singlePeaked_deterministicWithSameSeed() {
        BallotGenerator gen = new SinglePeakedGenerator();
        List<Ballot> first = gen.generate(candidates, 50, new Random(11));
        List<Ballot> second = gen.generate(candidates, 50, new Random(11));
        assertEquals(first, second);
    }

    @Test
    void singlePeaked_validBallots() {
        BallotGenerator gen = new SinglePeakedGenerator();
        List<Ballot> ballots = gen.generate(candidates, 100, new Random(13));
        assertValidBallots(ballots, candidates, 100);
    }

    @Test
    void singlePeaked_firstIsPeakAndRestOrderedByDistance() {
        BallotGenerator gen = new SinglePeakedGenerator();
        List<Ballot> ballots = gen.generate(candidates, 100, new Random(17));
        for (Ballot ballot : ballots) {
            List<Candidate> ranking = ballot.ranking();
            Candidate peak = ranking.get(0);
            int peakIdx = candidates.indexOf(peak);
            List<Integer> distances = ranking.stream()
                    .map(c -> Math.abs(candidates.indexOf(c) - peakIdx))
                    .collect(Collectors.toList());
            List<Integer> sorted = new ArrayList<>(distances);
            Collections.sort(sorted);
            assertEquals(sorted, distances, "порядок должен быть по возрастанию расстояния от пика");
        }
    }

    @Test
    void singlePeaked_reachesAllPeaksOnLargeSample() {
        BallotGenerator gen = new SinglePeakedGenerator();
        List<Ballot> ballots = gen.generate(candidates, 200, new Random(19));
        Set<Candidate> peaks = ballots.stream()
                .map(b -> b.ranking().get(0))
                .collect(Collectors.toSet());
        assertEquals(new HashSet<>(candidates), peaks,
                "на большой выборке должны встретиться все возможные пики");
    }

    @Test
    void clustered_deterministicWithSameSeed() {
        BallotGenerator gen = new ClusteredGenerator(
                List.of(List.of(a, b, c), List.of(c, b, a)),
                List.of(0.5, 0.5));
        List<Ballot> first = gen.generate(candidates, 100, new Random(23));
        List<Ballot> second = gen.generate(candidates, 100, new Random(23));
        assertEquals(first, second);
    }

    @Test
    void clustered_validBallots() {
        BallotGenerator gen = new ClusteredGenerator(
                List.of(List.of(a, b, c), List.of(c, b, a)),
                List.of(0.5, 0.5));
        List<Ballot> ballots = gen.generate(candidates, 100, new Random(29));
        assertValidBallots(ballots, candidates, 100);
    }

    @Test
    void clustered_onlyConfiguredOrders() {
        List<Candidate> order1 = List.of(a, b, c);
        List<Candidate> order2 = List.of(c, b, a);
        BallotGenerator gen = new ClusteredGenerator(
                List.of(order1, order2),
                List.of(0.5, 0.5));
        List<Ballot> ballots = gen.generate(candidates, 200, new Random(31));
        Set<List<Candidate>> allowed = Set.of(order1, order2);
        for (Ballot ballot : ballots) {
            assertTrue(allowed.contains(ballot.ranking()),
                    "кластерный генератор выдал порядок вне конфигурации: " + ballot.ranking());
        }
    }

    @Test
    void clustered_weightsRoughlyRespected() {
        BallotGenerator gen = new ClusteredGenerator(
                List.of(List.of(a, b, c), List.of(c, b, a)),
                List.of(0.9, 0.1));
        List<Ballot> ballots = gen.generate(candidates, 2000, new Random(37));
        List<String> expectedIds = List.of(a.id(), b.id(), c.id());
        long firstCluster = ballots.stream()
                .filter(b -> b.ranking().stream().map(Candidate::id).toList().equals(expectedIds))
                .count();
        double ratio = firstCluster / (double) ballots.size();
        assertTrue(ratio > 0.8 && ratio < 0.98,
                "доля первого кластера=" + ratio + ", firstCluster=" + firstCluster);
    }

    @Test
    void clustered_electionAcceptsBallots() {
        BallotGenerator gen = new ClusteredGenerator(
                List.of(List.of(a, b, c), List.of(c, b, a)),
                List.of(0.5, 0.5));
        List<Ballot> ballots = gen.generate(candidates, 10, new Random(41));
        assertDoesNotThrow(() -> new Election(candidates, ballots));
    }
}