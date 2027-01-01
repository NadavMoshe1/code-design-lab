package bookscrabble.search;

import static bookscrabble.Checks.*;
import static bookscrabble.search.FileSearcher.Result.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SearchTests {
    private SearchTests() {}

    public static void run(Path first, Path second) throws Exception {
        String a = first.toString(), b = second.toString();
        String missing = first.resolveSibling("missing.txt").toString();
        test("S01  Serial and parallel agree on tokens, EOF and buffer splits", () -> {
            try (var serial = new IOSearcher(); var parallel = new ParIOSearcher(2)) {
                for (FileSearcher searcher : new FileSearcher[] {serial, parallel}) {
                    for (String target : new String[] {" HORN ", "farm", "Pi", "AT", "ORCHARD", "night"}) {
                        check(searcher.search(target, a, b), "missing " + target);
                    }
                    for (String miss : new String[] {"CAT", "ORCH", "HORN FARM", "", null}) {
                        check(!searcher.search(miss, a, b), "bad match " + miss);
                    }
                    equal(ABSENT, searcher.find("ORCHARD", a));
                    equal(ABSENT, searcher.find("VOID"));
                    equal(FAILED, searcher.find("VOID", missing));
                    check(!searcher.search("VOID", a, missing), "missing file");
                    equal(FOUND, searcher.find("HORN", b, b, b, a));
                }
            }
        });
        test("S02  A later file wins and the slow worker is interrupted", () -> {
            ControlledReader reader = new ControlledReader();
            try (var parallel = new ParIOSearcher(2, reader)) {
                FutureTask<FileSearcher.Result> call = runCall(parallel, "slow", "fast");
                equal(FOUND, call.get(5, TimeUnit.SECONDS));
                check(reader.interrupted.await(5, TimeUnit.SECONDS), "loser kept running");
                equal(FOUND, parallel.find("WORD", "fast"));
            }
        });
        test("S03  stop releases an active caller and prevents reuse", () -> {
            ControlledReader reader = new ControlledReader();
            try (var parallel = new ParIOSearcher(1, reader)) {
                FutureTask<FileSearcher.Result> call = runCall(parallel, "slow", "fast");
                check(reader.entered.await(5, TimeUnit.SECONDS), "worker did not start");
                parallel.stop();
                parallel.stop();
                equal(FAILED, call.get(5, TimeUnit.SECONDS));
                check(reader.interrupted.await(5, TimeUnit.SECONDS), "stop did not interrupt");
                check(reader.stopped.get(), "delegate was not stopped");
                check(!parallel.search("HORN", a), "closed searcher still usable");
            }
            IOSearcher serial = new IOSearcher();
            serial.stop();
            check(!serial.search("HORN", a), "stopped sequential reader");
        });
        test("S04  An interrupted caller keeps its interrupt flag", () -> {
            ControlledReader reader = new ControlledReader();
            try (var parallel = new ParIOSearcher(1, reader)) {
                FutureTask<Boolean> task = new FutureTask<>(() ->
                    !parallel.search("WORD", "slow") && Thread.currentThread().isInterrupted());
                Thread caller = new Thread(task);
                caller.start();
                check(reader.entered.await(5, TimeUnit.SECONDS), "worker did not start");
                caller.interrupt();
                check(task.get(5, TimeUnit.SECONDS), "interrupt flag lost");
                check(reader.interrupted.await(5, TimeUnit.SECONDS), "caller left a worker running");
            }
        });
        test("S05  Failed worker is reported without disabling the pool", () -> {
            try (var parallel = new ParIOSearcher(1, new ControlledReader())) {
                equal(FAILED, parallel.find("WORD", "throw"));
                equal(ABSENT, parallel.find("WORD", "empty"));
            }
        });
        test("S06  A hit counts even when another book cannot be read", () -> {
            // One worker reads the books in order, so the failure is always seen first.
            try (var serial = new IOSearcher(); var parallel = new ParIOSearcher(1)) {
                for (FileSearcher searcher : new FileSearcher[] {serial, parallel}) {
                    equal(FOUND, searcher.find("NIGHT", missing, b));
                    equal(FOUND, searcher.find("NIGHT", b, missing));
                    equal(FAILED, searcher.find("VOID", missing, b));
                    equal(FAILED, searcher.find("VOID", b, missing));
                }
            }
            try (var parallel = new ParIOSearcher(1, new ControlledReader())) {
                equal(FOUND, parallel.find("WORD", "throw", "hit"));
            }
        });
        test("S07  Contractions, accents and ordinals add no fake words", () -> {
            Path book = first.resolveSibling("tokens.txt");
            try (var searcher = new IOSearcher()) {
                Files.writeString(book, "We'll see. I\u2019ve a caf\u00e9 on 3rd st. 'Dogs' and farmers' well-known hens'");
                for (String real : "SEE A ON ST DOGS AND FARMERS WELL KNOWN HENS".split(" ")) {
                    equal(FOUND, searcher.find(real, book.toString()));
                }
                for (String fake : "WE LL I VE CAF RD".split(" ")) {
                    equal(ABSENT, searcher.find(fake, book.toString()));
                }
                // Move the apostrophe across the edge of the 4096-character buffer.
                for (int pad = 4090; pad < 4098; pad++) {
                    Files.writeString(book, " ".repeat(pad) + "we'll go");
                    equal(ABSENT, searcher.find("LL", book.toString()));
                    equal(ABSENT, searcher.find("WE", book.toString()));
                    equal(FOUND, searcher.find("GO", book.toString()));
                }
            } finally {
                Files.deleteIfExists(book);
            }
        });
    }

    private static FutureTask<FileSearcher.Result> runCall(FileSearcher searcher, String... files) {
        FutureTask<FileSearcher.Result> task = new FutureTask<>(() -> searcher.find("WORD", files));
        new Thread(task, "test-search-caller").start();
        return task;
    }

    private static final class ControlledReader implements FileSearcher {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch interrupted = new CountDownLatch(1);
        final AtomicBoolean stopped = new AtomicBoolean();

        @Override public Result find(String word, String... files) {
            equal(1, files.length);
            try {
                switch (files[0]) {
                    case "slow" -> {
                        entered.countDown();
                        new CountDownLatch(1).await(10, TimeUnit.SECONDS);
                        return ABSENT;
                    }
                    case "fast" -> { return entered.await(5, TimeUnit.SECONDS) ? FOUND : FAILED; }
                    case "hit" -> { return FOUND; }
                    case "throw" -> throw new IllegalStateException("simulated reader failure");
                    default -> { return ABSENT; }
                }
            } catch (InterruptedException e) {
                interrupted.countDown();
                Thread.currentThread().interrupt();
                return FAILED;
            }
        }

        @Override public void stop() { stopped.set(true); }
    }
}
