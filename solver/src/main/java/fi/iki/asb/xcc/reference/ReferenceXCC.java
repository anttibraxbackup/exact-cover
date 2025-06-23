package fi.iki.asb.xcc.reference;

import fi.iki.asb.xcc.ItemProvider;
import fi.iki.asb.xcc.SecondaryItem;
import fi.iki.asb.xcc.XCC;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * A generic exact cover with color solver. An implementation of Knuth's
 * "Algorithm X" using dancing links. This implementation uses arrays to
 * implement the doubly linked lists.
 *
 * <p>The algorithm is described in
 * <a href="https://www-cs-faculty.stanford.edu/~knuth/fasc5c.ps.gz">
 *     fasc5c.ps.gz
 * </a>.
 */
public final class ReferenceXCC<O> implements XCC<O> {

    private final ItemProvider<O> itemProvider;

    private final Map<O, List<Object>> optionItems;

    public ReferenceXCC(final ItemProvider<O> itemProvider) {
        this(itemProvider, new HashMap<>());
    }

    private ReferenceXCC(
            final ItemProvider<O> itemProvider,
            final Map<O, List<Object>> optionItems) {
        this.itemProvider = itemProvider;
        this.optionItems = Collections.unmodifiableMap(optionItems);
    }

    @Override
    public ReferenceXCC<O> addOption(final O option) {
        if (optionItems.containsKey(option)) {
            throw new IllegalStateException(STR."Duplicate option [\{option}]");
        }

        final var optionItems = new HashMap<>(this.optionItems);
        optionItems.put(option, new ArrayList<>(itemProvider.from(option)));

        return new ReferenceXCC<>(itemProvider, optionItems);
    }

    @Override
    public void search(
            final Consumer<List<O>> solutionConsumer,
            final Set<O> preSelectedOptions,
            final BooleanSupplier emergencyBrake) {
        buildMatrix().search(
                solutionConsumer,
                new HashSet<>(preSelectedOptions),
                emergencyBrake);
    }

    private ReferenceXCCSearch<O> buildMatrix() {
        final List<Object> NAME = new ArrayList<>();
        final List<Integer> LLINK = new ArrayList<>();
        final List<Integer> RLINK = new ArrayList<>();
        final List<Integer> TOP = new ArrayList<>();
        final List<Integer> LEN = TOP;
        final List<Integer> ULINK = new ArrayList<>();
        final List<Integer> DLINK = new ArrayList<>();
        final List<Object> COLOR = new ArrayList<>();
        final List<Object> OPTION = new ArrayList<>();

        // Add header elements.
        NAME.add("header");
        LLINK.add(0);
        RLINK.add(0);
        LEN.add(-1);
        COLOR.add(null);
        OPTION.add(null);
        ULINK.add(-1);
        DLINK.add(-1);

        // Gather items from the options and add them.
        final Set<Object> uniqueItems = optionItems.values()
                .stream()
                .flatMap(Collection::stream)
                .collect(Collectors.toSet());

        final Set<Object> primaryItems = uniqueItems.stream()
                .filter(i -> !(i instanceof SecondaryItem))
                .collect(Collectors.toSet());
        final Set<Object> secondaryItems = uniqueItems.stream()
                .filter(i -> i instanceof SecondaryItem)
                .collect(Collectors.toSet());

        // Initialize column header for each primary item.
        for (Object item : primaryItems) {
            int i = NAME.size();

            NAME.add(item);
            LLINK.add(i - 1);
            RLINK.add(0);
            RLINK.set(LLINK.getFirst(), i);
            LLINK.set(0, i);

            LEN.add(0);
            COLOR.add(null);
            OPTION.add(null);
            ULINK.add(i);
            DLINK.add(i);
        }

        // Initialize column header for each secondary item. The last primary
        // item column is not linked to the first secondary item column.
        boolean firstSecondary = true;
        for (Object item : secondaryItems) {
            int i = NAME.size(); // Current item.
            int p = i - 1;

            NAME.add(item);
            if (firstSecondary) {
                firstSecondary = false;
                LLINK.add(i);
                RLINK.add(i);
            } else {
                RLINK.add(RLINK.get(p));
                LLINK.add(p);
                LLINK.set(RLINK.get(i), i);
                RLINK.set(LLINK.get(i), i);
            }

            LEN.add(0);
            COLOR.add(null);
            OPTION.add(null);
            ULINK.add(i);
            DLINK.add(i);
        }

        // Number of options. The value is negative. The actual number of options
        // is the absolute value.
        int numOptions = 0;

        // Add first spacer after the column row.
        TOP.add(numOptions--);
        COLOR.add(null);
        OPTION.add(null);
        ULINK.add(-1);
        DLINK.add(-1);

        for (O option : optionItems.keySet()) {
            final Collection<Object> items = itemProvider.from(option);

            int rowStart = TOP.size() - 1;
            for (Object item : items) {
                // Add item.
                int column = NAME.indexOf(item);
                int i = TOP.size();
                TOP.add(column);

                if (item instanceof SecondaryItem) {
                    COLOR.add(((SecondaryItem) item).getColor());
                } else {
                    COLOR.add(null);
                }

                OPTION.add(option);
                ULINK.add(ULINK.get(column));
                DLINK.add(column);

                // Update existing links.
                DLINK.set(ULINK.get(column), i);
                ULINK.set(column, i);
                LEN.set(column, LEN.get(column) + 1);
            }

            // Link row start spacer to the end of row.
            DLINK.set(rowStart, TOP.size() - 1);

            // Row start spacer for next row.
            TOP.add(numOptions--);
            COLOR.add(null);
            OPTION.add(null);
            ULINK.add(rowStart + 1);
            DLINK.add(-1);
        }

        return new ReferenceXCCSearch<>(
                NAME.toArray(),
                toIntArray(LLINK),
                toIntArray(RLINK),
                toIntArray(TOP),
                toIntArray(ULINK),
                toIntArray(DLINK),
                COLOR.toArray(),
                OPTION.toArray());
    }

    private int[] toIntArray(List<Integer> list) {
        return list.stream()
                .mapToInt(Integer::intValue)
                .toArray();
    }
}
