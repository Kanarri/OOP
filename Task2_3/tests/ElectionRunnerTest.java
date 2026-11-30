import result.Result;
import runner.*;
import method.*;
import model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ElectionRunnerTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");

    private Election election() {
        return new Election(List.of(a, b, c), List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b))
        ));
    }

    @Test
    void rejectsEmptyMethods() {
        assertThrows(IllegalArgumentException.class, () -> new ElectionRunner(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ElectionRunner(null));
    }

    @Test
    void runAllReturnsAllMethods() {
        ElectionRunner runner = new ElectionRunner(List.of(
                new Plurality(), new Borda(), new Condorcet()
        ));
        Map<VotingMethod, Result> results = runner.runAll(election());
        assertEquals(3, results.size());
    }

    @Test
    void winnersSummaryShowsCondorcetCycle() {
        ElectionRunner runner = new ElectionRunner(List.of(
                new Plurality(), new Condorcet()
        ));
        Map<String, String> table = runner.winnersSummary(election());
        assertEquals("нет победителя Кондорсе", table.get("Метод Кондорсе"));
    }

    @Test
    void runAllDistricts() {
        District north = new District("north", List.of(a, b, c));
        List<Voter> voters = List.of(
                new Voter("v1", "north", new Ballot(List.of(a, b, c))),
                new Voter("v2", "north", new Ballot(List.of(b, c, a))),
                new Voter("v3", "north", new Ballot(List.of(c, a, b)))
        );
        Map<String, Election> byDistrict = ElectionAssembler.forAllDistricts(
                List.of(north), voters);

        ElectionRunner runner = new ElectionRunner(List.of(new Condorcet()));
        Map<String, Map<String, String>> all = runner.runAllDistricts(byDistrict);

        assertEquals(1, all.size());
        assertEquals("нет победителя Кондорсе", all.get("north").get("Метод Кондорсе"));
    }
}