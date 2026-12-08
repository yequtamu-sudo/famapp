package com.example.myapplication;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AboutMeActivity extends AppCompatActivity {

    private static final String[] ROLES_IN_ORDER = {
            "Database Administrator",
            "Web Developer",
            "App Developer"
    };

    private static final long VISIBLE_DURATION_MS = 1500L;
    private static final long BLANK_PAUSE_MS = 350L;

    private final Handler loopHandler = new Handler(Looper.getMainLooper());
    private TextView rotatingRoleView;
    private int currentRoleIndex = 0;
    private boolean showRoleNext = true;

    private final Runnable roleLoopRunnable = new Runnable() {
        @Override
        public void run() {
            if (rotatingRoleView == null || isFinishing() || isDestroyed()) {
                return;
            }

            if (showRoleNext) {
                rotatingRoleView.setText(ROLES_IN_ORDER[currentRoleIndex]);
                rotatingRoleView.setVisibility(View.VISIBLE);
                showRoleNext = false;
                loopHandler.postDelayed(this, VISIBLE_DURATION_MS);
            } else {
                rotatingRoleView.setVisibility(View.INVISIBLE);
                rotatingRoleView.setText("");
                currentRoleIndex = (currentRoleIndex + 1) % ROLES_IN_ORDER.length;
                showRoleNext = true;
                loopHandler.postDelayed(this, BLANK_PAUSE_MS);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
        heading.setPadding(0, 20, 0, 14);
        root.addView(heading);

        // Box where each role appears, disappears, moves to the next role, and loops
        LinearLayout roleBannerBox = new LinearLayout(this);
        roleBannerBox.setOrientation(LinearLayout.VERTICAL);
        roleBannerBox.setGravity(Gravity.CENTER);
        roleBannerBox.setMinimumHeight(130);
        roleBannerBox.setBackgroundColor(Color.parseColor("#DBEAFE"));
        roleBannerBox.setPadding(24, 24, 24, 24);

        LinearLayout.LayoutParams bannerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        bannerParams.setMargins(0, 0, 0, 20);
        root.addView(roleBannerBox, bannerParams);

        rotatingRoleView = new TextView(this);
        rotatingRoleView.setTextSize(20f);
        rotatingRoleView.setTypeface(null, Typeface.BOLD);
        rotatingRoleView.setTextColor(Color.parseColor("#1565C0"));
        rotatingRoleView.setGravity(Gravity.CENTER);
        roleBannerBox.addView(rotatingRoleView);

        TextView noteView = new TextView(this);
        noteView.setText(
                "Note: I work as a Database Administrator, Web Developer, and App Developer at different times depending on the task, project phase, or study/work schedule."
        );
        noteView.setTextSize(15f);
        noteView.setTextColor(Color.parseColor("#1E293B"));
        noteView.setLineSpacing(8f, 1.15f);
        noteView.setBackgroundColor(Color.WHITE);
        noteView.setPadding(28, 28, 28, 28);
        root.addView(noteView);

        setContentView(scrollView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        currentRoleIndex = 0;
        showRoleNext = true;
        loopHandler.removeCallbacks(roleLoopRunnable);
        loopHandler.post(roleLoopRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        loopHandler.removeCallbacks(roleLoopRunnable);
    }
}