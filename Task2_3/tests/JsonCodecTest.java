import io.*;
import method.*;
import model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ElectionJsonCodecTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");
    private final List<Candidate> cs = List.of(a, b, c);

    private Election sample() {
        return new Election(cs, List.of(
                new Ballot(List.of(a, b, c)),
                new Ballot(List.of(b, c, a)),
                new Ballot(List.of(c, a, b))));
    }

    @Test
    void roundTrip_preservesStructure() throws Exception {
        ElectionJsonCodec codec = new ElectionJsonCodec();
        Election original = sample();

        String json = codec.toJson(original);
        Election loaded = codec.fromJson(json);

        assertEquals(original.candidates(), loaded.candidates());
        assertEquals(original.ballots(), loaded.ballots());
    }

    @Test
    void roundTrip_sameMethodResults() throws Exception {
        ElectionJsonCodec codec = new ElectionJsonCodec();
        Election original = sample();
        Election loaded = codec.fromJson(codec.toJson(original));

        List<VotingMethod> methods = List.of(
                new Plurality(), new Borda(), new Condorcet());
        for (VotingMethod m : methods) {
            assertEquals(m.count(original).winners(), m.count(loaded).winners(),
                    "метод " + m.name() + " дал разный результат");
        }
    }

    @Test
    void fromJson_resolvesCandidatesById() throws Exception {
        ElectionJsonCodec codec = new ElectionJsonCodec();
        Election loaded = codec.fromJson(codec.toJson(sample()));

        // все кандидаты в бюллетенях должны быть теми же объектами,
        // что в списке candidates (проверяем по ссылке)
        for (Ballot b : loaded.ballots()) {
            for (Candidate cand : b.ranking()) {
                assertTrue(loaded.candidates().stream().anyMatch(x -> x == cand),
                        "кандидат в бюллетене не из списка candidates: " + cand);
            }
        }
    }

    @Test
    void fromJson_unknownCandidateId_throws() {
        ElectionJsonCodec codec = new ElectionJsonCodec();
        String bad = """
                {
                  "candidates": [{"id":"A","name":"Аня"}],
                  "ballots": [{"ranking":["A","X"]}]
                }
                """;
        assertThrows(IllegalArgumentException.class, () -> codec.fromJson(bad));
    }

    @Test
    void fromJson_duplicateCandidateId_throws() {
        ElectionJsonCodec codec = new ElectionJsonCodec();
        String bad = """
                {
                  "candidates": [{"id":"A","name":"Аня"},{"id":"A","name":"Другая"}],
                  "ballots": [{"ranking":["A"]}]
                }
                """;
        assertThrows(IllegalArgumentException.class, () -> codec.fromJson(bad));
    }

    @Test
    void fromJson_emptyBallots_throws() {
        ElectionJsonCodec codec = new ElectionJsonCodec();
        String bad = """
                {
                  "candidates": [{"id":"A","name":"Аня"}],
                  "ballots": []
                }
                """;
        assertThrows(IllegalArgumentException.class, () -> codec.fromJson(bad));
    }
}