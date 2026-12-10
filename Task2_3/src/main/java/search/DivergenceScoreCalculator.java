package search;

import method.*;
import model.*;
import result.*;
import runner.*;

import java.util.*;

public final class DivergenceScoreCalculator {

    /** Строковое представление исхода: "A", "НИЧЬЯ:{A,B}", "ЦИКЛ". */
    public static String outcomeKey(Result r) {
        if (r.isCondorcetCycle()) return "ЦИКЛ";
        if (r.hasSingleWinner()) return r.singleWinner().id();
        // ничья — сортируем id, чтобы порядок не влиял
        List<String> ids = r.winners().stream().map(Candidate::id).sorted().toList();
        return "НИЧЬЯ:" + String.join(",", ids);
    }

    /** Сколько различных исходов дали методы на данном профиле. */
    public static int distinctOutcomes(Election election, List<VotingMethod> methods) {
        Set<String> outcomes = new HashSet<>();
        for (VotingMethod m : methods) {
            outcomes.add(outcomeKey(m.count(election)));
        }
        return outcomes.size();
    }
}