package bookscrabble.search;

import java.io.IOException;

/** Each call has its own reader and token buffer, also when shared by parallel tasks. */
public final class IOSearcher implements FileSearcher {
    private volatile boolean stopped;

    @Override public Result find(String word, String... fileNames) {
        String target = BookText.normalize(word);
        if (stopped || target == null || fileNames == null) return Result.FAILED;
        Result answer = Result.ABSENT;
        for (String file : fileNames) {
            answer = answer.combine(findIn(file, target));
            if (stopped || Thread.currentThread().isInterrupted()) return Result.FAILED;
            if (answer == Result.FOUND) return answer;
        }
        return answer;
    }

    private Result findIn(String file, String target) {
        if (file == null) return Result.FAILED;
        try {
            return BookText.scan(file, target::equals, () -> stopped) ? Result.FOUND : Result.ABSENT;
        } catch (IOException | IllegalArgumentException | SecurityException e) {
            return Result.FAILED;
        }
    }

    @Override public void stop() { stopped = true; }
}
