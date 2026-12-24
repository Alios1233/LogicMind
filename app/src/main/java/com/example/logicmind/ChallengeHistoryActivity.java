package com.example.logicmind;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChallengeHistoryActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_challenge_history);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        LinearLayout list = findViewById(R.id.history_list);
        List<DailyChallengeRepository.HistoryEntry> entries = new DailyChallengeRepository(this).getHistory();
        if (entries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.history_empty);
            empty.setTextSize(16);
            list.addView(empty);
        } else {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            SimpleDateFormat displayFormat = new SimpleDateFormat("d MMMM yyyy", Locale.FRENCH);
            for (DailyChallengeRepository.HistoryEntry entry : entries) {
                String rawDate = entry.date;
                String date;
                try {
                    Date parsed = inputFormat.parse(rawDate);
                    date = parsed != null ? displayFormat.format(parsed) : rawDate;
                } catch (ParseException exception) {
                    date = rawDate;
                }
                TextView row = new TextView(this);
                row.setText(getString(R.string.history_entry, date,
                        entry.question, getString(entry.solved ? R.string.history_solved : R.string.history_failed)));
                row.setTextSize(16);
                row.setPadding(0, 20, 0, 20);
                row.setOnClickListener(view -> {
                    Intent intent = new Intent(this, DailyChallengeActivity.class);
                    intent.putExtra(DailyChallengeActivity.EXTRA_DATE, rawDate);
                    startActivity(intent);
                });
                list.addView(row);
            }
        }

        Button back = findViewById(R.id.history_back_button);
        back.setOnClickListener(view -> finish());
    }
}
