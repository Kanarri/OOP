import io.ElectionIO;
import model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ElectionIOTest {

    @TempDir
    Path tempDir;

    @Test
    void saveLoad_roundTrip() throws Exception {
        Candidate a = new Candidate("A", "Аня");
        Candidate b = new Candidate("B", "Боря");
        Election original = new Election(
                List.of(a, b),
                List.of(new Ballot(List.of(a, b)), new Ballot(List.of(b, a))));

        ElectionIO io = new ElectionIO();
        Path file = tempDir.resolve("election.json");
        io.save(original, file);

        assertTrue(java.nio.file.Files.exists(file));
        Election loaded = io.load(file);

        assertEquals(original.candidates(), loaded.candidates());
        assertEquals(original.ballots(), loaded.ballots());
    }
}