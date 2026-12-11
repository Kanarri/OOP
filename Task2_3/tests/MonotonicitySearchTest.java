package monotonicity;

import generator.*;
import method.*;
import model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MonotonicitySearchTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");
    private final List<Candidate> cs = List.of(a, b, c);

    // ---------- детерминизм ----------

    @Test
    void deterministicBySeed_sameThreads() {
        MonotonicitySearch s1 = new MonotonicitySearch(new Borda());
        MonotonicitySearch s2 = new MonotonicitySearch(new Borda());

        var v1 = s1.search(cs, 3, 1000, 42L, 4);
        var v2 = s2.search(cs, 3, 1000, 42L, 4);

        assertEquals(v1 == null, v2 == null);
        if (v1 != null) {
            assertEquals(v1.profile(), v2.profile());
            assertEquals(v1.ballotIndex(), v2.ballotIndex());
            assertEquals(v1.winner(), v2.winner());
        }
    }

    @Test
    void deterministicBySeed_differentThreads() {
        MonotonicitySearch s1 = new MonotonicitySearch(new Borda());
        MonotonicitySearch s4 = new MonotonicitySearch(new Borda());

        var v1 = s1.search(cs, 3, 1000, 42L, 1);
        var v4 = s4.search(cs, 3, 1000, 42L, 4);

        assertEquals(v1 == null, v4 == null);
        if (v1 != null) {
            assertEquals(v1.profile(), v4.profile());
            assertEquals(v1.ballotIndex(), v4.ballotIndex());
        }
    }

    @Test
    void sameSeed_sameResult() {
        MonotonicitySearch s = new MonotonicitySearch(new STV());
        var v1 = s.search(cs, 3, 500, 7L, 2);
        var v2 = s.search(cs, 3, 500, 7L, 2);
        assertEquals(v1 == null, v2 == null);
        if (v1 != null) assertEquals(v1.profile(), v2.profile());
    }

    @Test
    void differentSeeds_mayGiveDifferentResults() {
        MonotonicitySearch s = new MonotonicitySearch(new Borda());
        var v1 = s.search(cs, 5, 1000, 1L, 4);
        var v2 = s.search(cs, 5, 1000, 2L, 4);
        // не гарантируем различие, но если оба null или оба не-null — тоже ок
        if (v1 != null && v2 != null) {
            // профили могут совпасть, это не ошибка
            assertNotNull(v1.profile());
            assertNotNull(v2.profile());
        }
    }

    // ---------- монотонные методы ----------

    @Test
    void plurality_noViolationOnLargeSample() {
        MonotonicitySearch s = new MonotonicitySearch(new Plurality());
        assertNull(s.search(cs, 3, 1000, 42L, 4),
                "Plurality монотонен — нарушений быть не должно");
    }

    @Test
    void plurality_noViolation_n5() {
        MonotonicitySearch s = new MonotonicitySearch(new Plurality());
        assertNull(s.search(cs, 5, 1000, 42L, 4));
    }

    @Test
    void condorcet_noViolationOnLargeSample() {
        MonotonicitySearch s = new MonotonicitySearch(new Condorcet());
        assertNull(s.search(cs, 5, 1000, 42L, 4),
                "Condorcet монотонен — нарушений быть не должно");
    }

    // ---------- fake-метод через search ----------

    @Test
    void fakeNonMonotonic_foundQuickly() {
        VotingMethod fake = new VotingMethod() {
            @Override public String name() { return "fake"; }
            @Override public result.Result count(Election e) {
                var first = new java.util.LinkedHashMap<Candidate, Integer>();
                for (Candidate c : e.candidates()) first.put(c, 0);
                for (Ballot b : e.ballots()) first.merge(b.ranking().get(0), 1, Integer::sum);
                boolean allSame = e.ballots().stream()
                        .map(b -> b.ranking().get(0)).distinct().count() == 1;
                Candidate winner = allSame
                        ? e.candidates().stream()
                        .filter(c -> !c.equals(e.ballots().get(0).ranking().get(0)))
                        .findFirst().orElseThrow()
                        : first.entrySet().stream()
                        .max(java.util.Map.Entry.comparingByValue()).orElseThrow().getKey();
                return new result.Result(List.of(winner), false,
                        List.of(new result.ProtocolStep(1, first, List.of(), "fake")));
            }
        };
        MonotonicitySearch s = new MonotonicitySearch(fake, new ImpartialCultureGenerator());
        var v = s.search(cs, 3, 200, 1L, 2);
        // fake ломается на профилях, где все первые одинаковы — таких на 200 профилях
        // по 3 бюллетеня должно хватить
        assertNotNull(v, "fake-метод должен дать нарушение");
        assertFalse(v.after().winners().contains(v.winner()));
    }

    // ---------- исключения ----------

    @Test
    void exceptionPropagates() {
        VotingMethod broken = new VotingMethod() {
            @Override public String name() { return "broken"; }
            @Override public result.Result count(Election e) {
                throw new IllegalStateException("boom");
            }
        };
        MonotonicitySearch s = new MonotonicitySearch(broken);
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> s.search(cs, 3, 10, 1L, 2));
        assertNotNull(ex.getCause());
        assertEquals("boom", ex.getCause().getMessage());
    }

    @Test
    void invalidArgs_throw() {
        MonotonicitySearch s = new MonotonicitySearch(new Plurality());
        assertThrows(IllegalArgumentException.class, () -> s.search(List.of(), 3, 10, 1L, 1));
        assertThrows(IllegalArgumentException.class, () -> s.search(cs, 0, 10, 1L, 1));
        assertThrows(IllegalArgumentException.class, () -> s.search(cs, 3, 0, 1L, 1));
        assertThrows(IllegalArgumentException.class, () -> s.search(cs, 3, 10, 1L, 0));
        assertThrows(IllegalArgumentException.class, () -> s.search(null, 3, 10, 1L, 1));
    }

    @Test
    void nullMethod_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> new MonotonicitySearch(null));
    }

    @Test
    void nullGenerator_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> new MonotonicitySearch(new Plurality(), null));
    }

    // ---------- кастомный генератор ----------

    @Test
    void customGenerator_used() {
        // фиксированный генератор — все A>B>C, нарушений нет
        MonotonicitySearch s = new MonotonicitySearch(
                new Plurality(), new FixedOrderGenerator(List.of(a, b, c)));
        assertNull(s.search(cs, 3, 50, 1L, 2));
    }

    // ---------- исчерпывающий fake через малый n ----------

    @Test
    void searchWithBallotCount1_noViolation() {
        // один бюллетень — поднимать нечего
        MonotonicitySearch s = new MonotonicitySearch(new Borda());
        assertNull(s.search(cs, 1, 100, 1L, 2));
    }
}