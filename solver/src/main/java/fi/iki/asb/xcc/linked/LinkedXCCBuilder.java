package fi.iki.asb.xcc.linked;

import fi.iki.asb.xcc.ItemProvider;
import fi.iki.asb.xcc.SecondaryItem;
import fi.iki.asb.xcc.XCCBuilder;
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

    private final ItemProvider<O> itemProvider;

    private final Map<O, List<Object>> optionItems;

    public LinkedXCCBuilder(final ItemProvider<O> itemProvider) {
        this(itemProvider, new HashMap<>());
    }

    private LinkedXCCBuilder(
            final ItemProvider<O> itemProvider,
            final Map<O, List<Object>> optionItems) {
        this.itemProvider = itemProvider;
        this.optionItems = Collections.unmodifiableMap(optionItems);
    }

    @Override
    public LinkedXCCBuilder<O> addOption(final O option) {
        if (optionItems.containsKey(option)) {
            throw new IllegalStateException(STR."Duplicate option [\{option}]");
        }

        final var optionItems = new HashMap<>(this.optionItems);
        optionItems.put(option, new ArrayList<>(itemProvider.from(option)));

        return new LinkedXCCBuilder<>(itemProvider, optionItems);
    }

    @Override
    public void search(
            final Consumer<List<O>> solutionConsumer,
            final Set<O> preSelectedOptions,
            final BooleanSupplier emergencyBrake) {
        final Column<O> head = buildMatrix();
        final LinkedXCCSearch<O> xcc = new LinkedXCCSearch<>(head);
        xcc.search(
                solutionConsumer,
                new HashSet<>(preSelectedOptions),
                emergencyBrake);
    }

    /**
     * Build matrix and return the column head.
     */
    private Column<O> buildMatrix() {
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

        return primaryHead;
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