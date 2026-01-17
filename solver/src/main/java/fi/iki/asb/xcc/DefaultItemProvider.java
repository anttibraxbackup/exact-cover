package fi.iki.asb.xcc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class DefaultItemProvider<O> implements ItemProvider<O> {

    private final Map<O, ArrayList<Object>> optionItemsMap = new HashMap<>();

    @Override
    public Collection<Object> from(O option) {
        return Collections.unmodifiableList(optionItemsMap.get(option));
    }

    public Collection<O> options() {
        return optionItemsMap.keySet();
    }

    public DefaultItemProvider<O> addAll(O option, Collection<Object> items) {
        Collections.addAll(get(option), items);
        return this;
    }

    public DefaultItemProvider<O> add(O option, Object ... items) {
        Collections.addAll(get(option), items);
        return this;
    }

    private ArrayList<Object> get(O option) {
        return optionItemsMap.computeIfAbsent(option, o -> new ArrayList<>());
    }
}
