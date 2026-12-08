package com.example.myapplication;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "tamefamily_prefs";
    private static final String KEY_ROLE_INDEX = "selected_role_index";
    private static final String KEY_PIN_CODE = "user_pin_code";
    private static final String KEY_PIN_ENABLED = "pin_lock_enabled";
    private static final String DEFAULT_PIN = "1234";

    private static final String[] ROLES = {
            "Database Administrator",
            "Web Developer",
            "App Developer"
    };

    private static final String[] CATEGORIES = {
            "Mom & Dad",
            "Brotherhood",
            "Relatives",
            "Friends",
            "Special Events"
    };

    private static final int[] CATEGORY_COUNTS = {5, 0, 5, 5, 8};

    private static final String[] CATEGORY_COLORS = {
            "#1565C0",
            "#2E7D32",
            "#6A1B9A",
            "#00838F",
            "#AD1457"
    };

    private int currentRoleIndex = 0;
    private boolean isUnlocked = true;
    private boolean pendingUnlockPrompt = false;

    private TextView roleSubtitleView;
    private TextView pinStatusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        try {
            currentRoleIndex = prefs.getInt(KEY_ROLE_INDEX, 0);
        } catch (ClassCastException e) {
            currentRoleIndex = 0;
        }
        if (currentRoleIndex < 0 || currentRoleIndex >= ROLES.length) {
            currentRoleIndex = 0;
        }

        boolean pinEnabled = false;
        try {
            pinEnabled = prefs.getBoolean(KEY_PIN_ENABLED, false);
        } catch (ClassCastException e) {
            pinEnabled = false;
        }

        isUnlocked = !pinEnabled;
        pendingUnlockPrompt = pinEnabled && !isUnlocked;

        buildUi();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && pendingUnlockPrompt && !isUnlocked && !isFinishing() && !isDestroyed()) {
            pendingUnlockPrompt = false;
            showUnlockPinDialog();
        }
    }

    private void buildUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#F1F5F9"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(44, 36, 44, 48);
        scrollView.addView(root);

        // Top bar: "About Me" on the LEFT corner, "Settings" on the RIGHT corner
        RelativeLayout topBar = new RelativeLayout(this);
        LinearLayout.LayoutParams topBarParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        topBarParams.setMargins(0, 0, 0, 14);
        root.addView(topBar, topBarParams);

        Button aboutLeftBtn = new Button(this);
        aboutLeftBtn.setText("About Me");
        aboutLeftBtn.setTextSize(13f);
        aboutLeftBtn.setTypeface(null, Typeface.BOLD);
        aboutLeftBtn.setTextColor(Color.parseColor("#0F172A"));
        aboutLeftBtn.setAllCaps(false);
        aboutLeftBtn.setBackground(createHeaderPillDrawable("#E0E7FF", "#3730A3"));
        aboutLeftBtn.setPadding(28, 12, 28, 12);

        RelativeLayout.LayoutParams aboutLeftParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
        );
        aboutLeftParams.addRule(RelativeLayout.ALIGN_PARENT_START);
        topBar.addView(aboutLeftBtn, aboutLeftParams);

        aboutLeftBtn.setOnClickListener(v -> {
            if (!ensureUnlocked()) {
                return;
            }
            Intent intent = new Intent(MainActivity.this, AboutMeActivity.class);
            intent.putExtra(AboutMeActivity.EXTRA_CURRENT_ROLE, ROLES[currentRoleIndex]);
            startActivity(intent);
        });

        Button settingsPill = new Button(this);
        settingsPill.setText("Settings");
        settingsPill.setTextSize(13f);
        settingsPill.setTypeface(null, Typeface.BOLD);
        settingsPill.setTextColor(Color.parseColor("#0F172A"));
        settingsPill.setAllCaps(false);
        settingsPill.setBackground(createHeaderPillDrawable("#DBEAFE", "#1E3A8A"));
        settingsPill.setPadding(28, 12, 28, 12);

        RelativeLayout.LayoutParams settingsRightParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
        );
        settingsRightParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        topBar.addView(settingsPill, settingsRightParams);

        settingsPill.setOnClickListener(v -> {
            if (ensureUnlocked()) {
                showPinSettingsDialog();
            }
        });

        // Main Heading
        TextView titleView = new TextView(this);
        titleView.setText("Tamefamily");
        titleView.setTextSize(28f);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(Color.parseColor("#0F172A"));
        titleView.setGravity(Gravity.CENTER);
        root.addView(titleView);

        // Gallery Subtitle
        TextView gallerySubView = new TextView(this);
        gallerySubView.setText("Family & Friends Photo Gallery");
        gallerySubView.setTextSize(15f);
        gallerySubView.setTextColor(Color.parseColor("#334155"));
        gallerySubView.setGravity(Gravity.CENTER);
        gallerySubView.setPadding(0, 8, 0, 10);
        root.addView(gallerySubView);

        // Active Role Subtitle (tap to cycle role)
        roleSubtitleView = new TextView(this);
        roleSubtitleView.setText("Role: " + ROLES[currentRoleIndex] + " (Tap to switch)");
        roleSubtitleView.setTextSize(13f);
        roleSubtitleView.setTypeface(null, Typeface.BOLD);
        roleSubtitleView.setTextColor(Color.parseColor("#1D4ED8"));
        roleSubtitleView.setGravity(Gravity.CENTER);
        roleSubtitleView.setPadding(0, 0, 0, 20);
        roleSubtitleView.setOnClickListener(v -> cycleRole());
        root.addView(roleSubtitleView);

        // Category Pills
        for (int i = 0; i < CATEGORIES.length; i++) {
            final String categoryName = CATEGORIES[i];
            final int count = CATEGORY_COUNTS[i];
            final String colorHex = CATEGORY_COLORS[i];

            Button catButton = new Button(this);
            catButton.setText(categoryName + " (" + count + ")");
            catButton.setTextSize(16f);
            catButton.setTypeface(null, Typeface.BOLD);
            catButton.setTextColor(Color.WHITE);
            catButton.setAllCaps(false);
            catButton.setBackground(createCategoryPillDrawable(colorHex));
            catButton.setPadding(32, 32, 32, 32);

            LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            btnParams.setMargins(0, 0, 0, 20);
            root.addView(catButton, btnParams);

            catButton.setOnClickListener(v -> {
                if (!ensureUnlocked()) {
                    return;
                }
                Intent intent = new Intent(MainActivity.this, GalleryActivity.class);
                intent.putExtra(GalleryActivity.EXTRA_CATEGORY, categoryName);
                intent.putExtra(GalleryActivity.EXTRA_INITIAL_COUNT, count);
                intent.putExtra(GalleryActivity.EXTRA_ACTIVE_ROLE, ROLES[currentRoleIndex]);
                startActivity(intent);
            });
        }

        // PIN Status Footer
        pinStatusView = new TextView(this);
        pinStatusView.setTextSize(12f);
        pinStatusView.setTextColor(Color.parseColor("#475569"));
        pinStatusView.setGravity(Gravity.CENTER);
        pinStatusView.setPadding(0, 8, 0, 0);
        updatePinStatusLabel();
        root.addView(pinStatusView);

        setContentView(scrollView);
    }

    private GradientDrawable createHeaderPillDrawable(String fillHex, String strokeHex) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(999f);
        drawable.setColor(Color.parseColor(fillHex));
        drawable.setStroke(3, Color.parseColor(strokeHex));
        return drawable;
    }

    private GradientDrawable createCategoryPillDrawable(String hexColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(999f);
        drawable.setColor(Color.parseColor(hexColor));
        return drawable;
    }

    private void cycleRole() {
        currentRoleIndex = (currentRoleIndex + 1) % ROLES.length;
        roleSubtitleView.setText("Role: " + ROLES[currentRoleIndex] + " (Tap to switch)");

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putInt(KEY_ROLE_INDEX, currentRoleIndex).apply();

        Toast.makeText(this, "Role: " + ROLES[currentRoleIndex], Toast.LENGTH_SHORT).show();
    }

    private boolean ensureUnlocked() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean pinEnabled = prefs.getBoolean(KEY_PIN_ENABLED, false);
        if (pinEnabled && !isUnlocked) {
            showUnlockPinDialog();
            return false;
        }
        return true;
    }

    private void updatePinStatusLabel() {
        if (pinStatusView == null) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean pinEnabled = prefs.getBoolean(KEY_PIN_ENABLED, false);
        String currentPin = prefs.getString(KEY_PIN_CODE, DEFAULT_PIN);
        pinStatusView.setText(pinEnabled
                ? "PIN Lock: ENABLED"
                : "PIN Lock: OFF (Default PIN: " + currentPin + ")");
    }

    private void showUnlockPinDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final String savedPin = prefs.getString(KEY_PIN_CODE, DEFAULT_PIN);

        final EditText pinInput = createPinEditText("Enter PIN");

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Unlock Tamefamily")
                .setMessage("Enter your PIN to continue.")
                .setView(pinInput)
                .setCancelable(false)
                .setPositiveButton("Unlock", null)
                .setNegativeButton("Reset Default", (d, which) -> {
                    prefs.edit().putString(KEY_PIN_CODE, DEFAULT_PIN).apply();
                    isUnlocked = true;
                    updatePinStatusLabel();
                    Toast.makeText(this, "PIN reset to " + DEFAULT_PIN, Toast.LENGTH_SHORT).show();
                })
                .create();

        dialog.setOnShowListener(d -> {
            Button unlockBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            unlockBtn.setOnClickListener(v -> {
                String entered = pinInput.getText().toString().trim();
                if (entered.equals(savedPin)) {
                    isUnlocked = true;
                    updatePinStatusLabel();
                    dialog.dismiss();
                    Toast.makeText(this, "Unlocked", Toast.LENGTH_SHORT).show();
                } else {
                    pinInput.setError("Incorrect PIN");
                }
            });
        });

        dialog.show();
    }

    private void showPinSettingsDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final String storedPin = prefs.getString(KEY_PIN_CODE, DEFAULT_PIN);
        final boolean currentPinLock = prefs.getBoolean(KEY_PIN_ENABLED, false);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(48, 24, 48, 12);

        final EditText oldPinInput = createPinEditText("Old PIN (current: " + storedPin + ")");
        final EditText newPinInput = createPinEditText("New PIN (4-8 digits)");
        final EditText confirmPinInput = createPinEditText("Confirm New PIN");

        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        fieldParams.setMargins(0, 0, 0, 16);

        container.addView(oldPinInput, fieldParams);
        container.addView(newPinInput, fieldParams);
        container.addView(confirmPinInput, fieldParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("PIN Settings")
                .setMessage("Verify Old PIN to set a New PIN, or toggle PIN Lock.")
                .setView(container)
                .setPositiveButton("Save New PIN", null)
                .setNeutralButton(currentPinLock ? "Disable PIN Lock" : "Enable PIN Lock", (d, which) -> {
                    boolean nextLockState = !currentPinLock;
                    prefs.edit().putBoolean(KEY_PIN_ENABLED, nextLockState).apply();
                    isUnlocked = true;
                    updatePinStatusLabel();
                    Toast.makeText(
                            this,
                            nextLockState ? "PIN Lock enabled" : "PIN Lock disabled",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button saveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            saveBtn.setOnClickListener(v -> {
                String oldPinEntered = oldPinInput.getText().toString().trim();
                String newPinEntered = newPinInput.getText().toString().trim();
                String confirmPinEntered = confirmPinInput.getText().toString().trim();

                if (!oldPinEntered.equals(storedPin)) {
                    oldPinInput.setError("Old PIN does not match");
                    return;
                }
                if (newPinEntered.length() < 4 || newPinEntered.length() > 8 || !newPinEntered.matches("\\d+")) {
                    newPinInput.setError("Use 4 to 8 digits");
                    return;
                }
                if (!newPinEntered.equals(confirmPinEntered)) {
                    confirmPinInput.setError("New PINs do not match");
                    return;
                }

                prefs.edit()
                        .putString(KEY_PIN_CODE, newPinEntered)
                        .putBoolean(KEY_PIN_ENABLED, true)
                        .apply();
                isUnlocked = true;
                updatePinStatusLabel();
                dialog.dismiss();
                Toast.makeText(this, "New PIN saved and PIN Lock enabled", Toast.LENGTH_SHORT).show();
            });
        });

        dialog.show();
    }

    private EditText createPinEditText(String hint) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
        return editText;
    }
}