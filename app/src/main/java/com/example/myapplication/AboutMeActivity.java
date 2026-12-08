package com.example.myapplication;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AboutMeActivity extends AppCompatActivity {

    public static final String EXTRA_CURRENT_ROLE = "extra_current_role";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String currentRole = getIntent().getStringExtra(EXTRA_CURRENT_ROLE);
        if (currentRole == null || currentRole.trim().isEmpty()) {
            currentRole = "App Developer";
        }

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#F1F5F9"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 48);
        scrollView.addView(root);

        Button backBtn = new Button(this);
        backBtn.setText("Back");
        backBtn.setAllCaps(false);
        backBtn.setOnClickListener(v -> finish());
        root.addView(backBtn);

        TextView heading = new TextView(this);
        heading.setText("About Me");
        heading.setTextSize(26f);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(Color.parseColor("#0F172A"));
        heading.setPadding(0, 20, 0, 12);
        root.addView(heading);

        // All three roles on the SAME line
        TextView sameLineRoles = new TextView(this);
        sameLineRoles.setText("Database Administrator • Web Developer • App Developer");
        sameLineRoles.setTextSize(14f);
        sameLineRoles.setTypeface(null, Typeface.BOLD);
        sameLineRoles.setTextColor(Color.parseColor("#1565C0"));
        sameLineRoles.setGravity(Gravity.CENTER);
        sameLineRoles.setBackgroundColor(Color.parseColor("#DBEAFE"));
        sameLineRoles.setPadding(20, 20, 20, 20);
        LinearLayout.LayoutParams roleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        roleParams.setMargins(0, 4, 0, 20);
        root.addView(sameLineRoles, roleParams);

        // Note explaining working in each role at different times
        TextView noteView = new TextView(this);
        noteView.setText(
                "Note: I work across Database Administration, Web Development, and App Development at different times depending on the task, project phase, or study/work schedule—while keeping all three roles represented together here.\n\n"
                        + "Currently Selected Role: " + currentRole
        );
        noteView.setTextSize(15f);
        noteView.setTextColor(Color.parseColor("#1E293B"));
        noteView.setLineSpacing(8f, 1.15f);
        noteView.setBackgroundColor(Color.WHITE);
        noteView.setPadding(28, 28, 28, 28);
        root.addView(noteView);

        setContentView(scrollView);
    }
}