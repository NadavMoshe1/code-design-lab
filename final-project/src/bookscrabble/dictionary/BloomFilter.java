package bookscrabble.dictionary;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.BitSet;

/** A compact membership hint. Never use a positive bit pattern as proof. */
public final class BloomFilter {
    private final BitSet bits;
    private final int width;
    private final MessageDigest[] functions;

    public BloomFilter(int width, String... algorithms) {
        if (width <= 0 || algorithms.length == 0) {
            throw new IllegalArgumentException("Need a positive width and at least one hash");
        }
        this.width = width;
        bits = new BitSet(width);
        functions = new MessageDigest[algorithms.length];
        try {
            for (int i = 0; i < algorithms.length; i++) {
                functions[i] = MessageDigest.getInstance(algorithms[i]);
            }
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalArgumentException("Unknown digest", e);
        }
    }

    private int position(MessageDigest digest, byte[] bytes) {
        int value = new BigInteger(digest.digest(bytes)).intValue();
        // Widen first so that even Integer.MIN_VALUE has a positive magnitude.
        return (int) (Math.abs((long) value) % width);
    }

    public synchronized void add(String word) {
        byte[] bytes = word.getBytes(StandardCharsets.UTF_8);
        for (MessageDigest f : functions) bits.set(position(f, bytes));
    }

    public synchronized boolean contains(String word) {
        byte[] bytes = word.getBytes(StandardCharsets.UTF_8);
        for (MessageDigest f : functions) {
            if (!bits.get(position(f, bytes))) return false;
        }
        return true;
    }

    @Override public synchronized String toString() {
        StringBuilder result = new StringBuilder(bits.length());
        for (int i = 0; i < bits.length(); i++) result.append(bits.get(i) ? '1' : '0');
        return result.toString();
    }
}
