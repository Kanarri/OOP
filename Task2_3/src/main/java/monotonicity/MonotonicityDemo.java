package monotonicity;

import method.*;
import model.*;

import java.util.List;

public class MonotonicityDemo {
    public static void main(String[] args) {
        Candidate a = new Candidate("A", "Аня");
        Candidate b = new Candidate("B", "Боря");
        Candidate c = new Candidate("C", "Вера");
        List<Candidate> cs = List.of(a, b, c);

        List<VotingMethod> methods = List.of(
                new Plurality(), new TwoRounds(), new Borda(), new Condorcet(), new STV());

        int profilesCount = 5000;
        int ballotCount = 3;
        long seed = 42L;
        int threads = 4;

        for (VotingMethod m : methods) {
            MonotonicitySearch search = new MonotonicitySearch(m);
            MonotonicityChecker.Violation v = search.search(cs, ballotCount, profilesCount, seed, threads);
            if (v == null) {
                System.out.println(m.name() + ": нарушений не найдено на "
                        + profilesCount + " профилях");
            } else {
                System.out.println(m.name() + ": НАРУШЕНИЕ");
                System.out.println("  профиль: " + v.profile());
                System.out.println("  победитель: " + v.winner());
                System.out.println("  бюллетень #" + v.ballotIndex()
                        + ", поднят с " + v.fromPosition() + " на " + v.toPosition());
                System.out.println("  было: " + v.before().winners());
                System.out.println("  стало: " + v.after().winners());
            }
        }
    }
}