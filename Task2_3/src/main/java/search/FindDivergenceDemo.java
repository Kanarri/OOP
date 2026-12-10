package search;

import method.*;
import model.*;

import java.util.List;

public class FindDivergenceDemo {
    public static void main(String[] args) {
        Candidate a = new Candidate("A", "Аня");
        Candidate b = new Candidate("B", "Боря");
        Candidate c = new Candidate("C", "Вера");
        List<Candidate> cs = List.of(a, b, c);

        List<VotingMethod> methods = List.of(
                new Plurality(), new TwoRounds(), new Borda(), new Condorcet(), new STV());

        DivergenceSearch search = new DivergenceSearch(methods);

        List<DivergenceSearch.ProfileScore> top = search.searchRandom(
                cs, 5, 20_000, 10, 42L, 4);

        for (var ps : top) {
            System.out.println("distinct=" + ps.distinctOutcomes() + " profile=" + ps.profile());
            ps.outcomesByMethod().forEach((m, o) -> System.out.println("   " + m + " -> " + o));
        }

        List<DivergenceSearch.ProfileScore> exhaustive = search.searchExhaustive(cs, 3, 5);
        System.out.println("\nИсчерпывающий, топ-5:");
        exhaustive.forEach(ps -> System.out.println(ps.distinctOutcomes() + " " + ps.profile()));
    }
}