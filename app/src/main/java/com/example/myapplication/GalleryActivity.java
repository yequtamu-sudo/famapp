package com.example.myapplication;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GalleryActivity extends AppCompatActivity {

    public static final String EXTRA_CATEGORY = "extra_category";
    public static final String EXTRA_INITIAL_COUNT = "extra_initial_count";

    private static final String PREFS_NAME = "tamefamily_prefs";
    private static final String KEY_PHOTOS_JSON = "saved_photos_json";

    private String selectedCategory = "Mom & Dad";
    private int initialCount = 0;

    private final List<PhotoItem> allPhotos = new ArrayList<>();
    private ActivityResultLauncher<String> pickMultipleImagesLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String cat = getIntent().getStringExtra(EXTRA_CATEGORY);
        if (cat != null && !cat.trim().isEmpty()) {
            selectedCategory = cat;
        }
        initialCount = getIntent().getIntExtra(EXTRA_INITIAL_COUNT, 0);

        pickMultipleImagesLauncher = registerForActivityResult(
                new ActivityResultContracts.GetMultipleContents(),
                this::handlePickedImageUris
        );

        loadPhotosFromStorage();
        renderTwoGridGallery();
    }

    private void loadPhotosFromStorage() {
        allPhotos.clear();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String rawJson = prefs.getString(KEY_PHOTOS_JSON, null);

        if (rawJson != null) {
            try {
                JSONArray array = new JSONArray(rawJson);
                for (int i = 0; i < array.length(); i++) {
                    allPhotos.add(PhotoItem.fromJson(array.getJSONObject(i)));
                }
                return;
            } catch (JSONException ignored) {
                // Fall back to starter items if JSON was malformed
            }
        }

        for (int i = 1; i <= initialCount; i++) {
            allPhotos.add(new PhotoItem(
                    UUID.randomUUID().toString(),
                    selectedCategory + " #" + i,
                    selectedCategory,
                    "",
                    R.drawable.ic_launcher_foreground,
                    false,
                    ""
            ));
        }
        savePhotosToStorage();
    }

    private void savePhotosToStorage() {
        JSONArray array = new JSONArray();
        for (PhotoItem item : allPhotos) {
            try {
                array.put(item.toJson());
            } catch (JSONException ignored) {
            }
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_PHOTOS_JSON, array.toString())
                .apply();
    }

    private void handlePickedImageUris(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) {
            return;
        }

        int addedCount = 0;
        int nextNumber = getCategoryPhotos().size() + 1;

        for (Uri uri : uris) {
            if (uri == null) {
                continue;
            }
            File copiedFile = copyUriToInternalFile(uri, addedCount);
            if (copiedFile != null) {
                PhotoItem newItem = new PhotoItem(
                        UUID.randomUUID().toString(),
                        selectedCategory + " Photo " + (nextNumber + addedCount),
                        selectedCategory,
                        copiedFile.getAbsolutePath(),
                        R.drawable.ic_launcher_foreground,
                        false,
                        ""
                );
                allPhotos.add(0, newItem);
                addedCount++;
            }
        }

        if (addedCount > 0) {
            savePhotosToStorage();
            renderTwoGridGallery();
            Toast.makeText(
                    this,
                    addedCount + (addedCount == 1 ? " photo" : " photos") + " added to " + selectedCategory,
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            Toast.makeText(this, "Could not import selected photos", Toast.LENGTH_SHORT).show();
        }
    }

    private File copyUriToInternalFile(Uri uri, int indexOffset) {
        File dir = new File(getFilesDir(), "gallery_photos");
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        File dest = new File(dir, "photo_" + System.currentTimeMillis() + "_" + indexOffset + ".jpg");
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) {
                return null;
            }
            byte[] buffer = new byte[4096];
            int len;
            while ((len = in.read(buffer)) > 0) {
                out.write(buffer, 0, len);
            }
            out.flush();
            return dest;
        } catch (IOException e) {
            return null;
        }
    }

    private List<PhotoItem> getCategoryPhotos() {
        List<PhotoItem> result = new ArrayList<>();
        for (PhotoItem item : allPhotos) {
            if (selectedCategory.equalsIgnoreCase(item.getCategory())) {
                result.add(item);
            }
        }
        return result;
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

    private void renderTwoGridGallery() {
        List<PhotoItem> categoryItems = getCategoryPhotos();

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#F1F5F9"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 48);
        scrollView.addView(root);

        Button backBtn = new Button(this);
        backBtn.setText("Back");
        backBtn.setAllCaps(false);
        backBtn.setTextColor(Color.parseColor("#0F172A"));
        backBtn.setBackground(createPillDrawable("#E2E8F0", "#64748B", 2));
        backBtn.setPadding(28, 12, 28, 12);
        backBtn.setOnClickListener(v -> finish());
        root.addView(backBtn);

        TextView titleView = new TextView(this);
        titleView.setText(selectedCategory + " (" + categoryItems.size() + ")");
        titleView.setTextSize(24f);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(Color.parseColor("#0F172A"));
        titleView.setPadding(4, 14, 4, 14);
        root.addView(titleView);

        Button pickMultipleBtn = new Button(this);
        pickMultipleBtn.setText("+ Add Photos");
        pickMultipleBtn.setAllCaps(false);
        pickMultipleBtn.setBackground(createPillDrawable("#1565C0", "#1565C0", 0));
        pickMultipleBtn.setTextColor(Color.WHITE);
        pickMultipleBtn.setTypeface(null, Typeface.BOLD);
        pickMultipleBtn.setPadding(32, 22, 32, 22);
        pickMultipleBtn.setOnClickListener(v -> pickMultipleImagesLauncher.launch("image/*"));

        LinearLayout.LayoutParams pickParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        pickParams.setMargins(0, 0, 0, 18);
        root.addView(pickMultipleBtn, pickParams);

        if (categoryItems.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("No photos in " + selectedCategory + ". Tap \"+ Add Photos\" to select one or more.");
            emptyView.setTextSize(15f);
            emptyView.setTextColor(Color.parseColor("#334155"));
            emptyView.setPadding(8, 24, 8, 8);
            root.addView(emptyView);
        } else {
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(2);

            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int totalHorizontalPadding = 28 * 2;
            int cellMargin = 10;
            int cardWidth = Math.max(200, (screenWidth - totalHorizontalPadding - (cellMargin * 4)) / 2);

            for (PhotoItem item : categoryItems) {
                GridLayout.LayoutParams cellParams = new GridLayout.LayoutParams();
                cellParams.width = cardWidth;
                cellParams.height = GridLayout.LayoutParams.WRAP_CONTENT;
                cellParams.setMargins(cellMargin, cellMargin, cellMargin, cellMargin);
                grid.addView(createGridCard(item, cardWidth), cellParams);
            }

            root.addView(grid);
        }

        setContentView(scrollView);
    }

    private LinearLayout createGridCard(PhotoItem item, int cardWidth) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackgroundColor(item.isMarked() ? Color.parseColor("#FEF9C3") : Color.WHITE);
        card.setPadding(14, 14, 14, 14);

        ImageView imageView = new ImageView(this);
        int imgSize = Math.max(140, cardWidth - 40);
        LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(imgSize, imgSize);
        imgParams.setMargins(0, 0, 0, 10);

        Bitmap bitmap = decodeBitmapSafely(item.getFilePath(), imgSize, imgSize);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setImageResource(item.getFallbackResId());
        }
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setOnClickListener(v -> showPhotoNoteDialog(item));
        card.addView(imageView, imgParams);

        TextView titleTv = new TextView(this);
        titleTv.setText(item.getTitle());
        titleTv.setTextSize(13f);
        titleTv.setTypeface(null, Typeface.BOLD);
        titleTv.setTextColor(Color.parseColor("#0F172A"));
        titleTv.setGravity(Gravity.CENTER);
        titleTv.setPadding(0, 0, 0, 4);
        card.addView(titleTv);

        if (item.getNote() != null && !item.getNote().trim().isEmpty()) {
            TextView noteTv = new TextView(this);
            noteTv.setText(item.getNote());
            noteTv.setTextSize(12f);
            noteTv.setTextColor(Color.parseColor("#334155"));
            noteTv.setGravity(Gravity.CENTER);
            noteTv.setPadding(4, 0, 4, 8);
            card.addView(noteTv);
        }

        Button noteBtn = new Button(this);
        noteBtn.setText(item.getNote().isEmpty() ? "Note" : "Edit Note");
        noteBtn.setTextSize(12f);
        noteBtn.setAllCaps(false);
        noteBtn.setMinimumWidth(0);
        noteBtn.setMinimumHeight(0);
        noteBtn.setTextColor(Color.parseColor("#0F172A"));
        noteBtn.setBackground(createPillDrawable("#E0E7FF", "#3730A3", 2));
        noteBtn.setPadding(16, 8, 16, 8);
        noteBtn.setOnClickListener(v -> showPhotoNoteDialog(item));

        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        noteParams.setMargins(0, 0, 0, 6);
        card.addView(noteBtn, noteParams);

        // Horizontal row for Mark and Delete buttons
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);

        Button markBtn = new Button(this);
        markBtn.setText(item.isMarked() ? "★" : "☆");
        markBtn.setTextSize(13f);
        markBtn.setAllCaps(false);
        markBtn.setMinimumWidth(0);
        markBtn.setMinimumHeight(0);
        markBtn.setTextColor(Color.parseColor("#0F172A"));
        markBtn.setBackground(createPillDrawable("#F1F5F9", "#94A3B8", 2));
        markBtn.setPadding(16, 8, 16, 8);
        markBtn.setOnClickListener(v -> {
            item.setMarked(!item.isMarked());
            savePhotosToStorage();
            renderTwoGridGallery();
        });

        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        markParams.setMargins(0, 0, 6, 0);
        actionRow.addView(markBtn, markParams);

        Button deleteBtn = new Button(this);
        deleteBtn.setText("Del");
        deleteBtn.setTextSize(12f);
        deleteBtn.setAllCaps(false);
        deleteBtn.setMinimumWidth(0);
        deleteBtn.setMinimumHeight(0);
        deleteBtn.setTextColor(Color.parseColor("#B91C1C"));
        deleteBtn.setBackground(createPillDrawable("#FEE2E2", "#B91C1C", 2));
        deleteBtn.setPadding(16, 8, 16, 8);
        deleteBtn.setOnClickListener(v -> {
            deletePhotoFileIfPresent(item.getFilePath());
            allPhotos.remove(item);
            savePhotosToStorage();
            renderTwoGridGallery();
            Toast.makeText(this, "Photo deleted", Toast.LENGTH_SHORT).show();
        });

        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        actionRow.addView(deleteBtn, deleteParams);

        card.addView(actionRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        return card;
    }

    private void showPhotoNoteDialog(PhotoItem item) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 16, 40, 8);

        TextView subLabel = new TextView(this);
        subLabel.setText("Add a sweet memory note for this photo");
        subLabel.setTextSize(14f);
        subLabel.setTypeface(null, Typeface.BOLD);
        subLabel.setTextColor(Color.parseColor("#1E3A8A"));
        subLabel.setPadding(6, 0, 0, 12);
        box.addView(subLabel);

        final EditText noteInput = new EditText(this);
        noteInput.setHint("Write memory note...");
        noteInput.setText(item.getNote());
        noteInput.setTextSize(15f);
        noteInput.setTextColor(Color.parseColor("#0F172A"));
        noteInput.setBackground(createPillDrawable("#EEF2FF", "#3B82F6", 4));
        noteInput.setPadding(30, 22, 30, 22);
        box.addView(noteInput);

        new AlertDialog.Builder(this)
                .setTitle("Photo Memory Note")
                .setView(box)
                .setPositiveButton("SAVE NOTE", (d, which) -> {
                    item.setNote(noteInput.getText().toString().trim());
                    savePhotosToStorage();
                    renderTwoGridGallery();
                    Toast.makeText(this, "Memory note saved", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private Bitmap decodeBitmapSafely(String path, int reqWidth, int reqHeight) {
        if (path == null || path.trim().isEmpty()) {
            return null;
        }
        File file = new File(path);
        if (!file.exists()) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);

        int inSampleSize = 1;
        if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
            int halfHeight = options.outHeight / 2;
            int halfWidth = options.outWidth / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = inSampleSize;
        return BitmapFactory.decodeFile(path, options);
    }

    private void deletePhotoFileIfPresent(String path) {
        if (path != null && !path.trim().isEmpty()) {
            File file = new File(path);
            if (file.exists()) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }
}