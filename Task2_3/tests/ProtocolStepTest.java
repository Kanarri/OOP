import result.*;
import model.Candidate;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ProtocolStepTest {

    private final Candidate a = new Candidate("A", "Аня");

    @Test
    void normalizesNulls() {
        ProtocolStep s = new ProtocolStep(1, Map.of(a, 1), null, null);
        assertEquals(List.of(), s.eliminated());
        assertEquals("", s.note());
    }

    @Test
    void rejectsBadRound() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProtocolStep(0, Map.of(a, 1), List.of(), "x"));
    }

    @Test
    void rejectsNullScores() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProtocolStep(1, null, List.of(), "x"));
    }
}