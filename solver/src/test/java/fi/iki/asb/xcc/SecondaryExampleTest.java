package fi.iki.asb.xcc;

import fi.iki.asb.xcc.linked.LinkedXCCBuilder;
import fi.iki.asb.xcc.reference.ReferenceXCCBuilder;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Basic tests based on the Wikipedia example, with the addition of
 * colored secondary items.
 */
public class SecondaryExampleTest {

    /** Secondary item "S"; equality ignores colour, so all share one column. */
    record S(String color) implements SecondaryItem {
        @Override public Object getColor() { return color; }
        @Override public boolean equals(Object o) { return o instanceof S; }
        @Override public int hashCode() { return 0; }
    }

    public static final ItemProvider<String> WIKIPEDIA_EXAMPLE =
        new DefaultItemProvider<String>()
                .add("A", 0, 3, 6)
                .add("B", 0, 3, new S("red"))
                .add("C", 3, 4, 6)
                .add("D", 2, 4, 5)
                .add("E", 1, 2, 5, 6)
                .add("F", 1, 6)
                .add("G", 2, 4, 5, new S("blue"))
                .add("H", 2, 4, 5, new S("red"))
            ;

    public static XCCBuilder<String> createBuilder(
            final Function<ItemProvider<String>, XCCBuilder<String>> init) {
        final XCCBuilder<String> xcc = init.apply(WIKIPEDIA_EXAMPLE);
        return xcc
                .addOption("A")
                .addOption("B")
                .addOption("C")
                .addOption("D")
                .addOption("E")
                .addOption("F")
                .addOption("G")
                .addOption("H")
                ;
    }

    private final List<String> solutions = new ArrayList<>();

    private synchronized void solutionConsumer(List<String> solution) {
        solutions.add(String.join(",", solution));
    }

    // =================================================================== //
    // Happy path test.

    public void runBasicTest(XCCBuilder<String> xcc) {
        solutions.clear();
        xcc.search(this::solutionConsumer, Set.of("B"));

        assertEquals(2, solutions.size());
        assertTrue(solutions.contains("B,F,D"));
        assertTrue(solutions.contains("B,F,H"));
    }

    @Test
    public void givenSerialLinkedXcc_shouldFindSolution() {
        runBasicTest(createBuilder(LinkedXCCBuilder::serial));
    }

    // @Test
    public void givenParallelLinkedXcc_shouldFindSolution() {
        // Matrix copying fails at the moment, so this test is disabled.
        runBasicTest(createBuilder(LinkedXCCBuilder::parallel));
    }

    @Test
    public void givenSerialReferenceXcc_shouldFindSolution() {
        runBasicTest(createBuilder(ReferenceXCCBuilder::serial));
    }

    @Test
    public void givenParallelReferenceXcc_shouldFindSolution() {
        runBasicTest(createBuilder(ReferenceXCCBuilder::parallel));
    }

    // =================================================================== //
    // Test that failure is derected with conflicting pre-selection.

    public void runConflictingPreSelectionTestBC(XCCBuilder<String> xcc) {
        solutions.clear();
        xcc.search(this::solutionConsumer, Set.of("B", "C"));
    }

    @Test(expected = IllegalStateException.class)
    public void givenSerialReferenceXcc_shouldFailConflictingPreSelection() {
        runConflictingPreSelectionTestBC(createBuilder(ReferenceXCCBuilder::serial));
    }

    @Test(expected = IllegalStateException.class)
    public void givenParallelReferenceXcc_shouldFailConflictingPreSelection() {
        runConflictingPreSelectionTestBC(createBuilder(ReferenceXCCBuilder::parallel));
    }

    @Test(expected = IllegalStateException.class)
    public void givenSerialLinkedXcc_shouldFailConflictingPreSelection() {
        runConflictingPreSelectionTestBC(createBuilder(LinkedXCCBuilder::serial));
    }

    @Test(expected = IllegalStateException.class)
    public void givenParallelLinkedXcc_shouldFailConflictingPreSelection() {
        runConflictingPreSelectionTestBC(createBuilder(LinkedXCCBuilder::parallel));
    }

    // =================================================================== //
    // Test that failure is detected with conflicting pre-selection.

    public void runConflictingPreSelectionTestBA(XCCBuilder<String> xcc) {
        solutions.clear();
        xcc.search(this::solutionConsumer, Set.of("B", "A"));
    }

    @Test(expected = IllegalStateException.class)
    public void givenSerialReferenceXcc_shouldFailConflictingPreSelectionBA() {
        runConflictingPreSelectionTestBA(createBuilder(ReferenceXCCBuilder::serial));
    }

    @Test(expected = IllegalStateException.class)
    public void givenParallelReferenceXcc_shouldFailConflictingPreSelectionBA() {
        runConflictingPreSelectionTestBA(createBuilder(ReferenceXCCBuilder::parallel));
    }

    @Test(expected = IllegalStateException.class)
    public void givenSerialLinkedXcc_shouldFailConflictingPreSelectionBA() {
        runConflictingPreSelectionTestBA(createBuilder(LinkedXCCBuilder::serial));
    }

    @Test(expected = IllegalStateException.class)
    public void givenParallelLinkedXcc_shouldFailConflictingPreSelectionBA() {
        runConflictingPreSelectionTestBA(createBuilder(LinkedXCCBuilder::parallel));
    }
}
