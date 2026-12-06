package com.example.logicmind;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

/** A short number-pattern puzzle as a second standalone logic game. */
public class LogicSequenceActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        page.setPadding(pad, pad, pad, pad);
        page.setBackgroundColor(getColor(R.color.surface_background));

        TextView title = new TextView(this);
        title.setText(R.string.sequence_title);
        title.setTextSize(26);
        title.setTextColor(getColor(R.color.ink));
        title.setGravity(Gravity.CENTER);
        page.addView(title);

        TextView question = new TextView(this);
        question.setText(getString(R.string.sequence_question) + "\n\n" + getString(R.string.sequence_hint));
        question.setTextSize(20);
        question.setGravity(Gravity.CENTER);
        question.setPadding(0, pad, 0, pad);
        page.addView(question);

        EditText answer = new EditText(this);
        answer.setHint(R.string.sequence_answer_hint);
        answer.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        answer.setGravity(Gravity.CENTER);
        page.addView(answer);

        TextView result = new TextView(this);
        result.setGravity(Gravity.CENTER);
        result.setPadding(0, pad / 2, 0, pad / 2);
        page.addView(result);

        Button check = new Button(this);
        check.setText(R.string.sequence_check);
        check.setOnClickListener(v -> result.setText("32".equals(answer.getText().toString().trim())
                ? R.string.sequence_correct : R.string.sequence_wrong));
        page.addView(check);

        Button back = new Button(this);
        back.setText(R.string.back_home);
        back.setOnClickListener(v -> finish());
        page.addView(back);
        setContentView(page);
    }
}
