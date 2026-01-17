package fi.iki.asb.xcc.executor;

import fi.iki.asb.xcc.exception.SearchInterruptedException;
import fi.iki.asb.xcc.exception.SearchTimeoutException;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Search executor that uses a <code>ThreadPoolExecutor</code> with thread
 * count matching the number of processors.
 *
 * <p>This is just a quick and dirty implementation. It would need some
 * configurability to be of generic use.</p>
 */
public class ParallelSearchExecutor extends DefaultSearchExecutor {

    private final ThreadPoolExecutor executor;

    public ParallelSearchExecutor(int maxThreadCount) {
        executor = new ThreadPoolExecutor(
                maxThreadCount, maxThreadCount,
                10L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>());
    }

    @Override
    public boolean hasFreeThreads() {
        return executor.getActiveCount() < executor.getMaximumPoolSize();
    }

    @Override
    public void submit(Runnable task) {
        executor.execute(task);
    }

    @Override
    public void join() throws SearchTimeoutException, SearchInterruptedException {
        executor.shutdown();

        try {
            // TODO Make this configurable.
            if (! executor.awaitTermination(365, TimeUnit.DAYS)) {
                throw new SearchTimeoutException("timeout waiting for tasks to finish");
            }
        } catch (InterruptedException ex) {
            throw new SearchInterruptedException("search interrupted", ex);
        }
    }
}
