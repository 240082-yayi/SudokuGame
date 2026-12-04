package es.sanalberto.SudokuGame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import javax.swing.Timer;

/**
 * Juego de Sudoku completo en Java 21
 * Todas las clases en un solo archivo para facilitar el uso
 */
public final class SudokuGame {

    private SudokuGame() {
        // Clase utilitaria, no instanciable
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SudokuFrame frame = new SudokuFrame();
            frame.setVisible(true);
        });
    }

    // ==================== MODELO ====================

    /**
     * Representa una celda del tablero de Sudoku.
     */
    public record Cell(int value, boolean fixed, boolean error) {
        public static final int EMPTY = 0;

        public static Cell empty() {
            return new Cell(EMPTY, false, false);
        }

        public static Cell fixed(int value) {
            return new Cell(value, true, false);
        }

        public Cell withValue(int newValue) {
            return new Cell(newValue, fixed, false);
        }

        public Cell withError(boolean hasError) {
            return new Cell(value, fixed, hasError);
        }

        public boolean isEmpty() {
            return value == EMPTY;
        }
    }

    /**
     * Niveles de dificultad del Sudoku.
     */
    public enum Difficulty {
        EASY("Fácil", 35),
        MEDIUM("Medio", 45),
        HARD("Difícil", 55);

        private final String displayName;
        private final int cellsToRemove;

        Difficulty(String displayName, int cellsToRemove) {
            this.displayName = displayName;
            this.cellsToRemove = cellsToRemove;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getCellsToRemove() {
            return cellsToRemove;
        }

        public static Difficulty fromDisplayName(String name) {
            for (Difficulty d : values()) {
                if (d.displayName.equalsIgnoreCase(name)) {
                    return d;
                }
            }
            return MEDIUM;
        }
    }

    /**
     * Lógica central del tablero de Sudoku.
     */
    public static class SudokuBoard {
        public static final int SIZE = 9;
        public static final int BOX = 3;

        private final Cell[][] grid = new Cell[SIZE][SIZE];
        private final int[][] solution = new int[SIZE][SIZE];
        private final Random random = new Random();

        public SudokuBoard() {
            clear();
        }

        public void clear() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    grid[r][c] = Cell.empty();
                }
            }
        }

        public void generate(Difficulty difficulty) {
            clear();
            fillBoard(0, 0);
            saveSolution();
            removeCells(difficulty.getCellsToRemove());
            clearErrors();
        }

        private boolean fillBoard(int row, int col) {
            if (row == SIZE) return true;
            int nextRow = (col == SIZE - 1) ? row + 1 : row;
            int nextCol = (col == SIZE - 1) ? 0 : col + 1;

            if (!grid[row][col].isEmpty()) {
                return fillBoard(nextRow, nextCol);
            }

            List<Integer> numbers = shuffledNumbers();
            for (int n : numbers) {
                if (isValid(row, col, n)) {
                    grid[row][col] = Cell.fixed(n);
                    if (fillBoard(nextRow, nextCol)) return true;
                    grid[row][col] = Cell.empty();
                }
            }
            return false;
        }

        private void saveSolution() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    solution[r][c] = grid[r][c].value();
                }
            }
        }

        private void removeCells(int count) {
            List<int[]> positions = new ArrayList<>();
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    positions.add(new int[]{r, c});
                }
            }
            Collections.shuffle(positions, random);

            int removed = 0;
            for (int[] pos : positions) {
                if (removed >= count) break;
                grid[pos[0]][pos[1]] = Cell.empty();
                removed++;
            }
        }

        private List<Integer> shuffledNumbers() {
            List<Integer> nums = new ArrayList<>();
            for (int i = 1; i <= 9; i++) nums.add(i);
            Collections.shuffle(nums, random);
            return nums;
        }

        public boolean isValid(int row, int col, int n) {
            for (int c = 0; c < SIZE; c++) {
                if (grid[row][c].value() == n) return false;
            }
            for (int r = 0; r < SIZE; r++) {
                if (grid[r][col].value() == n) return false;
            }
            int boxRow = (row / BOX) * BOX;
            int boxCol = (col / BOX) * BOX;
            for (int r = boxRow; r < boxRow + BOX; r++) {
                for (int c = boxCol; c < boxCol + BOX; c++) {
                    if (grid[r][c].value() == n) return false;
                }
            }
            return true;
        }

        public boolean setValue(int row, int col, int value) {
            Cell cell = grid[row][col];
            if (cell.fixed()) return false;

            if (value == Cell.EMPTY) {
                grid[row][col] = Cell.empty();
            } else {
                boolean error = !isValid(row, col, value);
                grid[row][col] = new Cell(value, false, error);
            }
            return true;
        }

        public void refreshErrors() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    Cell cell = grid[r][c];
                    if (cell.fixed() || cell.isEmpty()) continue;
                    boolean err = !isValidIgnoringSelf(r, c, cell.value());
                    grid[r][c] = cell.withError(err);
                }
            }
        }

        private boolean isValidIgnoringSelf(int row, int col, int n) {
            for (int c = 0; c < SIZE; c++) {
                if (c != col && grid[row][c].value() == n) return false;
            }
            for (int r = 0; r < SIZE; r++) {
                if (r != row && grid[r][col].value() == n) return false;
            }
            int boxRow = (row / BOX) * BOX;
            int boxCol = (col / BOX) * BOX;
            for (int r = boxRow; r < boxRow + BOX; r++) {
                for (int c = boxCol; c < boxCol + BOX; c++) {
                    if ((r != row || c != col) && grid[r][c].value() == n) return false;
                }
            }
            return true;
        }

        public void clearErrors() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    Cell cell = grid[r][c];
                    if (cell.error()) {
                        grid[r][c] = cell.withError(false);
                    }
                }
            }
        }

        public int getSolutionValue(int row, int col) {
            return solution[row][col];
        }

        public Cell getCell(int row, int col) {
            return grid[row][col];
        }

        public Cell[][] getGrid() {
            return grid;
        }

        public boolean isSolved() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    Cell cell = grid[r][c];
                    if (cell.isEmpty() || cell.error()) return false;
                    if (cell.value() != solution[r][c]) return false;
                }
            }
            return true;
        }

        public void fillWithSolution() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    if (!grid[r][c].fixed()) {
                        grid[r][c] = new Cell(solution[r][c], false, false);
                    }
                }
            }
        }
    }

    // ==================== UI ====================

    /**
     * Panel que dibuja el tablero de Sudoku.
     */
    public static class SudokuPanel extends JPanel {
        private static final int CELL_SIZE = 60;
        private static final int BOARD_SIZE = CELL_SIZE * SudokuBoard.SIZE;

        private static final Color COLOR_BG = new Color(250, 250, 252);
        private static final Color COLOR_GRID_THIN = new Color(180, 180, 190);
        private static final Color COLOR_GRID_THICK = new Color(40, 40, 50);
        private static final Color COLOR_HIGHLIGHT_REGION = new Color(220, 230, 250);
        private static final Color COLOR_HIGHLIGHT_SAME = new Color(180, 210, 255);
        private static final Color COLOR_SELECTED = new Color(130, 180, 255);
        private static final Color COLOR_FIXED = new Color(30, 30, 40);
        private static final Color COLOR_USER = new Color(30, 90, 200);
        private static final Color COLOR_ERROR = new Color(220, 60, 60);
        private static final Color COLOR_ERROR_BG = new Color(255, 210, 210);

        private final SudokuBoard board;
        private int selectedRow = -1;
        private int selectedCol = -1;
        private java.util.function.IntConsumer onKeyInput;

        public SudokuPanel(SudokuBoard board) {
            this.board = board;
            setPreferredSize(new Dimension(BOARD_SIZE, BOARD_SIZE));
            setBackground(COLOR_BG);
            setFocusable(true);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    int col = e.getX() / CELL_SIZE;
                    int row = e.getY() / CELL_SIZE;
                    if (row >= 0 && row < SudokuBoard.SIZE && col >= 0 && col < SudokuBoard.SIZE) {
                        selectedRow = row;
                        selectedCol = col;
                        repaint();
                    }
                }
            });

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    int code = e.getKeyCode();
                    int value = -1;
                    if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_9) {
                        value = code - KeyEvent.VK_0;
                    } else if (code == KeyEvent.VK_DELETE || code == KeyEvent.VK_BACK_SPACE) {
                        value = 0;
                    } else if (code == KeyEvent.VK_UP && selectedRow > 0) {
                        selectedRow--; repaint(); return;
                    } else if (code == KeyEvent.VK_DOWN && selectedRow < 8) {
                        selectedRow++; repaint(); return;
                    } else if (code == KeyEvent.VK_LEFT && selectedCol > 0) {
                        selectedCol--; repaint(); return;
                    } else if (code == KeyEvent.VK_RIGHT && selectedCol < 8) {
                        selectedCol++; repaint(); return;
                    }
                    if (value >= 0 && onKeyInput != null) {
                        onKeyInput.accept(value);
                    }
                }
            });
        }

        public void setOnKeyInput(java.util.function.IntConsumer cb) {
            this.onKeyInput = cb;
        }

        public int getSelectedRow() { return selectedRow; }
        public int getSelectedCol() { return selectedCol; }

        public void clearSelection() {
            selectedRow = -1;
            selectedCol = -1;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            drawHighlights(g2);
            drawCells(g2);
            drawGrid(g2);

            g2.dispose();
        }

        private void drawHighlights(Graphics2D g2) {
            if (selectedRow < 0 || selectedCol < 0) return;

            int selectedValue = board.getCell(selectedRow, selectedCol).value();
            int boxRow = (selectedRow / SudokuBoard.BOX) * SudokuBoard.BOX;
            int boxCol = (selectedCol / SudokuBoard.BOX) * SudokuBoard.BOX;

            g2.setColor(COLOR_HIGHLIGHT_REGION);
            g2.fillRect(0, selectedRow * CELL_SIZE, BOARD_SIZE, CELL_SIZE);
            g2.fillRect(selectedCol * CELL_SIZE, 0, CELL_SIZE, BOARD_SIZE);

            g2.fillRect(boxCol * CELL_SIZE, boxRow * CELL_SIZE,
                    SudokuBoard.BOX * CELL_SIZE, SudokuBoard.BOX * CELL_SIZE);

            if (selectedValue != Cell.EMPTY) {
                g2.setColor(COLOR_HIGHLIGHT_SAME);
                for (int r = 0; r < SudokuBoard.SIZE; r++) {
                    for (int c = 0; c < SudokuBoard.SIZE; c++) {
                        if (board.getCell(r, c).value() == selectedValue) {
                            g2.fillRect(c * CELL_SIZE, r * CELL_SIZE, CELL_SIZE, CELL_SIZE);
                        }
                    }
                }
            }

            g2.setColor(COLOR_SELECTED);
            g2.fillRect(selectedCol * CELL_SIZE, selectedRow * CELL_SIZE, CELL_SIZE, CELL_SIZE);
        }

        private void drawCells(Graphics2D g2) {
            Font fixedFont = new Font("SansSerif", Font.BOLD, 28);
            Font userFont = new Font("SansSerif", Font.PLAIN, 28);

            for (int r = 0; r < SudokuBoard.SIZE; r++) {
                for (int c = 0; c < SudokuBoard.SIZE; c++) {
                    Cell cell = board.getCell(r, c);
                    if (cell.isEmpty()) continue;

                    int x = c * CELL_SIZE;
                    int y = r * CELL_SIZE;

                    if (cell.error()) {
                        g2.setColor(COLOR_ERROR_BG);
                        g2.fillRect(x, y, CELL_SIZE, CELL_SIZE);
                    }

                    if (cell.error()) {
                        g2.setColor(COLOR_ERROR);
                        g2.setFont(userFont);
                    } else if (cell.fixed()) {
                        g2.setColor(COLOR_FIXED);
                        g2.setFont(fixedFont);
                    } else {
                        g2.setColor(COLOR_USER);
                        g2.setFont(userFont);
                    }

                    String text = String.valueOf(cell.value());
                    int textWidth = g2.getFontMetrics().stringWidth(text);
                    int textX = x + (CELL_SIZE - textWidth) / 2;
                    int textY = y + (CELL_SIZE + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2;
                    g2.drawString(text, textX, textY);
                }
            }
        }

        private void drawGrid(Graphics2D g2) {
            g2.setColor(COLOR_GRID_THIN);
            g2.setStroke(new BasicStroke(1f));
            for (int i = 1; i < SudokuBoard.SIZE; i++) {
                if (i % SudokuBoard.BOX == 0) continue;
                g2.drawLine(i * CELL_SIZE, 0, i * CELL_SIZE, BOARD_SIZE);
                g2.drawLine(0, i * CELL_SIZE, BOARD_SIZE, i * CELL_SIZE);
            }

            g2.setColor(COLOR_GRID_THICK);
            g2.setStroke(new BasicStroke(3f));
            for (int i = 0; i <= SudokuBoard.SIZE; i += SudokuBoard.BOX) {
                g2.drawLine(i * CELL_SIZE, 0, i * CELL_SIZE, BOARD_SIZE);
                g2.drawLine(0, i * CELL_SIZE, BOARD_SIZE, i * CELL_SIZE);
            }
        }
    }

    /**
     * Panel lateral con los botones numéricos.
     */
    public static class NumberPad extends JPanel {
        private final JButton[] buttons = new JButton[10];

        public NumberPad(java.util.function.IntConsumer onNumberClicked) {
            setLayout(new GridLayout(5, 2, 8, 8));
            setBackground(new Color(240, 240, 245));

            Font font = new Font("SansSerif", Font.BOLD, 22);
            Color bg = new Color(230, 235, 250);
            Color fg = new Color(30, 60, 140);

            for (int i = 1; i <= 9; i++) {
                buttons[i] = createButton(String.valueOf(i), i, font, bg, fg, onNumberClicked);
                add(buttons[i]);
            }

            buttons[0] = createButton("⌫", 0, font, new Color(255, 220, 220), new Color(180, 40, 40), onNumberClicked);
            add(buttons[0]);
        }

        private JButton createButton(String text, int value, Font font, Color bg, Color fg,
                                     java.util.function.IntConsumer onNumberClicked) {
            JButton btn = new JButton(text);
            btn.setFont(font);
            btn.setBackground(bg);
            btn.setForeground(fg);
            btn.setFocusPainted(false);
            btn.addActionListener(e -> onNumberClicked.accept(value));
            return btn;
        }
    }

    /**
     * Ventana principal del juego.
     */
    public static class SudokuFrame extends JFrame {
        private final SudokuBoard board = new SudokuBoard();
        private final SudokuPanel panel;
        private final JLabel timerLabel;
        private final JLabel statusLabel;
        private Timer timer;
        private int elapsedSeconds = 0;

        public SudokuFrame() {
            setTitle("🧩 Sudoku - Java 21");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setLocationRelativeTo(null);
            setResizable(false);

            panel = new SudokuPanel(board);
            panel.setFocusable(true);
            panel.setOnKeyInput(this::handleNumberInput);

            // Panel superior
            JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            topPanel.setBackground(new Color(245, 245, 250));

            JLabel diffLabel = new JLabel("Dificultad:");
            diffLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
            JComboBox<Difficulty> difficultyBox = new JComboBox<>(Difficulty.values());
            difficultyBox.setFont(new Font("SansSerif", Font.PLAIN, 14));

            JButton newGameBtn = new JButton("🎲 Nuevo juego");
            styleButton(newGameBtn);
            newGameBtn.addActionListener(e -> {
                Difficulty diff = (Difficulty) difficultyBox.getSelectedItem();
                startNewGame(diff);
            });

            topPanel.add(diffLabel);
            topPanel.add(difficultyBox);
            topPanel.add(newGameBtn);

            // Panel derecho
            JPanel rightPanel = new JPanel(new BorderLayout(10, 10));
            rightPanel.setBackground(new Color(240, 240, 245));
            rightPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            NumberPad numberPad = new NumberPad(this::handleNumberInput);
            rightPanel.add(numberPad, BorderLayout.CENTER);

            JPanel actionsPanel = new JPanel();
            actionsPanel.setLayout(new BoxLayout(actionsPanel, BoxLayout.Y_AXIS));
            actionsPanel.setBackground(new Color(240, 240, 245));

            JButton hintBtn = new JButton("💡 Pista");
            JButton solveBtn = new JButton("✨ Resolver");
            JButton checkBtn = new JButton("✔ Comprobar");
            JButton clearSelBtn = new JButton("✖ Deseleccionar");

            for (JButton b : new JButton[]{hintBtn, solveBtn, checkBtn, clearSelBtn}) {
                styleButton(b);
                actionsPanel.add(b);
                actionsPanel.add(Box.createVerticalStrut(6));
            }

            hintBtn.addActionListener(e -> giveHint());
            solveBtn.addActionListener(e -> solvePuzzle());
            checkBtn.addActionListener(e -> checkSolution());
            clearSelBtn.addActionListener(e -> panel.clearSelection());

            rightPanel.add(actionsPanel, BorderLayout.SOUTH);

            // Panel inferior
            JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 8));
            bottomPanel.setBackground(new Color(245, 245, 250));

            timerLabel = new JLabel("⏱ 00:00");
            timerLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
            statusLabel = new JLabel("¡Buena suerte!");
            statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 14));
            statusLabel.setForeground(new Color(80, 80, 100));

            bottomPanel.add(timerLabel);
            bottomPanel.add(statusLabel);

            // Layout principal
            JPanel centerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
            centerPanel.setBackground(new Color(235, 235, 240));
            centerPanel.add(panel);
            centerPanel.add(rightPanel);

            setLayout(new BorderLayout());
            add(topPanel, BorderLayout.NORTH);
            add(centerPanel, BorderLayout.CENTER);
            add(bottomPanel, BorderLayout.SOUTH);

            pack();
            startNewGame(Difficulty.EASY);
        }

        private void styleButton(JButton btn) {
            btn.setFont(new Font("SansSerif", Font.BOLD, 13));
            btn.setBackground(new Color(220, 230, 250));
            btn.setForeground(new Color(30, 60, 140));
            btn.setFocusPainted(false);
            btn.setPreferredSize(new Dimension(150, 32));
            btn.setMaximumSize(new Dimension(150, 32));
        }

        private void startNewGame(Difficulty difficulty) {
            board.generate(difficulty);
            panel.clearSelection();
            elapsedSeconds = 0;
            updateTimerLabel();
            statusLabel.setText("Dificultad: " + difficulty.getDisplayName());
            startTimer();
            panel.repaint();
        }

        private void startTimer() {
            if (timer != null) timer.stop();
            timer = new Timer(1000, e -> {
                elapsedSeconds++;
                updateTimerLabel();
            });
            timer.start();
        }

        private void updateTimerLabel() {
            int m = elapsedSeconds / 60;
            int s = elapsedSeconds % 60;
            timerLabel.setText(String.format("⏱ %02d:%02d", m, s));
        }

        private void handleNumberInput(int value) {
            int r = panel.getSelectedRow();
            int c = panel.getSelectedCol();
            if (r < 0 || c < 0) return;

            if (board.getCell(r, c).fixed()) {
                statusLabel.setText("⚠ Esa celda es una pista fija");
                return;
            }

            board.setValue(r, c, value);
            board.refreshErrors();
            panel.repaint();

            if (board.isSolved()) {
                timer.stop();
                statusLabel.setText("🎉 ¡Resuelto en " + timerLabel.getText().substring(2) + "!");
                JOptionPane.showMessageDialog(this,
                        """
                        🎉 ¡Felicidades!
                        Has resuelto el Sudoku.
                        """,
                        "¡Ganaste!", JOptionPane.INFORMATION_MESSAGE);
            }
        }

        private void giveHint() {
            int r = panel.getSelectedRow();
            int c = panel.getSelectedCol();
            if (r < 0 || c < 0) {
                statusLabel.setText("⚠ Selecciona una celda primero");
                return;
            }
            if (board.getCell(r, c).fixed()) {
                statusLabel.setText("⚠ Esa celda ya es una pista");
                return;
            }
            int correct = board.getSolutionValue(r, c);
            board.setValue(r, c, correct);
            board.refreshErrors();
            panel.repaint();

            if (board.isSolved()) {
                timer.stop();
                statusLabel.setText("🎉 ¡Resuelto!");
                JOptionPane.showMessageDialog(this, "🎉 ¡Completado!", "¡Ganaste!", JOptionPane.INFORMATION_MESSAGE);
            } else {
                statusLabel.setText("💡 Pista colocada");
            }
        }

        private void solvePuzzle() {
            int choice = JOptionPane.showConfirmDialog(this,
                    "¿Seguro que quieres ver la solución?",
                    "Resolver puzzle", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) return;

            timer.stop();
            board.fillWithSolution();
            panel.repaint();
            statusLabel.setText("✨ Puzzle resuelto");
        }

        private void checkSolution() {
            board.refreshErrors();
            panel.repaint();
            boolean hasErrors = false;
            for (int r = 0; r < SudokuBoard.SIZE; r++) {
                for (int c = 0; c < SudokuBoard.SIZE; c++) {
                    if (board.getCell(r, c).error()) {
                        hasErrors = true;
                        break;
                    }
                }
                if (hasErrors) break;
            }
            statusLabel.setText(hasErrors ? "❌ Hay errores marcados en rojo" : "✔ Sin errores por ahora");
        }
    }
}