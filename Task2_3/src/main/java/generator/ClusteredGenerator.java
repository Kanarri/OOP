package generator;

import model.*;

import java.util.*;

public final class ClusteredGenerator implements BallotGenerator {
    private final List<List<Candidate>> clusters; // каждый кластер - фиксированный порядок
    private final List<Double> weights; // вероятности кластеров

    public ClusteredGenerator(List<List<Candidate>> clusters, List<Double> weights) {
        this.clusters = List.copyOf(clusters);
        this.weights = List.copyOf(weights);
    }

    @Override
    public List<Ballot> generate(List<Candidate> candidates, int count, Random rnd) {
        List<Ballot> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int idx = pickWeighted(rnd);
            out.add(new Ballot(clusters.get(idx)));
        }
        return out;
    }

    private int pickWeighted(Random rnd) {
        double r = rnd.nextDouble();
        double acc = 0;
        for (int i = 0; i < weights.size(); i++) {
            acc += weights.get(i);
            if (r < acc) return i;
        }
        return weights.size() - 1;
    }
}
