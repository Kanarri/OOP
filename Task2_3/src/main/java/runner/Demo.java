package runner;

import generator.*;
import method.*;
import model.*;
import java.util.*;

public class Demo {
    public static void main(String[] args) {
        Candidate a = new Candidate("A", "Аня");
        Candidate b = new Candidate("B", "Боря");
        Candidate c = new Candidate("C", "Вера");
        List<Candidate> cs = List.of(a, b, c);

        Random rnd = new Random(42);

        BallotGenerator gen = new ImpartialCultureGenerator();
        List<Ballot> ballots = gen.generate(cs, 10, rnd);
        ballots.forEach(System.out::println);

        Election election = new Election(cs, ballots);
        ElectionRunner runner = new ElectionRunner(List.of(new Plurality(), new Borda(), new Condorcet()));
        runner.winnersSummary(election).forEach((m, w) -> System.out.println(m + " -> " + w));
    }
}