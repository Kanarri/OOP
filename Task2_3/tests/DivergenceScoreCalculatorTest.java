import method.*;
import model.*;
import result.*;
import search.*;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DivergenceScoreCalculatorTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");
    private final List<Candidate> cs = List.of(a, b, c);

    // outcomeKey: три исхода

    @Test
    void outcomeKey_singleWinner_returnsId() {
        // профиль, где Plurality точно даёт одного победителя:
        // A>B>C, A>B>C, B>A>C  -> у A два первых места, у B одно
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, a, c)));
        Result r = new Plurality().count(new Election(cs, profile));

        assertTrue(r.hasSingleWinner());
        assertEquals("A", DivergenceScoreCalculator.outcomeKey(r));
    }

    @Test
    void outcomeKey_tie_sortedByIds() {
        // профиль, где Plurality даёт ничью A и B:
        // A>B>C, B>A>C  -> по одному первому месту
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, a, c)));
        Result r = new Plurality().count(new Election(cs, profile));

        assertTrue(r.isTie());
        assertEquals("НИЧЬЯ:A,B", DivergenceScoreCalculator.outcomeKey(r));
    }

    @Test
    void outcomeKey_condorcetCycle_returnsCycle() {
        // классический цикл: A>B>C, B>C>A, C>A>B
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b)));
        Result r = new Condorcet().count(new Election(cs, profile));

        assertTrue(r.isCondorcetCycle());
        assertEquals("ЦИКЛ", DivergenceScoreCalculator.outcomeKey(r));
    }

    @Test
    void outcomeKey_null_throws() {
        assertThrows(NullPointerException.class,
                () -> DivergenceScoreCalculator.outcomeKey(null));
    }

    // distinctOutcomes

    @Test
    void distinctOutcomes_allMethodsAgree_returnsOne() {
        // все голосуют A>B>C -> все методы должны выбрать A
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(a, b, c)));
        Election e = new Election(cs, profile);

        List<VotingMethod> methods = List.of(
                new Plurality(), new TwoRounds(), new Borda(), new Condorcet(), new STV());

        assertEquals(1, DivergenceScoreCalculator.distinctOutcomes(e, methods));
    }

    @Test
    void distinctOutcomes_methodsDiverge_greaterThanOne() {
        // классический цикл: методы должны разойтись хотя бы на 2 исхода
        List<Ballot> profile = List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b)));
        Election e = new Election(cs, profile);

        List<VotingMethod> methods = List.of(
                new Plurality(), new TwoRounds(), new Borda(), new Condorcet(), new STV());

        assertTrue(DivergenceScoreCalculator.distinctOutcomes(e, methods) >= 2);
    }
}