package com.example.logicmind;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.PopupMenu;
import android.widget.Toast;
import android.view.View;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        Button dailyChallenge = findViewById(R.id.open_daily_challenge);

        Spinner difficulty = findViewById(R.id.difficulty_spinner);
        Spinner gameChoice = findViewById(R.id.game_spinner);
        Spinner language = findViewById(R.id.language_spinner);
        String currentLanguage = AppCompatDelegate.getApplicationLocales().toLanguageTags();
        language.setSelection(currentLanguage.startsWith("en") ? 1 : 0);
        language.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                String tag = position == 1 ? "en" : "fr";
                if (!tag.equals(currentLanguage)) AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag));
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        EditText playerName = findViewById(R.id.player_name);
        Button saveName = findViewById(R.id.save_player_name);
        playerName.setText(PlayerProfile.getName(this));
        saveName.setOnClickListener(view -> savePlayerName(playerName));
        gameChoice.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                difficulty.setVisibility(position == 0 ? View.VISIBLE : View.GONE);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        dailyChallenge.setOnClickListener(view -> {
            if (savePlayerName(playerName)) startActivity(new Intent(this, DailyChallengeActivity.class));
        });

        Button play = findViewById(R.id.open_game);
        play.setOnClickListener(view -> {
            if (!savePlayerName(playerName)) return;
            if (gameChoice.getSelectedItemPosition() == 1) {
                startActivity(new Intent(this, DailyChallengeActivity.class));
                return;
            }
            if (gameChoice.getSelectedItemPosition() == 2) {
                startActivity(new Intent(this, LogicSequenceActivity.class));
                return;
            }
            Intent intent = new Intent(this, GameActivity.class);
            intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty.getSelectedItemPosition());
            startActivity(intent);
        });
        Button scores = findViewById(R.id.open_scores);
        scores.setOnClickListener(view -> startActivity(new Intent(this, ScoresActivity.class)));

        Button options = findViewById(R.id.home_options);
        options.setOnClickListener(view -> showOptions(options, gameChoice));
    }

    private boolean savePlayerName(EditText input) {
        String name = input.getText().toString().trim();
        if (name.isEmpty()) {
            input.setError(getString(R.string.player_name_required));
            return false;
        }
        PlayerProfile.saveName(this, name);
        Toast.makeText(this, R.string.player_name_saved, Toast.LENGTH_SHORT).show();
        return true;
    }

    private void showOptions(Button anchor, Spinner gameChoice) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(R.string.rules_menu).setOnMenuItemClickListener(item -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(R.string.rules_title)
                    .setMessage(getString(gameChoice.getSelectedItemPosition() == 1
                            ? R.string.daily_rules : R.string.puzzle_rules))
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return true;
        });
        menu.getMenu().add(R.string.options_reminders).setOnMenuItemClickListener(item -> {
            startActivity(new Intent(this, DailyChallengeActivity.class));
            return true;
        });
        menu.getMenu().add(R.string.open_scores).setOnMenuItemClickListener(item -> {
            startActivity(new Intent(this, ScoresActivity.class));
            return true;
        });
        menu.show();
    }
}
