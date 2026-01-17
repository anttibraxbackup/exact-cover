package fi.iki.asb.xcc.examples.words;

import fi.iki.asb.xcc.ItemProvider;
import fi.iki.asb.xcc.examples.words.item.CellOccupied;
import fi.iki.asb.xcc.examples.words.item.ColOccupied;
import fi.iki.asb.xcc.examples.words.item.RowOccupied;
import fi.iki.asb.xcc.examples.words.item.WordConsumed;
import fi.iki.asb.xcc.examples.words.option.Direction;
import fi.iki.asb.xcc.examples.words.option.WordPlaced;

import java.util.Collection;
import java.util.HashSet;

public class WordsItemProvider implements ItemProvider<WordPlaced> {

    @Override
    public Collection<Object> from(WordPlaced option) {
        final Collection<Object> items = new HashSet<>();
        items.add(new WordConsumed(option.word()));
        if (option.dir() == Direction.HORIZONTAL) {
            horizontal(option.row(), option.word(), items);
        } else {
            vertical(option.col(), option.word(), items);
        }
        return items;
    }

    private void horizontal(int row, String word, Collection<Object> items) {
        items.add(new RowOccupied(row));
        for (int i = 0; i < word.length(); i++) {
            items.add(new CellOccupied(row, i, word.charAt(i)));
        }
    }

    private void vertical(int col, String word, Collection<Object> items) {
        items.add(new ColOccupied(col));
        for (int i = 0; i < word.length(); i++) {
            items.add(new CellOccupied(i, col, word.charAt(i)));
        }
    }
}
