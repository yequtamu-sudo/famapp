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
import android.view.MotionEvent;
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
    private static final String KEY_APP_NAME = "custom_app_name";
    private static final String KEY_PIN_CODE = "user_pin_code";
    private static final String KEY_PIN_ENABLED = "pin_lock_enabled";
    private static final String DEFAULT_APP_NAME = "Tamefamily";
    private static final String DEFAULT_PIN = "1234";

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

    private boolean isUnlocked = true;
    private boolean pendingUnlockPrompt = false;
    private String currentAppName = DEFAULT_APP_NAME;

    private TextView titleView;
    private TextView pinStatusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        currentAppName = prefs.getString(KEY_APP_NAME, DEFAULT_APP_NAME);
        if (currentAppName == null || currentAppName.trim().isEmpty()) {
            currentAppName = DEFAULT_APP_NAME;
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
        aboutLeftBtn.setBackground(createPillDrawable("#E0E7FF", "#3730A3", 3));
        aboutLeftBtn.setPadding(28, 12, 28, 12);

        RelativeLayout.LayoutParams aboutLeftParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
        );
        aboutLeftParams.addRule(RelativeLayout.ALIGN_PARENT_START);
        aboutLeftParams.addRule(RelativeLayout.CENTER_VERTICAL);
        topBar.addView(aboutLeftBtn, aboutLeftParams);

        aboutLeftBtn.setOnClickListener(v -> {
            if (!ensureUnlocked()) {
                return;
            }
            startActivity(new Intent(MainActivity.this, AboutMeActivity.class));
        });

        Button settingsPill = new Button(this);
        settingsPill.setText("Settings");
        settingsPill.setTextSize(13f);
        settingsPill.setTypeface(null, Typeface.BOLD);
        settingsPill.setTextColor(Color.parseColor("#0F172A"));
        settingsPill.setAllCaps(false);
        settingsPill.setBackground(createPillDrawable("#DBEAFE", "#1E3A8A", 3));
        settingsPill.setPadding(28, 12, 28, 12);

        RelativeLayout.LayoutParams settingsRightParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
        );
        settingsRightParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        settingsRightParams.addRule(RelativeLayout.CENTER_VERTICAL);
        topBar.addView(settingsPill, settingsRightParams);

        settingsPill.setOnClickListener(v -> {
            if (ensureUnlocked()) {
                showSettingsDialog();
            }
        });

        // Main Heading
        titleView = new TextView(this);
        titleView.setText(currentAppName);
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
        gallerySubView.setPadding(0, 8, 0, 22);
        root.addView(gallerySubView);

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
            catButton.setBackground(createPillDrawable(colorHex, colorHex, 0));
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

    private GradientDrawable createPillDrawable(String fillHex, String strokeHex, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(999f);
        drawable.setColor(Color.parseColor(fillHex));
        if (strokeWidth > 0) {
            drawable.setStroke(strokeWidth, Color.parseColor(strokeHex));
        }
        return drawable;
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

        final EditText pinInput = createRoundedPinInput("Enter PIN", false);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Unlock " + currentAppName)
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

    private void showSettingsDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final String storedPin = prefs.getString(KEY_PIN_CODE, DEFAULT_PIN);
        final boolean currentPinLock = prefs.getBoolean(KEY_PIN_ENABLED, false);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(44, 20, 44, 12);

        TextView appNameLabel = new TextView(this);
        appNameLabel.setText("App Name");
        appNameLabel.setTextSize(14f);
        appNameLabel.setTypeface(null, Typeface.BOLD);
        appNameLabel.setTextColor(Color.parseColor("#0F172A"));
        appNameLabel.setPadding(6, 0, 0, 8);
        container.addView(appNameLabel);

        final EditText appNameInput = new EditText(this);
        appNameInput.setText(currentAppName);
        appNameInput.setHint("Enter app name");
        appNameInput.setTextSize(16f);
        appNameInput.setTextColor(Color.parseColor("#0F172A"));
        appNameInput.setBackground(createPillDrawable("#FFFFFF", "#1565C0", 4));
        appNameInput.setPadding(32, 22, 32, 22);

        LinearLayout.LayoutParams appNameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        appNameParams.setMargins(0, 0, 0, 18);
        container.addView(appNameInput, appNameParams);

        // Label without "(Eye toggles visibility)"
        TextView pinHeaderLabel = new TextView(this);
        pinHeaderLabel.setText("Existing PIN -> New PIN");
        pinHeaderLabel.setTextSize(14f);
        pinHeaderLabel.setTypeface(null, Typeface.BOLD);
        pinHeaderLabel.setTextColor(Color.parseColor("#0F172A"));
        pinHeaderLabel.setPadding(6, 0, 0, 10);
        container.addView(pinHeaderLabel);

        LinearLayout pinRow = new LinearLayout(this);
        pinRow.setOrientation(LinearLayout.HORIZONTAL);
        pinRow.setGravity(Gravity.CENTER_VERTICAL);

        final EditText oldPinInput = createRoundedPinInput("Old PIN", true);
        LinearLayout.LayoutParams oldParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        oldParams.setMargins(0, 0, 10, 0);
        pinRow.addView(oldPinInput, oldParams);

        final EditText newPinInput = createRoundedPinInput("New PIN", true);
        LinearLayout.LayoutParams newParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        newParams.setMargins(10, 0, 0, 0);
        pinRow.addView(newPinInput, newParams);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.setMargins(0, 0, 0, 14);
        container.addView(pinRow, rowParams);

        Button lockToggleBtn = new Button(this);
        lockToggleBtn.setText(currentPinLock ? "Disable PIN Lock" : "Enable PIN Lock");
        lockToggleBtn.setAllCaps(false);
        lockToggleBtn.setTextColor(Color.parseColor("#0F172A"));
        lockToggleBtn.setBackground(createPillDrawable("#E2E8F0", "#64748B", 2));
        lockToggleBtn.setPadding(24, 14, 24, 14);
        container.addView(lockToggleBtn);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Settings")
                .setView(container)
                .setPositiveButton("SAVE", null)
                .setNegativeButton("CANCEL", null)
                .create();

        lockToggleBtn.setOnClickListener(v -> {
            boolean nextLockState = !prefs.getBoolean(KEY_PIN_ENABLED, false);
            prefs.edit().putBoolean(KEY_PIN_ENABLED, nextLockState).apply();
            isUnlocked = true;
            updatePinStatusLabel();
            lockToggleBtn.setText(nextLockState ? "Disable PIN Lock" : "Enable PIN Lock");
            Toast.makeText(
                    this,
                    nextLockState ? "PIN Lock enabled" : "PIN Lock disabled",
                    Toast.LENGTH_SHORT
            ).show();
        });

        dialog.setOnShowListener(d -> {
            Button saveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            saveBtn.setOnClickListener(v -> {
                String enteredAppName = appNameInput.getText().toString().trim();
                if (enteredAppName.isEmpty()) {
                    appNameInput.setError("App name cannot be empty");
                    return;
                }

                String oldPinEntered = oldPinInput.getText().toString().trim();
                String newPinEntered = newPinInput.getText().toString().trim();

                SharedPreferences.Editor editor = prefs.edit();
                editor.putString(KEY_APP_NAME, enteredAppName);

                if (!oldPinEntered.isEmpty() || !newPinEntered.isEmpty()) {
                    if (!oldPinEntered.equals(storedPin)) {
                        oldPinInput.setError("Old PIN does not match");
                        return;
                    }
                    if (newPinEntered.length() < 4 || newPinEntered.length() > 8 || !newPinEntered.matches("\\d+")) {
                        newPinInput.setError("Use 4 to 8 digits");
                        return;
                    }
                    editor.putString(KEY_PIN_CODE, newPinEntered);
                    editor.putBoolean(KEY_PIN_ENABLED, true);
                }

                editor.apply();
                currentAppName = enteredAppName;
                if (titleView != null) {
                    titleView.setText(currentAppName);
                }
                isUnlocked = true;
                updatePinStatusLabel();
                dialog.dismiss();
                Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
            });
        });

        dialog.show();
    }

    private EditText createRoundedPinInput(String hint, boolean withEyeToggle) {
        final EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setTextSize(14f);
        editText.setSingleLine(true);
        editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
        editText.setBackground(createPillDrawable("#FFFFFF", "#1565C0", 4));
        editText.setPadding(24, 18, 24, 18);

        if (withEyeToggle) {
            final boolean[] visible = {false};
            editText.setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.ic_menu_view, 0);
            editText.setCompoundDrawablePadding(8);

            editText.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    int drawableWidth = editText.getCompoundDrawables()[2] != null
                            ? editText.getCompoundDrawables()[2].getBounds().width()
                            : 0;
                    if (drawableWidth > 0 && event.getX() >= (editText.getWidth() - editText.getPaddingRight() - drawableWidth - 20)) {
                        visible[0] = !visible[0];
                        if (visible[0]) {
                            editText.setTransformationMethod(null);
                            editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_NORMAL);
                        } else {
                            editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
                            editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
                        }
                        editText.setSelection(editText.getText().length());
                        v.performClick();
                        return true;
                    }
                }
                return false;
            });
        }

        return editText;
    }
}