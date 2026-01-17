package fi.iki.asb.xcc.executor;

import fi.iki.asb.xcc.exception.SearchInterruptedException;

/**
 * Default search executor that always returns false from hasFreeThreads()
 * causing the searches to be executed in a single thread.
 */
public class DefaultSearchExecutor {

    public boolean hasFreeThreads() {
        return false;
    }

    public void submit(Runnable task) {
        throw new IllegalStateException("submitting task to serial executor");
    }

    public void join() throws SearchInterruptedException {
        // NOP
    }

}
