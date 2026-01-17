package fi.iki.asb.xcc;

import fi.iki.asb.xcc.linked.LinkedXCCBuilder;
import fi.iki.asb.xcc.reference.ReferenceXCCBuilder;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;

/**
 * Basic tests based on the Wikipedia example.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Knuth%27s_Algorithm_X">Knuth%27s_Algorithm_X</a>
 */
public class WikipediaExampleTest {

    public static final ItemProvider<String> WIKIPEDIA_EXAMPLE =
        new DefaultItemProvider<String>()
        .add("A", 0, 3, 6)
        .add("B", 0, 3)
        .add("C", 3, 4, 6)
        .add("D", 2, 4, 5)
        .add("E", 1, 2, 5, 6)
        .add("F", 1, 6);

    public static XCCBuilder<String> createBuilder(
            final Function<ItemProvider<String>, XCCBuilder<String>> init) {
        final XCCBuilder<String> xcc = init.apply(WIKIPEDIA_EXAMPLE);
        return xcc
                .addOption("A")
                .addOption("B")
                .addOption("C")
                .addOption("D")
                .addOption("E")
                .addOption("F");
    }

    private final List<String> solutions = new ArrayList<>();

    private synchronized void solutionConsumer(List<String> solution) {
        solutions.add(String.join(",", solution));
    }

    // =================================================================== //
    // Happy path test.

    public void runBasicTest(XCCBuilder<String> xcc) {
        solutions.clear();
        xcc.search(this::solutionConsumer);

        assertEquals(1, solutions.size());
        assertEquals("B,D,F", solutions.getFirst());
    }

    @Test
    public void givenSerialLinkedXcc_shouldFindSolution() {
        runBasicTest(createBuilder(LinkedXCCBuilder::serial));
    }

    @Test
    public void givenParallelLinkedXcc_shouldFindSolution() {
        for (int i = 0; i < 10; i++)
            runBasicTest(createBuilder(LinkedXCCBuilder::parallel));
    }

    @Test
    public void givenSerialReferenceXcc_shouldFindSolution() {
        runBasicTest(createBuilder(ReferenceXCCBuilder::serial));
    }

    @Test
    public void givenParallelReferenceXcc_shouldFindSolution() {
        for (int i = 0; i < 10; i++)
            runBasicTest(createBuilder(ReferenceXCCBuilder::parallel));
    }

    // =================================================================== //
    // Test that solution is found with pre-selected options.

    /*
    public void runPreSelectedTest(XCCBuilder<String> xcc) {
        xcc.search(this::solutionConsumer, List.of("F"));
        assertEquals(1, solutions.size());
        // Order is different since pre-selected options are added to the
        // solution first.
        assertEquals("F,B,D", solutions.getFirst());
    }

    @Test
    public void givenLinkedXcc_withPreSelectedOptions_shouldFindSolution() {
        runPreSelectedTest(createSolver(LinkedXCCBuilder::new));
    }
     */
}
