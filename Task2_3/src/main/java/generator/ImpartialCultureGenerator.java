package generator;

import model.*;
import java.util.*;

public final class ImpartialCultureGenerator implements BallotGenerator {
    @Override
    public List<Ballot> generate(List<Candidate> candidates, int count, Random rnd) {
        List<Ballot> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            List<Candidate> shuffled = new ArrayList<>(candidates);
            Collections.shuffle(shuffled, rnd);
            out.add(new Ballot(shuffled));
        }
        return out;
    }
}
