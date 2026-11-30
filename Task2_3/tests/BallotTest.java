import model.*;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BallotTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");

    @Test
    void rejectsNullEmptyAndDuplicates() {
        assertThrows(IllegalArgumentException.class, () -> new Ballot(null));
        assertThrows(IllegalArgumentException.class, () -> new Ballot(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Ballot(List.of(a, a)));
    }

    @Test
    void defensiveCopy() {
        List<Candidate> src = new ArrayList<>(List.of(a, b, c));
        Ballot ballot = new Ballot(src);
        src.clear();
        assertEquals(3, ballot.size());
        assertThrows(UnsupportedOperationException.class, () -> ballot.ranking().add(a));
    }

    @Test
    void positionOf() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        assertEquals(0, ballot.positionOf(a));
        assertEquals(2, ballot.positionOf(c));
        assertEquals(-1, ballot.positionOf(new Candidate("X", "Чужой")));
    }

    @Test
    void isFirstUpperThanSecond() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        assertTrue(ballot.isFirstUpperThanSecond(a, b));
        assertFalse(ballot.isFirstUpperThanSecond(b, a));
        assertThrows(IllegalArgumentException.class,
                () -> ballot.isFirstUpperThanSecond(a, new Candidate("X", "Чужой")));
    }
}