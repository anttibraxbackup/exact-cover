package fi.iki.asb.xcc.exception;

/**
 * Thrown to indicate that the wait for parallel search threads to finish
 * was interrupted
 */
public class SearchInterruptedException extends SearchException {

    public SearchInterruptedException(String message, Throwable cause) {
        super(message, cause);
    }

}
