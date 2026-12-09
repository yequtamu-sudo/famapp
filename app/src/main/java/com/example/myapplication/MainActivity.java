package com.example.myapplication;

import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "tamefamily_prefs";
    private static final String KEY_APP_NAME = "custom_app_name";
    private static final String KEY_PIN_CODE = "user_pin_code";
    private static final String KEY_PIN_ENABLED = "pin_lock_enabled";
    private static final String DEFAULT_APP_NAME = "Tamefamily";
    private static final String DEFAULT_PIN = "1234";
    private static final int MAX_ATTEMPTS = 3;
    private static final int REQUEST_DEVICE_CREDENTIAL_FOR_PIN_RESET = 2041;
    private static final float RECT_RADIUS = 28f;

    private static final String[] CATEGORIES = {
            "Mom & Dad",
            "Brotherhood",
            "Relatives",
            "Friends",
            "Special Events"
    };

    private static final String[] CATEGORY_COLORS = {
            "#1565C0",
            "#2E7D32",
            "#6A1B9A",
            "#00838F",
            "#AD1457"
    };

    private boolean isUnlocked = true;
    private boolean pendingUnlockPrompt = false;
    private boolean keepPinEnabledAfterReset = true;
    private String currentAppName = DEFAULT_APP_NAME;
    private int failedPinAttempts = 0;

    private TextView titleView;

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
    protected void onResume() {
        super.onResume();
        if (titleView != null) {
            buildUi();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && pendingUnlockPrompt && !isUnlocked && !isFinishing() && !isDestroyed()) {
            pendingUnlockPrompt = false;
            showUnlockPinDialog();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_DEVICE_CREDENTIAL_FOR_PIN_RESET) {
            if (resultCode == RESULT_OK) {
                showResetPinAfterScreenLockDialog(keepPinEnabledAfterReset);
            } else {
                isUnlocked = false;
                Toast.makeText(
                        this,
                        "Screen lock verification cancelled. PIN was not reset.",
                        Toast.LENGTH_SHORT
                ).show();
                showUnlockPinDialog();
            }
        }
    }

    private void buildUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#EEF2F6"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(40, 34, 40, 44);
        scrollView.addView(root);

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
        aboutLeftBtn.setBackground(createRectDrawable("#DBEAFE", "#1E40AF", 2, RECT_RADIUS));
        aboutLeftBtn.setPadding(26, 12, 26, 12);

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

        Button settingsBtn = new Button(this);
        settingsBtn.setText("Settings");
        settingsBtn.setTextSize(13f);
        settingsBtn.setTypeface(null, Typeface.BOLD);
        settingsBtn.setTextColor(Color.parseColor("#0F172A"));
        settingsBtn.setAllCaps(false);
        settingsBtn.setBackground(createRectDrawable("#E2E8F0", "#334155", 2, RECT_RADIUS));
        settingsBtn.setPadding(26, 12, 26, 12);

        RelativeLayout.LayoutParams settingsRightParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
        );
        settingsRightParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        settingsRightParams.addRule(RelativeLayout.CENTER_VERTICAL);
        topBar.addView(settingsBtn, settingsRightParams);

        settingsBtn.setOnClickListener(v -> {
            if (ensureUnlocked()) {
                showSettingsMenuDialog();
            }
        });

        titleView = new TextView(this);
        titleView.setText(currentAppName);
        titleView.setTextSize(28f);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(Color.parseColor("#0F172A"));
        titleView.setGravity(Gravity.CENTER);
        root.addView(titleView);

        TextView gallerySubView = new TextView(this);
        gallerySubView.setText("Family & Friends Photo Gallery");
        gallerySubView.setTextSize(15f);
        gallerySubView.setTextColor(Color.parseColor("#334155"));
        gallerySubView.setGravity(Gravity.CENTER);
        gallerySubView.setPadding(0, 8, 0, 22);
        root.addView(gallerySubView);

        for (int i = 0; i < CATEGORIES.length; i++) {
            final String categoryName = CATEGORIES[i];
            final int photoCount = countStoredPhotosForCategory(categoryName);
            final String colorHex = CATEGORY_COLORS[i];

            Button catButton = new Button(this);
            String label = photoCount > 0 ? categoryName + " (" + photoCount + ")" : categoryName;
            catButton.setText(label);
            catButton.setTextSize(16f);
            catButton.setTypeface(null, Typeface.BOLD);
            catButton.setTextColor(Color.WHITE);
            catButton.setAllCaps(false);
            catButton.setBackground(createRectDrawable(colorHex, colorHex, 0, RECT_RADIUS));
            catButton.setPadding(30, 30, 30, 30);

            LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            btnParams.setMargins(0, 0, 0, 18);
            root.addView(catButton, btnParams);

            catButton.setOnClickListener(v -> {
                if (!ensureUnlocked()) {
                    return;
                }
                Intent intent = new Intent(MainActivity.this, GalleryActivity.class);
                intent.putExtra(GalleryActivity.EXTRA_CATEGORY, categoryName);
                intent.putExtra(GalleryActivity.EXTRA_INITIAL_COUNT, photoCount);
                startActivity(intent);
            });
        }

        setContentView(scrollView);
    }

    private int countStoredPhotosForCategory(String categoryName) {
        int count = 0;
        String normalizedCategory = categoryName.toLowerCase(Locale.ROOT);

        File categoryDir = new File(new File(getFilesDir(), "gallery_photos"), categoryName);
        if (categoryDir.exists() && categoryDir.isDirectory()) {
            File[] subFiles = categoryDir.listFiles();
            if (subFiles != null) {
                for (File f : subFiles) {
                    if (f != null && f.isFile()) {
                        count++;
                    }
                }
            }
        }

        File rootPhotosDir = new File(getFilesDir(), "gallery_photos");
        if (rootPhotosDir.exists() && rootPhotosDir.isDirectory()) {
            File[] files = rootPhotosDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f != null && f.isFile()) {
                        String lowerName = f.getName().toLowerCase(Locale.ROOT);
                        if (lowerName.startsWith(normalizedCategory + "_") || lowerName.contains(normalizedCategory)) {
                            count++;
                        }
                    }
                }
            }
        }

        return count;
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

    private boolean ensureUnlocked() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean pinEnabled = prefs.getBoolean(KEY_PIN_ENABLED, false);
        if (pinEnabled && !isUnlocked) {
            showUnlockPinDialog();
            return false;
        }
        return true;
    }

    private void showUnlockPinDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final String savedPin = prefs.getString(KEY_PIN_CODE, DEFAULT_PIN);
        final EditText pinInput = createRoundedPinInput("Enter PIN", true);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(createRectDrawable("#1E293B", "#0F172A", 2, RECT_RADIUS));
        box.setPadding(32, 24, 32, 20);
        box.addView(pinInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Unlock " + currentAppName)
                .setMessage("Enter your PIN to continue.")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("Unlock", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button unlockBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            unlockBtn.setOnClickListener(v -> {
                String entered = pinInput.getText().toString().trim();
                if (entered.equals(savedPin)) {
                    failedPinAttempts = 0;
                    isUnlocked = true;
                    dialog.dismiss();
                    Toast.makeText(this, "Unlocked", Toast.LENGTH_SHORT).show();
                } else {
                    failedPinAttempts++;
                    int remaining = MAX_ATTEMPTS - failedPinAttempts;
                    pinInput.setText("");
                    if (failedPinAttempts < MAX_ATTEMPTS) {
                        pinInput.setError("Incorrect PIN (" + remaining + " tries left)");
                    } else {
                        failedPinAttempts = 0;
                        dialog.dismiss();
                        launchScreenLockForPinReset(true);
                    }
                }
            });
        });
        dialog.show();
    }

    private void showSettingsMenuDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        LinearLayout menuBox = new LinearLayout(this);
        menuBox.setOrientation(LinearLayout.VERTICAL);
        menuBox.setBackground(createRectDrawable("#1E293B", "#0F172A", 2, RECT_RADIUS));
        menuBox.setPadding(36, 26, 36, 22);

        Button appNameBtn = new Button(this);
        appNameBtn.setText("App Name");
        appNameBtn.setTextSize(16f);
        appNameBtn.setTypeface(null, Typeface.BOLD);
        appNameBtn.setAllCaps(false);
        appNameBtn.setTextColor(Color.WHITE);
        appNameBtn.setBackground(createRectDrawable("#1565C0", "#1D4ED8", 2, RECT_RADIUS));
        appNameBtn.setPadding(30, 24, 30, 24);

        LinearLayout.LayoutParams firstBtnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        firstBtnParams.setMargins(0, 0, 0, 16);
        menuBox.addView(appNameBtn, firstBtnParams);

        Button pinSettingBtn = new Button(this);
        pinSettingBtn.setText("PIN Setting");
        pinSettingBtn.setTextSize(16f);
        pinSettingBtn.setTypeface(null, Typeface.BOLD);
        pinSettingBtn.setAllCaps(false);
        pinSettingBtn.setTextColor(Color.WHITE);
        pinSettingBtn.setBackground(createRectDrawable("#6A1B9A", "#7E22CE", 2, RECT_RADIUS));
        pinSettingBtn.setPadding(30, 24, 30, 24);
        menuBox.addView(pinSettingBtn);

        AlertDialog menuDialog = new AlertDialog.Builder(this)
                .setTitle("Settings")
                .setView(menuBox)
                .setNegativeButton("CANCEL", null)
                .create();

        appNameBtn.setOnClickListener(v -> {
            menuDialog.dismiss();
            showAppNameBoxDialog();
        });
        pinSettingBtn.setOnClickListener(v -> {
            menuDialog.dismiss();
            showPinSettingBoxDialog();
        });
        menuDialog.show();
    }

    private void showAppNameBoxDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(createRectDrawable("#0F172A", "#1E3A8A", 2, RECT_RADIUS));
        box.setPadding(36, 26, 36, 20);

        final EditText appNameInput = new EditText(this);
        appNameInput.setText(currentAppName);
        appNameInput.setHint("Enter app name");
        appNameInput.setHintTextColor(Color.parseColor("#94A3B8"));
        appNameInput.setTextSize(16f);
        appNameInput.setTextColor(Color.WHITE);
        appNameInput.setBackground(createRectDrawable("#1E293B", "#38BDF8", 3, RECT_RADIUS));
        appNameInput.setPadding(28, 20, 28, 20);
        box.addView(appNameInput);

        new AlertDialog.Builder(this)
                .setTitle("App Name")
                .setView(box)
                .setPositiveButton("SAVE", (d, which) -> {
                    String enteredName = appNameInput.getText().toString().trim();
                    if (enteredName.isEmpty()) {
                        appNameInput.setError("App name cannot be empty");
                        Toast.makeText(this, "App name cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.edit().putString(KEY_APP_NAME, enteredName).apply();
                    currentAppName = enteredName;
                    if (titleView != null) {
                        titleView.setText(currentAppName);
                    }
                    Toast.makeText(this, "App name updated", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void showPinSettingBoxDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final String storedPin = prefs.getString(KEY_PIN_CODE, DEFAULT_PIN);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackground(createRectDrawable("#0F172A", "#6A1B9A", 2, RECT_RADIUS));
        container.setPadding(36, 24, 36, 20);

        LinearLayout pinRow = new LinearLayout(this);
        pinRow.setOrientation(LinearLayout.HORIZONTAL);
        pinRow.setGravity(Gravity.CENTER_VERTICAL);

        final EditText oldPinInput = createRoundedPinInput("Old PIN", true);
        LinearLayout.LayoutParams oldParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        oldParams.setMargins(0, 0, 10, 0);
        pinRow.addView(oldPinInput, oldParams);

        final EditText newPinInput = createRoundedPinInput("New PIN", true);
        LinearLayout.LayoutParams newParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        );
        newParams.setMargins(10, 0, 0, 0);
        pinRow.addView(newPinInput, newParams);

        container.addView(pinRow);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("PIN Setting")
                .setView(container)
                .setPositiveButton("SAVE", null)
                .setNegativeButton("CANCEL", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button saveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            saveBtn.setOnClickListener(v -> {
                String oldPinEntered = oldPinInput.getText().toString().trim();
                String newPinEntered = newPinInput.getText().toString().trim();

                if (!oldPinEntered.equals(storedPin)) {
                    failedPinAttempts++;
                    int remaining = MAX_ATTEMPTS - failedPinAttempts;
                    oldPinInput.setText("");
                    if (failedPinAttempts < MAX_ATTEMPTS) {
                        oldPinInput.setError("Old PIN wrong (" + remaining + " tries left)");
                    } else {
                        failedPinAttempts = 0;
                        dialog.dismiss();
                        launchScreenLockForPinReset(false);
                    }
                    return;
                }

                if (newPinEntered.length() < 4 || newPinEntered.length() > 8 || !newPinEntered.matches("\\d+")) {
                    newPinInput.setText("");
                    newPinInput.setError("Use 4 to 8 digits");
                    return;
                }

                prefs.edit()
                        .putString(KEY_PIN_CODE, newPinEntered)
                        .putBoolean(KEY_PIN_ENABLED, true)
                        .apply();
                failedPinAttempts = 0;
                isUnlocked = true;
                dialog.dismiss();
                Toast.makeText(this, "PIN saved & lock enabled", Toast.LENGTH_SHORT).show();
            });
        });
        dialog.show();
    }

    private void launchScreenLockForPinReset(boolean keepEnabledAfterReset) {
        keepPinEnabledAfterReset = keepEnabledAfterReset;
        isUnlocked = false;

        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (keyguardManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Intent lockIntent = keyguardManager.createConfirmDeviceCredentialIntent(
                    "Verify Device Screen Lock",
                    "3 incorrect PIN attempts reached. Confirm your phone lock screen to reset PIN."
            );
            if (lockIntent != null) {
                startActivityForResult(lockIntent, REQUEST_DEVICE_CREDENTIAL_FOR_PIN_RESET);
                return;
            }
        }

        Toast.makeText(
                this,
                "No device screen lock set on phone. Set a screen lock in Settings or reset PIN here.",
                Toast.LENGTH_LONG
        ).show();
        showResetPinAfterScreenLockDialog(keepEnabledAfterReset);
    }

    private void showResetPinAfterScreenLockDialog(boolean keepEnabledAfterReset) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(createRectDrawable("#1E293B", "#38BDF8", 2, RECT_RADIUS));
        box.setPadding(36, 22, 36, 18);

        final EditText updatedPinInput = createRoundedPinInput("New PIN (4-8 digits)", true);
        box.addView(updatedPinInput);

        new AlertDialog.Builder(this)
                .setTitle("Reset PIN")
                .setMessage("Enter a new 4 to 8 digit PIN.")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("SAVE NEW PIN", (d, which) -> {
                    String newPinVal = updatedPinInput.getText().toString().trim();
                    if (newPinVal.length() < 4 || newPinVal.length() > 8 || !newPinVal.matches("\\d+")) {
                        Toast.makeText(this, "New PIN must be 4 to 8 digits", Toast.LENGTH_SHORT).show();
                        showResetPinAfterScreenLockDialog(keepEnabledAfterReset);
                        return;
                    }

                    prefs.edit()
                            .putString(KEY_PIN_CODE, newPinVal)
                            .putBoolean(KEY_PIN_ENABLED, keepEnabledAfterReset)
                            .apply();
                    failedPinAttempts = 0;
                    isUnlocked = true;
                    Toast.makeText(this, "PIN reset successfully", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("CANCEL", (d, which) -> {
                    isUnlocked = false;
                    showUnlockPinDialog();
                })
                .show();
    }

    private EditText createRoundedPinInput(String hint, boolean withEyeToggle) {
        final EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setHintTextColor(Color.parseColor("#94A3B8"));
        editText.setTextColor(Color.WHITE);
        editText.setTextSize(14f);
        editText.setSingleLine(true);
        editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
        editText.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            editText.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        editText.setBackground(createRectDrawable("#1E293B", "#38BDF8", 3, RECT_RADIUS));
        editText.setPadding(24, 18, 24, 18);

        if (withEyeToggle) {
            final boolean[] visible = {false};
            final Drawable hiddenEyeDrawable = createVisibilityIcon(false);
            final Drawable visibleEyeDrawable = createVisibilityIcon(true);

            editText.setCompoundDrawablesWithIntrinsicBounds(null, null, hiddenEyeDrawable, null);
            editText.setCompoundDrawablePadding(10);
            editText.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    Drawable rightDrawable = editText.getCompoundDrawables()[2];
                    int drawableWidth = rightDrawable != null ? rightDrawable.getBounds().width() : 0;
                    if (drawableWidth > 0 && event.getX() >= (editText.getWidth() - editText.getPaddingRight() - drawableWidth - 24)) {
                        visible[0] = !visible[0];
                        if (visible[0]) {
                            editText.setTransformationMethod(null);
                            editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_NORMAL);
                            editText.setCompoundDrawablesWithIntrinsicBounds(null, null, visibleEyeDrawable, null);
                        } else {
                            editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
                            editText.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
                            editText.setCompoundDrawablesWithIntrinsicBounds(null, null, hiddenEyeDrawable, null);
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

    private Drawable createVisibilityIcon(boolean isVisibleMode) {
        int sizePx = (int) (24 * getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#E2E8F0"));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.6f * (sizePx / 24f));
        paint.setStrokeCap(Paint.Cap.ROUND);

        float w = sizePx;
        float h = sizePx;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float rx = w * 0.38f;
        float ry = h * 0.22f;

        canvas.drawArc(cx - rx, cy - ry, cx + rx, cy + ry, 0, 360, false, paint);

        Paint pupilPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pupilPaint.setColor(Color.parseColor("#38BDF8"));
        pupilPaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, cy, w * 0.09f, pupilPaint);

        if (!isVisibleMode) {
            Paint slashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            slashPaint.setColor(Color.parseColor("#F87171"));
            slashPaint.setStrokeWidth(2.8f * (sizePx / 24f));
            slashPaint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(w * 0.20f, h * 0.80f, w * 0.80f, h * 0.20f, slashPaint);
        }

        BitmapDrawable drawable = new BitmapDrawable(getResources(), bitmap);
        drawable.setBounds(0, 0, sizePx, sizePx);
        return drawable;
    }
}