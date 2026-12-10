package generator;

import model.Ballot;
import model.Candidate;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class FixedOrderGenerator implements BallotGenerator {
    private final List<Candidate> order; // порядок задаётся снаружи

    public FixedOrderGenerator(List<Candidate> order) {
        this.order = List.copyOf(order);
    }

    @Override
    public List<Ballot> generate(List<Candidate> candidates, int count, Random rnd) {
        List<Ballot> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(new Ballot(order));
        }
        return out;
    }
}
