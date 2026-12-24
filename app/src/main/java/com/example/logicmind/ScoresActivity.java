package com.example.logicmind;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.PopupMenu;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

public class ScoresActivity extends AppCompatActivity {
    private LinearLayout list;
    private Spinner gameFilter;
    private Spinner difficultyFilter;
    private Spinner sortOrder;
    private ScoreRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_scores);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        list = findViewById(R.id.score_list);
        gameFilter = findViewById(R.id.score_game_filter);
        difficultyFilter = findViewById(R.id.score_difficulty_filter);
        sortOrder = findViewById(R.id.score_sort_order);
        repository = new ScoreRepository(this);
        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                renderScores();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        };
        gameFilter.setOnItemSelectedListener(listener);
        difficultyFilter.setOnItemSelectedListener(listener);
        sortOrder.setOnItemSelectedListener(listener);
        renderScores();

        Button back = findViewById(R.id.scores_back_button);
        back.setOnClickListener(view -> finish());
    }

    private void renderScores() {
        list.removeAllViews();
        String selectedGame = gameFilter.getSelectedItemPosition() == 1
                ? ScoreRepository.GAME_SLIDING_PUZZLE
                : gameFilter.getSelectedItemPosition() == 2 ? ScoreRepository.GAME_DAILY_CHALLENGE : null;
        int selectedDifficulty = difficultyFilter.getSelectedItemPosition() - 1;
        boolean sortByDate = sortOrder.getSelectedItemPosition() == 1;
        List<ScoreRepository.Entry> scores = repository.getEntries(selectedGame, selectedDifficulty, sortByDate, 10);

        if (scores.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.scores_empty);
            empty.setTextSize(16);
            list.addView(empty);
            return;
        }

        String player = PlayerProfile.getName(this);
        String[] levels = getResources().getStringArray(R.array.difficulties);
        for (int i = 0; i < scores.size(); i++) {
            ScoreRepository.Entry entry = scores.get(i);
            String level = entry.gameId.equals(ScoreRepository.GAME_DAILY_CHALLENGE)
                    ? getString(R.string.daily_challenge_title)
                    : levels[Math.max(0, Math.min(levels.length - 1, entry.difficulty))];
            String displayName = entry.name.equals(player) ? getString(R.string.score_you, entry.name) : entry.name;
            TextView row = new TextView(this);
            row.setText(getString(R.string.score_row, i + 1, displayName, entry.score, level, entry.date));
            row.setTextColor(getColor(R.color.ink));
            row.setTextSize(16);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 18, 0, 18);
            row.setOnClickListener(view -> showDetails(entry, level));
            row.setOnLongClickListener(view -> showContextMenu(row, entry));
            list.addView(row);
        }
    }

    private void showDetails(ScoreRepository.Entry entry, String level) {
        String game = entry.gameId.equals(ScoreRepository.GAME_DAILY_CHALLENGE)
                ? getString(R.string.daily_challenge_title) : getString(R.string.game_title);
        new AlertDialog.Builder(this)
                .setTitle(R.string.score_details_title)
                .setMessage(getString(R.string.score_details, entry.name, entry.score, game, level, entry.date))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private boolean showContextMenu(TextView anchor, ScoreRepository.Entry entry) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(R.string.view_score_details).setOnMenuItemClickListener(item -> {
            String level = entry.gameId.equals(ScoreRepository.GAME_DAILY_CHALLENGE)
                    ? getString(R.string.daily_challenge_title)
                    : getResources().getStringArray(R.array.difficulties)[Math.max(0, Math.min(2, entry.difficulty))];
            showDetails(entry, level);
            return true;
        });
        menu.getMenu().add(R.string.delete_score).setOnMenuItemClickListener(item -> {
            repository.delete(entry.id);
            renderScores();
            return true;
        });
        menu.show();
        return true;
    }
}
