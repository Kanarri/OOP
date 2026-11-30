import method.*;
import model.*;
import result.Result;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CondorcetParadoxTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");

    private final Election paradox = new Election(
            List.of(a, b, c),
            List.of(
                    new Ballot(List.of(a, b, c)),
                    new Ballot(List.of(b, c, a)),
                    new Ballot(List.of(c, a, b))
            )
    );

    @Test
    void condorcetHasNoWinner() {
        Result r = new Condorcet().count(paradox);
        assertTrue(r.isCondorcetCycle());
        assertTrue(r.winners().isEmpty());
    }

    @Test
    void pluralityIsNotCycle() {
        Result r = new Plurality().count(paradox);
        assertFalse(r.isCondorcetCycle());
        assertTrue(r.isTie());
    }

    @Test
    void sameBallotsDifferentOutcomes() {
        Result condorcet = new Condorcet().count(paradox);
        Result plurality = new Plurality().count(paradox);

        assertTrue(condorcet.isCondorcetCycle());
        assertFalse(plurality.isCondorcetCycle());
        assertNotEquals(condorcet.isCondorcetCycle(), plurality.isCondorcetCycle());
    }
}