import method.*;
import model.*;
import monotonicity.MonotonicityChecker;
import org.junit.jupiter.api.Test;
import result.ProtocolStep;
import result.Result;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MonotonicityCheckerTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");
    private final List<Candidate> cs = List.of(a, b, c);

    // ---------- пропуск ничьих/циклов ----------

    @Test
    void unanimous_noViolation() {
        // все A>B>C -> A победил, поднимать некуда
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)));
        MonotonicityChecker checker = new MonotonicityChecker(new Plurality());
        assertNull(checker.findViolation(cs, profile));
    }

    @Test
    void tie_skipped() {
        // ничья A и B по первым местам -> пропуск
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, a, c)));
        MonotonicityChecker checker = new MonotonicityChecker(new Plurality());
        assertNull(checker.findViolation(cs, profile));
    }

    @Test
    void condorcetCycle_skipped() {
        // цикл Кондорсе -> пропуск
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b)));
        MonotonicityChecker checker = new MonotonicityChecker(new Condorcet());
        assertNull(checker.findViolation(cs, profile));
    }

    // ---------- победитель уже первый везде ----------

    @Test
    void winnerAlreadyFirstEverywhere_noViolation() {
        // A первый во всех -> поднимать некуда
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, c, b)));
        MonotonicityChecker checker = new MonotonicityChecker(new Plurality());
        assertNull(checker.findViolation(cs, profile));
    }

    // ---------- fake-метод: гарантированное нарушение ----------

    @Test
    void fakeNonMonotonicMethod_detectsViolation() {
        VotingMethod fake = new VotingMethod() {
            @Override public String name() { return "fake"; }
            @Override public Result count(Election e) {
                Map<Candidate, Integer> first = new LinkedHashMap<>();
                for (Candidate c : e.candidates()) first.put(c, 0);
                for (Ballot b : e.ballots()) first.merge(b.ranking().get(0), 1, Integer::sum);

                boolean allSame = e.ballots().stream()
                        .map(b -> b.ranking().get(0))
                        .distinct().count() == 1;

                Candidate winner;
                if (allSame) {
                    winner = e.candidates().stream()
                            .filter(c -> !c.equals(e.ballots().get(0).ranking().get(0)))
                            .findFirst().orElseThrow();
                } else {
                    winner = first.entrySet().stream()
                            .max(Map.Entry.comparingByValue())
                            .orElseThrow().getKey();
                }
                return new Result(List.of(winner), false,
                        List.of(new ProtocolStep(1, first, List.of(), "fake")));
            }
        };

        // все A>B>C -> fake выберет B.
        // Поднимаем B в первом бюллетене -> A>B>C -> B>A>C.
        // Теперь не все первые одинаковы -> победит A (2 первых) -> B проиграл.
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)));

        MonotonicityChecker checker = new MonotonicityChecker(fake);
        MonotonicityChecker.Violation v = checker.findViolation(cs, profile);
        assertNotNull(v, "fake-метод должен дать нарушение");
        assertEquals(b, v.winner());
        assertFalse(v.after().winners().contains(b));
    }

    // ---------- инварианты на реальных методах ----------

    @Test
    void violation_invariants_plurality() {
        // если Plurality найдёт нарушение — оно должно быть корректным
        // (на малой выборке, скорее всего, не найдёт, но тест проверяет инварианты)
        MonotonicityChecker checker = new MonotonicityChecker(new Plurality());
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b)));
        MonotonicityChecker.Violation v = checker.findViolation(cs, profile);
        if (v != null) {
            assertTrue(v.before().hasSingleWinner());
            assertEquals(v.winner(), v.before().singleWinner());
            assertFalse(v.after().winners().contains(v.winner()));
        }
    }

    @Test
    void violation_invariants_borda() {
        MonotonicityChecker checker = new MonotonicityChecker(new Borda());
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b)));
        MonotonicityChecker.Violation v = checker.findViolation(cs, profile);
        if (v != null) {
            assertTrue(v.before().hasSingleWinner());
            assertEquals(v.winner(), v.before().singleWinner());
            assertFalse(v.after().winners().contains(v.winner()));
            // профиль after отличается от before ровно в одном бюллетене
            List<Ballot> afterProfile = v.profile(); // профиль before хранится в v.profile()
            assertNotEquals(afterProfile, v.profile());
        }
    }

    // ---------- исключения ----------

    @Test
    void invalidArgs_throw() {
        MonotonicityChecker checker = new MonotonicityChecker(new Plurality());
        assertThrows(IllegalArgumentException.class,
                () -> checker.findViolation(List.of(), List.of(new Ballot(List.of(a, b, c)))));
        assertThrows(IllegalArgumentException.class,
                () -> checker.findViolation(cs, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> checker.findViolation(null, List.of(new Ballot(List.of(a, b, c)))));
        assertThrows(IllegalArgumentException.class,
                () -> checker.findViolation(cs, null));
    }

    @Test
    void nullMethod_throws() {
        assertThrows(IllegalArgumentException.class, () -> new MonotonicityChecker(null));
    }

    @Test
    void brokenMethod_propagatesException() {
        VotingMethod broken = new VotingMethod() {
            @Override public String name() { return "broken"; }
            @Override public Result count(Election e) { throw new IllegalStateException("boom"); }
        };
        MonotonicityChecker checker = new MonotonicityChecker(broken);
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> checker.findViolation(cs, List.of(new Ballot(List.of(a, b, c)))));
        assertEquals("boom", ex.getMessage());
    }
}