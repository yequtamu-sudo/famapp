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
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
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

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "tamefamily_prefs";
    private static final String KEY_APP_NAME = "custom_app_name";
    private static final String KEY_PIN_CODE = "user_pin_code";
    private static final String KEY_PIN_ENABLED = "pin_lock_enabled";
    private static final String KEY_CUSTOM_CATEGORIES = "custom_categories_json";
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

    private static final String[] CUSTOM_COLOR_OPTIONS = {
            "#6A1B9A", // Relatives Purple (Default)
            "#1565C0", // Deep Blue
            "#2E7D32", // Forest Green
            "#00838F", // Teal
            "#AD1457", // Crimson
            "#D84315", // Burnt Orange
            "#283593", // Indigo
            "#37474F"  // Slate
    };

    private static final String[] CUSTOM_COLOR_NAMES = {
            "Relatives Purple",
            "Deep Blue",
            "Forest Green",
            "Teal",
            "Crimson",
            "Burnt Orange",
            "Indigo",
            "Slate"
    };

    private static class CategoryEntry {
        final String name;
        final String colorHex;
        final boolean isCustom;

        CategoryEntry(String name, String colorHex, boolean isCustom) {
            this.name = name;
            this.colorHex = colorHex;
            this.isCustom = isCustom;
        }
    }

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

    private List<CategoryEntry> getAllCategories() {
        List<CategoryEntry> list = new ArrayList<>();
        for (int i = 0; i < CATEGORIES.length; i++) {
            list.add(new CategoryEntry(CATEGORIES[i], CATEGORY_COLORS[i], false));
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String rawCustom = prefs.getString(KEY_CUSTOM_CATEGORIES, null);
        if (rawCustom != null && !rawCustom.trim().isEmpty()) {
            try {
                JSONArray array = new JSONArray(rawCustom);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    String name = obj.optString("name", "").trim();
                    String color = obj.optString("color", "#6A1B9A").trim();
                    if (!name.isEmpty()) {
                        list.add(new CategoryEntry(name, color, true));
                    }
                }
            } catch (JSONException ignored) {
            }
        }
        return list;
    }

    private void addCustomCategory(String optionalName, String colorHex) {
        List<CategoryEntry> existing = getAllCategories();
        String finalName = optionalName != null ? optionalName.trim() : "";

        // Name is optional; if empty, generate a unique Relatives-style category name
        if (finalName.isEmpty()) {
            String baseName = "Relatives";
            int suffix = 2;
            while (categoryExists(existing, baseName + " " + suffix)) {
                suffix++;
            }
            finalName = baseName + " " + suffix;
        } else if (categoryExists(existing, finalName)) {
            Toast.makeText(this, "Category \"" + finalName + "\" already exists", Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        JSONArray array = new JSONArray();
        String rawCustom = prefs.getString(KEY_CUSTOM_CATEGORIES, null);
        if (rawCustom != null) {
            try {
                array = new JSONArray(rawCustom);
            } catch (JSONException ignored) {
                array = new JSONArray();
            }
        }

        try {
            JSONObject obj = new JSONObject();
            obj.put("name", finalName);
            obj.put("color", colorHex);
            array.put(obj);
            prefs.edit().putString(KEY_CUSTOM_CATEGORIES, array.toString()).apply();
            buildUi();
            Toast.makeText(this, "Category \"" + finalName + "\" created", Toast.LENGTH_SHORT).show();
        } catch (JSONException e) {
            Toast.makeText(this, "Could not save category", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteCustomCategoryByName(String categoryName) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String rawCustom = prefs.getString(KEY_CUSTOM_CATEGORIES, null);
        if (rawCustom == null || rawCustom.trim().isEmpty()) {
            return;
        }

        JSONArray updatedArray = new JSONArray();
        try {
            JSONArray array = new JSONArray(rawCustom);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String name = obj.optString("name", "").trim();
                if (!name.equalsIgnoreCase(categoryName)) {
                    updatedArray.put(obj);
                }
            }
            prefs.edit().putString(KEY_CUSTOM_CATEGORIES, updatedArray.toString()).apply();
            buildUi();
            Toast.makeText(this, "Deleted \"" + categoryName + "\"", Toast.LENGTH_SHORT).show();
        } catch (JSONException e) {
            Toast.makeText(this, "Could not delete category", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean categoryExists(List<CategoryEntry> list, String candidate) {
        for (CategoryEntry entry : list) {
            if (entry.name.equalsIgnoreCase(candidate)) {
                return true;
            }
        }
        return false;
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

        List<CategoryEntry> allCategories = getAllCategories();
        for (int i = 0; i < allCategories.size(); i++) {
            final CategoryEntry entry = allCategories.get(i);
            final String categoryName = entry.name;
            final int photoCount = countStoredPhotosForCategory(categoryName);
            final String colorHex = entry.colorHex;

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
                openCategoryGallery(categoryName, photoCount);
            });

            // Delete option only appears after pressing/holding a user-created category (never on first 5)
            if (entry.isCustom) {
                catButton.setOnLongClickListener(v -> {
                    if (!ensureUnlocked()) {
                        return true;
                    }
                    showCreatedCategoryActionDialog(categoryName, photoCount);
                    return true;
                });
            }
        }

        setContentView(scrollView);
    }

    private void openCategoryGallery(String categoryName, int photoCount) {
        Intent intent = new Intent(MainActivity.this, GalleryActivity.class);
        intent.putExtra(GalleryActivity.EXTRA_CATEGORY, categoryName);
        intent.putExtra(GalleryActivity.EXTRA_INITIAL_COUNT, photoCount);
        startActivity(intent);
    }

    private void showCreatedCategoryActionDialog(String categoryName, int photoCount) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(createRectDrawable("#1E293B", "#0F172A", 2, RECT_RADIUS));
        box.setPadding(36, 24, 36, 20);

        Button openBtn = new Button(this);
        openBtn.setText("Open Category");
        openBtn.setTextSize(15f);
        openBtn.setTypeface(null, Typeface.BOLD);
        openBtn.setAllCaps(false);
        openBtn.setTextColor(Color.WHITE);
        openBtn.setBackground(createRectDrawable("#1565C0", "#1D4ED8", 2, RECT_RADIUS));
        openBtn.setPadding(28, 22, 28, 22);

        LinearLayout.LayoutParams openParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        openParams.setMargins(0, 0, 0, 14);
        box.addView(openBtn, openParams);

        Button deleteCategoryBtn = new Button(this);
        deleteCategoryBtn.setText("Delete Category");
        deleteCategoryBtn.setTextSize(15f);
        deleteCategoryBtn.setTypeface(null, Typeface.BOLD);
        deleteCategoryBtn.setAllCaps(false);
        deleteCategoryBtn.setTextColor(Color.WHITE);
        deleteCategoryBtn.setBackground(createRectDrawable("#B91C1C", "#F87171", 2, RECT_RADIUS));
        deleteCategoryBtn.setPadding(28, 22, 28, 22);
        box.addView(deleteCategoryBtn);

        AlertDialog actionDialog = new AlertDialog.Builder(this)
                .setTitle(categoryName)
                .setMessage("Choose an action for this created category.")
                .setView(box)
                .setNegativeButton("CANCEL", null)
                .create();

        openBtn.setOnClickListener(v -> {
            actionDialog.dismiss();
            openCategoryGallery(categoryName, photoCount);
        });

        deleteCategoryBtn.setOnClickListener(v -> {
            actionDialog.dismiss();
            showConfirmPinToDeleteCategoryDialog(categoryName);
        });

        actionDialog.show();
    }

    private void showConfirmPinToDeleteCategoryDialog(String categoryName) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final String storedPin = prefs.getString(KEY_PIN_CODE, DEFAULT_PIN);
        final EditText pinInput = createRoundedPinInput("Enter PIN to delete", true);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(createRectDrawable("#1E293B", "#B91C1C", 2, RECT_RADIUS));
        box.setPadding(32, 24, 32, 20);
        box.addView(pinInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Delete \"" + categoryName + "\"")
                .setMessage("Enter your PIN to confirm deleting this category.")
                .setView(box)
                .setPositiveButton("DELETE", null)
                .setNegativeButton("CANCEL", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button deleteBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            deleteBtn.setOnClickListener(v -> {
                String enteredPin = pinInput.getText().toString().trim();
                if (enteredPin.equals(storedPin)) {
                    failedPinAttempts = 0;
                    dialog.dismiss();
                    deleteCustomCategoryByName(categoryName);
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
        try {
            drawable.setColor(Color.parseColor(fillHex));
        } catch (IllegalArgumentException e) {
            drawable.setColor(Color.parseColor("#6A1B9A"));
        }
        if (strokeWidth > 0) {
            try {
                drawable.setStroke(strokeWidth, Color.parseColor(strokeHex));
            } catch (IllegalArgumentException e) {
                drawable.setStroke(strokeWidth, Color.parseColor("#6A1B9A"));
            }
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

        LinearLayout.LayoutParams secondBtnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        secondBtnParams.setMargins(0, 0, 0, 16);
        menuBox.addView(pinSettingBtn, secondBtnParams);

        Button createCategoryBtn = new Button(this);
        createCategoryBtn.setText("Create Category");
        createCategoryBtn.setTextSize(16f);
        createCategoryBtn.setTypeface(null, Typeface.BOLD);
        createCategoryBtn.setAllCaps(false);
        createCategoryBtn.setTextColor(Color.WHITE);
        createCategoryBtn.setBackground(createRectDrawable("#00838F", "#00ACC1", 2, RECT_RADIUS));
        createCategoryBtn.setPadding(30, 24, 30, 24);
        menuBox.addView(createCategoryBtn);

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
        createCategoryBtn.setOnClickListener(v -> {
            menuDialog.dismiss();
            showCreateCategoryBoxDialog();
        });
        menuDialog.show();
    }

    private void showCreateCategoryBoxDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        final String[] selectedColorHex = {CUSTOM_COLOR_OPTIONS[0]};

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(createRectDrawable("#0F172A", "#6A1B9A", 2, RECT_RADIUS));
        box.setPadding(36, 24, 36, 20);

        TextView nameLabel = new TextView(this);
        nameLabel.setText("Category Name (Optional)");
        nameLabel.setTextSize(13f);
        nameLabel.setTypeface(null, Typeface.BOLD);
        nameLabel.setTextColor(Color.parseColor("#CBD5E1"));
        nameLabel.setPadding(6, 0, 0, 8);
        box.addView(nameLabel);

        final EditText categoryNameInput = new EditText(this);
        categoryNameInput.setHint("Leave empty for Relatives style name");
        categoryNameInput.setHintTextColor(Color.parseColor("#94A3B8"));
        categoryNameInput.setTextSize(15f);
        categoryNameInput.setTextColor(Color.WHITE);
        categoryNameInput.setSingleLine(true);
        categoryNameInput.setBackground(createRectDrawable("#1E293B", "#38BDF8", 3, RECT_RADIUS));
        categoryNameInput.setPadding(24, 18, 24, 18);

        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        inputParams.setMargins(0, 0, 0, 16);
        box.addView(categoryNameInput, inputParams);

        TextView colorLabel = new TextView(this);
        colorLabel.setText("Choose Button Color");
        colorLabel.setTextSize(13f);
        colorLabel.setTypeface(null, Typeface.BOLD);
        colorLabel.setTextColor(Color.parseColor("#CBD5E1"));
        colorLabel.setPadding(6, 0, 0, 10);
        box.addView(colorLabel);

        final Button[] swatchButtons = new Button[CUSTOM_COLOR_OPTIONS.length];

        for (int row = 0; row < 2; row++) {
            LinearLayout colorRow = new LinearLayout(this);
            colorRow.setOrientation(LinearLayout.HORIZONTAL);
            colorRow.setGravity(Gravity.CENTER_VERTICAL);

            for (int col = 0; col < 4; col++) {
                final int idx = row * 4 + col;
                final String hex = CUSTOM_COLOR_OPTIONS[idx];

                Button swatch = new Button(this);
                swatch.setText(idx == 0 ? "✓" : "");
                swatch.setTextSize(14f);
                swatch.setTypeface(null, Typeface.BOLD);
                swatch.setTextColor(Color.WHITE);
                swatch.setMinimumWidth(0);
                swatch.setMinimumHeight(0);
                swatch.setBackground(createRectDrawable(
                        hex,
                        idx == 0 ? "#FFFFFF" : hex,
                        idx == 0 ? 4 : 0,
                        RECT_RADIUS
                ));
                swatch.setPadding(0, 16, 0, 16);

                LinearLayout.LayoutParams swatchParams = new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                );
                swatchParams.setMargins(col == 0 ? 0 : 6, 0, col == 3 ? 0 : 6, 0);
                colorRow.addView(swatch, swatchParams);
                swatchButtons[idx] = swatch;

                swatch.setOnClickListener(v -> {
                    selectedColorHex[0] = hex;
                    for (int j = 0; j < swatchButtons.length; j++) {
                        boolean isSelected = (j == idx);
                        swatchButtons[j].setText(isSelected ? "✓" : "");
                        swatchButtons[j].setBackground(createRectDrawable(
                                CUSTOM_COLOR_OPTIONS[j],
                                isSelected ? "#FFFFFF" : CUSTOM_COLOR_OPTIONS[j],
                                isSelected ? 4 : 0,
                                RECT_RADIUS
                        ));
                    }
                    Toast.makeText(this, "Color: " + CUSTOM_COLOR_NAMES[idx], Toast.LENGTH_SHORT).show();
                });
            }

            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowParams.setMargins(0, 0, 0, row == 0 ? 10 : 0);
            box.addView(colorRow, rowParams);
        }

        new AlertDialog.Builder(this)
                .setTitle("Create Category")
                .setView(box)
                .setPositiveButton("CREATE", (d, which) -> {
                    String enteredName = categoryNameInput.getText().toString().trim();
                    addCustomCategory(enteredName, selectedColorHex[0]);
                })
                .setNegativeButton("CANCEL", null)
                .show();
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

        final EditText oldPinInput = createRoundedPinInput("Old PIN", true);
        LinearLayout.LayoutParams oldParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        oldParams.setMargins(0, 0, 0, 12);
        container.addView(oldPinInput, oldParams);

        final EditText newPinInput = createRoundedPinInput("New PIN (4-8 digits)", true);
        LinearLayout.LayoutParams newParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        newParams.setMargins(0, 0, 0, 12);
        container.addView(newPinInput, newParams);

        final EditText confirmPinInput = createRoundedPinInput("Confirm New PIN", true);
        LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        container.addView(confirmPinInput, confirmParams);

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
                String confirmPinEntered = confirmPinInput.getText().toString().trim();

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
                    confirmPinInput.setText("");
                    newPinInput.setError("Use 4 to 8 digits");
                    return;
                }

                if (!newPinEntered.equals(confirmPinEntered)) {
                    confirmPinInput.setText("");
                    confirmPinInput.setError("New PIN and Confirm PIN do not match");
                    return;
                }

                prefs.edit()
                        .putString(KEY_PIN_CODE, newPinEntered)
                        .putBoolean(KEY_PIN_ENABLED, true)
                        .apply();
                failedPinAttempts = 0;
                isUnlocked = true;
                dialog.dismiss();
                Toast.makeText(this, "PIN confirmed, saved & lock enabled", Toast.LENGTH_SHORT).show();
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
        LinearLayout.LayoutParams newParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        newParams.setMargins(0, 0, 0, 12);
        box.addView(updatedPinInput, newParams);

        final EditText confirmUpdatedPinInput = createRoundedPinInput("Confirm New PIN", true);
        box.addView(confirmUpdatedPinInput);

        new AlertDialog.Builder(this)
                .setTitle("Reset PIN")
                .setMessage("Enter and confirm a new 4 to 8 digit PIN.")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("SAVE NEW PIN", (d, which) -> {
                    String newPinVal = updatedPinInput.getText().toString().trim();
                    String confirmPinVal = confirmUpdatedPinInput.getText().toString().trim();
                    if (newPinVal.length() < 4 || newPinVal.length() > 8 || !newPinVal.matches("\\d+")) {
                        Toast.makeText(this, "New PIN must be 4 to 8 digits", Toast.LENGTH_SHORT).show();
                        showResetPinAfterScreenLockDialog(keepEnabledAfterReset);
                        return;
                    }
                    if (!newPinVal.equals(confirmPinVal)) {
                        Toast.makeText(this, "PINs do not match", Toast.LENGTH_SHORT).show();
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
            final boolean[] isShown = {false};
            final Drawable hiddenEyeDrawable = createVisibilityIcon(false);
            final Drawable visibleEyeDrawable = createVisibilityIcon(true);

            // Start masked (hidden) with slashed eye icon
            editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
            editText.setCompoundDrawablesWithIntrinsicBounds(null, null, hiddenEyeDrawable, null);
            editText.setCompoundDrawablePadding(10);

            // Enforce masking or showing immediately during text insertion
            editText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (isShown[0]) {
                        if (editText.getTransformationMethod() != null) {
                            editText.setTransformationMethod(null);
                        }
                    } else {
                        if (!(editText.getTransformationMethod() instanceof PasswordTransformationMethod)) {
                            editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
                        }
                    }
                    editText.requestLayout();
                    editText.invalidate();
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });

            editText.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    Drawable rightDrawable = editText.getCompoundDrawables()[2];
                    int drawableWidth = rightDrawable != null ? rightDrawable.getBounds().width() : 0;
                    if (drawableWidth > 0 && event.getX() >= (editText.getWidth() - editText.getPaddingRight() - drawableWidth - 24)) {
                        isShown[0] = !isShown[0];
                        int cursorPos = editText.getText().length();
                        if (isShown[0]) {
                            // Eye shown: reveal PIN digits while typing
                            editText.setTransformationMethod(null);
                            editText.setCompoundDrawablesWithIntrinsicBounds(null, null, visibleEyeDrawable, null);
                        } else {
                            // Slashed eye: mask PIN digits as dots while typing
                            editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
                            editText.setCompoundDrawablesWithIntrinsicBounds(null, null, hiddenEyeDrawable, null);
                        }
                        editText.setSelection(cursorPos);
                        editText.requestLayout();
                        editText.invalidate();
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