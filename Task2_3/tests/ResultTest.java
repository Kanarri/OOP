import result.*;
import model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ResultTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final ProtocolStep step = new ProtocolStep(1, Map.of(a, 1), List.of(), "test");

    @Test
    void winner() {
        Result r = new Result(List.of(a), false, List.of(step));
        assertTrue(r.hasSingleWinner());
        assertFalse(r.isTie());
        assertFalse(r.isCondorcetCycle());
        assertEquals(a, r.singleWinner());
    }

    @Test
    void tie() {
        Result r = new Result(List.of(a, b), false, List.of(step));
        assertFalse(r.hasSingleWinner());
        assertTrue(r.isTie());
        assertThrows(IllegalStateException.class, r::singleWinner);
    }

    @Test
    void condorcetCycle() {
        Result r = new Result(List.of(), true, List.of(step));
        assertTrue(r.isCondorcetCycle());
        assertFalse(r.isTie());
        assertFalse(r.hasSingleWinner());
    }

    @Test
    void rejectsEmptyWinnersWithoutCycle() {
        assertThrows(IllegalArgumentException.class,
                () -> new Result(List.of(), false, List.of(step)));
    }

    @Test
    void rejectsWinnersWithCycle() {
        assertThrows(IllegalArgumentException.class,
                () -> new Result(List.of(a), true, List.of(step)));
    }

    @Test
    void rejectsEmptyProtocol() {
        assertThrows(IllegalArgumentException.class,
                () -> new Result(List.of(a), false, List.of()));
    }
}