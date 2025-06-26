package fi.iki.asb.xcc;

import fi.iki.asb.xcc.linked.LinkedXCCBuilder;
import fi.iki.asb.xcc.reference.ReferenceXCCBuilder;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import static java.util.Arrays.asList;
import static org.junit.Assert.assertEquals;

/**
 * Basic tests based on the Wikipedia example.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Knuth%27s_Algorithm_X">Knuth%27s_Algorithm_X</a>
 */
public class WikipediaExampleTest {

    private static class WikipediaExample implements ItemProvider<String> {
        @Override
        public Collection<Object> from(String rowValue) {
            return switch (rowValue) {
                case "A" -> asList(0, 3, 6);
                case "B" -> asList(0, 3);
                case "C" -> asList(3, 4, 6);
                case "D" -> asList(2, 4, 5);
                case "E" -> asList(1, 2, 5, 6);
                case "F" -> asList(1, 6);
                default -> Collections.emptyList();
            };
        }
    }

    private final List<String> solutions = new ArrayList<>();

    private XCCBuilder<String> createSolver(
            final Function<ItemProvider<String>, XCCBuilder<String>> init) {
        final XCCBuilder<String> xcc = init.apply(new WikipediaExample());
        return xcc
                .addOption("A")
                .addOption("B")
                .addOption("C")
                .addOption("D")
                .addOption("E")
                .addOption("F");
    }

    private void solutionConsumer(List<String> solution) {
        solutions.add(String.join(",", solution));
    }

    // =================================================================== //
    // Happy path test.

    public void runBasicTest(XCCBuilder<String> xcc) {
        xcc.search(this::solutionConsumer);
        assertEquals(1, solutions.size());
        assertEquals("B,D,F", solutions.getFirst());
    }

    @Test
    public void givenLinkedXcc_shouldFindSolution() {
        runBasicTest(createSolver(LinkedXCCBuilder::new));
    }

    @Test
    public void givenReferenceXcc_shouldFindSolution() {
        runBasicTest(createSolver(ReferenceXCCBuilder::standard));
    }

    // =================================================================== //
    // Happy path test can be run twice in a row.

    @Test
    public void givenLinkedXcc_shouldFindSolutionTwice() {
        XCCBuilder<String> solver = createSolver(LinkedXCCBuilder::new);
        runBasicTest(solver);
        solutions.clear();
        runBasicTest(solver);
    }

    @Test
    public void givenReferenceXcc_shouldFindSolutionTwice() {
        XCCBuilder<String> solver = createSolver(ReferenceXCCBuilder::standard);
        runBasicTest(solver);
        solutions.clear();
        runBasicTest(solver);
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
