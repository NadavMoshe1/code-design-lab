package bookscrabble.demo;

import bookscrabble.board.Word;
import bookscrabble.dictionary.Dictionary;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** Optional Swing playground. Book reads run off the event dispatch thread. */
public final class Desktop {
    private static final Color PAPER = new Color(0xF8F8F2), INK = new Color(0x123F37);
    private static final Color MINT = new Color(0xBDE8D4), GOLD = new Color(0xFDC758);
    private final Dictionary dictionary;
    private final JPanel root = new JPanel(new BorderLayout(20, 0));
    private final JPanel controls = new JPanel(new GridLayout(0, 1, 0, 9));
    private final JTextField pattern = new JTextField("HORN");
    private final JSpinner row = coordinate(7), col = coordinate(5);
    private final JComboBox<String> direction = new JComboBox<>(new String[]{"Across", "Down"});
    private final BoardView view = new BoardView((r, c) -> { row.setValue(r); col.setValue(c); });
    private final JLabel score = label("0 points", 28, GOLD);
    private final JLabel message = label("Select a square or try the example.", 15, Color.WHITE);
    private final JLabel detail = label("Use _ to reuse an existing letter.", 15, MINT);
    private final JButton step = button("Next example", GOLD, this::next);
    private Session session;
    private int index;

    Desktop(Dictionary dictionary) {
        this.dictionary = dictionary;
        session = new Session(dictionary);
        root.setBorder(new EmptyBorder(16, 4, 20, 20));
        root.setBackground(PAPER);
        root.add(view, BorderLayout.CENTER);
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(INK);
        side.setPreferredSize(new Dimension(385, 644));
        side.setBorder(new EmptyBorder(18, 22, 20, 22));
        controls.setOpaque(false);
        side.add(controls);
        root.add(side, BorderLayout.EAST);
        controls.add(label("Book Scrabble", 30, Color.WHITE));
        controls.add(score);
        controls.add(label("WORD    /    A-Z  OR  _", 13, MINT));
        pattern.setFont(new Font(Font.MONOSPACED, Font.BOLD, 21));
        pattern.setMargin(new Insets(3, 9, 3, 9));
        controls.add(pattern);
        controls.add(pair(label("ROW             COL", 13, MINT), label("DIRECTION", 13, MINT)));
        controls.add(pair(pair(row, col), direction));
        controls.add(pair(button("Play word", MINT, this::manual), step));
        controls.add(pair(button("Query", PAPER, () -> lookup(false)),
                          button("Challenge", PAPER, () -> lookup(true))));
        controls.add(message);
        controls.add(detail);
        controls.add(label("DL / TL    Double / triple letter", 14, MINT));
        controls.add(label("DW / TW    Double / triple word", 14, MINT));
        controls.add(button("Reset board", PAPER, this::reset));
        pattern.addActionListener(e -> manual());
    }

    JPanel panel() { return root; }

    private static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        return label;
    }

    private static JSpinner coordinate(int initial) {
        return new JSpinner(new SpinnerNumberModel(initial, 0, 14, 1));
    }

    private static JPanel pair(Component a, Component b) {
        JPanel line = new JPanel(new GridLayout(1, 2, 8, 0));
        line.setOpaque(false);
        line.add(a);
        line.add(b);
        return line;
    }

    private static JButton button(String caption, Color fill, Runnable onClick) {
        JButton b = new JButton(caption);
        b.setUI(new BasicButtonUI());
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        b.setBorder(new EmptyBorder(2, 4, 2, 4));
        b.setFocusPainted(false);
        b.setBackground(fill);
        b.setForeground(INK);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> onClick.run());
        return b;
    }

    private void manual() {
        try {
            Word move = Word.at(pattern.getText().strip(), (int) row.getValue(), (int) col.getValue(),
                                direction.getSelectedIndex() == 1);
            play(move, false);
        } catch (IllegalArgumentException e) {
            status("Invalid input", "Enter letters A-Z or an underscore.");
        }
    }

    private void next() {
        Word move = Session.EXAMPLE.get(index);
        select(move);
        play(move, true);
    }

    private void select(Word move) {
        pattern.setText(move.text());
        row.setValue(move.getRow());
        col.setValue(move.getCol());
        direction.setSelectedIndex(move.isVertical() ? 1 : 0);
    }

    private void play(Word move, boolean example) {
        background(() -> {
            Session.Turn result = session.play(move);
            return () -> {
                if (example) index++;
                else if (result.points() > 0) index = Session.EXAMPLE.size();
                view.display(session.board.getTiles());
                score.setText(result.total() + " points");
                status(move + "    +" + result.points(), result.detail());
            };
        });
    }

    private void lookup(boolean exact) {
        String word = pattern.getText().strip();
        if (!word.matches("[A-Za-z]+")) {
            status("Enter one complete word", "Search uses letters only.");
            return;
        }
        background(() -> {
            boolean hit = exact ? dictionary.challenge(word) : dictionary.query(word);
            String answer = !hit ? "No match" : exact ? "Found in a book" : "Possible match";
            return () -> status((exact ? "Challenge" : "Query") + "   /   " + word, answer);
        });
    }

    private void status(String top, String bottom) {
        message.setText(top);
        detail.setText(bottom);
        message.setToolTipText(top);
        detail.setToolTipText(bottom);
    }

    private void reset() {
        session = new Session(dictionary);
        index = 0;
        select(Session.EXAMPLE.get(0));
        step.setEnabled(true);
        view.display(session.board.getTiles());
        score.setText("0 points");
        status("Board cleared", "Choose a word or replay the example.");
    }

    private static void enable(Component component, boolean enabled) {
        component.setEnabled(enabled);
        if (component instanceof Container parent) {
            for (Component child : parent.getComponents()) enable(child, enabled);
        }
    }

    private void background(Callable<Runnable> action) {
        enable(controls, false);
        view.setEnabled(false);
        new SwingWorker<Runnable, Void>() {
            @Override protected Runnable doInBackground() throws Exception { return action.call(); }
            @Override protected void done() {
                enable(controls, true);
                view.setEnabled(true);
                try {
                    get().run();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    status("Interrupted", "Please try again.");
                } catch (ExecutionException e) {
                    status("Cannot complete operation", e.getCause().getMessage());
                }
                step.setEnabled(index < Session.EXAMPLE.size());
            }
        }.execute();
    }

    public static void main(String[] args) {
        Dictionary dictionary = new Dictionary(args.length == 0 ? Session.BOOKS : args);
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Book Scrabble");
            frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent e) { dictionary.close(); }
            });
            frame.setContentPane(new Desktop(dictionary).panel());
            frame.pack();
            frame.setMinimumSize(new Dimension(900, 660));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
