package monotonicity;

import method.VotingMethod;
import model.Ballot;
import model.Candidate;
import model.Election;
import result.Result;

import java.util.ArrayList;
import java.util.List;

/**
 * Проверка монотонности одного метода на одном профиле.
 *
 * Монотонность: если w — единственный победитель, то подъём w
 * в любом бюллетене (с сохранением порядка остальных) не должен
 * сделать w проигравшим. Нарушение - w выпал из winners.
 *
 * Профили с ничьёй/циклом пропускаются (монотонность про одного победителя).
 */
public final class MonotonicityChecker {

    /** Нарушение: профиль, бюллетень, победитель, подъём, было/стало. */
    public record Violation(
            List<Ballot> profile,
            int ballotIndex,
            Candidate winner,
            int fromPosition,
            int toPosition,
            Result before,
            Result after
    ) {
        public Violation {
            if (profile == null) throw new IllegalArgumentException("profile is null");
            if (winner == null) throw new IllegalArgumentException("winner is null");
            if (before == null) throw new IllegalArgumentException("before is null");
            if (after == null) throw new IllegalArgumentException("after is null");
            profile = List.copyOf(profile);
        }
    }

    private final VotingMethod method;

    public MonotonicityChecker(VotingMethod method) {
        if (method == null) throw new IllegalArgumentException("method is null");
        this.method = method;
    }

    public VotingMethod method() {
        return method;
    }

    /**
     * Ищет нарушение монотонности на одном профиле.
     * Возвращает первое найденное нарушение
     */
    public Violation findViolation(List<Candidate> candidates, List<Ballot> profile) {
        if (candidates == null || candidates.isEmpty())
            throw new IllegalArgumentException("candidates is null or empty");
        if (profile == null || profile.isEmpty())
            throw new IllegalArgumentException("profile is null or empty");

        Election base = new Election(candidates, profile);
        Result baseResult = method.count(base);

        if (!baseResult.hasSingleWinner()) return null;
        Candidate w = baseResult.singleWinner();

        for (int b = 0; b < profile.size(); b++) {
            Ballot ballot = profile.get(b);
            int currentPos = ballot.positionOf(w);
            if (currentPos <= 0) continue;

            for (int target = 0; target < currentPos; target++) {
                Ballot lifted = BallotMover.lift(ballot, w, target);

                List<Ballot> newProfile = new ArrayList<>(profile);
                newProfile.set(b, lifted);

                Election modified = new Election(candidates, newProfile);
                Result after = method.count(modified);

                if (!after.winners().contains(w)) {
                    return new Violation(profile, b, w, currentPos, target, baseResult, after);
                }
            }
        }
        return null;
    }
}