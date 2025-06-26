package fi.iki.asb.xcc.reference;

/**
 * Default search executor that always returns false from hasFreeThreads()
 * causing the searches to be executed in a single thread.
 */
class DefaultSearchExecutor {

    DefaultSearchExecutor() {
    }

    boolean hasFreeThreads() {
        return false;
    }

    void submit(Runnable task) {
        throw new IllegalStateException("submitting task to serial executor");
    }

    void join() throws InterruptedException {
        // NOP
    }

}
