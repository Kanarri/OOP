package monotonicity;

import model.Ballot;
import model.Candidate;

import java.util.ArrayList;
import java.util.List;

/**
 * Подъём кандидата в бюллетене с сохранением относительного порядка остальных.
 *
 * Пример: [A,B,C], поднять C на 0 -> [C,A,B]; на 1 -> [A,C,B].
 */
public final class BallotMover {

    private BallotMover() {}

    /**
     * Вернуть новый бюллетень, в котором {@code w} поднят на позицию {@code target}.
     * Требуется {@code 0 <= target < текущей позиции w}.
     */
    public static Ballot lift(Ballot ballot, Candidate w, int target) {
        if (ballot == null) throw new IllegalArgumentException("ballot is null");
        if (w == null) throw new IllegalArgumentException("candidate is null");

        List<Candidate> ranking = ballot.ranking();
        int current = ranking.indexOf(w);
        if (current < 0)
            throw new IllegalArgumentException("candidate not in ballot: " + w);
        if (target < 0 || target >= current)
            throw new IllegalArgumentException(
                    "target must be in [0, " + current + "), got " + target);

        List<Candidate> moved = new ArrayList<>(ranking);
        moved.remove(current);
        moved.add(target, w);
        return new Ballot(moved);
    }
}