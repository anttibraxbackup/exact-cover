package fi.iki.asb.xcc.exception;

/**
 * Thrown to indicate that the wait for parallel search threads ended
 * in a timeout before the threads could finish.
 */
public class SearchTimeoutException extends SearchException {

    public SearchTimeoutException(String message) {
        super(message);
    }

}
