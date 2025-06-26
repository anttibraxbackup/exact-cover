package fi.iki.asb.xcc.reference;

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
class ParallelSearchExecutor extends DefaultSearchExecutor {

    private final ThreadPoolExecutor executor;

    ParallelSearchExecutor(int maxThreadCount) {
        executor = new ThreadPoolExecutor(
                maxThreadCount, maxThreadCount,
                10L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>());
    }

    @Override
    boolean hasFreeThreads() {
        return executor.getActiveCount() < executor.getMaximumPoolSize();
    }

    @Override
    void submit(Runnable task) {
        executor.execute(task);
    }

    @Override
    void join() throws InterruptedException {
        // TODO Make this configurable.
        executor.shutdown();
        executor.awaitTermination(365, TimeUnit.DAYS);
    }
}
