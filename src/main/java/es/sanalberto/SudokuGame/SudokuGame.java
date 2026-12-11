package es.sanalberto.SudokuGame;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;
import javafx.stage.Stage;
import javafx.animation.AnimationTimer;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.util.Duration;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;


import java.util.*;
import java.util.List;

/**
 * ============================================================================
 * JUEGO DE SUDOKU COMPLETO EN JAVAFX - JAVA 21
 * ============================================================================
 *
 * Este juego implementa un Sudoku funcional con:
 * - Generador automático de puzzles válidos
 * - 3 niveles de dificultad
 * - Detección de errores en tiempo real
 * - Sistema de pistas y auto-resolución
 * - Interfaz gráfica moderna con JavaFX
 * - Soporte completo de teclado y ratón
 *
 * Todas las clases están en un solo archivo para facilitar el uso.
 *
 * @author Generado con IA
 * @version 2.0 (JavaFX)
 */
public class SudokuGame extends Application {

    /**
     * ========================================================================
     * PUNTO DE ENTRADA PRINCIPAL
     * ========================================================================
     *
     * Inicia la aplicación JavaFX.
     * El método launch() es el punto de entrada estándar de JavaFX.
     *
     * @param args Argumentos de línea de comandos (no utilizados)
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * ========================================================================
     * MÉTODO START - INICIALIZACIÓN DE LA VENTANA
     * ========================================================================
     *
     * Método principal de JavaFX que se llama automáticamente después de init().
     * Aquí se configura la ventana principal (Stage) y se construye la interfaz.
     *
     * @param primaryStage La ventana principal de la aplicación
     */
    @Override
    public void start(Stage primaryStage) {
        // Crear el modelo del juego
        SudokuBoard board = new SudokuBoard();

        // Crear el controlador principal que gestiona la UI
        SudokuController controller = new SudokuController(board);

        // Construir la interfaz gráfica
        BorderPane root = controller.buildUI();

        // Crear la escena con la interfaz
        Scene scene = new Scene(root, 800, 650);

        // Configurar la ventana principal
        primaryStage.setTitle("🧩 Sudoku - JavaFX");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();

        // Iniciar primer juego con dificultad fácil
        controller.startNewGame(Difficulty.EASY);
    }

    // ========================================================================
    // MÓDULO 1: MODELO DE DATOS
    // ========================================================================
    // Este módulo contiene las clases que representan la estructura del juego:
    // - Cell: representa una celda individual del tablero
    // - Difficulty: enum con los niveles de dificultad
    // - SudokuBoard: lógica central del tablero (generación, validación, etc.)

    /**
     * ========================================================================
     * CLASE: Cell (Celda)
     * ========================================================================
     *
     * Representa una celda individual del tablero de Sudoku.
     * Usa un record (característica de Java 14+) para inmutabilidad y concisión.
     *
     * Una celda tiene tres propiedades:
     * - value: el número actual (0 si está vacía, 1-9 si tiene un valor)
     * - fixed: true si es una pista inicial del puzzle (no editable por el jugador)
     * - error: true si el valor actual viola las reglas del Sudoku
     *
     * @param value Valor actual de la celda (0 = vacía)
     * @param fixed true si es una pista fija del puzzle
     * @param error true si el valor es incorrecto
     */
    public record Cell(int value, boolean fixed, boolean error) {

        /** Constante que representa una celda vacía */
        public static final int EMPTY = 0;

        /**
         * Factory method: crea una celda vacía.
         *
         * @return Nueva celda con valor 0, no fija, sin error
         */
        public static Cell empty() {
            return new Cell(EMPTY, false, false);
        }

        /**
         * Factory method: crea una celda fija (pista del puzzle).
         *
         * @param value Número de la pista (1-9)
         * @return Nueva celda fija con el valor dado
         */
        public static Cell fixed(int value) {
            return new Cell(value, true, false);
        }

        /**
         * Crea una copia de esta celda con un nuevo valor.
         * Mantiene las propiedades fixed y error originales.
         *
         * @param newValue Nuevo valor para la celda
         * @return Nueva celda con el valor actualizado
         */
        public Cell withValue(int newValue) {
            return new Cell(newValue, fixed, false);
        }

        /**
         * Crea una copia de esta celda marcándola como error o no.
         *
         * @param hasError true si la celda tiene un valor incorrecto
         * @return Nueva celda con el estado de error actualizado
         */
        public Cell withError(boolean hasError) {
            return new Cell(value, fixed, hasError);
        }

        /**
         * Verifica si la celda está vacía.
         *
         * @return true si el valor es 0 (EMPTY)
         */
        public boolean isEmpty() {
            return value == EMPTY;
        }
    }

    /**
     * ========================================================================
     * ENUM: Difficulty (Dificultad)
     * ========================================================================
     *
     * Define los niveles de dificultad del juego.
     * Cada nivel especifica cuántas celdas se retiran del tablero completo.
     *
     * - EASY: 35 celdas retiradas (54 pistas visibles)
     * - MEDIUM: 45 celdas retiradas (44 pistas visibles)
     * - HARD: 55 celdas retiradas (34 pistas visibles)
     */
    public enum Difficulty {
        EASY("Fácil", 35),
        MEDIUM("Medio", 45),
        HARD("Difícil", 55);

        private final String displayName;      // Nombre visible en la UI
        private final int cellsToRemove;       // Cantidad de celdas a retirar

        /**
         * Constructor del enum.
         *
         * @param displayName Nombre para mostrar en la interfaz
         * @param cellsToRemove Número de celdas a retirar del tablero
         */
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

        /**
         * Devuelve el nombre visible para mostrar en ComboBox.
         */
        @Override
        public String toString() {
            return displayName;
        }
    }

    /**
     * ========================================================================
     * CLASE: SudokuBoard (Tablero de Sudoku)
     * ========================================================================
     *
     * Lógica central del juego. Gestiona:
     * - El estado actual del tablero (grid)
     * - La solución completa (para validación y pistas)
     * - Generación de puzzles válidos
     * - Validación de movimientos
     * - Detección de errores
     *
     * El tablero es una matriz 9x9 de celdas.
     */
    public static class SudokuBoard {

        /** Tamaño del tablero (9x9) */
        public static final int SIZE = 9;

        /** Tamaño de cada bloque 3x3 */
        public static final int BOX = 3;

        /** Matriz 9x9 que representa el estado actual del tablero */
        private final Cell[][] grid = new Cell[SIZE][SIZE];

        /** Matriz 9x9 que guarda la solución completa del puzzle */
        private final int[][] solution = new int[SIZE][SIZE];

        /** Generador de números aleatorios */
        private final Random random = new Random();

        /**
         * Constructor: inicializa el tablero vacío.
         */
        public SudokuBoard() {
            clear();
        }

        /**
         * Limpia todo el tablero, creando celdas vacías.
         * Se llama al inicio de cada nuevo juego.
         */
        public void clear() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    grid[r][c] = Cell.empty();
                }
            }
        }

        /**
         * ====================================================================
         * GENERADOR DE PUZZLES
         * ====================================================================
         *
         * Genera un puzzle nuevo con la dificultad indicada.
         *
         * Proceso:
         * 1. Limpia el tablero
         * 2. Llena el tablero completamente con backtracking aleatorio
         * 3. Guarda esa solución completa
         * 4. Retira celdas aleatoriamente según la dificultad
         * 5. Limpia marcas de error
         *
         * @param difficulty Nivel de dificultad (cuántas celdas retirar)
         */
        public void generate(Difficulty difficulty) {
            clear();                          // Paso 1: limpiar
            fillBoard(0, 0);                  // Paso 2: llenar con solución válida
            saveSolution();                   // Paso 3: guardar solución
            removeCells(difficulty.getCellsToRemove()); // Paso 4: crear puzzle
            clearErrors();                    // Paso 5: limpiar errores
        }

        /**
         * ====================================================================
         * ALGORITMO DE BACKTRACKING PARA LLENAR EL TABLERO
         * ====================================================================
         *
         * Rellena el tablero completo usando backtracking con aleatoriedad.
         *
         * Backtracking es una técnica de búsqueda que:
         * - Prueba un valor en una celda
         * - Si es válido, avanza a la siguiente celda
         * - Si no lleva a solución, retrocede y prueba otro valor
         *
         * La aleatoriedad se logra barajando los números antes de probarlos,
         * lo que genera puzzles diferentes cada vez.
         *
         * @param row Fila actual
         * @param col Columna actual
         * @return true si se completó el tablero exitosamente
         */
        private boolean fillBoard(int row, int col) {
            // Caso base: si llegamos al final del tablero, está completo
            if (row == SIZE) return true;

            // Calcular siguiente posición (avanzar en columna, luego en fila)
            int nextRow = (col == SIZE - 1) ? row + 1 : row;
            int nextCol = (col == SIZE - 1) ? 0 : col + 1;

            // Si la celda ya tiene valor, saltar a la siguiente
            if (!grid[row][col].isEmpty()) {
                return fillBoard(nextRow, nextCol);
            }

            // Probar números 1-9 en orden aleatorio
            List<Integer> numbers = shuffledNumbers();
            for (int n : numbers) {
                // Si el número es válido según las reglas del Sudoku
                if (isValid(row, col, n)) {
                    // Colocar el número
                    grid[row][col] = Cell.fixed(n);

                    // Intentar completar el resto del tablero
                    if (fillBoard(nextRow, nextCol)) return true;

                    // Si no funciona, retroceder (backtracking)
                    grid[row][col] = Cell.empty();
                }
            }
            // Ningún número funcionó, retroceder
            return false;
        }

        /**
         * Guarda la solución actual en un array separado.
         * Esto permite:
         * - Validar si el jugador resolvió correctamente
         * - Dar pistas mostrando el valor correcto
         * - Auto-resolver el puzzle
         */
        private void saveSolution() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    solution[r][c] = grid[r][c].value();
                }
            }
        }

        /**
         * ====================================================================
         * CREADOR DEL PUZZLE
         * ====================================================================
         *
         * Retira N celdas aleatoriamente para crear el puzzle jugable.
         *
         * Proceso:
         * 1. Crear lista de todas las posiciones (0,0) a (8,8)
         * 2. Barajar la lista aleatoriamente
         * 3. Retirar las primeras N celdas de la lista barajada
         *
         * @param count Número de celdas a retirar
         */
        private void removeCells(int count) {
            // Crear lista de todas las posiciones posibles
            List<int[]> positions = new ArrayList<>();
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    positions.add(new int[]{r, c});
                }
            }

            // Barajar aleatoriamente
            Collections.shuffle(positions, random);

            // Retirar las primeras 'count' celdas
            int removed = 0;
            for (int[] pos : positions) {
                if (removed >= count) break;
                grid[pos[0]][pos[1]] = Cell.empty();
                removed++;
            }
        }

        /**
         * Crea una lista de números 1-9 en orden aleatorio.
         * Se usa en el backtracking para probar valores en orden diferente cada vez.
         *
         * @return Lista barajada de números del 1 al 9
         */
        private List<Integer> shuffledNumbers() {
            List<Integer> nums = new ArrayList<>();
            for (int i = 1; i <= 9; i++) nums.add(i);
            Collections.shuffle(nums, random);
            return nums;
        }

        /**
         * ====================================================================
         * VALIDADOR DE MOVIMIENTOS
         * ====================================================================
         *
         * Comprueba si colocar el número 'n' en la posición (row, col) es válido
         * según las reglas del Sudoku:
         *
         * 1. No debe haber otro 'n' en la misma fila
         * 2. No debe haber otro 'n' en la misma columna
         * 3. No debe haber otro 'n' en el mismo bloque 3x3
         *
         * @param row Fila donde se quiere colocar el número
         * @param col Columna donde se quiere colocar el número
         * @param n Número a validar (1-9)
         * @return true si el movimiento es válido
         */
        public boolean isValid(int row, int col, int n) {
            // Regla 1: verificar fila completa
            for (int c = 0; c < SIZE; c++) {
                if (grid[row][c].value() == n) return false;
            }

            // Regla 2: verificar columna completa
            for (int r = 0; r < SIZE; r++) {
                if (grid[r][col].value() == n) return false;
            }

            // Regla 3: verificar bloque 3x3
            // Calcular esquina superior izquierda del bloque
            int boxRow = (row / BOX) * BOX;
            int boxCol = (col / BOX) * BOX;

            // Recorrer las 9 celdas del bloque
            for (int r = boxRow; r < boxRow + BOX; r++) {
                for (int c = boxCol; c < boxCol + BOX; c++) {
                    if (grid[r][c].value() == n) return false;
                }
            }

            // Si pasó todas las validaciones, es válido
            return true;
        }

        /**
         * ====================================================================
         * COLOCAR VALOR EN CELDA
         * ====================================================================
         *
         * Coloca un número en la celda especificada.
         *
         * Reglas:
         * - No se puede modificar una celda fija (pista del puzzle)
         * - Si value es 0, se limpia la celda
         * - Si value es 1-9, se coloca y se valida inmediatamente
         *
         * @param row Fila de la celda
         * @param col Columna de la celda
         * @param value Valor a colocar (0 para limpiar, 1-9 para número)
         * @return true si se colocó correctamente, false si la celda es fija
         */
        public boolean setValue(int row, int col, int value) {
            Cell cell = grid[row][col];

            // No permitir modificar pistas fijas
            if (cell.fixed()) return false;

            if (value == Cell.EMPTY) {
                // Limpiar celda
                grid[row][col] = Cell.empty();
            } else {
                // Colocar número y validar inmediatamente
                boolean error = !isValid(row, col, value);
                grid[row][col] = new Cell(value, false, error);
            }
            return true;
        }

        /**
         * ====================================================================
         * REFRESCAR ERRORES
         * ====================================================================
         *
         * Recalcula los errores de todo el tablero.
         * Se llama después de cada movimiento para actualizar el estado visual.
         *
         * Una celda tiene error si:
         * - No es fija (es del jugador)
         * - No está vacía
         * - Su valor viola las reglas del Sudoku
         */
        public void refreshErrors() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    Cell cell = grid[r][c];

                    // Solo validar celdas del jugador (no fijas) y no vacías
                    if (cell.fixed() || cell.isEmpty()) continue;

                    // Validar sin considerar la propia celda
                    boolean err = !isValidIgnoringSelf(r, c, cell.value());
                    grid[r][c] = cell.withError(err);
                }
            }
        }

        /**
         * Versión especial de isValid que ignora la propia celda.
         * Necesario porque al validar una celda, no debe compararse consigo misma.
         *
         * @param row Fila de la celda a validar
         * @param col Columna de la celda a validar
         * @param n Número a validar
         * @return true si no hay conflictos con otras celdas
         */
        private boolean isValidIgnoringSelf(int row, int col, int n) {
            // Verificar fila (excluyendo la propia celda)
            for (int c = 0; c < SIZE; c++) {
                if (c != col && grid[row][c].value() == n) return false;
            }

            // Verificar columna (excluyendo la propia celda)
            for (int r = 0; r < SIZE; r++) {
                if (r != row && grid[r][col].value() == n) return false;
            }

            // Verificar bloque 3x3 (excluyendo la propia celda)
            int boxRow = (row / BOX) * BOX;
            int boxCol = (col / BOX) * BOX;
            for (int r = boxRow; r < boxRow + BOX; r++) {
                for (int c = boxCol; c < boxCol + BOX; c++) {
                    if ((r != row || c != col) && grid[r][c].value() == n) return false;
                }
            }
            return true;
        }

        /**
         * Limpia todas las marcas de error del tablero.
         */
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

        /**
         * Obtiene el valor correcto de una celda desde la solución guardada.
         * Se usa para el sistema de pistas.
         *
         * @param row Fila
         * @param col Columna
         * @return Valor correcto (1-9)
         */
        public int getSolutionValue(int row, int col) {
            return solution[row][col];
        }

        /**
         * Obtiene una celda específica del tablero.
         *
         * @param row Fila
         * @param col Columna
         * @return La celda en esa posición
         */
        public Cell getCell(int row, int col) {
            return grid[row][col];
        }

        /**
         * Obtiene el tablero completo.
         *
         * @return Matriz 9x9 de celdas
         */
        public Cell[][] getGrid() {
            return grid;
        }

        /**
         * ====================================================================
         * DETECTOR DE VICTORIA
         * ====================================================================
         *
         * Comprueba si el tablero está completamente y correctamente resuelto.
         *
         * Condiciones para ganar:
         * 1. No hay celdas vacías
         * 2. No hay errores
         * 3. Todos los valores coinciden con la solución
         *
         * @return true si el puzzle está resuelto correctamente
         */
        public boolean isSolved() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    Cell cell = grid[r][c];
                    // Debe estar llena, sin errores, y coincidir con la solución
                    if (cell.isEmpty() || cell.error()) return false;
                    if (cell.value() != solution[r][c]) return false;
                }
            }
            return true;
        }

        /**
         * ====================================================================
         * AUTO-RESOLUCIÓN
         * ====================================================================
         *
         * Rellena el tablero completo con la solución.
         * Solo modifica celdas no fijas (respuestas del jugador).
         * Se usa con el botón "Resolver".
         */
        public void fillWithSolution() {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    // Solo rellenar celdas del jugador (no pistas)
                    if (!grid[r][c].fixed()) {
                        grid[r][c] = new Cell(solution[r][c], false, false);
                    }
                }
            }
        }
    }

    // ========================================================================
    // MÓDULO 2: CONTROLADOR Y VISTA (MVC)
    // ========================================================================
    // Este módulo contiene el controlador que gestiona:
    // - La construcción de la interfaz gráfica
    // - El dibujo del tablero en Canvas
    // - La gestión de eventos (ratón, teclado, botones)
    // - El temporizador del juego

    /**
     * ========================================================================
     * CLASE: SudokuController (Controlador Principal)
     * ========================================================================
     *
     * Controlador que implementa el patrón MVC:
     * - Gestiona el modelo (SudokuBoard)
     * - Construye y controla la vista (interfaz gráfica)
     * - Maneja toda la lógica de interacción del usuario
     *
     * Componentes de la interfaz:
     * - Canvas: área de dibujo del tablero
     * - ComboBox: selector de dificultad
     * - Botones: acciones del juego
     * - Labels: temporizador y mensajes de estado
     */
    public static class SudokuController {

        // ====================================================================
        // CONSTANTES DE DISEÑO
        // ====================================================================
        private static final int CELL_SIZE = 60;
        private static final int BOARD_SIZE = CELL_SIZE * SudokuBoard.SIZE;

        // Paleta de colores (versión JavaFX de Color)
        private static final Color COLOR_BG = Color.rgb(250, 250, 252);
        private static final Color COLOR_GRID_THIN = Color.rgb(180, 180, 190);
        private static final Color COLOR_GRID_THICK = Color.rgb(40, 40, 50);
        private static final Color COLOR_HIGHLIGHT_REGION = Color.rgb(220, 230, 250);
        private static final Color COLOR_HIGHLIGHT_SAME = Color.rgb(180, 210, 255);
        private static final Color COLOR_SELECTED = Color.rgb(130, 180, 255);
        private static final Color COLOR_FIXED = Color.rgb(30, 30, 40);
        private static final Color COLOR_USER = Color.rgb(30, 90, 200);
        private static final Color COLOR_ERROR = Color.rgb(220, 60, 60);
        private static final Color COLOR_ERROR_BG = Color.rgb(255, 210, 210);

        // ====================================================================
        // COMPONENTES DEL MODELO
        // ====================================================================
        private final SudokuBoard board;

        // ====================================================================
        // COMPONENTES DE LA VISTA
        // ====================================================================
        private Canvas canvas;
        private GraphicsContext gc;
        private ComboBox<Difficulty> difficultyBox;
        private Label timerLabel;
        private Label statusLabel;

        // ====================================================================
        // ESTADO DEL JUEGO
        // ====================================================================
        private int selectedRow = -1;
        private int selectedCol = -1;
        private Timeline timer;
        private int elapsedSeconds = 0;

        /**
         * Constructor del controlador.
         *
         * @param board Referencia al tablero lógico
         */
        public SudokuController(SudokuBoard board) {
            this.board = board;
        }

        /**
         * ====================================================================
         * CONSTRUCCIÓN DE LA INTERFAZ GRÁFICA
         * ====================================================================
         *
         * Construye toda la interfaz de usuario usando componentes JavaFX.
         *
         * Layout principal (BorderPane):
         * - TOP: Panel de dificultad y nuevo juego
         * - CENTER: Canvas del tablero
         * - RIGHT: Pad numérico y botones de acción
         * - BOTTOM: Temporizador y mensajes de estado
         *
         * @return BorderPane raíz con toda la interfaz
         */
        public BorderPane buildUI() {
            BorderPane root = new BorderPane();
            root.setStyle("-fx-background-color: #f5f5fa;");

            // Crear componentes principales
            buildTopPanel(root);
            buildCenterPanel(root);
            buildRightPanel(root);
            buildBottomPanel(root);

            return root;
        }

        /**
         * ====================================================================
         * PANEL SUPERIOR: Dificultad + Nuevo Juego
         * ====================================================================
         */
        private void buildTopPanel(BorderPane root) {
            HBox topPanel = new HBox(15);
            topPanel.setAlignment(Pos.CENTER_LEFT);
            topPanel.setPadding(new Insets(15));
            topPanel.setStyle("-fx-background-color: #f0f0f5;");

            // Etiqueta "Dificultad"
            Label diffLabel = new Label("Dificultad:");
            diffLabel.setFont(Font.font("System", FontWeight.BOLD, 14));

            // ComboBox con niveles de dificultad
            difficultyBox = new ComboBox<>();
            difficultyBox.getItems().addAll(Difficulty.values());
            difficultyBox.getSelectionModel().selectFirst();
            difficultyBox.setPrefWidth(120);

            // Botón "Nuevo juego"
            Button newGameBtn = new Button("🎲 Nuevo juego");
            styleButton(newGameBtn);
            newGameBtn.setOnAction(e -> {
                Difficulty diff = difficultyBox.getSelectionModel().getSelectedItem();
                startNewGame(diff);
            });

            topPanel.getChildren().addAll(diffLabel, difficultyBox, newGameBtn);
            root.setTop(topPanel);
        }

        /**
         * ====================================================================
         * PANEL CENTRAL: Canvas del Tablero
         * ====================================================================
         */
        private void buildCenterPanel(BorderPane root) {
            // Crear canvas para dibujar el tablero
            canvas = new Canvas(BOARD_SIZE, BOARD_SIZE);
            gc = canvas.getGraphicsContext2D();

            // Configurar eventos del canvas
            setupCanvasEvents();

            // Panel contenedor del canvas
            StackPane centerPanel = new StackPane(canvas);
            centerPanel.setPadding(new Insets(20));
            centerPanel.setStyle("-fx-background-color: #ebebf0;");

            root.setCenter(centerPanel);
        }

        /**
         * ====================================================================
         * PANEL DERECHO: Pad Numérico + Botones de Acción
         * ====================================================================
         */
        private void buildRightPanel(BorderPane root) {
            VBox rightPanel = new VBox(15);
            rightPanel.setPadding(new Insets(20));
            rightPanel.setStyle("-fx-background-color: #f0f0f5;");
            rightPanel.setPrefWidth(200);

            // Pad numérico (botones 1-9)
            GridPane numberPad = buildNumberPad();

            // Botones de acción
            VBox actionButtons = buildActionButtons();

            rightPanel.getChildren().addAll(numberPad, actionButtons);
            root.setRight(rightPanel);
        }

        /**
         * ====================================================================
         * PAD NUMÉRICO
         * ====================================================================
         *
         * Crea un panel de cuadrícula con botones numéricos 1-9.
         * Cada botón coloca su número en la celda seleccionada.
         */
        private GridPane buildNumberPad() {
            GridPane grid = new GridPane();
            grid.setHgap(8);
            grid.setVgap(8);

            // Crear botones 1-9 en una cuadrícula 3x3
            int num = 1;
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    final int value = num++;
                    Button btn = new Button(String.valueOf(value));
                    styleNumberButton(btn);
                    btn.setOnAction(e -> handleNumberInput(value));
                    grid.add(btn, col, row);
                }
            }

            // Botón de borrar (0)
            Button clearBtn = new Button("⌫");
            styleNumberButton(clearBtn);
            clearBtn.setStyle("-fx-background-color: #ffdddd; -fx-text-fill: #b42828;");
            clearBtn.setOnAction(e -> handleNumberInput(0));
            grid.add(clearBtn, 0, 3, 3, 1); // Ocupa 3 columnas

            return grid;
        }

        /**
         * ====================================================================
         * BOTONES DE ACCIÓN
         * ====================================================================
         *
         * Crea los botones de acciones especiales:
         * - Pista: coloca el valor correcto en la celda seleccionada
         * - Resolver: muestra la solución completa
         * - Comprobar: marca errores
         * - Deseleccionar: limpia la selección actual
         */
        private VBox buildActionButtons() {
            VBox buttons = new VBox(10);

            Button hintBtn = new Button("💡 Pista");
            Button solveBtn = new Button("✨ Resolver");
            Button checkBtn = new Button("✔ Comprobar");
            Button clearSelBtn = new Button("✖ Deseleccionar");

            for (Button btn : new Button[]{hintBtn, solveBtn, checkBtn, clearSelBtn}) {
                styleButton(btn);
                btn.setMaxWidth(Double.MAX_VALUE);
            }

            hintBtn.setOnAction(e -> giveHint());
            solveBtn.setOnAction(e -> solvePuzzle());
            checkBtn.setOnAction(e -> checkSolution());
            clearSelBtn.setOnAction(e -> clearSelection());

            buttons.getChildren().addAll(hintBtn, solveBtn, checkBtn, clearSelBtn);
            return buttons;
        }

        /**
         * ====================================================================
         * PANEL INFERIOR: Temporizador + Estado
         * ====================================================================
         */
        private void buildBottomPanel(BorderPane root) {
            HBox bottomPanel = new HBox(30);
            bottomPanel.setAlignment(Pos.CENTER);
            bottomPanel.setPadding(new Insets(10));
            bottomPanel.setStyle("-fx-background-color: #f0f0f5;");

            timerLabel = new Label("⏱ 00:00");
            timerLabel.setFont(Font.font("System", FontWeight.BOLD, 16));

            statusLabel = new Label("¡Buena suerte!");
            statusLabel.setFont(Font.font("System", FontPosture.ITALIC, 14));
            statusLabel.setTextFill(Color.rgb(80, 80, 100));

            bottomPanel.getChildren().addAll(timerLabel, statusLabel);
            root.setBottom(bottomPanel);
        }

        /**
         * ====================================================================
         * CONFIGURACIÓN DE EVENTOS DEL CANVAS
         * ====================================================================
         *
         * Configura los manejadores de eventos para:
         * - Clicks del ratón (selección de celdas)
         * - Teclado (números y flechas)
         */
        private void setupCanvasEvents() {
            // Evento de click del ratón
            canvas.setOnMouseClicked((MouseEvent e) -> {
                int col = (int) e.getX() / CELL_SIZE;
                int row = (int) e.getY() / CELL_SIZE;

                if (row >= 0 && row < SudokuBoard.SIZE &&
                        col >= 0 && col < SudokuBoard.SIZE) {
                    selectedRow = row;
                    selectedCol = col;
                    drawBoard();
                }
            });

            // Hacer el canvas enfocable para recibir eventos de teclado
            canvas.setFocusTraversable(true);

            // Evento de teclado
            canvas.setOnKeyPressed(e -> {
                KeyCode code = e.getCode();
                int value = -1;

                // ✅ CÓDIGO CORREGIDO
                int codeOrdinal = code.ordinal();
                int digit1Ordinal = KeyCode.DIGIT1.ordinal();
                int digit9Ordinal = KeyCode.DIGIT9.ordinal();

                if (codeOrdinal >= digit1Ordinal && codeOrdinal <= digit9Ordinal) {
                    value = codeOrdinal - digit1Ordinal + 1;
                }
                // Teclas de borrar
                else if (code == KeyCode.DELETE || code == KeyCode.BACK_SPACE) {
                    value = 0;
                }
                // Flechas de navegación
                else if (code == KeyCode.UP && selectedRow > 0) {
                    selectedRow--; drawBoard(); return;
                } else if (code == KeyCode.DOWN && selectedRow < 8) {
                    selectedRow++; drawBoard(); return;
                } else if (code == KeyCode.LEFT && selectedCol > 0) {
                    selectedCol--; drawBoard(); return;
                } else if (code == KeyCode.RIGHT && selectedCol < 8) {
                    selectedCol++; drawBoard(); return;
                }

                // Si se presionó un número, procesarlo
                if (value >= 0) {
                    handleNumberInput(value);
                }
            });
        }

        /**
         * ====================================================================
         * MÉTODOS DE ESTILO
         * ====================================================================
         */
        private void styleButton(Button btn) {
            btn.setFont(Font.font("System", FontWeight.BOLD, 13));
            btn.setStyle("-fx-background-color: #dce6fa; -fx-text-fill: #1e3c8c;");
            btn.setPrefSize(150, 32);
        }

        private void styleNumberButton(Button btn) {
            btn.setFont(Font.font("System", FontWeight.BOLD, 22));
            btn.setStyle("-fx-background-color: #e6ebfa; -fx-text-fill: #1e3c8c;");
            btn.setPrefSize(50, 50);
        }

        /**
         * ====================================================================
         * INICIAR NUEVO JUEGO
         * ====================================================================
         *
         * Genera un puzzle nuevo con la dificultad especificada.
         * Reinicia el temporizador y limpia la selección.
         *
         * @param difficulty Nivel de dificultad
         */
        public void startNewGame(Difficulty difficulty) {
            board.generate(difficulty);
            clearSelection();
            elapsedSeconds = 0;
            updateTimerLabel();
            statusLabel.setText("Dificultad: " + difficulty.getDisplayName());
            startTimer();
            drawBoard();
        }

        /**
         * ====================================================================
         * TEMPORIZADOR
         * ====================================================================
         *
         * Inicia/reinicia el temporizador que cuenta los segundos de juego.
         * Usa Timeline de JavaFX para actualizaciones periódicas.
         */
        private void startTimer() {
            if (timer != null) timer.stop();

            timer = new Timeline(
                    new KeyFrame(Duration.seconds(1), e -> {
                        elapsedSeconds++;
                        updateTimerLabel();
                    })
            );
            timer.setCycleCount(Timeline.INDEFINITE);
            timer.play();
        }

        /**
         * Actualiza la etiqueta del temporizador con formato MM:SS.
         */
        private void updateTimerLabel() {
            int m = elapsedSeconds / 60;
            int s = elapsedSeconds % 60;
            timerLabel.setText(String.format("⏱ %02d:%02d", m, s));
        }

        /**
         * ====================================================================
         * MANEJADOR DE ENTRADA NUMÉRICA
         * ====================================================================
         *
         * Procesa la entrada de números (desde teclado o botones).
         * Coloca el número en la celda seleccionada si es válido.
         *
         * @param value Número ingresado (0 para borrar, 1-9 para colocar)
         */
        private void handleNumberInput(int value) {
            if (selectedRow < 0 || selectedCol < 0) return;

            if (board.getCell(selectedRow, selectedCol).fixed()) {
                statusLabel.setText("⚠ Esa celda es una pista fija");
                return;
            }

            board.setValue(selectedRow, selectedCol, value);
            board.refreshErrors();
            drawBoard();

            if (board.isSolved()) {
                timer.stop();
                statusLabel.setText("🎉 ¡Resuelto en " +
                        timerLabel.getText().substring(2) + "!");
                showWinDialog();
            }
        }

        /**
         * ====================================================================
         * SISTEMA DE PISTAS
         * ====================================================================
         */
        private void giveHint() {
            if (selectedRow < 0 || selectedCol < 0) {
                statusLabel.setText("⚠ Selecciona una celda primero");
                return;
            }
            if (board.getCell(selectedRow, selectedCol).fixed()) {
                statusLabel.setText("⚠ Esa celda ya es una pista");
                return;
            }

            int correct = board.getSolutionValue(selectedRow, selectedCol);
            board.setValue(selectedRow, selectedCol, correct);
            board.refreshErrors();
            drawBoard();

            if (board.isSolved()) {
                timer.stop();
                statusLabel.setText("🎉 ¡Resuelto!");
                showWinDialog();
            } else {
                statusLabel.setText("💡 Pista colocada");
            }
        }

        /**
         * ====================================================================
         * AUTO-RESOLUCIÓN
         * ====================================================================
         */
        private void solvePuzzle() {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Resolver puzzle");
            alert.setHeaderText(null);
            alert.setContentText("¿Seguro que quieres ver la solución?");

            Optional<ButtonType> result = alert.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                timer.stop();
                board.fillWithSolution();
                drawBoard();
                statusLabel.setText("✨ Puzzle resuelto");
            }
        }

        /**
         * ====================================================================
         * COMPROBAR SOLUCIÓN
         * ====================================================================
         */
        private void checkSolution() {
            board.refreshErrors();
            drawBoard();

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

            statusLabel.setText(hasErrors ?
                    "❌ Hay errores marcados en rojo" :
                    "✔ Sin errores por ahora");
        }

        /**
         * Limpia la selección actual.
         */
        private void clearSelection() {
            selectedRow = -1;
            selectedCol = -1;
            drawBoard();
        }

        /**
         * Muestra diálogo de victoria.
         */
        private void showWinDialog() {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("¡Ganaste!");
            alert.setHeaderText(null);
            alert.setContentText("""
                🎉 ¡Felicidades!
                Has resuelto el Sudoku.
                """);
            alert.show();
        }

        /**
         * ====================================================================
         * DIBUJO DEL TABLERO
         * ====================================================================
         *
         * Método principal de dibujo. Redibuja todo el canvas:
         * 1. Fondo
         * 2. Resaltados
         * 3. Números
         * 4. Cuadrícula
         */
        private void drawBoard() {
            // Limpiar canvas
            gc.setFill(COLOR_BG);
            gc.fillRect(0, 0, BOARD_SIZE, BOARD_SIZE);

            // Dibujar en orden de capas
            drawHighlights();
            drawCells();
            drawGrid();
        }

        /**
         * Dibuja los resaltados de selección.
         */
        private void drawHighlights() {
            if (selectedRow < 0 || selectedCol < 0) return;

            int selectedValue = board.getCell(selectedRow, selectedCol).value();
            int boxRow = (selectedRow / SudokuBoard.BOX) * SudokuBoard.BOX;
            int boxCol = (selectedCol / SudokuBoard.BOX) * SudokuBoard.BOX;

            // Resaltar fila y columna
            gc.setFill(COLOR_HIGHLIGHT_REGION);
            gc.fillRect(0, selectedRow * CELL_SIZE, BOARD_SIZE, CELL_SIZE);
            gc.fillRect(selectedCol * CELL_SIZE, 0, CELL_SIZE, BOARD_SIZE);

            // Resaltar bloque 3x3
            gc.fillRect(boxCol * CELL_SIZE, boxRow * CELL_SIZE,
                    SudokuBoard.BOX * CELL_SIZE, SudokuBoard.BOX * CELL_SIZE);

            // Resaltar celdas con el mismo número
            if (selectedValue != Cell.EMPTY) {
                gc.setFill(COLOR_HIGHLIGHT_SAME);
                for (int r = 0; r < SudokuBoard.SIZE; r++) {
                    for (int c = 0; c < SudokuBoard.SIZE; c++) {
                        if (board.getCell(r, c).value() == selectedValue) {
                            gc.fillRect(c * CELL_SIZE, r * CELL_SIZE,
                                    CELL_SIZE, CELL_SIZE);
                        }
                    }
                }
            }

            // Resaltar celda seleccionada
            gc.setFill(COLOR_SELECTED);
            gc.fillRect(selectedCol * CELL_SIZE, selectedRow * CELL_SIZE,
                    CELL_SIZE, CELL_SIZE);
        }

        /**
         * Dibuja los números en las celdas.
         */
        private void drawCells() {
            for (int r = 0; r < SudokuBoard.SIZE; r++) {
                for (int c = 0; c < SudokuBoard.SIZE; c++) {
                    Cell cell = board.getCell(r, c);
                    if (cell.isEmpty()) continue;

                    int x = c * CELL_SIZE;
                    int y = r * CELL_SIZE;

                    // Fondo de error
                    if (cell.error()) {
                        gc.setFill(COLOR_ERROR_BG);
                        gc.fillRect(x, y, CELL_SIZE, CELL_SIZE);
                    }

                    // Color y fuente según tipo de celda
                    if (cell.error()) {
                        gc.setFill(COLOR_ERROR);
                        gc.setFont(Font.font("System", FontWeight.NORMAL, 28));
                    } else if (cell.fixed()) {
                        gc.setFill(COLOR_FIXED);
                        gc.setFont(Font.font("System", FontWeight.BOLD, 28));
                    } else {
                        gc.setFill(COLOR_USER);
                        gc.setFont(Font.font("System", FontWeight.NORMAL, 28));
                    }

                    // Dibujar número centrado
                    String text = String.valueOf(cell.value());
                    double textWidth = gc.getFont().getSize() * 0.6; // Aproximación
                    double textX = x + (CELL_SIZE - textWidth) / 2;
                    double textY = y + CELL_SIZE / 2 + gc.getFont().getSize() / 3;
                    gc.fillText(text, textX, textY);
                }
            }
        }

        /**
         * Dibuja la cuadrícula del tablero.
         */
        private void drawGrid() {
            // Líneas finas
            gc.setStroke(COLOR_GRID_THIN);
            gc.setLineWidth(1);
            for (int i = 1; i < SudokuBoard.SIZE; i++) {
                if (i % SudokuBoard.BOX == 0) continue;
                gc.strokeLine(i * CELL_SIZE, 0, i * CELL_SIZE, BOARD_SIZE);
                gc.strokeLine(0, i * CELL_SIZE, BOARD_SIZE, i * CELL_SIZE);
            }

            // Líneas gruesas
            gc.setStroke(COLOR_GRID_THICK);
            gc.setLineWidth(3);
            for (int i = 0; i <= SudokuBoard.SIZE; i += SudokuBoard.BOX) {
                gc.strokeLine(i * CELL_SIZE, 0, i * CELL_SIZE, BOARD_SIZE);
                gc.strokeLine(0, i * CELL_SIZE, BOARD_SIZE, i * CELL_SIZE);
            }
        }
    }
}