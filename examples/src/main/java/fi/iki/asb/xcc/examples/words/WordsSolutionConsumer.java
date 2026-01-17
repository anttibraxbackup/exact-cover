package fi.iki.asb.xcc.examples.words;

import fi.iki.asb.xcc.examples.words.option.Direction;
import fi.iki.asb.xcc.examples.words.option.WordPlaced;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class WordsSolutionConsumer implements Consumer<List<WordPlaced>> {

    private final int width;

    private final char[] chars;

    private final ArrayList<String> solutions = new ArrayList<>();

    public WordsSolutionConsumer(int width, int height) {
        this.width = width;
        this.chars = new char[width * height];
    }

    @Override
    public synchronized void accept(List<WordPlaced> solution) {
        for (WordPlaced wp: solution) {
            if (wp.dir() == Direction.HORIZONTAL) {
                horizontal(wp.row(), wp.word());
            } else {
                vertical(wp.col(), wp.word());
            }
        }

        solutions.add(new String(chars));
    }

    private void horizontal(int row, String word) {
        for (int i = 0; i < word.length(); i++) {
            chars[row * width + i] = word.charAt(i);
        }
    }

    private void vertical(int col, String word) {
        for (int i = 0; i < word.length(); i++) {
            chars[i * width + col] = word.charAt(i);
        }
    }

    public List<String> getSolutions() {
        return solutions;
    }

    public boolean isSolutionFound() {
        return ! solutions.isEmpty();
    }
}
