package generator;

import model.*;
import java.util.*;

public final class SinglePeakedGenerator implements BallotGenerator {
    @Override
    public List<Ballot> generate(List<Candidate> candidates, int count, Random rnd) {
        List<Ballot> out = new ArrayList<>();
        int k = candidates.size();
        for (int i = 0; i < count; i++) {
            int peak = rnd.nextInt(k);
            List<Candidate> ranked = new ArrayList<>(candidates);
            ranked.sort(Comparator.comparingInt(c -> Math.abs(candidates.indexOf(c) - peak)));
            out.add(new Ballot(ranked));
        }
        return out;
    }
}
