package bookscrabble.search;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.*;

/** A bounded parallel proxy. All file parsing stays in the sequential implementation. */
public final class ParIOSearcher implements FileSearcher {
    private final int workers;
    private final ExecutorService pool;
    private final FileSearcher sequential;

    public ParIOSearcher() {
        this(Math.max(2, Math.min(8, Runtime.getRuntime().availableProcessors())));
    }

    public ParIOSearcher(int workers) { this(workers, new IOSearcher()); }

    ParIOSearcher(int workers, FileSearcher sequential) {
        this.sequential = Objects.requireNonNull(sequential);
        this.workers = workers;
        this.pool = Executors.newFixedThreadPool(workers);
    }

    @Override public Result find(String word, String... fileNames) {
        String target = BookText.normalize(word);
        if (pool.isShutdown() || target == null || fileNames == null) return Result.FAILED;
        CompletionService<Result> done = new ExecutorCompletionService<>(pool);
        Set<Future<Result>> active = new HashSet<>();
        Result answer = Result.ABSENT;
        int next = 0;
        try {
            while (next < fileNames.length || !active.isEmpty()) {
                if (pool.isShutdown() || Thread.currentThread().isInterrupted()) return Result.FAILED;
                while (active.size() < workers && next < fileNames.length) {
                    String file = fileNames[next++];
                    active.add(done.submit(() -> sequential.find(target, file)));
                }
                // shutdownNow may remove queued work before it can signal completion.
                Future<Result> completed = done.poll(50, TimeUnit.MILLISECONDS);
                if (completed == null) continue;
                active.remove(completed);
                answer = answer.combine(resultOf(completed));
                if (pool.isShutdown()) return Result.FAILED;
                if (answer == Result.FOUND) return answer;
            }
            return answer;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.FAILED;
        } catch (RejectedExecutionException | CancellationException e) {
            return Result.FAILED;
        } finally {
            // Cancel siblings of this request only. Keep the pool for the next challenge.
            for (Future<Result> job : active) job.cancel(true);
        }
    }

    /** A reader that crashes counts as one unreadable book. The others may still have the word. */
    private static Result resultOf(Future<Result> job) throws InterruptedException {
        try {
            return job.get();
        } catch (ExecutionException e) {
            return Result.FAILED;
        }
    }

    @Override public void stop() {
        pool.shutdownNow();
        sequential.stop();
    }
}
