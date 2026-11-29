package ru.kelcu.windows.screens.games.minesweeper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class MinesweeperBoard {

    public enum CellState {
        HIDDEN,     // закрыта
        FLAGGED,    // флаг
        QUESTION,   // вопросик (если включены вопросики)
        REVEALED    // открыта
    }

    public enum Phase {
        READY,      // мины ещё не расставлены, ждём первого клика
        PLAYING,
        WON,
        LOST
    }

    public static final class Cell {
        public CellState state = CellState.HIDDEN;
        public boolean mine;
        public boolean exploded;      // мина, на которую наступили (красный фон в XP)
        public boolean markedWrong;   // мина с флагом после проигрыша — «флаг, а мины нет»
        public boolean pressedByHold; // визуальное «вжимание» при удержании ЛКМ
        public int adjacentMines;     // валидно после первого клика
    }

    private final int width;
    private final int height;
    private int totalMines;
    private boolean questionMarksEnabled; // «?» между флагом и пустотой

    private final Cell[][] cells;
    private final Random random = new Random();

    private Phase phase = Phase.READY;
    private long startedAtMillis = -1;
    private long elapsedMillis;
    private long frozenMillis;
    private int minesLeft;
    private int revealedCount;
    private int lastClickX = -1;
    private int lastClickY = -1;

    public MinesweeperBoard(int width, int height, int mines, boolean questionMarks) {
        if (mines >= width * height) {
            throw new IllegalArgumentException("Слишком много мин: поле не оставляет места");
        }
        this.width = width;
        this.height = height;
        this.totalMines = mines;
        this.minesLeft = mines;
        this.questionMarksEnabled = questionMarks;
        this.cells = new Cell[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                cells[y][x] = new Cell();
            }
        }
    }

    public int getWidth()  { return width; }
    public int getHeight() { return height; }
    public Phase getPhase() { return phase; }
    public Cell getCell(int x, int y) { return cells[y][x]; }
    public int getMinesLeft() { return minesLeft; }
    public int getLastClickX() { return lastClickX; }
    public int getLastClickY() { return lastClickY; }

    public int getElapsedSeconds() {
        long ms = (phase == Phase.PLAYING)
                ? elapsedMillis + (System.currentTimeMillis() - startedAtMillis)
                : frozenMillis;
        // В XP табло трёхзначное, 999 — потолок
        return (int) Math.min(999, ms / 1000);
    }

    public void tick() {
        if (phase == Phase.PLAYING) {
            elapsedMillis = System.currentTimeMillis() - startedAtMillis;
        }
    }

    public void setQuestionMarksEnabled(boolean enabled) {
        this.questionMarksEnabled = enabled;
        if (!enabled) {
            for (Cell[] row : cells) {
                for (Cell c : row) {
                    if (c.state == CellState.QUESTION) c.state = CellState.HIDDEN;
                }
            }
        }
    }

    /**
     * Визуальное «вжимание» клетки: экран зовёт при нажатии ЛКМ и отпускании.
     * Возвращает true, если клетка валидна для этого (иначе UI сбросит подсветку).
     */
    public boolean pressCell(int x, int y) {
        lastClickX = x;
        lastClickY = y;
        if (!inBounds(x, y)) return false;
        Cell c = cells[y][x];
        if (c.state != CellState.HIDDEN) return false;
        c.pressedByHold = true;
        return true;
    }

    public void releaseCell() {
        for (Cell[] row : cells) {
            for (Cell c : row) c.pressedByHold = false;
        }
    }

    /** Левый клик. */
    public void reveal(int x, int y) {
        if (phase == Phase.WON || phase == Phase.LOST || !inBounds(x, y)) return;
        Cell c = cells[y][x];
        if (c.state != CellState.HIDDEN) return; // по флагам и открытым не кликаем

        if (phase == Phase.READY) {
            placeMines(x, y); // первая клетка гарантированно пустая
            phase = Phase.PLAYING;
            startedAtMillis = System.currentTimeMillis();
        }

        if (c.mine) {
            c.exploded = true;
            lose();
            return;
        }

        floodReveal(x, y);
        checkWin();
    }

    /** Chord: клик по открытой цифре — открыть всех соседей, если флагов вокруг столько же. */
    public void chord(int x, int y) {
        if (phase != Phase.PLAYING || !inBounds(x, y)) return;
        Cell c = cells[y][x];
        if (c.state != CellState.REVEALED || c.adjacentMines == 0) return;

        List<int[]> hidden = new ArrayList<>();
        int flags = 0;
        for (int[] n : neighbors(x, y)) {
            Cell nc = cells[n[1]][n[0]];
            if (nc.state == CellState.FLAGGED) flags++;
            else if (nc.state == CellState.HIDDEN) hidden.add(n);
        }
        if (flags != c.adjacentMines) return; // в оригинале ничего не происходит

        for (int[] n : hidden) {
            Cell nc = cells[n[1]][n[0]];
            if (nc.mine) {
                nc.exploded = true;
                lose();
                return;
            }
            floodReveal(n[0], n[1]);
        }
        checkWin();
    }

    /** Правый клик: флаг → (вопросик) → пусто. */
    public void cycleFlag(int x, int y) {
        if (phase == Phase.WON || phase == Phase.LOST || !inBounds(x, y)) return;
        Cell c = cells[y][x];
        switch (c.state) {
            case HIDDEN -> { c.state = CellState.FLAGGED; minesLeft--; }
            case FLAGGED -> {
                if (questionMarksEnabled) c.state = CellState.QUESTION;
                else c.state = CellState.HIDDEN;
                minesLeft++;
            }
            case QUESTION -> { c.state = CellState.HIDDEN; }
            default -> { /* по открытым флаги не ставим */ }
        }
    }

    /** Новая игра по клику на смайлик. Сбрасываем всё на месте, без пересоздания объекта. */
    public void reset() {
        phase = Phase.READY;
        totalMines = totalMines; // если захотите менять сложность — делайте новый экземпляр
        minesLeft = totalMines;
        startedAtMillis = -1;
        elapsedMillis = 0;
        frozenMillis = 0;
        revealedCount = 0;
        for (Cell[] row : cells) {
            for (Cell c : row) {
                c.state = CellState.HIDDEN;
                c.mine = false;
                c.exploded = false;
                c.markedWrong = false;
                c.pressedByHold = false;
                c.adjacentMines = 0;
            }
        }
    }

    /** Смайлик: что рисовать. */
    public Face getFace() {
        return switch (phase) {
            case WON -> Face.WIN;
            case LOST -> Face.DEAD;
            default -> isMouseDownOnField() ? Face.SURPRISED : Face.NORMAL;
        };
    }

    public enum Face { NORMAL, SURPRISED, WIN, DEAD }

    private boolean isMouseDownOnField() {
        return lastClickX >= 0 && inBounds(lastClickX, lastClickY)
                && cells[lastClickY][lastClickX].pressedByHold;
    }

    // ---------- Внутренняя кухня ----------

    /**
     * Расстановка мин. Первая клетка (и её соседи) гарантированно без мин —
     * это классическое поведение «первый клик всегда безопасен и открывает область».
     */
    private void placeMines(int safeX, int safeY) {
        List<Integer> forbidden = new ArrayList<>();
        forbidden.add(safeY * width + safeX);
        for (int[] n : neighbors(safeX, safeY)) forbidden.add(n[1] * width + n[0]);

        List<Integer> pool = new ArrayList<>();
        for (int i = 0; i < width * height; i++) {
            if (!forbidden.contains(i)) pool.add(i);
        }

        for (int i = 0; i < totalMines; i++) {
            int idx = random.nextInt(pool.size());
            int pos = pool.remove(idx);
            cells[pos / width][pos % width].mine = true;
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (!cells[y][x].mine) {
                    cells[y][x].adjacentMines = countAdjacentMines(x, y);
                }
            }
        }
    }

    private int countAdjacentMines(int x, int y) {
        int n = 0;
        for (int[] p : neighbors(x, y)) {
            if (cells[p[1]][p[0]].mine) n++;
        }
        return n;
    }

    /**
     * Раскрытие области: BFS через очередь, без рекурсии.
     * Открываем только пустые клетки; цифры открываются как «край» области.
     */
    private void floodReveal(int startX, int startY) {
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startX, startY});
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            int x = p[0], y = p[1];
            Cell c = cells[y][x];
            if (c.state != CellState.HIDDEN) continue; // флаги и вопросики защищены
            c.state = CellState.REVEALED;
            revealedCount++;
            if (c.adjacentMines == 0) {
                for (int[] n : neighbors(x, y)) {
                    if (cells[n[1]][n[0]].state == CellState.HIDDEN) {
                        queue.add(n);
                    }
                }
            }
        }
    }

    private void lose() {
        phase = Phase.LOST;
        frozenMillis = elapsedMillis + (System.currentTimeMillis() - startedAtMillis);
        releaseCell();
        // Расставляем всё как в оригинале:
        for (Cell[] row : cells) {
            for (Cell c : row) {
                if (c.mine && c.state != CellState.REVEALED) c.state = CellState.REVEALED;
                if (!c.mine && c.state == CellState.FLAGGED) c.markedWrong = true;
                if (c.mine && c.state == CellState.FLAGGED) {
                    // правильно поставленный флаг остаётся флагом — мины под ним не видно
                    c.state = CellState.FLAGGED;
                }
            }
        }
    }

    private void checkWin() {
        int totalNonMines = width * height - totalMines;
        if (revealedCount == totalNonMines) {
            phase = Phase.WON;
            frozenMillis = elapsedMillis + (System.currentTimeMillis() - startedAtMillis);
            // Все оставшиеся мины «обвешиваются» флагами автоматически
            for (Cell[] row : cells) {
                for (Cell c : row) {
                    if (c.mine && c.state != CellState.FLAGGED) {
                        c.state = CellState.FLAGGED;
                        minesLeft--;
                    }
                }
            }
            minesLeft = 0;
        }
    }

    private boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    /** Соседи с учётом краёв — все 8 направлений. */
    private List<int[]> neighbors(int x, int y) {
        List<int[]> result = new ArrayList<>(8);
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dy == 0) continue;
                int nx = x + dx, ny = y + dy;
                if (inBounds(nx, ny)) result.add(new int[]{nx, ny});
            }
        }
        return result;
    }
}