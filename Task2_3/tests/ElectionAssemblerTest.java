import model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ElectionAssemblerTest {

    private final Candidate a = new Candidate("A", "Аня");
    private final Candidate b = new Candidate("B", "Боря");
    private final Candidate c = new Candidate("C", "Вера");

    @Test
    void forDistrictFiltersByDistrict() {
        District north = new District("north", List.of(a, b, c));
        District south = new District("south", List.of(a, b, c));

        List<Voter> voters = List.of(
                new Voter("v1", "north", new Ballot(List.of(a, b, c))),
                new Voter("v2", "south", new Ballot(List.of(b, a, c))),
                new Voter("v3", "north", new Ballot(List.of(c, b, a)))
        );

        Election e = ElectionAssembler.forDistrict(north, voters);
        assertEquals(2, e.ballotCount()); // только north
    }

    @Test
    void forDistrictRejectsNoVoters() {
        District north = new District("north", List.of(a, b, c));
        List<Voter> voters = List.of(
                new Voter("v1", "south", new Ballot(List.of(a, b, c)))
        );
        assertThrows(IllegalArgumentException.class,
                () -> ElectionAssembler.forDistrict(north, voters));
    }

    @Test
    void forDistrictRejectsWrongSize() {
        District north = new District("north", List.of(a, b, c));
        List<Voter> voters = List.of(
                new Voter("v1", "north", new Ballot(List.of(a, b)))
        );
        assertThrows(IllegalArgumentException.class,
                () -> ElectionAssembler.forDistrict(north, voters));
    }

    @Test
    void forAllDistricts() {
        District north = new District("north", List.of(a, b, c));
        District south = new District("south", List.of(a, b, c));
        List<Voter> voters = List.of(
                new Voter("v1", "north", new Ballot(List.of(a, b, c))),
                new Voter("v2", "south", new Ballot(List.of(b, a, c)))
        );

        Map<String, Election> byDistrict =
                ElectionAssembler.forAllDistricts(List.of(north, south), voters);

        assertEquals(2, byDistrict.size());
        assertEquals(1, byDistrict.get("north").ballotCount());
        assertEquals(1, byDistrict.get("south").ballotCount());
    }

    @Test
    void forAllDistrictsRejectsUnknownDistrict() {
        District north = new District("north", List.of(a, b, c));
        List<Voter> voters = List.of(
                new Voter("v1", "atlantis", new Ballot(List.of(a, b, c)))
        );
        assertThrows(IllegalArgumentException.class,
                () -> ElectionAssembler.forAllDistricts(List.of(north), voters));
    }
}