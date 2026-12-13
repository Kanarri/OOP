import org.junit.jupiter.api.Test;
import runner.CliOptions;

import static org.junit.jupiter.api.Assertions.*;

class CliOptionsTest {

    @Test
    void parse_basic() {
        CliOptions o = CliOptions.parse(new String[]{"--n", "5", "--seed", "42"});
        assertEquals(5, o.getInt("n", 0));
        assertEquals(42L, o.getInt("seed", 0));
    }

    @Test
    void parse_singleOption() {
        CliOptions o = CliOptions.parse(new String[]{"--out", "file.json"});
        assertEquals("file.json", o.get("out", "default"));
    }

    @Test
    void parse_multipleOptions() {
        CliOptions o = CliOptions.parse(new String[]{
                "--n", "7", "--profiles", "50000", "--seed", "42", "--threads", "4"});
        assertEquals(7, o.getInt("n", 0));
        assertEquals(50000, o.getInt("profiles", 0));
        assertEquals(42L, o.getInt("seed", 0));
        assertEquals(4, o.getInt("threads", 0));
    }

    @Test
    void parse_stringValuesWithDotsAndSlashes() {
        CliOptions o = CliOptions.parse(new String[]{"--out", "./data/election.json"});
        assertEquals("./data/election.json", o.get("out", ""));
    }

    @Test
    void parse_defaults() {
        CliOptions o = CliOptions.parse(new String[]{});
        assertEquals(5, o.getInt("n", 5));
        assertEquals("x", o.get("missing", "x"));
        assertFalse(o.has("missing"));
    }

    @Test
    void has_existingKey_returnsTrue() {
        CliOptions o = CliOptions.parse(new String[]{"--n", "5"});
        assertTrue(o.has("n"));
    }

    @Test
    void has_missingKey_returnsFalse() {
        CliOptions o = CliOptions.parse(new String[]{"--n", "5"});
        assertFalse(o.has("seed"));
    }

    // ---------- ошибки: кривой синтаксис ----------

    @Test
    void parse_invalidKey_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> CliOptions.parse(new String[]{"n", "5"}));
    }

    @Test
    void parse_emptyKey_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> CliOptions.parse(new String[]{"--", "5"}));
    }

    @Test
    void parse_flagWithoutValue_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> CliOptions.parse(new String[]{"--verbose"}));
    }

    @Test
    void parse_keyAtEndWithoutValue_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> CliOptions.parse(new String[]{"--n"}));
    }

    @Test
    void parse_keyFollowedByAnotherKey_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> CliOptions.parse(new String[]{"--n", "--seed", "42"}));
    }

    @Test
    void parse_nonNumericInt_throws() {
        CliOptions o = CliOptions.parse(new String[]{"--n", "abc"});
        assertThrows(IllegalArgumentException.class, () -> o.getInt("n", 0));
    }

    @Test
    void parse_nonNumericLong_throws() {
        CliOptions o = CliOptions.parse(new String[]{"--seed", "xyz"});
        assertThrows(IllegalArgumentException.class, () -> o.getInt("seed", 0));
    }
}