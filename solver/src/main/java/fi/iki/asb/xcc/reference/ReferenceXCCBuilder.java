package fi.iki.asb.xcc.reference;

import fi.iki.asb.xcc.ItemProvider;
import fi.iki.asb.xcc.SecondaryItem;
import fi.iki.asb.xcc.XCCBuilder;
import fi.iki.asb.xcc.executor.DefaultSearchExecutor;
import fi.iki.asb.xcc.executor.ParallelSearchExecutor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static fi.iki.asb.xcc.reference.ReferenceXCCSearch.UNCOLORED;

public class ReferenceXCCBuilder<O> implements XCCBuilder<O> {

    /**
     * Create a parallel reference search implementation with specific
     * thread count.
     */
    public static <O> ReferenceXCCBuilder<O> parallel(
            final ItemProvider<O> itemProvider,
            final int threadCount) {
        if (threadCount < 1)
            throw new IllegalArgumentException("thread count " + threadCount);

        return new ReferenceXCCBuilder<>(itemProvider, threadCount);
    }

    /**
     * Create a parallel reference search implementation with thread count that
     * matches the runtime's processor count.
     */
    public static <O> ReferenceXCCBuilder<O> parallel(final ItemProvider<O> itemProvider) {
        final int threadCount = Runtime.getRuntime().availableProcessors();
        return parallel(itemProvider, threadCount);
    }

    /**
     * Create a reference search implementation that does not
     */
    public static <O> ReferenceXCCBuilder<O> serial(final ItemProvider<O> itemProvider) {
        return new ReferenceXCCBuilder<>(itemProvider, 1);
    }

    /**
     * Create a "default builder".
     */
    public static <O> ReferenceXCCBuilder<O> standard(final ItemProvider<O> itemProvider) {
        return parallel(itemProvider);
    }

    // =================================================================== //

    private final ItemProvider<O> itemProvider;

    private final Map<O, List<Object>> optionItems;

    private final Map<Object, Integer> colorMap = new HashMap<>();

    private final int threadCount;

    private ReferenceXCCBuilder(
            final ItemProvider<O> itemProvider,
            final int threadCount) {
        this(itemProvider, threadCount, new HashMap<>());
    }

    private ReferenceXCCBuilder(
            final ItemProvider<O> itemProvider,
            final int threadCount,
            final Map<O, List<Object>> optionItems) {
        if (threadCount < 1)
            throw new IllegalArgumentException("Thread count " + threadCount);

        this.itemProvider = itemProvider;
        this.threadCount = threadCount;
        this.optionItems = Collections.unmodifiableMap(optionItems);
    }

    @Override
    public XCCBuilder<O> addOption(O option) {
        if (optionItems.containsKey(option)) {
            throw new IllegalStateException("Duplicate option " + option);
        }

        final var optionItems = new HashMap<>(this.optionItems);
        optionItems.put(option, new ArrayList<>(itemProvider.from(option)));

        return new ReferenceXCCBuilder<>(itemProvider, threadCount, optionItems);
    }

    @Override
    public void search(
            final Consumer<List<O>> solutionConsumer,
            final Set<O> preSelectedOptions,
            final BooleanSupplier emergencyBrake) {
        buildMatrix().search(solutionConsumer, preSelectedOptions, emergencyBrake);
    }

    private ReferenceXCCSearch<O> buildMatrix() {
        final List<Object> NAME = new ArrayList<>();
        final List<Integer> LLINK = new ArrayList<>();
        final List<Integer> RLINK = new ArrayList<>();
        final List<Integer> TOP = new ArrayList<>();
        final List<Integer> LEN = TOP;
        final List<Integer> ULINK = new ArrayList<>();
        final List<Integer> DLINK = new ArrayList<>();
        final List<Integer> COLOR = new ArrayList<>();
        final List<O> OPTION = new ArrayList<>();

        // Add header elements.
        NAME.add("header");
        LLINK.add(0);
        RLINK.add(0);
        LEN.add(-1);
        COLOR.add(UNCOLORED);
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
            COLOR.add(UNCOLORED);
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
            COLOR.add(UNCOLORED);
            OPTION.add(null);
            ULINK.add(i);
            DLINK.add(i);
        }

        // Number of options. The value is negative. The actual number of options
        // is the absolute value.
        int numOptions = 0;

        // Add first spacer after the column row.
        TOP.add(numOptions--);
        COLOR.add(UNCOLORED);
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

                COLOR.add(item instanceof SecondaryItem si
                        ? mapColor(si.getColor())
                        : UNCOLORED);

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
            COLOR.add(UNCOLORED);
            OPTION.add(null);
            ULINK.add(rowStart + 1);
            DLINK.add(-1);
        }

        // Parallel search is created with one less thread because the main
        // thread also does work.
        final DefaultSearchExecutor executor = (threadCount > 1)
                ? new ParallelSearchExecutor(threadCount - 1)
                : new DefaultSearchExecutor();
        return new ReferenceXCCSearch<>(
                NAME.toArray(),
                toIntArray(LLINK),
                toIntArray(RLINK),
                toIntArray(TOP),
                toIntArray(ULINK),
                toIntArray(DLINK),
                toIntArray(COLOR),
                OPTION.toArray(),
                executor);
    }

    private int[] toIntArray(List<Integer> list) {
        return list.stream()
                .mapToInt(Integer::intValue)
                .toArray();
    }

    /**
     * Map color to an integer. -1 is reserved for no color. -2 is reserved for
     * a purified node.
     */
    private int mapColor(Object color) {
        if (color == null)
            return UNCOLORED;

        return colorMap.computeIfAbsent(color, c -> colorMap.size());
    }
}
