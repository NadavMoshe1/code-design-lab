package bookscrabble;

import java.util.Objects;

public final class Checks {
    private static int count;
    private Checks() {}

    @FunctionalInterface public interface Case { void run() throws Exception; }

    public static void test(String name, Case body) throws Exception {
        try {
            body.run();
            count++;
            System.out.println("PASS  " + name);
        } catch (Exception | AssertionError failure) {
            throw new AssertionError("FAIL  " + name, failure);
        }
    }

    public static int count() { return count; }

    public static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void equal(Object expected, Object actual) {
        if (!Objects.deepEquals(expected, actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    public static void rejects(Class<? extends Throwable> type, Case body) throws Exception {
        try {
            body.run();
        } catch (Exception failure) {
            if (type.isInstance(failure)) return;
            throw failure;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }
}
