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
        gallerySubView.setText("five fixed category + please create additional ");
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
                .setMessage("Enter your PIN to continue.")
                .setView(box)
                .setCancelable(false)
                .setNeutralButton("Leave", (d, which) -> {
                    isUnlocked = false;
                    d.dismiss();
                    finishAffinity();
                })
                .setPositiveButton("Unlock", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button unlockBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            Button leaveBtn = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);

            if (leaveBtn != null) {
                if (unlockBtn != null) {
                    leaveBtn.setTextColor(unlockBtn.getCurrentTextColor());
                }
                leaveBtn.setTypeface(null, Typeface.BOLD);
                leaveBtn.setAllCaps(true);
                leaveBtn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                if (leaveBtn.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) leaveBtn.getLayoutParams();
                    lp.width = 0;
                    lp.weight = 1f;
                    leaveBtn.setLayoutParams(lp);
                }
            }

            if (unlockBtn != null) {
                unlockBtn.setAllCaps(true);
                unlockBtn.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                unlockBtn.setOnClickListener(v -> {
                    String entered = pinInput.getText().toString().trim();
                    if (entered.isEmpty()) {
                        pinInput.setError("Enter your PIN first");
                        return;
                    }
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
            }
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
        box.setBackground(createRectDrawable("#1E293B", "#0F172A", 2, RECT_RADIUS));
        box.setPadding(32, 24, 32, 20);

        final EditText nameInput = new EditText(this);
        nameInput.setText(currentAppName);
        nameInput.setHint("Enter app name");
        nameInput.setTextColor(Color.WHITE);
        nameInput.setHintTextColor(Color.parseColor("#94A3B8"));
        nameInput.setSingleLine(true);
        nameInput.setBackground(createRectDrawable("#0F172A", "#38BDF8", 2, RECT_RADIUS));
        nameInput.setPadding(24, 18, 24, 18);
        box.addView(nameInput);

        new AlertDialog.Builder(this)
                .setTitle("App Name")
                .setView(box)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", (d, which) -> {
                    String updated = nameInput.getText().toString().trim();
                    if (updated.isEmpty()) {
                        updated = DEFAULT_APP_NAME;
                    }
                    currentAppName = updated;
                    prefs.edit().putString(KEY_APP_NAME, currentAppName).apply();
                    buildUi();
                    Toast.makeText(this, "App name updated", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showPinSettingBoxDialog() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        LinearLayout pinBox = new LinearLayout(this);
        pinBox.setOrientation(LinearLayout.VERTICAL);
        pinBox.setBackground(createRectDrawable("#1E293B", "#0F172A", 2, RECT_RADIUS));
        pinBox.setPadding(36, 26, 36, 22);

        Button changePinBtn = new Button(this);
        changePinBtn.setText("Change PIN");
        changePinBtn.setTextSize(16f);
        changePinBtn.setTypeface(null, Typeface.BOLD);
        changePinBtn.setAllCaps(false);
        changePinBtn.setTextColor(Color.WHITE);
        changePinBtn.setBackground(createRectDrawable("#6A1B9A", "#7E22CE", 2, RECT_RADIUS));
        changePinBtn.setPadding(30, 24, 30, 24);
        pinBox.addView(changePinBtn);

        AlertDialog pinDialog = new AlertDialog.Builder(this)
                .setTitle("PIN Setting")
                .setView(pinBox)
                .setNegativeButton("CANCEL", null)
                .create();

        changePinBtn.setOnClickListener(v -> {
            pinDialog.dismiss();
            showResetPinAfterScreenLockDialog(true);
        });

        pinDialog.show();
    }

    private void launchScreenLockForPinReset(boolean keepEnabled) {
        keepPinEnabledAfterReset = keepEnabled;
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km != null && km.isDeviceSecure()) {
            @SuppressWarnings("deprecation")
            Intent intent = km.createConfirmDeviceCredentialIntent(
                    "Verify Device Lock",
                    "Confirm your screen lock to reset your app PIN."
            );
            if (intent != null) {
                @SuppressWarnings("deprecation")
                boolean started = true;
                //noinspection deprecation
                startActivityForResult(intent, REQUEST_DEVICE_CREDENTIAL_FOR_PIN_RESET);
                if (started) {
                    return;
                }
            }
        }
        showResetPinAfterScreenLockDialog(keepEnabled);
    }

    private void showResetPinAfterScreenLockDialog(boolean keepEnabled) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final String savedPin = prefs.getString(KEY_PIN_CODE, DEFAULT_PIN);

        // First box: old PIN; second box: used first for new PIN, then cleared to confirm new PIN
        final EditText oldPinInput = createRoundedPinInput("Old PIN", true);
        final EditText newOrConfirmPinInput = createRoundedPinInput("New PIN (4+ digits)", true);
        final boolean[] awaitingConfirm = {false};
        final String[] pendingNewPin = {""};

        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        gap.setMargins(0, 16, 0, 0);
        newOrConfirmPinInput.setLayoutParams(gap);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(createRectDrawable("#1E293B", "#0F172A", 2, RECT_RADIUS));
        box.setPadding(32, 24, 32, 20);
        box.addView(oldPinInput);
        box.addView(newOrConfirmPinInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Change PIN")
                .setMessage("Enter old PIN and new PIN, then confirm in the second box.")
                .setView(box)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("NEXT", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button actionBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            actionBtn.setOnClickListener(v -> {
                String oldEntered = oldPinInput.getText().toString().trim();
                if (oldEntered.isEmpty()) {
                    oldPinInput.setError("Enter old PIN first");
                    return;
                }
                if (!oldEntered.equals(savedPin)) {
                    oldPinInput.setError("Old PIN is incorrect");
                    return;
                }

                String secondValue = newOrConfirmPinInput.getText().toString().trim();
                if (!awaitingConfirm[0]) {
                    if (secondValue.length() < 4) {
                        newOrConfirmPinInput.setError("PIN must be at least 4 digits");
                        return;
                    }
                    pendingNewPin[0] = secondValue;
                    awaitingConfirm[0] = true;
                    newOrConfirmPinInput.setText("");
                    newOrConfirmPinInput.setHint("Confirm new PIN");
                    actionBtn.setText("SAVE");
                    Toast.makeText(this, "Enter the new PIN again in the second box to confirm", Toast.LENGTH_SHORT).show();
                } else {
                    if (secondValue.isEmpty()) {
                        newOrConfirmPinInput.setError("Confirm your new PIN");
                        return;
                    }
                    if (!secondValue.equals(pendingNewPin[0])) {
                        newOrConfirmPinInput.setText("");
                        newOrConfirmPinInput.setError("PINs do not match");
                        return;
                    }
                    prefs.edit()
                            .putString(KEY_PIN_CODE, pendingNewPin[0])
                            .putBoolean(KEY_PIN_ENABLED, keepEnabled)
                            .apply();
                    isUnlocked = true;
                    dialog.dismiss();
                    Toast.makeText(this, "PIN updated", Toast.LENGTH_SHORT).show();
                }
            });
        });
        dialog.show();
    }

    private EditText createRoundedPinInput(String hint, boolean masked) {
        final EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.parseColor("#94A3B8"));
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setTransformationMethod(masked ? PasswordTransformationMethod.getInstance() : null);
        input.setBackground(createRectDrawable("#0F172A", "#38BDF8", 2, RECT_RADIUS));
        input.setPadding(24, 20, 76, 20);

        final Drawable eyeIcon = createEyeIconDrawable(masked);
        input.setCompoundDrawablesWithIntrinsicBounds(null, null, eyeIcon, null);

        input.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                Drawable rightDrawable = input.getCompoundDrawables()[2];
                if (rightDrawable != null) {
                    int iconWidth = rightDrawable.getIntrinsicWidth();
                    int touchStart = input.getWidth() - input.getPaddingRight() - iconWidth - 20;
                    if (event.getX() >= touchStart) {
                        boolean currentlyMasked = (input.getTransformationMethod() != null);
                        boolean nextMasked = !currentlyMasked;
                        input.setTransformationMethod(
                                nextMasked ? PasswordTransformationMethod.getInstance() : null
                        );
                        input.setCompoundDrawablesWithIntrinsicBounds(
                                null, null, createEyeIconDrawable(nextMasked), null
                        );
                        input.setSelection(input.getText().length());
                        return true;
                    }
                }
            }
            return false;
        });

        input.addTextChangedListener(new TextWatcher() {
            private boolean selfChange = false;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (selfChange) {
                    return;
                }
                selfChange = true;
                String digitsOnly = s.toString().replaceAll("\\D", "");
                if (!digitsOnly.contentEquals(s)) {
                    s.replace(0, s.length(), digitsOnly);
                }
                selfChange = false;
            }
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }

        return input;
    }

    private Drawable createEyeIconDrawable(boolean masked) {
        int size = 44;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#CBD5E1"));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);

        canvas.drawOval(4f, 12f, size - 4f, size - 12f, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(size / 2f, size / 2f, 5f, paint);

        if (!masked) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            canvas.drawLine(7f, size - 7f, size - 7f, 7f, paint);
        }

        return new BitmapDrawable(getResources(), bitmap);
    }
}