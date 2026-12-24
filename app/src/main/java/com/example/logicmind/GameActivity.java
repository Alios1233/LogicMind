package com.example.logicmind;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Random;

/** F2: sliding puzzle board, legal tile movement, timer, move counter, hints, and game completion. */
public class GameActivity extends AppCompatActivity {
    public static final String EXTRA_DIFFICULTY = "difficulty";
    private static final String STATE_DIFFICULTY = "state_difficulty";
    private static final String STATE_BOARD = "state_board";
    private static final String STATE_MOVES = "state_moves";
    private static final String STATE_ELAPSED = "state_elapsed";
    private static final String STATE_FINISHED = "state_finished";
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerTick = new Runnable() {
        @Override
        public void run() {
            updateTimer();
            if (!finished) timerHandler.postDelayed(this, 1000);
        }
    };

    private int difficulty;
    private int size;
    private int[] board;
    private int moves;
    private long startElapsedRealtime;
    private long previousElapsedSeconds;
    private boolean finished;
    private GridLayout grid;
    private TextView movesText;
    private TextView timerText;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_game);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        grid = findViewById(R.id.puzzle_grid);
        movesText = findViewById(R.id.game_moves);
        timerText = findViewById(R.id.game_timer);
        statusText = findViewById(R.id.game_status);
        Button hintButton = findViewById(R.id.game_hint);
        Button backButton = findViewById(R.id.game_back_button);

        if (savedInstanceState == null) {
            difficulty = Math.max(0, Math.min(2, getIntent().getIntExtra(EXTRA_DIFFICULTY, 0)));
            size = difficulty + 3;
            moves = 0;
            board = makeScrambledBoard(size);
            startElapsedRealtime = SystemClock.elapsedRealtime();
        } else {
            difficulty = savedInstanceState.getInt(STATE_DIFFICULTY, 0);
            size = difficulty + 3;
            board = savedInstanceState.getIntArray(STATE_BOARD);
            if (board == null || board.length != size * size) board = makeScrambledBoard(size);
            moves = savedInstanceState.getInt(STATE_MOVES, 0);
            previousElapsedSeconds = savedInstanceState.getLong(STATE_ELAPSED, 0L);
            finished = savedInstanceState.getBoolean(STATE_FINISHED, false);
            startElapsedRealtime = SystemClock.elapsedRealtime();
        }

        findViewById(R.id.game_hint).setOnClickListener(view -> showHint());
        backButton.setOnClickListener(view -> finish());
        renderBoard();
        updateMoves();
        updateTimer();
        if (!finished) timerHandler.post(timerTick);
        else showSaveScoreDialog(calculateScore());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_DIFFICULTY, difficulty);
        outState.putIntArray(STATE_BOARD, board);
        outState.putInt(STATE_MOVES, moves);
        outState.putLong(STATE_ELAPSED, getElapsedSeconds());
        outState.putBoolean(STATE_FINISHED, finished);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        timerHandler.removeCallbacks(timerTick);
        super.onDestroy();
    }

    private int[] makeScrambledBoard(int dimension) {
        int[] tiles = new int[dimension * dimension];
        for (int i = 0; i < tiles.length - 1; i++) tiles[i] = i + 1;
        tiles[tiles.length - 1] = 0;
        Random random = new Random();
        int empty = tiles.length - 1;
        int previousEmpty = -1;
        for (int step = 0; step < dimension * dimension * 30; step++) {
            int[] neighbors = getNeighbors(empty, dimension);
            int selected;
            do {
                selected = neighbors[random.nextInt(neighbors.length)];
            } while (selected == previousEmpty && neighbors.length > 1);
            tiles[empty] = tiles[selected];
            tiles[selected] = 0;
            previousEmpty = empty;
            empty = selected;
        }
        if (isSolvedBoard(tiles)) return makeScrambledBoard(dimension);
        return tiles;
    }

    private boolean isSolvedBoard(int[] tiles) {
        for (int i = 0; i < tiles.length - 1; i++) if (tiles[i] != i + 1) return false;
        return tiles[tiles.length - 1] == 0;
    }

    private int[] getNeighbors(int index, int dimension) {
        int row = index / dimension;
        int column = index % dimension;
        int[] candidates = new int[4];
        int count = 0;
        if (row > 0) candidates[count++] = index - dimension;
        if (row < dimension - 1) candidates[count++] = index + dimension;
        if (column > 0) candidates[count++] = index - 1;
        if (column < dimension - 1) candidates[count++] = index + 1;
        int[] result = new int[count];
        System.arraycopy(candidates, 0, result, 0, count);
        return result;
    }

    private void renderBoard() {
        grid.removeAllViews();
        grid.setColumnCount(size);
        grid.setRowCount(size);
        int availableWidthDp = (int) (getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density) - 56;
        int cellSizeDp = Math.max(44, Math.min(88, availableWidthDp / size));
        int cellSizePx = (int) (cellSizeDp * getResources().getDisplayMetrics().density);
        int margin = size >= 5 ? 2 : 4;
        for (int index = 0; index < board.length; index++) {
            final int tileIndex = index;
            Button tile = new Button(this);
            int value = board[index];
            tile.setText(value == 0 ? "" : String.valueOf(value));
            tile.setTextSize(size >= 5 ? 18 : 22);
            tile.setGravity(Gravity.CENTER);
            tile.setMinWidth(0);
            tile.setMinimumWidth(0);
            tile.setMinHeight(0);
            tile.setMinimumHeight(0);
            tile.setPadding(0, 0, 0, 0);
            tile.setAllCaps(false);
            tile.setBackgroundTintList(ColorStateList.valueOf(value == 0
                    ? getColor(R.color.outline) : getColor(R.color.accent)));
            tile.setTextColor(getColor(R.color.white));
            tile.setEnabled(!finished && value != 0);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(index / size, 1, 1f), GridLayout.spec(index % size, 1, 1f));
            params.width = 0;
            params.height = cellSizePx;
            params.setMargins(margin, margin, margin, margin);
            tile.setLayoutParams(params);
            tile.setOnClickListener(view -> moveTile(tileIndex));
            grid.addView(tile);
        }
    }

    private void moveTile(int index) {
        int empty = findEmpty();
        if (!isNeighbor(index, empty)) return;
        board[empty] = board[index];
        board[index] = 0;
        moves++;
        statusText.setText("");
        updateMoves();
        renderBoard();
        if (isSolved()) finishGame();
    }

    private boolean isNeighbor(int first, int second) {
        int rowDistance = Math.abs(first / size - second / size);
        int columnDistance = Math.abs(first % size - second % size);
        return rowDistance + columnDistance == 1;
    }

    private int findEmpty() {
        for (int i = 0; i < board.length; i++) if (board[i] == 0) return i;
        return board.length - 1;
    }

    private void showHint() {
        int empty = findEmpty();
        int bestTile = -1;
        int bestDistance = totalManhattanDistance();
        for (int candidate : getNeighbors(empty, size)) {
            int value = board[candidate];
            board[empty] = value;
            board[candidate] = 0;
            int distance = totalManhattanDistance();
            board[candidate] = value;
            board[empty] = 0;
            if (distance < bestDistance) {
                bestDistance = distance;
                bestTile = candidate;
            }
        }
        if (bestTile < 0) bestTile = getNeighbors(empty, size)[0];
        statusText.setText(getString(R.string.hint_move_tile, board[bestTile]));
    }

    private int totalManhattanDistance() {
        int total = 0;
        for (int i = 0; i < board.length; i++) {
            int value = board[i];
            if (value == 0) continue;
            int goal = value - 1;
            total += Math.abs(i / size - goal / size) + Math.abs(i % size - goal % size);
        }
        return total;
    }

    private boolean isSolved() {
        for (int i = 0; i < board.length - 1; i++) if (board[i] != i + 1) return false;
        return board[board.length - 1] == 0;
    }

    private void updateMoves() {
        movesText.setText(getString(R.string.moves_label, moves));
    }

    private long getElapsedSeconds() {
        return previousElapsedSeconds + (finished ? 0 : (SystemClock.elapsedRealtime() - startElapsedRealtime) / 1000L);
    }

    private void updateTimer() {
        long seconds = getElapsedSeconds();
        timerText.setText(getString(R.string.timer_label, seconds / 60, seconds % 60));
    }

    private void finishGame() {
        previousElapsedSeconds = getElapsedSeconds();
        finished = true;
        timerHandler.removeCallbacks(timerTick);
        updateTimer();
        renderBoard();
        showSaveScoreDialog(calculateScore());
    }

    private int calculateScore() {
        return Math.max(0, size * 1000 - moves * 20 - (int) previousElapsedSeconds * 2);
    }

    private void showSaveScoreDialog(int result) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.game_finished_title)
                .setMessage(getString(R.string.game_finished_message, result, moves, previousElapsedSeconds))
                .setCancelable(false)
                .setPositiveButton(R.string.save_score, (dialog, which) -> {
                    String name = PlayerProfile.getName(this);
                    if (name.isEmpty()) name = getString(R.string.default_player_name);
                    new ScoreRepository(this).save(name, result, difficulty, ScoreRepository.GAME_SLIDING_PUZZLE);
                    startActivity(new Intent(this, ScoresActivity.class));
                    finish();
                })
                .setNegativeButton(R.string.back_to_home, (dialog, which) -> finish())
                .show();
    }
}
