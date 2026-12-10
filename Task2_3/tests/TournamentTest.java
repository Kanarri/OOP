import generator.*;
import method.*;
import model.*;
import tournament.*;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class TournamentTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");
    private final List<Candidate> cs = List.of(a, b, c);

    private List<VotingMethod> methods() {
        return List.of(new Plurality(), new TwoRounds(), new Borda(), new Condorcet(), new STV());
    }

    @Test
    void runRandom_deterministicBySeed() {
        Tournament t1 = new Tournament(methods());
        Tournament t2 = new Tournament(methods());

        var r1 = t1.runRandom(cs, 3, 50, 7L);
        var r2 = t2.runRandom(cs, 3, 50, 7L);

        assertEquals(r1.rows().size(), r2.rows().size());
        for (int i = 0; i < r1.rows().size(); i++) {
            assertEquals(r1.rows().get(i).profile(), r2.rows().get(i).profile());
            assertEquals(r1.rows().get(i).outcomes(), r2.rows().get(i).outcomes());
        }
    }

    @Test
    void runRandom_rowsCountMatches() {
        Tournament t = new Tournament(methods());
        var r = t.runRandom(cs, 3, 100, 1L);
        assertEquals(100, r.rows().size());
    }

    @Test
    void runRandom_statsCoverAllMethods() {
        Tournament t = new Tournament(methods());
        var r = t.runRandom(cs, 3, 20, 1L);
        assertEquals(methods().size(), r.stats().size());
        for (var s : r.stats()) {
            assertEquals(20, s.profiles());
        }
    }

    @Test
    void runOnProfiles_unanimous_singleOutcome() {
        // все голосуют A>B>C -> все методы выбирают A
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)));
        Tournament t = new Tournament(methods());
        var r = t.runOnProfiles(cs, List.of(profile));

        Tournament.Row row = r.rows().get(0);
        for (var entry : row.outcomes().entrySet()) {
            assertEquals("A", entry.getValue(),
                    "метод " + entry.getKey() + " должен выбрать A");
        }
    }

    @Test
    void runOnProfiles_condorcetCycle_containsCycle() {
        // классический цикл
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b)));
        Tournament t = new Tournament(methods());
        var r = t.runOnProfiles(cs, List.of(profile));

        Tournament.Row row = r.rows().get(0);
        assertEquals("ЦИКЛ", row.outcomes().get("Метод Кондорсе"));
    }

    @Test
    void runOnProfiles_tie_containsTie() {
        // ничья A и B по первым местам
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, a, c)));
        Tournament t = new Tournament(List.of(new Plurality()));
        var r = t.runOnProfiles(cs, List.of(profile));

        assertTrue(r.rows().get(0).outcomes().get("Относ. большинство").startsWith("НИЧЬЯ"));
    }

    @Test
    void stats_uniqueAndMajority_countedCorrectly() {
        // профиль с циклом: Condorcet даёт ЦИКЛ (уникально), остальные — кого-то одного
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b)));
        Tournament t = new Tournament(methods());
        var r = t.runOnProfiles(cs, List.of(profile));

        Tournament.MethodStats condorcet = r.stats().stream()
                .filter(s -> s.methodName().equals("Метод Кондорсе"))
                .findFirst().orElseThrow();

        assertEquals(1, condorcet.cycles());
        assertEquals(1, condorcet.uniqueOutcomes(), "ЦИКЛ — уникальный исход");
    }

    @Test
    void toTable_nonEmpty() {
        Tournament t = new Tournament(methods());
        var r = t.runRandom(cs, 3, 5, 1L);
        String table = r.toTable();
        assertTrue(table.contains("АГРЕГАТЫ"));
        assertTrue(table.contains("Метод Борда"));
    }

    @Test
    void invalidArgs_throw() {
        Tournament t = new Tournament(methods());
        assertThrows(IllegalArgumentException.class, () -> t.runRandom(List.of(), 3, 10, 1L));
        assertThrows(IllegalArgumentException.class, () -> t.runRandom(cs, 0, 10, 1L));
        assertThrows(IllegalArgumentException.class, () -> t.runRandom(cs, 3, 0, 1L));
    }

    @Test
    void constructor_invalidArgs() {
        assertThrows(IllegalArgumentException.class, () -> new Tournament(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Tournament(null));
        assertThrows(IllegalArgumentException.class,
                () -> new Tournament(java.util.Arrays.asList((VotingMethod) null)));
    }
}