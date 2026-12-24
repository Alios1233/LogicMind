package com.example.logicmind;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** F4: date-based daily puzzles, successful-challenge history, and reminders. */
public class DailyChallengeActivity extends AppCompatActivity {
    public static final String EXTRA_DATE = "challenge_date";
    private static final int NOTIFICATION_PERMISSION_REQUEST = 41;
    private TextView statusText;
    private TextView dateText;
    private EditText answerInput;
    private Button submitButton;
    private Switch reminderSwitch;
    private DailyChallengeRepository repository;
    private String selectedDateKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_daily_challenge);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        repository = new DailyChallengeRepository(this);
        dateText = findViewById(R.id.challenge_date);
        TextView questionText = findViewById(R.id.challenge_question);
        statusText = findViewById(R.id.challenge_status);
        answerInput = findViewById(R.id.challenge_answer);
        submitButton = findViewById(R.id.challenge_submit);
        reminderSwitch = findViewById(R.id.reminder_switch);
        Button historyButton = findViewById(R.id.challenge_history_button);
        Button backButton = findViewById(R.id.challenge_back_button);
        Button chooseDateButton = findViewById(R.id.select_challenge_date);

        selectedDateKey = getIntent().getStringExtra(EXTRA_DATE);
        if (selectedDateKey == null || selectedDateKey.isEmpty()) selectedDateKey = repository.getTodayKey();
        updateChallenge(questionText);
        chooseDateButton.setOnClickListener(view -> showDatePicker(questionText));

        reminderSwitch.setChecked(repository.isReminderEnabled());
        reminderSwitch.setOnCheckedChangeListener((button, enabled) -> {
            if (enabled && Build.VERSION.SDK_INT >= 33
                    && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                reminderSwitch.setChecked(false);
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION_REQUEST);
                return;
            }
            repository.setReminderEnabled(this, enabled);
            Toast.makeText(this, enabled ? R.string.reminder_enabled : R.string.reminder_disabled,
                    Toast.LENGTH_SHORT).show();
        });

        submitButton.setOnClickListener(view -> submitAnswer());
        historyButton.setOnClickListener(view -> startActivity(new Intent(this, ChallengeHistoryActivity.class)));
        backButton.setOnClickListener(view -> finish());
    }

    private void showDatePicker(TextView questionText) {
        Calendar initialDate = Calendar.getInstance();
        try {
            Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(selectedDateKey);
            if (parsed != null) initialDate.setTime(parsed);
        } catch (ParseException ignored) {
            // Fall back to today's date if an invalid key was passed from another screen.
        }
        DatePickerDialog dialog = new DatePickerDialog(this, (picker, year, month, day) -> {
            selectedDateKey = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month + 1, day);
            updateChallenge(questionText);
        }, initialDate.get(Calendar.YEAR), initialDate.get(Calendar.MONTH), initialDate.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void updateChallenge(TextView questionText) {
        Date parsed = null;
        try {
            parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(selectedDateKey);
        } catch (ParseException ignored) {
            selectedDateKey = repository.getTodayKey();
        }
        if (parsed == null) parsed = new Date();
        dateText.setText(new SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).format(parsed));
        questionText.setText(repository.getChallenge(selectedDateKey).question);
        answerInput.setText("");
        refreshCompletionState();
    }

    private void submitAnswer() {
        String answer = answerInput.getText().toString();
        if (answer.trim().isEmpty()) {
            answerInput.setError(getString(R.string.answer_required));
            return;
        }
        if (repository.isDateCompleted(selectedDateKey)) {
            refreshCompletionState();
            return;
        }
        if (repository.isCorrectAnswer(answer, selectedDateKey)) {
            repository.saveCompletion(selectedDateKey, true);
            String name = PlayerProfile.getName(this);
            if (name.isEmpty()) name = getString(R.string.default_player_name);
            new ScoreRepository(this).save(name, 100, -1, ScoreRepository.GAME_DAILY_CHALLENGE);
            Toast.makeText(this, R.string.correct_answer, Toast.LENGTH_SHORT).show();
            refreshCompletionState();
        } else {
            Toast.makeText(this, R.string.wrong_answer, Toast.LENGTH_SHORT).show();
            statusText.setText(R.string.challenge_try_again);
        }
    }

    private void refreshCompletionState() {
        if (!repository.isDateCompleted(selectedDateKey)) {
            statusText.setText(selectedDateKey.equals(repository.getTodayKey())
                    ? R.string.challenge_not_completed : R.string.challenge_not_completed_archive);
            submitButton.setEnabled(true);
            answerInput.setEnabled(true);
            return;
        }
        statusText.setText(repository.didSolveDate(selectedDateKey)
                ? R.string.challenge_solved : R.string.challenge_failed);
        submitButton.setEnabled(false);
        answerInput.setEnabled(false);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            reminderSwitch.setChecked(true);
        } else if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            Toast.makeText(this, R.string.notification_permission_needed, Toast.LENGTH_LONG).show();
        }
    }
}
