package fi.iki.asb.xcc.linked;

import fi.iki.asb.xcc.XCCTrace;
import fi.iki.asb.xcc.executor.DefaultSearchExecutor;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * A generic exact cover with color solver. An implementation of Knuth's
 * "Algorithm X" using dancing links. This implementation uses pointers
 * to implement the doubly linked lists.
 *
 * <p>This class is <i>not thread safe</i>.</p>
 *
 * @param <O>
 *     The type associated to options. For example, in a sudoku solver this
 *     might be a class that represents "placing a number in a given row,
 *     column location".
 */
final class LinkedXCCSearch<O> {

    // Add this field to the class
    private static final Logger LOGGER = Logger.getLogger("LinkedXCCSearch");

    /**
     * A secret color that is used as a marker for items that have been
     * purified. This is technically not needed, but it removes the need
     * to go through the coloured items again once they have already been
     * purified.
     */
    private static final Object PURIFIED = new Object();

    /**
     * A constraint node in the matrix.
     *
     * @param <OO>
     *     The type associated to options.
     */
    static class Node<OO> {
        final Column<OO> column;
        final OO option;
        Node<OO> up, down, left, right;
        Object color = null;

        Node(Column<OO> column, OO option) {
            this.column = column != null
                    ? column
                    : (Column<OO>) this;
            this.option = option;
            up = down = left = right = this;
        }

        @Override
        public String toString() {
            return "Node{option=\"" + option + "\"}";
        }
    }

    /**
     * Column header in the matrix.
     *
     * @param <OO>
     *     The type associated to options. The type is not used directly in
     *     the column. It provides type safety for when the nodes in the
     *     column are accessed.
     */
    static class Column<OO> extends Node<OO> {
        final Object item;

        /**
         * Number of nodes in this column. This information is technically
         * redundant, but it helps optimize the algorithm as the column
         * with the least amount of nodes can now be chosen in O(N) time.
         */
        int size = 0;

        Column(Object item) {
            super(null, null);
            this.item = item;
        }

        @Override
        public String toString() {
            return "Column{name=\"" + item + "\", size=" + size + "}";
        }
    }

    // =================================================================== //

    /**
     * A permanent token that is on the left side of the first primary
     * item column. If the matrix is empty, <code>primaryHead.right</code>
     * points back to itself.
     */
    final Column<O> primaryHead;

    /**
     * A permanent token that is on the left side of the first secondary
     * item column. This reference is only stored so that the matrix can
     * be copied during parallel search mode.
     */
    final Column<O> secondaryHead;

    /**
     * Current solution. Although the solution is only needed during the
     * execution of the search, it is stored as an instance field to
     * reduce the number of parameters that need to be stored in stack
     * during the recursive calls.
     */
    LinkedList<O> solution;

    /**
     * Current solution consumer. Like with <code>solution</code> this is
     * stored as an instance field to reduce the number of parameters in
     * the recursive calls.
     */
    Consumer<List<O>> solutionConsumer;

    /**
     * Current emergency brake. Like with <code>solution</code> this is
     * stored as an instance field to reduce the number of parameters in
     * the recursive calls.
     */
    BooleanSupplier emergencyBrake;

    XCCTrace trace = null;

    final DefaultSearchExecutor executor;

    /**
     * Flag that keeps track if this is the main thread through which the
     * search was initiated. The main thread is the only one allowed to
     * create new threads in parallel execution. This simplifies the join
     * process after the main thread has finished execution as there is a
     * guarantee that no new threads will be added once the executor has
     * been terminated.
     */
    private boolean mainThread = false;

    // =================================================================== //

    /**
     * Create a new instance.
     */
    LinkedXCCSearch(
            final Column<O> primaryHead,
            final Column<O> secondaryHead,
            final DefaultSearchExecutor executor) {
        this.primaryHead = primaryHead;
        this.secondaryHead = secondaryHead;
        this.executor = executor;
    }

    void setTrace(XCCTrace trace) {
        this.trace = trace;
    }

    // =================================================================== //
    // The XCC solution.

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
     *
     * @throws IllegalStateException
     *      A previous <code>search</code> was interrupted by an exception
     *      and the matrix was left dirty. The XCC instance must be
     *      recreated.
     */
    void search(
            final Consumer<List<O>> solutionConsumer,
            final Set<O> preSelectedOptions,
            final BooleanSupplier emergencyBrake) {
        Objects.requireNonNull(solutionConsumer);
        Objects.requireNonNull(emergencyBrake);

        this.solution = new LinkedList<>();
        this.solutionConsumer = solutionConsumer;
        this.emergencyBrake = emergencyBrake;

        if (trace != null) {
            trace.onSearchStarted();
        }

        mainThread = true;
        preSelection(preSelectedOptions);
        recursiveSearch();

        executor.join();
    }

    private void preSelection(final Set<O> preSelectedOptions) {
        if (preSelectedOptions.isEmpty()) {
            return;
        }

        // For each O in preSelectedOptions, find the first node in the matrix
        // containing that option. Cover the column and commit each node in
        // the row.
        final Set<O> optionsLeft = new HashSet<>(preSelectedOptions);
        for (var column  = primaryHead.right; column != primaryHead; column = column.right) {
            for (var n = column.down; n != column; n = n.down) {
                if (optionsLeft.remove(n.option)) {
                    solution.add(n.option);

                    if (column.right.left != column) {
                        throw new IllegalStateException("Conflicting pre-selection with " + n.option);
                    }

                    coverItem((Column<O>) column);
                    for (var n1 = n.right; n1 != n; n1 = n1.right) {
                        commitItem(n1);
                    }
                    break;
                }
            }

            if (optionsLeft.isEmpty()) {
                return;
            }
        }

        if (!optionsLeft.isEmpty()) {
            throw new IllegalStateException("Conflicting pre-selection with " + optionsLeft);
        }
    }

    /**
     * Entry point for the recursive search (step C2).
     */
    private void recursiveSearch() {
        if (emergencyBrake.getAsBoolean()) {
            return;
        }

        // If there are no uncovered columns, the matrix is empty
        // and the list contains a solution (step C8).
        if (primaryHead.right == primaryHead) {
            solutionConsumer.accept(
                    Collections.unmodifiableList(solution));
            return;
        }

        // Select and cover column (step C3 and C4).
        final var column = findColumn();

        if (trace != null) {
            trace.onRecursionEntered(column.size);
        }

        coverItem(column);

        // If the column returned above by findColumn() has no nodes, it
        // means that this branch is unsolvable and must be backtracked.
        // Since in that case there are no nodes in the column, the rest
        // of this method only performs the cover and uncover operations
        // and the forEach executes zero times.

        // Go through each one of the options that are associated to the
        // covered item, add the option to the solution and recursively go
        // through the rest of the options that are still available.

        for (var n = column.down; n != column; n = n.down) {
            if (trace != null) {
                trace.onItemSelected();
            }

            // This loop should be a sub-method but that would mean that
            // there were two method calls in the recursion, which consumes
            // an unnecessary amount of stack space.

            // For each row that has a constraint in this column, add the
            // row value to the result, cover all columns that are in
            // conflict with this row constraint and recurse (step C5).
            for (var n1 = n.right; n1 != n; n1 = n1.right) {
                commitItem(n1);
            }

            solution.add(n.option);

            if (mainThread && executor.hasFreeThreads()) {
                var copy = LinkedXCCCopier.copy(this);
                executor.submit(copy::recursiveSearch);
            } else {
                recursiveSearch();
            }

            solution.removeLast();

            // Rollback changes made before recursion.
            for (var n1 = n.left; n1 != n; n1 = n1.left) {
                uncommitItem(n1);
            }
        }

        // Step C7 (or return to C6 if we are in recursion).
        uncoverItem(column);

        if (trace != null) {
            trace.onRecursionEnded();
        }
    }

    /**
     * Find column using "minimum remaining value" (MRV) heuristic (also
     * called "most constrained variable" or "fail-first" heuristics,
     * because it helps in discovering inconsistencies earlier). The
     * column with the fewest remaining values is chosen.
     */
    private Column<O> findColumn() {
        // This method is never called if primaryHead.right points to
        // primaryHead.
        var fewest = (Column<O>) primaryHead.right;
        var candidate = (Column<O>) fewest.right;
        while (candidate != primaryHead) {
            if (candidate.size < fewest.size) {
                fewest = candidate;
            }

            candidate = (Column<O>) candidate.right;
        }

        return fewest;
    }

    // =================================================================== //
    // Operations for manipulating the matrix during search.

    /**
     * Commit to an item. If the item is a primary item or an uncolored
     * secondary item, it gets covered. Otherwise, if the item is a
     * non-purified secondary item, the item gets purified.
     */
    private void commitItem(final Node<O> node) {

        LOGGER.finest(() -> "Commiting option: " + node);

        final var color = node.color;
        if (color == null) {
            coverItem(node.column);
        } else if (color != PURIFIED) {
            purifyOption(node);
        }
    }

    /**
     * Purify the option by hiding all other options with mismatching
     * color that are associated to it. As the result of purification,
     * the "unpure" options that have wrong color, are purged from the
     * matrix.
     */
    private void purifyOption(final Node<O> node) {

        LOGGER.finest(() -> "Purifying option: " + node);

        final var color = node.color;
        final var column = node.column;

        // Save item color for unpurification.
        column.color = color;

        for (var n = column.down; n != column; n = n.down) {
            if (n.color == color) {
                n.color = PURIFIED;
            } else {
                hideOption(n);
            }
        }
    }

    /**
     * Hide the column from the matrix. As described in the
     * <a href="https://en.wikipedia.org/wiki/Dancing_Links">dancing links
     * Wikipedia article</a>, the column is hidden by taking the link coming
     * in from the column header on the left, "pulling" it over this column
     * and pointing it to the column header on the right (and vice versa to
     * the other incoming link). The column is thus "covered" by the links
     * pulled over it.
     *
     * <p>The links going out from this column header can be left intact
     * because after the incoming links have been moved, the <code>
     * findColumn()</code> method can no longer find this column.</p>
     *
     * <p>The nodes in the rows connected to this column are also covered
     * from the matrix because placing them in the solution would cause
     * conflicts in the constraints in this column.</p>
     *
     * <p>The column does not get lost at any point. The knowledge that it
     * exists is stored in the recursion stack and will be restored from
     * there when the algorithm backtracks.</p>
     */
    private void coverItem(final Column<O> column) {

        LOGGER.finest(() -> "Covering item: " + column);

        for (var n = column.down; n != column; n = n.down) {
            hideOption(n);
        }

        column.left.right = column.right;
        column.right.left = column.left;
    }

    /**
     * Hide the option associated to the specific node. The method goes
     * through all other nodes on the same row and unlinks them from the
     * columns. After this method has finished, the option associated to
     * the item can no longer be added to the solution as the search dives
     * deeper into the recursion (because the items still in the matrix no
     * longer link to it).
     */
    private void hideOption(final Node<O> node) {

        LOGGER.finest(() -> "Hiding option: " + node);

        for (var n = node.right; n != node; n = n.right) {
            if (n.color != PURIFIED) {
                n.down.up = n.up;
                n.up.down = n.down;
                n.column.size--;
            }
        }
    }

    /**
     * Reverse of {@see commitItem}.
     */
    private void uncommitItem(final Node<O> node) {
        final var color = node.color;
        if (color == null) {
            uncoverItem(node.column);
        } else if (color != PURIFIED) {
            unpurifyOption(node);
        }
    }

    /**
     * Reverse of {@see purifyOption}.
     */
    private void unpurifyOption(final Node<O> node) {
        final var column = node.column;
        final var color = column.color;

        for (var n = column.up; n != column; n = n.up) {
            if (n.color == PURIFIED) {
                n.color = color;
            } else {
                unhideOption(n);
            }
        }
    }

    /**
     * Reverse of {@see uncoverItem}. Because during the covering operation
     * the links going out from this column (and the rows connected to it)
     * were not changed, we still know the columns that were originally on
     * the left and right side and the links coming in from them can be
     * restored.
     */
    private void uncoverItem(final Column<O> column) {
        column.right.left = column;
        column.left.right = column;

        for (var n = column.up; n != column; n = n.up) {
            unhideOption(n);
        }
    }

    /**
     * Reverse of {@see hideOption}
     */
    private void unhideOption(final Node<O> node) {
        for (var n = node.left; n != node; n = n.left) {
            if (n.color != PURIFIED) {
                n.up.down = n;
                n.down.up = n;
                n.column.size++;
            }
        }
    }

    /**
     * Cover the columns that need to be hidden because of the
     * pre-selected items.
     */
    private Set<Column<O>> getPreSelectedColumns(
            final Set<O> preSelectedOptions) {
        final Set<Column<O>> preSelectedColumns = new HashSet<>();

        for (var c = primaryHead.right; c != primaryHead; c = c.right) {
            final var column = (Column<O>) c;

            for (var n = c.down; n != c; n = n.down) {
                if (preSelectedOptions.contains(n.option)) {
                    preSelectedColumns.add(column);
                    break;
                }
            }
        }

        return preSelectedColumns;
    }
}
