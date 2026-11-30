import method.*;
import model.*;
import result.Result;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MethodTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");

    private Election election(List<Ballot> ballots) {
        return new Election(List.of(a, b, c), ballots);
    }

    //Plurality

    @Test
    void pluralityPicksMostFirstPlaces() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, c, b)),
                new Ballot(List.of(b, a, c))
        ));
        Result r = new Plurality().count(e);
        assertEquals(a, r.singleWinner());
    }

    @Test
    void pluralityTie() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, a, c))
        ));
        Result r = new Plurality().count(e);
        assertTrue(r.isTie());
    }

    //Borda

    @Test
    void bordaPoints() {
        // A>B>C: A=2,B=1,C=0; B>A>C: B=2,A=1,C=0
        // A=3, B=3, C=0 -> ничья A/B
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, a, c))
        ));
        Result r = new Borda().count(e);
        assertTrue(r.isTie());
        assertEquals(3, r.protocol().get(0).scores().get(a));
        assertEquals(3, r.protocol().get(0).scores().get(b));
        assertEquals(0, r.protocol().get(0).scores().get(c));
    }

    @Test
    void bordaSingleWinner() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, c, b)),
                new Ballot(List.of(b, a, c))
        ));
        Result r = new Borda().count(e);
        assertEquals(a, r.singleWinner());
    }

    //TwoRounds

    @Test
    void twoRoundsFirstRoundMajority() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, c, b)),
                new Ballot(List.of(a, b, c))
        ));
        Result r = new TwoRounds().count(e);
        assertEquals(a, r.singleWinner());
        assertEquals(1, r.protocol().size()); // победил в 1 туре
    }

    @Test
    void twoRoundsSecondRound() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, c, b)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(b, a, c)),
                new Ballot(List.of(c, b, a))
        ));
        Result r = new TwoRounds().count(e);
        assertEquals(b, r.singleWinner());
        assertEquals(2, r.protocol().size()); // два тура
    }

    // Condorcet

    @Test
    void condorcetWinner() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, c, b)),
                new Ballot(List.of(b, c, a))
        ));
        Result r = new Condorcet().count(e);
        assertEquals(a, r.singleWinner());
    }

    @Test
    void condorcetCycle() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b))
        ));
        Result r = new Condorcet().count(e);
        assertTrue(r.isCondorcetCycle());
        assertTrue(r.winners().isEmpty());
    }

    //STV

    @Test
    void stvMajorityFirstRound() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, c, b)),
                new Ballot(List.of(a, b, c))
        ));
        Result r = new STV().count(e);
        assertEquals(a, r.singleWinner());
    }

    @Test
    void stvTransfersVotes() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, c, b)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(b, a, c)),
                new Ballot(List.of(c, b, a))
        ));
        Result r = new STV().count(e);
        assertEquals(b, r.singleWinner());
    }

    @Test
    void stvLastStanding() {
        Election e = election(List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, a, c)),
                new Ballot(List.of(c, a, b))
        ));
        Result r = new STV().count(e);
        assertFalse(r.isCondorcetCycle());
        assertTrue(r.hasSingleWinner() || r.isTie());
    }
}