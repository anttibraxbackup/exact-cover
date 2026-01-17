package fi.iki.asb.xcc.examples.words;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import fi.iki.asb.xcc.XCCBuilder;
import fi.iki.asb.xcc.linked.LinkedXCCBuilder;
import fi.iki.asb.xcc.examples.words.option.WordPlaced;
import fi.iki.asb.xcc.reference.ReferenceXCCBuilder;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

public class WordsSolverTest {

    // =================================================================== //
    // Trivial test with one result.

    private void runTrivialTest(
            final Function<WordsItemProvider, XCCBuilder<WordPlaced>> xccInitializer) {
        final WordsSolver solver = new WordsSolver(3, 2, xccInitializer);
        solver.addWord("abc");
        solver.addWord("def");
        solver.addWord("xxx");

        solver.addWord("ad");
        solver.addWord("be");
        solver.addWord("cf");
        solver.addWord("yy");

        solver.solve();

        assertTrue(solver.getSolutions().contains("abcdef"));
        assertEquals(1, solver.getSolutions().size());
    }

    @Test
    public void givenParallelLinkedXcc_shouldFindSolutionToTrivialExample() {
        runTrivialTest(LinkedXCCBuilder::parallel);
    }

    @Test
    public void givenSerialLinkedXcc_shouldFindSolutionToTrivialExample() {
        runTrivialTest(LinkedXCCBuilder::serial);
    }

    @Test
    public void givenSerialReferenceXcc_shouldFindSolutionToTrivialExample() {
        runTrivialTest(ReferenceXCCBuilder::serial);
    }

    @Test
    public void givenParallelReferenceXcc_shouldFindSolutionToTrivialExample() {
        runTrivialTest(ReferenceXCCBuilder::parallel);
    }

    // =================================================================== //
    // Test with Finnish four-letter words.

    private void runFinnish4x4Test(
            final Function<WordsItemProvider, XCCBuilder<WordPlaced>> xccInitializer)
            throws IOException {
        final WordsSolver solver = new WordsSolver(4, 4, xccInitializer);

        Files.lines(Path.of("src/test/resources/sanat4.txt"), StandardCharsets.UTF_8)
                .map(String::toLowerCase)
                .forEach(solver::addWord);

        solver.solve();
        assertTrue(solver.getSolutions().contains("ahtiliedtukeasua"));
        assertEquals(32160, solver.getSolutions().size());
    }

    @Test
    public void givenParallelLinkedXcc_shouldFindSolutionToFinnish4x4Box()
            throws IOException {
        runFinnish4x4Test(LinkedXCCBuilder::parallel);
    }

    @Test
    public void givenSerialLinkedXcc_shouldFindSolutionToFinnish4x4Box()
            throws IOException {
        // TODO For a yet unknown reason the linked version gives only
        // 31194 solutions. Given that the parallel version fails with
        // because a missing reference to a node column, this may be
        // due to a bug in the secondary item color handling.
        runFinnish4x4Test(LinkedXCCBuilder::serial);
    }

    @Test
    public void givenParallelReferenceXcc_shouldFindSolutionToFinnish4x4Box()
            throws IOException {
        runFinnish4x4Test(ReferenceXCCBuilder::parallel);
    }

    @Test
    public void givenSerialReferenceXcc_shouldFindSolutionToFinnish4x4Box()
            throws IOException {
        runFinnish4x4Test(ReferenceXCCBuilder::serial);
    }
}
