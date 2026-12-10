package tournament;

import method.*;
import model.*;

import java.util.List;

public class TournamentDemo {
    public static void main(String[] args) {
        Candidate a = new Candidate("A", "Аня");
        Candidate b = new Candidate("B", "Боря");
        Candidate c = new Candidate("C", "Вера");
        List<Candidate> cs = List.of(a, b, c);

        List<VotingMethod> methods = List.of(
                new Plurality(), new TwoRounds(), new Borda(), new Condorcet(), new STV());

        Tournament t = new Tournament(methods);

        // 200 случайных профилей по 3 бюллетеня, seed=42
        Tournament.Report report = t.runRandom(cs, 3, 200, 42L);

        System.out.println(report.toTable());
    }
}