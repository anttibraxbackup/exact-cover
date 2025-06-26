package fi.iki.asb.xcc.examples.pentomino;

import static org.junit.Assert.assertEquals;

import fi.iki.asb.xcc.XCCBuilder;
import fi.iki.asb.xcc.linked.LinkedXCCBuilder;
import fi.iki.asb.xcc.reference.ReferenceXCCBuilder;
import org.openjdk.jmh.Main;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.infra.Blackhole;

import java.io.IOException;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Performance test that uses a 6x10 pentomino solver.
 */
public class PentominoSolverPerf {

    /**
     * Count number of solutions. Used as a solution consumer lambda.
     */
    private static class SolutionCounter implements Consumer<PentominoGrid> {
        private int solutionCount = 0;

        @Override
        public void accept(PentominoGrid pentominoGrid) {
            solutionCount++;
        }
    }

    private abstract static class PentominoSolverState {
        protected abstract Function<PentominoItemProvider, XCCBuilder<PentominoPlacement>> getXccInitializer();

        public void solve(Blackhole sink) {
            final SolutionCounter solutionConsumer = new SolutionCounter();
            final PentominoSolver solver = new PentominoSolver(
                    10,
                    solutionConsumer,
                    getXccInitializer());
            solver.solve();
            assertEquals(4 * 2339, solutionConsumer.solutionCount);
        }
    }

    @State(Scope.Benchmark)
    public static class LinkedSolverState extends PentominoSolverState {
        public Function<PentominoItemProvider, XCCBuilder<PentominoPlacement>> getXccInitializer() {
            return LinkedXCCBuilder::new;
        }
    }

    @State(Scope.Benchmark)
    public static class SerialReferenceSolverState extends PentominoSolverState {
        public Function<PentominoItemProvider, XCCBuilder<PentominoPlacement>> getXccInitializer() {
            return ReferenceXCCBuilder::serial;
        }
    }

    @State(Scope.Benchmark)
    public static class ParallelReferenceSolverState extends PentominoSolverState {
        public Function<PentominoItemProvider, XCCBuilder<PentominoPlacement>> getXccInitializer() {
            return ReferenceXCCBuilder::parallel;
        }
    }

    // =================================================================== //

    @Benchmark
    public void testLinkedSolver(LinkedSolverState state, Blackhole sink) {
        state.solve(sink);
    }

    @Benchmark
    public void testSerialReferenceSolver(SerialReferenceSolverState state, Blackhole sink) {
        state.solve(sink);
    }

    @Benchmark
    public void testParallelReferenceSolver(ParallelReferenceSolverState state, Blackhole sink) {
        state.solve(sink);
    }

    public static void main(String[] args) throws IOException {
        Main.main(args);
    }
}
