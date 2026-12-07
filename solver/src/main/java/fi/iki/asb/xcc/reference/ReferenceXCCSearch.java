package fi.iki.asb.xcc.reference;

import fi.iki.asb.xcc.XCCTrace;
import fi.iki.asb.xcc.executor.DefaultSearchExecutor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A generic exact cover with color solver. An implementation of Knuth's
 * "Algorithm X" using dancing links that supports parallel execution.
 * This implementation uses arrays to implement the doubly linked lists.
 *
 * <p>The matrix is a single-use object. Once a search has been started,
 * the matrix is permanently modified and cannot be reused. A new matrix
 * must be created for each search.
 * </p>
 *
 * <p>The algorithm is described in
 * <a href="https://www-cs-faculty.stanford.edu/~knuth/fasc5c.ps.gz">
 *     fasc5c.ps.gz
 * </a>.
 */
final class ReferenceXCCSearch<O> {

    /**
     * A color that is used as a marker for items that do not
     * have a color.
     */
    static final int UNCOLORED = -1;

    /**
     * A secret color that is used as a marker for items that have been
     * purified. This is technically not needed, but it removes the need to
     * go through the colored items again once they have already been
     * purified.
     */
    private static final int PURIFIED = -2;

    /**
     * Names of items.
     */
    private final Object[] NAME;

    /**
     * Column header: index is the index of column <code>i</code>, value is
     * the index of column to the left of <code>i</code>.
     */
    private final int[] LLINK;

    /**
     * Column header: index is the index of column <code>i</code>, value is
     * the index of column to the right of <code>i</code>.
     */
    private final int[] RLINK;

    /**
     * Index is the index of item <code>x</code> value is the index of
     * <column>c</column> in which the index is.
     */
    private final int[] TOP;

    /**
     * The number of options the item in index <code>x</code> is part of.
     */
    private final int[] LEN;

    /**
     * Row: index is the index of item <code>x</code>, value is the index of
     * item above <code>x</code>. Except when the item is a spacer between
     * rows, when the value is the index of the item in the beginning of the
     * row.
     */
    private final int[] ULINK;

    /**
     * Row: index is the index of item <code>x</code>, value is the index of
     * item below <code>x</code>. Except when the item is a spacer between
     * rows, when the value is the index of the item in the end of the row
     * below. Except when the item is the last item when the value is empty.
     */
    private final int[] DLINK;

    /**
     * The color associated to each item. Null corresponds to 0 in the Knuth
     * algorithm, non-null value corresponds to a positive value and PURIFIED
     * corresponds to negative value.
     */
    private final int[] COLOR;

    /**
     * The option associated to each node in the matrix.
     */
    private final Object[] OPTION;

    // =================================================================== //

    /**
     * The solution is built to this list as the search progresses. Once
     * there are no more items to choose from (the header is empty), this
     * list contains a complete solution.
     */
    private List<O> solution;

    private Consumer<List<O>> solutionConsumer;

    private BooleanSupplier emergencyBrake;

    private XCCTrace trace = null;

    private final DefaultSearchExecutor executor;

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

    ReferenceXCCSearch(
            final Object[] NAME,
            final int[] LLINK,
            final int[] RLINK,
            final int[] TOP,
            final int[] ULINK,
            final int[] DLINK,
            final int[] COLOR,
            final Object[] OPTION,
            final DefaultSearchExecutor executor) {
        this.NAME = NAME;
        this.LLINK = LLINK;
        this.RLINK = RLINK;
        this.TOP = TOP;
        this.LEN = TOP;
        this.ULINK = ULINK;
        this.DLINK = DLINK;
        this.COLOR = COLOR;
        this.OPTION = OPTION;
        this.executor = executor;
    }

    void setTrace(XCCTrace trace) {
        this.trace = trace;
    }

    // =========================================================== //
    // The XCC solution.

    void search(
            final Consumer<List<O>> solutionConsumer,
            final Set<O> preSelectedOptions,
            final BooleanSupplier emergencyBrake) {

        this.solutionConsumer = Objects.requireNonNull(solutionConsumer);
        this.emergencyBrake = Objects.requireNonNull(emergencyBrake);
        this.solution = new ArrayList<>();

        if (trace != null) {
            trace.onSearchStarted();
        }

        mainThread = true;
        preSelection(preSelectedOptions);
        recursiveSearch();

        executor.join();
    }

    /**
     * Remove pre-selected options from the matrix before performing actual
     * search.
     */
    @SuppressWarnings("unchecked")
    private void preSelection(final Set<O> preSelectedOptions) {
        if (preSelectedOptions.isEmpty()) {
            return;
        }

        // For each O in preSelectedOptions, find the first node in the matrix
        // containing that option. Cover the column and commit each node in
        // the row.
        final Set<O> optionsLeft = new HashSet<>(preSelectedOptions);
        for (int p = 0; p < OPTION.length; p++) {
            if (OPTION[p] == null) {
                continue;
            }

            if (optionsLeft.remove((O) OPTION[p])) {
                solution.add((O) OPTION[p]);

                int j = TOP[p];

                // If column j has already been covered, then the pre-selection is conflicting.
                if (LLINK[RLINK[j]] != j) {
                    throw new IllegalStateException("Conflicting pre-selection with " + OPTION[p]);
                }

                cover(j);

                int q = p + 1;
                while (q != p) {
                    int k = TOP[q];
                    if (k <= 0) {
                        q = ULINK[q];
                    } else {
                        commit(q, k);
                        q++;
                    }
                }
            }

            if (optionsLeft.isEmpty()) {
                return;
            }
        }
    }

    /**
     * Step C2
     */
    @SuppressWarnings("unchecked")
    private void recursiveSearch() {
        if (emergencyBrake.getAsBoolean()) {
            return;
        }

        // If there are no uncovered columns, the matrix is empty
        // and the list contains a solution (step C8).
        if (RLINK[0] == 0) {
            solutionConsumer.accept(Collections.unmodifiableList(solution));
            return;
        }

        // Select and cover column (steps C3 and C4).
        int i = findColumn();

        if (trace != null) {
            trace.onRecursionEntered(LEN[i]);
        }

        cover(i);
        int x1 = DLINK[i];

        // Step C5
        while (x1 != i) {
            int p = x1 + 1;

            if (trace != null) {
                trace.onItemSelected();
            }

            while (p != x1) {
                int j = TOP[p];
                if (j <= 0) {
                    p = ULINK[p];
                } else {
                    commit(p, j);
                    p = p + 1;
                }
            }

            // Return to C2
            solution.add((O) OPTION[x1]);

            if (mainThread && executor.hasFreeThreads()) {
                var copy = copy();
                executor.submit(copy::recursiveSearch);
            } else {
                recursiveSearch();
            }

            solution.removeLast();

            // Step C6
            p = x1 - 1;
            while (p != x1) {
                int j = TOP[p];
                if (j <= 0) {
                    p = DLINK[p];
                } else {
                    uncommit(p, j);
                    p = p - 1;
                }
            }

            // Return to C5
            x1 = DLINK[x1];
        }

        // C7 or return to C6 if we are in recursion.
        uncover(i);

        if (trace != null) {
            trace.onRecursionEnded();
        }
    }

    /**
     * Find column using Minimum-Remaining-Value (MRV) heuristic. It chooses
     * the column with the fewest remaining values. Also called most
     * constrained variable or fail-first heuristics, because it helps in
     * discovering inconsistencies earlier.
     */
    private int findColumn() {
        int candidate = RLINK[0];
        int smallest = candidate;
        while (candidate != 0) {
            if (LEN[candidate] < LEN[smallest]) {
                smallest = candidate;
            }

            candidate = RLINK[candidate];
        }

        return smallest;
    }

    // =================================================================== //
    // Operations for manipulating the matrix during search.

    /**
     * @param p Node index
     * @param j Column index
     */
    private void commit(int p, int j) {
        int c = COLOR[p];
        if (c == UNCOLORED) {
            cover(j);
        } else if (c != PURIFIED) {
            purify(p);
        }
    }

    /**
     * @param p Node index
     */
    private void purify(int p) {
        int c = COLOR[p];
        int i = TOP[p];
        int q = DLINK[i];

        // Save color.
        COLOR[i] = c;

        while (q != i) {
            if (COLOR[q] == c) {
                COLOR[q] = PURIFIED;
            } else {
                hide(q);
            }

            q = DLINK[q];
        }
    }

    /**
     * @param i Column index
     */
    private void cover(int i) {
        int p = DLINK[i];
        while (p != i) {
            hide(p);
            p = DLINK[p];
        }

        final int l = LLINK[i];
        final int r = RLINK[i];
        RLINK[l] = r;
        LLINK[r] = l;
    }

    /**
     * @param p Node index
     */
    private void hide(int p) {
        int q = p + 1;
        while (q != p) {
            int x = TOP[q];
            int u = ULINK[q];

            if (x <= 0) {
                q = u;
            } else {
                if (COLOR[q] != PURIFIED) {
                    int d = DLINK[q];
                    DLINK[u] = d;
                    ULINK[d] = u;
                    LEN[x]--;
                }
                q++;
            }

        }
    }

    /**
     * @param p Node index
     * @param j Column index
     */
    private void uncommit(int p, int j) {
        int c = COLOR[p];
        if (c == UNCOLORED) {
            uncover(j);
        } else if (c != PURIFIED) {
            unpurify(p);
        }
    }

    /**
     * @param p Node index
     */
    private void unpurify(int p) {
        int i = TOP[p];
        int q = ULINK[i];
        int c = COLOR[i];

        while (q != i) {
            if (COLOR[q] == PURIFIED) {
                COLOR[q] = c;
            } else {
                unhide(q);
            }

            q = ULINK[q];
        }

        COLOR[i] = UNCOLORED;
    }

    /**
     * @param i Column index
     */
    private void uncover(int i) {
        final int l = LLINK[i];
        final int r = RLINK[i];
        RLINK[l] = i;
        LLINK[r] = i;

        int p = ULINK[i];
        while (p != i) {
            unhide(p);
            p = ULINK[p];
        }
    }

    /**
     * @param p Node index
     */
    private void unhide(int p) {
        int q = p - 1;
        while (q != p) {
            int x = TOP[q];
            int d = DLINK[q];

            if (x <= 0) {
                q = d;
            } else {
                if (COLOR[q] != PURIFIED) {
                    int u = ULINK[q];
                    DLINK[u] = q;
                    ULINK[d] = q;
                    LEN[x]++;
                }
                q--;
            }
        }
    }

    // =========================================================== //
    // Auxiliary methods.

    private ReferenceXCCSearch<O> copy() {
        // NAME and OPTION are not modified during the execution.
        final var copy = new ReferenceXCCSearch<O>(
                NAME,
                LLINK.clone(),
                RLINK.clone(),
                TOP.clone(),
                ULINK.clone(),
                DLINK.clone(),
                COLOR.clone(),
                OPTION,
                executor);

        copy.solution = new ArrayList<>(solution);
        copy.solutionConsumer = solutionConsumer;
        copy.emergencyBrake = emergencyBrake;
        copy.trace = trace;
        return copy;
    }
}
