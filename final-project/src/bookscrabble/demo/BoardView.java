package bookscrabble.demo;

import bookscrabble.board.Board;
import bookscrabble.board.Tile;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;
import javax.swing.JComponent;

/** A read-only snapshot. Cell clicks only select the next start position. */
final class BoardView extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int N = Board.SIZE;
    private static final Color INK = new Color(0x133F38);
    private transient Tile[][] current = new Tile[N][N];
    private transient Tile[][] previous = current;
    private int selectedRow = -1, selectedCol = -1;

    BoardView(BiConsumer<Integer,Integer> select) {
        setPreferredSize(new Dimension(644, 644));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int step = step();
                int c = e.getX() / step - 1, r = e.getY() / step - 1;
                if (isEnabled() && r >= 0 && c >= 0 && r < N && c < N) {
                    selectedRow = r;
                    selectedCol = c;
                    select.accept(r, c);
                    repaint();
                }
            }
        });
    }

    void display(Tile[][] next) {
        previous = current;
        current = next;
        selectedRow = selectedCol = -1;
        repaint();
    }

    private int step() { return Math.max(1, Math.min(getWidth(), getHeight()) / (N + 1)); }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int s = step();
        for (int i = 0; i < N; i++) {
            int mid = (i + 1) * s + s / 2;
            center(g, "" + i, s / 2, mid, s / 3, new Color(0x5B756C));
            center(g, "" + i, mid, s / 2, s / 3, new Color(0x5B756C));
        }
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                int x = (c + 1) * s, y = (r + 1) * s;
                Tile tile = current[r][c];
                String label = Board.bonusAt(r, c);
                boolean fresh = tile != null && previous[r][c] == null;
                Color fill = switch (label) {
                    case "TW" -> new Color(0xF19978);
                    case "DW", "*" -> new Color(0xFFD4A7);
                    case "TL" -> new Color(0x79BABB);
                    case "DL" -> new Color(0xB9DEE1);
                    default -> new Color(0xE1EAE2);
                };
                if (tile != null) {
                    g.setColor(new Color(0xA0885E));
                    g.fillRoundRect(x, y + 2, s - 3, s - 3, 7, 7);
                    fill = fresh ? new Color(0xFDC758) : new Color(0xFFF1CF);
                    label = tile.toString();
                }
                g.setColor(fill);
                g.fillRoundRect(x, y, s - 3, s - 3, 7, 7);
                if (r == selectedRow && c == selectedCol) {
                    g.setColor(INK);
                    g.setStroke(new BasicStroke(3));
                    g.drawRoundRect(x, y, s - 3, s - 3, 7, 7);
                }
                if (!label.isEmpty()) {
                    int size = tile != null ? s * 3 / 5 : label.equals("*") ? s * 2 / 3 : s * 3 / 10;
                    center(g, label, x + (s - 3) / 2, y + (s - 3) / 2, size, INK);
                    if (tile != null) center(g, "" + tile.score, x + s - 9, y + s - 9, s / 5, INK);
                }
            }
        }
        g.dispose();
    }

    private static void center(Graphics2D g, String text, int x, int y, int size, Color color) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(8, size)));
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x - fm.stringWidth(text) / 2, y + (fm.getAscent() - fm.getDescent()) / 2);
    }
}
