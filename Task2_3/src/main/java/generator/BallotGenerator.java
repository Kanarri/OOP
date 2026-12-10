package generator;

import model.Ballot;
import model.Candidate;

import java.util.List;
import java.util.Random;

public interface BallotGenerator {
    List<Ballot> generate(List<Candidate> candidates, int count, Random rnd);
}