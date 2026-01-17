package fi.iki.asb.xcc.examples.words.option;

/**
 * Option for placing a word on the board.
 * @param row Row number of first letter.
 * @param col Column number of first letter.
 * @param dir Direction of word.
 * @param word The word
 */
public record WordPlaced(
        int row,
        int col,
        Direction dir,
        String word) {

    public static WordPlaced horizontal(int row, String word) {
        return new WordPlaced(row, 0, Direction.HORIZONTAL, word);
    }

    public static WordPlaced vertical(int col, String word) {
        return new WordPlaced(0, col, Direction.VERTICAL, word);
    }
}
