import model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ElectionTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");

    @Test
    void validElection() {
        Election e = new Election(List.of(a, b, c),
                List.of(new Ballot(List.of(a, b, c))));
        assertEquals(3, e.candidateCount());
        assertEquals(1, e.ballotCount());
    }

    @Test
    void rejectsEmptyLists() {
        assertThrows(IllegalArgumentException.class,
                () -> new Election(List.of(), List.of(new Ballot(List.of(a)))));
        assertThrows(IllegalArgumentException.class,
                () -> new Election(List.of(a), List.of()));
    }

    @Test
    void rejectsDuplicateCandidates() {
        assertThrows(IllegalArgumentException.class,
                () -> new Election(List.of(a, a), List.of(new Ballot(List.of(a)))));
    }

    @Test
    void rejectsIncompleteBallot() {
        assertThrows(IllegalArgumentException.class,
                () -> new Election(List.of(a, b, c), List.of(new Ballot(List.of(a, b)))));
    }

    @Test
    void rejectsForeignCandidateInBallot() {
        Candidate x = new Candidate("X", "Чужой");
        assertThrows(IllegalArgumentException.class,
                () -> new Election(List.of(a, b, c), List.of(new Ballot(List.of(a, b, x)))));
    }
}