import model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CandidateTest {

    @Test
    void equalityById() {
        assertEquals(new Candidate("A", "Аня"), new Candidate("A", "Другое имя"));
        assertNotEquals(new Candidate("A", "Аня"), new Candidate("B", "Аня"));
    }

    @Test
    void equalsIsReflexiveAndNullSafe() {
        Candidate a = new Candidate("A", "Аня");
        assertEquals(a, a);
        assertNotEquals(a, null);
        assertNotEquals(a, "строка");
    }

    @Test
    void hashCodeConsistentWithEquals() {
        assertEquals(new Candidate("A", "Аня").hashCode(),
                new Candidate("A", "Другое").hashCode());
    }

    @Test
    void rejectsNulls() {
        assertThrows(IllegalArgumentException.class, () -> new Candidate(null, "Аня"));
        assertThrows(IllegalArgumentException.class, () -> new Candidate("A", null));
    }
}