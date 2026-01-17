package fi.iki.asb.xcc.linked;

import static fi.iki.asb.xcc.linked.LinkedXCCSearch.Column;
import static fi.iki.asb.xcc.linked.LinkedXCCSearch.Node;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;

/**
 * Creates a copy of the current state of a LinkedXCCSearch. Only
 * the data accessible via the matrix head nodes are copied (i.e.
 * the columns and nodes that have been hidden during a search are
 * not copied).
 */
final class LinkedXCCCopier<O> {

    static <O> LinkedXCCSearch<O> copy(LinkedXCCSearch<O> original) {
        return new LinkedXCCCopier<O>().copySearch(original);
    }

    /**
     * Map from original node to copied node.
     */
    private final Map<Node<O>, Node<O>> copies = new HashMap<>();

    private LinkedXCCSearch<O> copySearch(LinkedXCCSearch<O> original) {
        // Copy all column heads first so that they are guaranteed to exist
        // when nodes are copied.
        copyColumnHeads(original.primaryHead);
        copyColumnHeads(original.secondaryHead);

        copyMatrix(original.primaryHead);
        copyMatrix(original.secondaryHead);

        var copy = new LinkedXCCSearch<>(
                (Column<O>) copies.get(original.primaryHead),
                (Column<O>) copies.get(original.secondaryHead),
                original.executor);

        copy.solution = new LinkedList<>(original.solution);
        copy.solutionConsumer = original.solutionConsumer;
        copy.emergencyBrake = original.emergencyBrake;
        copy.trace = original.trace;

        // checkHeaderEquality(original.primaryHead, copy.primaryHead);
        // checkHeaderEquality(original.secondaryHead, copy.secondaryHead);

        return copy;
    }

    /**
     * Copy column heads from the given matrix head without updating the links.
     * This is done first so that the column heads exist when copying the nodes.
     * The column links are updated later.
     */
    private void copyColumnHeads(Column<O> matrixHead) {
        copies.put(matrixHead, new Column<>(matrixHead.item));

        var column = (Column<O>) matrixHead.right;
        while (column != matrixHead) {
            var columnCopy = new Column<O>(column.item);
            columnCopy.size = column.size;
            columnCopy.color = column.color;
            copies.put(column, columnCopy);

            column = (Column<O>) column.right;
        }
    }

    /**
     * Copy the matrix head and all the columns in the matrix.
     */
    private void copyMatrix(Column<O> matrixHead) {
        copyColumn(matrixHead);

        var column = (Column<O>) matrixHead.right;
        while (column != matrixHead) {
            copyColumn(column);
            column = (Column<O>) column.right;
        }
    }

    /**
     * Update the links of the copied column and copy its nodes.
     */
    private void copyColumn(Column<O> columnHead) {
        final var columnCopy = (Column<O>) copies.get(columnHead);

        var node = columnHead.down;
        while (node != columnHead) {
            var copyNode = copyNodeWithoutLinks(node);
            copyNode.up = copyNodeWithoutLinks(node.up);
            copyNode.down = copyNodeWithoutLinks(node.down);
            copyNode.left = copyNodeWithoutLinks(node.left);
            copyNode.right = copyNodeWithoutLinks(node.right);
            copyRow(node);

            node = node.down;
        }

        columnCopy.left = copies.get(columnHead.left);
        columnCopy.right = copies.get(columnHead.right);
        columnCopy.up = copies.get(columnHead.up);
        columnCopy.down = copies.get(columnHead.down);
    }

    private void copyRow(Node<O> rowHead) {
        var node = rowHead.right;
        while (node != rowHead) {
            var copyNode = copyNodeWithoutLinks(node);
            copyNode.up = copyNodeWithoutLinks(node.up);
            copyNode.down = copyNodeWithoutLinks(node.down);
            copyNode.left = copyNodeWithoutLinks(node.left);
            copyNode.right = copyNodeWithoutLinks(node.right);

            node = node.right;
        }
    }

    private Node<O> copyNodeWithoutLinks(final Node<O> original) {
        var copy = copies.get(original);
        if (copy == null) {
            // Column head has already been copied.
            copy = new Node<>((Column<O>) copies.get(original.column), original.option);
            copy.color = original.color;
            copies.put(original, copy);
        }
        return copy;
    }

    /* ======================================================================
     * Integrity check methods to ensure the copy is correct.
     * These methods are only used during development and testing.
     * ======================================================================

    private static void checkHeaderEquality(Column<?> original, Column<?> copy) {
        var originalColumn = original.right.column;
        var copyColumn = copy.right.column;

        while (originalColumn != original) {
            checkColumnEquality(originalColumn, copyColumn);

            originalColumn = originalColumn.right.column;
            copyColumn = copyColumn.right.column;
        }

        if (copyColumn != copy)
            throw new IllegalStateException("copy has extra columns in header " + copy.item);
    }

    private static void checkColumnEquality(Column<?> original, Column<?> copy) {
        var originalNode = original.down;
        var copyNode = copy.down;

        while (originalNode != original) {
            checkRowEquality(originalNode, copyNode);

            originalNode = originalNode.down;
            copyNode = copyNode.down;
        }

        if (copyNode != copy)
            throw new IllegalStateException("copy has extra rows in column");
    }

    private static void checkRowEquality(Node<?> original, Node<?> copy) {
        if (!original.option.equals(copy.option))
            throw new IllegalStateException("options differ: " + original.option + " vs " + copy.option);

        Node<?> originalRight = original.right;
        Node<?> copyRight = copy.right;
        while (originalRight != original) {
            checkNodeEquality(originalRight, copyRight);
            originalRight = originalRight.right;
            copyRight = copyRight.right;
        }

        if (copyRight != copy)
            throw new IllegalStateException("copy has extra nodes in row: " + copyRight.option);
    }

    private static void checkNodeEquality(Node<?> original, Node<?> copy) {
        if (!original.option.equals(copy.option))
            throw new IllegalStateException("options differ: " + original.option + " vs " + copy.option);
    }

     */
}
