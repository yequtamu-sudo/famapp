package com.example.myapplication;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AboutMeActivity extends AppCompatActivity {

    private static final String TELEGRAM_USERNAME = "yacobasoft";

    private static final String[] ROLES = {
            "Software Engineering Student @ WCU",
            "Database Administrator",
            "Web Developer",
            "App Developer",
            "Creator of Tamefamily Gallery"
    };

    private static final String[] ROLE_COLORS = {
            "#1565C0",
            "#6A1B9A",
            "#00838F",
            "#2E7D32",
            "#B45309"
    };

    private static final float RECT_RADIUS = 28f;
    private static final long ROLE_INTERVAL_MS = 2200L;

    private final Handler roleHandler = new Handler(Looper.getMainLooper());
    private int roleIndex = 0;
    private TextView roleBadgeView;

    private final Runnable roleRotator = new Runnable() {
        @Override
        public void run() {
            if (roleBadgeView != null && !isFinishing() && !isDestroyed()) {
                roleIndex = (roleIndex + 1) % ROLES.length;
                applyRoleStyle(roleIndex);
                roleHandler.postDelayed(this, ROLE_INTERVAL_MS);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        roleHandler.removeCallbacks(roleRotator);
        roleHandler.postDelayed(roleRotator, ROLE_INTERVAL_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        roleHandler.removeCallbacks(roleRotator);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        roleHandler.removeCallbacks(roleRotator);
    }

    private void buildUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#EEF2F6"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(40, 34, 40, 44);
        scrollView.addView(root);

        TextView headingView = new TextView(this);

        headingView.setTextSize(28f);
        headingView.setTypeface(null, Typeface.BOLD);
        headingView.setTextColor(Color.parseColor("#0F172A"));
        headingView.setGravity(Gravity.CENTER);
        root.addView(headingView);

        TextView nameView = new TextView(this);

        nameView.setTextSize(19f);
        nameView.setTypeface(null, Typeface.BOLD);
        nameView.setTextColor(Color.parseColor("#1E293B"));
        nameView.setGravity(Gravity.CENTER);
        nameView.setPadding(0, 8, 0, 4);
        root.addView(nameView);

        TextView uniView = new TextView(this);

        uniView.setTextSize(13f);
        uniView.setTypeface(null, Typeface.BOLD);
        uniView.setTextColor(Color.parseColor("#475569"));
        uniView.setGravity(Gravity.CENTER);
        uniView.setPadding(0, 0, 0, 18);
        root.addView(uniView);

        roleBadgeView = new TextView(this);
        roleBadgeView.setTextSize(14f);
        roleBadgeView.setTypeface(null, Typeface.BOLD);
        roleBadgeView.setTextColor(Color.WHITE);
        roleBadgeView.setGravity(Gravity.CENTER);
        roleBadgeView.setPadding(28, 20, 28, 20);
        applyRoleStyle(roleIndex);

        LinearLayout.LayoutParams roleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        roleParams.setMargins(0, 0, 0, 20);
        root.addView(roleBadgeView, roleParams);

        LinearLayout bioCard = new LinearLayout(this);
        bioCard.setOrientation(LinearLayout.VERTICAL);
        bioCard.setBackground(createRectDrawable("#1E293B", "#0F172A", 3, RECT_RADIUS));
        bioCard.setPadding(32, 26, 32, 28);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 18);
        root.addView(bioCard, cardParams);

        TextView bioTitle = new TextView(this);
        bioTitle.setText("Bio");
        bioTitle.setTextSize(16f);
        bioTitle.setTypeface(null, Typeface.BOLD);
        bioTitle.setTextColor(Color.parseColor("#93C5FD"));
        bioTitle.setPadding(0, 0, 0, 10);
        bioCard.addView(bioTitle);

        TextView bioBody = new TextView(this);
        bioBody.setText(
                "Hello, my name is Yaikob Tamrat/Jack and I am a Software Engineering student at Wachemo University, "
                        + "and I am more passionate about Database Administration + Web Dev + App Dev."
        );
        bioBody.setTextSize(15f);
        bioBody.setLineSpacing(6f, 1.18f);
        bioBody.setTextColor(Color.parseColor("#F8FAFC"));
        bioCard.addView(bioBody);

        Button telegramUsernameBtn = new Button(this);
        telegramUsernameBtn.setText("@" + TELEGRAM_USERNAME + "  ");
        telegramUsernameBtn.setTextSize(14f);
        telegramUsernameBtn.setTypeface(null, Typeface.BOLD);
        telegramUsernameBtn.setTextColor(Color.WHITE);
        telegramUsernameBtn.setAllCaps(false);
        telegramUsernameBtn.setBackground(createRectDrawable("#0284C7", "#0369A1", 2, RECT_RADIUS));
        telegramUsernameBtn.setPadding(28, 20, 28, 20);
        telegramUsernameBtn.setOnClickListener(v -> openTelegramProfile());

        LinearLayout.LayoutParams tgParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        tgParams.setMargins(0, 0, 0, 18);
        root.addView(telegramUsernameBtn, tgParams);

        Button backButton = new Button(this);
        backButton.setText("Back");
        backButton.setTextSize(15f);
        backButton.setTypeface(null, Typeface.BOLD);
        backButton.setTextColor(Color.WHITE);
        backButton.setAllCaps(false);
        backButton.setBackground(createRectDrawable("#0F172A", "#0F172A", 0, RECT_RADIUS));
        backButton.setPadding(32, 22, 32, 22);
        backButton.setOnClickListener(v -> finish());

        LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        root.addView(backButton, backParams);

        setContentView(scrollView);
    }

    private void openTelegramProfile() {
        Intent tgAppIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=" + TELEGRAM_USERNAME));
        try {
            startActivity(tgAppIntent);
        } catch (ActivityNotFoundException ex) {
            try {
                Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/" + TELEGRAM_USERNAME));
                startActivity(webIntent);
            } catch (ActivityNotFoundException ignored) {
                Toast.makeText(this, "Telegram @" + TELEGRAM_USERNAME, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void applyRoleStyle(int index) {
        String roleText = ROLES[index % ROLES.length];
        String colorHex = ROLE_COLORS[index % ROLE_COLORS.length];
        roleBadgeView.setText(roleText);
        roleBadgeView.setBackground(createRectDrawable(colorHex, colorHex, 0, RECT_RADIUS));
    }

    private GradientDrawable createRectDrawable(String fillHex, String strokeHex, int strokeWidth, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radius);
        drawable.setColor(Color.parseColor(fillHex));
        if (strokeWidth > 0) {
            drawable.setStroke(strokeWidth, Color.parseColor(strokeHex));
        }
        return drawable;
    }
}