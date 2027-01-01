package bookscrabble.search;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** Indexing and exact search must agree on word boundaries and case. */
public final class BookText {
    private static final Pattern WORD = Pattern.compile("[A-Za-z]+");

    private BookText() {}

    public static String normalize(String input) {
        if (input == null) return null;
        String trimmed = input.strip();
        return WORD.matcher(trimmed).matches() ? trimmed.toUpperCase(Locale.ROOT) : null;
    }

    /** Visit whole tokens until the visitor returns true, including a final token at EOF. */
    public static boolean scan(String file, Predicate<String> visitor, BooleanSupplier cancelled)
            throws IOException {
        try (Reader reader = Files.newBufferedReader(Path.of(file), StandardCharsets.UTF_8)) {
            char[] buffer = new char[4096];
            Tokenizer tokens = new Tokenizer(visitor);
            while (true) {
                if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) {
                    throw new InterruptedIOException("Book scan cancelled");
                }
                int count = reader.read(buffer);
                if (count == -1) return tokens.end();
                for (int i = 0; i < count; i++) {
                    if (tokens.next(buffer[i])) return true;
                }
            }
        }
    }

    /**
     * Reports tokens made only of A-Z. "We'll", "3rd" and accented words are single tokens with
     * something else inside. They are skipped whole, so a book never contributes LL or RD.
     */
    private static final class Tokenizer {
        private final Predicate<String> visitor;
        private final StringBuilder token = new StringBuilder();
        private boolean english = true;
        private boolean apostrophe; // Seen after a letter. The next character gives its meaning.

        Tokenizer(Predicate<String> visitor) { this.visitor = visitor; }

        /** Returns true once the visitor accepts a token. */
        boolean next(char ch) {
            if (ch >= 'a' && ch <= 'z') ch = (char) (ch - 'a' + 'A');
            if (Character.isLetterOrDigit(ch)) {
                english &= !apostrophe && ch >= 'A' && ch <= 'Z';
                apostrophe = false;
                token.append(ch);
                return false;
            }
            if ((ch == '\'' || ch == '\u2019') && token.length() > 0 && !apostrophe) {
                apostrophe = true;
                return false;
            }
            return end();
        }

        boolean end() {
            boolean accepted = token.length() > 0 && english && visitor.test(token.toString());
            token.setLength(0);
            english = true;
            apostrophe = false;
            return accepted;
        }
    }
}
