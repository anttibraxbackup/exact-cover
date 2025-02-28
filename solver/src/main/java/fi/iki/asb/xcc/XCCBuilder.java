package fi.iki.asb.xcc;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A builder class for initializing XCC data structures.
 * @param <O>
 */
public interface XCCBuilder<O> {

    /**
     * Return a new builder with the option added.
     */
    XCCBuilder<O> addOption(O option);

    /**
     * Search for exact cover solution with pre-selected options and an
     * emergency brake.
     *
     * @param solutionConsumer
     *      The consumer which collects the results. Cannot be null.
     *
     * @param preSelectedOptions
     *      The options that are pre-selected to be part of the solution
     *      (for example the initial numbers given in a sudoku puzzle).
     *      This object will be reused as the container for solutions
     *      found by the algorithm. Cannot be null. Can be empty.
     *
     * @throws IllegalStateException
     *      A previous <code>search</code> was interrupted by an exception
     *      and the matrix was left dirty. The XCC instance must be
     *      recreated.

     */
    void search(Consumer<List<O>> solutionConsumer,
                Set<O> preSelectedOptions,
                BooleanSupplier emergencyBrake);

    /**
     * Search for exact cover solution with an emergency brake.
     *
     * @param solutionConsumer
     *      The consumer which collects the results. Cannot be null.
     *
     * @param emergencyBrake
     *      A boolean supplier which is periodically checked to prevent
     *      runaway execution. When this supplier returns true, the
     *      execution is stopped as soon as possible. This can be used, for
     *      example, in conjunction with the solutionConsumer to stop
     *      execution as soon as a solution is found or to check if runtime
     *      limit has been exceeded. Cannot be null.
     *
     * @throws IllegalStateException
     *      A previous <code>search</code> was interrupted by an exception
     *      and the matrix was left dirty. The XCC instance must be
     *      recreated.
     */
    default void search(
            final Consumer<List<O>> solutionConsumer,
            final BooleanSupplier emergencyBrake) {
        search(solutionConsumer, Collections.emptySet(), emergencyBrake);
    }

    /**
     * Search for exact cover solution with pre-selected options. The default
     * implementation will not use an emergency brake, therefore it will find
     * every possible solution for the problem and can call the
     * solutionConsumer multiple times.
     *
     * @param solutionConsumer
     *        The consumer which collects the results. Cannot be null.
     */
    default void search(
            final Consumer<List<O>> solutionConsumer) {
        search(solutionConsumer, Collections.emptySet(), () -> false);
    }

    /**
     * Search for exact cover solution with pre-selected options. The default
     * implementation will not use an emergency brake, therefore it will find
     * every possible solution for the problem and can call the
     * solutionConsumer multiple times.
     *
     * @param solutionConsumer
     *      The consumer which collects the results. Cannot be null.
     *
     * @param preSelectedOptions
     *      The options that are pre-selected to be part of the solution
     *      (for example the initial numbers given in a sudoku puzzle).
     *      This object will be reused as the container for solutions
     *      found by the algorithm. Cannot be null. Can be empty.
     *
     * @throws IllegalStateException
     *      A previous <code>search</code> was interrupted by an exception
     *      and the matrix was left dirty. The XCC instance must be
     *      recreated.
     */
    default void search(
            final Consumer<List<O>> solutionConsumer,
            final Set<O> preSelectedOptions) {
        search(solutionConsumer, preSelectedOptions, () -> false);
    }
}
