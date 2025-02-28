package fi.iki.asb.xcc;

import java.util.List;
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
     * Search for exact cover solution with pre-selected options
     * and an emergency brake.
     *
     * @param solutionConsumer
     *        The consumer which collects the results. Cannot be null.
     *
     * @param emergencyBrake
     *      A boolean supplier which is periodically checked to prevent
     *      runaway execution. When this supplier returns true, the
     *      execution is stopped as soon as possible. This can be used, for
     *      example, in conjunction with the solutionConsumer to stop
     *      execution as soon as a solution is found or to check if runtime
     *      limit has been exceeded. Cannot be null.
     */
    void search(Consumer<List<O>> solutionConsumer,
                BooleanSupplier emergencyBrake);

    /**
     * Search for exact cover solution with pre-selected options. The default
     * implementation will not use an emergency brake, therefore it will find
     * every possible solution for the problem and can call the
     * solutionConsumer multiple times.
     *
     * @param solutionConsumer
     *        The consumer which collects the results. Cannot be null.
     */
    default void search(Consumer<List<O>> solutionConsumer) {
        search(solutionConsumer, () -> false);
    }
}
