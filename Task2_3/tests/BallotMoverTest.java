import model.Ballot;
import model.Candidate;
import monotonicity.BallotMover;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BallotMoverTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");
    private final Candidate d = new Candidate("D", "Дима");

    // ---------- корректный подъём ----------

    @Test
    void lift_toFirst() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        Ballot lifted = BallotMover.lift(ballot, c, 0);
        assertEquals(List.of(c, a, b), lifted.ranking());
    }

    @Test
    void lift_toMiddle() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        Ballot lifted = BallotMover.lift(ballot, c, 1);
        assertEquals(List.of(a, c, b), lifted.ranking());
    }

    @Test
    void lift_fromLastToFirst_longBallot() {
        Ballot ballot = new Ballot(List.of(a, b, c, d));
        Ballot lifted = BallotMover.lift(ballot, d, 0);
        assertEquals(List.of(d, a, b, c), lifted.ranking());
    }

    @Test
    void lift_fromLastToSecond_longBallot() {
        Ballot ballot = new Ballot(List.of(a, b, c, d));
        Ballot lifted = BallotMover.lift(ballot, d, 1);
        assertEquals(List.of(a, d, b, c), lifted.ranking());
    }

    @Test
    void lift_fromMiddle_upOne() {
        Ballot ballot = new Ballot(List.of(a, b, c, d));
        Ballot lifted = BallotMover.lift(ballot, c, 1);
        assertEquals(List.of(a, c, b, d), lifted.ranking());
    }

    @Test
    void lift_fromMiddle_upTwo() {
        Ballot ballot = new Ballot(List.of(a, b, c, d));
        Ballot lifted = BallotMover.lift(ballot, c, 0);
        assertEquals(List.of(c, a, b, d), lifted.ranking());
    }

    // ---------- сохранение относительного порядка ----------

    @Test
    void lift_preservesRelativeOrderOfOthers() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        Ballot lifted = BallotMover.lift(ballot, c, 0);
        assertTrue(lifted.positionOf(a) < lifted.positionOf(b));
    }

    @Test
    void lift_preservesRelativeOrderOfOthers_long() {
        Ballot ballot = new Ballot(List.of(a, b, c, d));
        Ballot lifted = BallotMover.lift(ballot, d, 1);
        assertTrue(lifted.positionOf(a) < lifted.positionOf(b));
        assertTrue(lifted.positionOf(b) < lifted.positionOf(c));
    }

    @Test
    void lift_onlyMovesTargetCandidate() {
        Ballot ballot = new Ballot(List.of(a, b, c, d));
        Ballot lifted = BallotMover.lift(ballot, c, 0);
        // все, кроме c, сохранили относительный порядок
        assertEquals(List.of(a, b, d), lifted.ranking().stream()
                .filter(x -> !x.equals(c)).toList());
    }

    // ---------- иммутабельность ----------

    @Test
    void lift_originalUnchanged() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        BallotMover.lift(ballot, c, 0);
        assertEquals(List.of(a, b, c), ballot.ranking(),
                "исходный бюллетень не должен меняться");
    }

    @Test
    void lift_originalUnchanged_long() {
        Ballot ballot = new Ballot(List.of(a, b, c, d));
        BallotMover.lift(ballot, d, 0);
        assertEquals(List.of(a, b, c, d), ballot.ranking());
    }

    // ---------- размер и состав ----------

    @Test
    void lift_preservesSize() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        Ballot lifted = BallotMover.lift(ballot, c, 0);
        assertEquals(ballot.size(), lifted.size());
    }

    @Test
    void lift_preservesCandidateSet() {
        Ballot ballot = new Ballot(List.of(a, b, c, d));
        Ballot lifted = BallotMover.lift(ballot, d, 1);
        assertEquals(
                ballot.ranking().stream().map(Candidate::id).sorted().toList(),
                lifted.ranking().stream().map(Candidate::id).sorted().toList());
    }

    @Test
    void lift_positionOfTargetEqualsTarget() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        Ballot lifted = BallotMover.lift(ballot, c, 0);
        assertEquals(0, lifted.positionOf(c));
    }

    // ---------- ошибки ----------

    @Test
    void lift_targetEqualsCurrent_throws() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        assertThrows(IllegalArgumentException.class, () -> BallotMover.lift(ballot, c, 2));
    }

    @Test
    void lift_targetGreaterThanCurrent_throws() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        assertThrows(IllegalArgumentException.class, () -> BallotMover.lift(ballot, c, 3));
    }

    @Test
    void lift_negativeTarget_throws() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        assertThrows(IllegalArgumentException.class, () -> BallotMover.lift(ballot, c, -1));
    }

    @Test
    void lift_candidateNotInBallot_throws() {
        Ballot ballot = new Ballot(List.of(a, b));
        assertThrows(IllegalArgumentException.class, () -> BallotMover.lift(ballot, c, 0));
    }

    @Test
    void lift_nullBallot_throws() {
        assertThrows(IllegalArgumentException.class, () -> BallotMover.lift(null, a, 0));
    }

    @Test
    void lift_nullCandidate_throws() {
        Ballot ballot = new Ballot(List.of(a, b, c));
        assertThrows(IllegalArgumentException.class, () -> BallotMover.lift(ballot, null, 0));
    }

    @Test
    void lift_firstCandidate_throws() {
        // a уже первый — поднимать некуда
        Ballot ballot = new Ballot(List.of(a, b, c));
        assertThrows(IllegalArgumentException.class, () -> BallotMover.lift(ballot, a, 0));
    }
}