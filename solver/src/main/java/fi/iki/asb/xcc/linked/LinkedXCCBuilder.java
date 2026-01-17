package fi.iki.asb.xcc.linked;

import fi.iki.asb.xcc.ItemProvider;
import fi.iki.asb.xcc.SecondaryItem;
import fi.iki.asb.xcc.XCCBuilder;
import fi.iki.asb.xcc.executor.DefaultSearchExecutor;
import fi.iki.asb.xcc.executor.ParallelSearchExecutor;
import fi.iki.asb.xcc.linked.LinkedXCCSearch.Column;
import fi.iki.asb.xcc.linked.LinkedXCCSearch.Node;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class LinkedXCCBuilder<O> implements XCCBuilder<O> {

    /**
     * Create a parallel reference search implementation with specific
     * thread count.
     */
    public static <O> LinkedXCCBuilder<O> parallel(
            final ItemProvider<O> itemProvider,
            final int threadCount) {
        if (threadCount < 1)
            throw new IllegalArgumentException("thread count " + threadCount);

        return new LinkedXCCBuilder<>(
                itemProvider,
                new HashMap<>(),
                threadCount);
    }

    /**
     * Create a parallel reference search implementation with thread count that
     * matches the runtime's processor count.
     */
    public static <O> LinkedXCCBuilder<O> parallel(final ItemProvider<O> itemProvider) {
        final int threadCount = Runtime.getRuntime().availableProcessors();
        return parallel(itemProvider, threadCount);
    }

    /**
     * Create a reference search implementation that does not
     */
    public static <O> LinkedXCCBuilder<O> serial(final ItemProvider<O> itemProvider) {
        return new LinkedXCCBuilder<>(
                itemProvider,
                new HashMap<>(),
                1);
    }

    /**
     * Create a "default builder".
     */
    public static <O> LinkedXCCBuilder<O> standard(final ItemProvider<O> itemProvider) {
        return parallel(itemProvider);
    }

    // =================================================================== //

    private final ItemProvider<O> itemProvider;

    private final Map<O, List<Object>> optionItems;

    private final int threadCount;

    // =================================================================== //

    private LinkedXCCBuilder(
            final ItemProvider<O> itemProvider,
            final Map<O, List<Object>> optionItems,
            final int threadCount) {
        if (threadCount < 1)
            throw new IllegalArgumentException("Thread count " + threadCount);

        this.itemProvider = itemProvider;
        this.optionItems = Collections.unmodifiableMap(optionItems);
        this.threadCount = threadCount;
    }

    // =================================================================== //

    @Override
    public LinkedXCCBuilder<O> addOption(final O option) {
        if (optionItems.containsKey(option)) {
            throw new IllegalStateException("Duplicate option " + option);
        }

        final var optionItems = new HashMap<>(this.optionItems);
        optionItems.put(option, new ArrayList<>(itemProvider.from(option)));

        return new LinkedXCCBuilder<>(itemProvider, optionItems, threadCount);
    }

    @Override
    public void search(
            final Consumer<List<O>> solutionConsumer,
            final Set<O> preSelectedOptions,
            final BooleanSupplier emergencyBrake) {
        final LinkedXCCSearch<O> xcc = buildMatrix();
        xcc.search(
                solutionConsumer,
                new HashSet<>(preSelectedOptions),
                emergencyBrake);
    }

    /**
     * Build matrix and return the column head.
     */
    LinkedXCCSearch<O> buildMatrix() {
        // A permanent token that is on the left side of the first primary
        // item column. If the matrix is empty, <code>primaryHead.right</code>
        // points back to itself.
        final Column<O> primaryHead = new Column<>("primaryHead");

        // A permanent token that is on the left side of the first secondary
        // item column. This is not used during search, it exists to simplify
        // matrix initialization.
        final Column<O> secondaryHead = new Column<>("secondaryHead");

        for (var entry: optionItems.entrySet()) {
            final O option = entry.getKey();
            final List<Object> items = entry.getValue();

            Node<O> previousNode = null;
            for (var item: items) {
                final var head = item instanceof SecondaryItem
                        ? secondaryHead
                        : primaryHead;
                final Column<O> column = getOrCreateColumn(item, head);
                final Node<O> newNode = new Node<>(column, option);

                if (item instanceof SecondaryItem si) {
                    newNode.color = si.getColor();
                }

                // Add new node to the column.
                newNode.down = column;
                newNode.up = column.up;
                column.up.down = newNode;
                column.up = newNode;
                column.size++;

                // Add new node to the row.
                if (previousNode != null) {
                    newNode.right = previousNode.right;
                    newNode.left = previousNode;
                    previousNode.right.left = newNode;
                    previousNode.right = newNode;
                }
                previousNode = newNode;
            }
        }

        // Parallel search is created with one less thread because the main
        // thread also does work.
        final DefaultSearchExecutor executor = (threadCount > 1)
                ? new ParallelSearchExecutor(threadCount - 1)
                : new DefaultSearchExecutor();
        return new LinkedXCCSearch<>(primaryHead, secondaryHead, executor);
    }

    /**
     * Get the column for a new item or create it if one does not exist yet.
     */
    private Column<O> getOrCreateColumn(
            final Object item,
            final Column<O> head) {

        var column = (Column<O>) head.right;
        while (column != head) {
            if (item.equals(column.item)) {
                return column;
            }
            column = (Column<O>) column.right;
        }

        column = new Column<>(item);

        // Secondary items are not mapped to the header row. Thus, they
        // get ignored when the search method checks if the matrix is
        // empty.
        column.left = head.left;
        column.right = head;
        head.left.right = column;
        head.left = column;
        return column;
    }
}