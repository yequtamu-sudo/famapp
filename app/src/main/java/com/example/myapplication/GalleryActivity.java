package com.example.myapplication;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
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
    public static final String EXTRA_ACTIVE_ROLE = "extra_active_role";

    private static final String PREFS_NAME = "tamefamily_prefs";
    private static final String KEY_PHOTOS_JSON = "saved_photos_json";

    private String selectedCategory = "Mom & Dad";
    private int initialCount = 0;
    private String activeRole = "App Developer";

    private final List<PhotoItem> allPhotos = new ArrayList<>();
    private ActivityResultLauncher<String> pickImageLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String cat = getIntent().getStringExtra(EXTRA_CATEGORY);
        if (cat != null && !cat.trim().isEmpty()) {
            selectedCategory = cat;
        }
        initialCount = getIntent().getIntExtra(EXTRA_INITIAL_COUNT, 0);

        String role = getIntent().getStringExtra(EXTRA_ACTIVE_ROLE);
        if (role != null && !role.trim().isEmpty()) {
            activeRole = role;
        }

        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::handlePickedImageUri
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

        // Seed starter items for the selected category if none exist yet
        for (int i = 1; i <= initialCount; i++) {
            allPhotos.add(new PhotoItem(
                    UUID.randomUUID().toString(),
                    selectedCategory + " #" + i,
                    selectedCategory,
                    "",
                    R.drawable.ic_launcher_foreground,
                    false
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

    private void handlePickedImageUri(Uri uri) {
        if (uri == null) {
            return;
        }
        File copiedFile = copyUriToInternalFile(uri);
        if (copiedFile == null) {
            Toast.makeText(this, "Could not import photo from gallery", Toast.LENGTH_SHORT).show();
            return;
        }

        int categoryCount = getCategoryPhotos().size() + 1;
        PhotoItem newItem = new PhotoItem(
                UUID.randomUUID().toString(),
                selectedCategory + " Photo " + categoryCount,
                selectedCategory,
                copiedFile.getAbsolutePath(),
                R.drawable.ic_launcher_foreground,
                false
        );
        allPhotos.add(0, newItem);
        savePhotosToStorage();
        renderTwoGridGallery();
        Toast.makeText(this, "Photo added to " + selectedCategory, Toast.LENGTH_SHORT).show();
    }

    private File copyUriToInternalFile(Uri uri) {
        File dir = new File(getFilesDir(), "gallery_photos");
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        File dest = new File(dir, "photo_" + System.currentTimeMillis() + ".jpg");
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

    private void renderTwoGridGallery() {
        List<PhotoItem> categoryItems = getCategoryPhotos();

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#F1F5F9"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 48);
        scrollView.addView(root);

        // Back button at top
        Button backBtn = new Button(this);
        backBtn.setText("Back");
        backBtn.setAllCaps(false);
        backBtn.setOnClickListener(v -> finish());
        root.addView(backBtn);

        TextView titleView = new TextView(this);
        titleView.setText(selectedCategory + " (" + categoryItems.size() + ")");
        titleView.setTextSize(24f);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(Color.parseColor("#0F172A"));
        titleView.setPadding(4, 14, 4, 4);
        root.addView(titleView);

        TextView roleView = new TextView(this);
        roleView.setText("Role: " + activeRole + "  |  2-Column Grid");
        roleView.setTextSize(13f);
        roleView.setTextColor(Color.parseColor("#475569"));
        roleView.setPadding(4, 0, 4, 14);
        root.addView(roleView);

        // Take Photo from Gallery button
        Button pickFromGalleryBtn = new Button(this);
        pickFromGalleryBtn.setText("Take Photo from Gallery");
        pickFromGalleryBtn.setAllCaps(false);
        pickFromGalleryBtn.setBackgroundColor(Color.parseColor("#1565C0"));
        pickFromGalleryBtn.setTextColor(Color.WHITE);
        pickFromGalleryBtn.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        LinearLayout.LayoutParams pickParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        pickParams.setMargins(0, 0, 0, 18);
        root.addView(pickFromGalleryBtn, pickParams);

        if (categoryItems.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("No photos in " + selectedCategory + ". Tap \"Take Photo from Gallery\" to add one.");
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
        card.setPadding(16, 16, 16, 16);

        ImageView imageView = new ImageView(this);
        int imgSize = Math.max(140, cardWidth - 48);
        LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(imgSize, imgSize);
        imgParams.setMargins(0, 0, 0, 10);

        Bitmap bitmap = decodeBitmapSafely(item.getFilePath(), imgSize, imgSize);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setImageResource(item.getFallbackResId());
        }
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(imageView, imgParams);

        TextView titleTv = new TextView(this);
        titleTv.setText(item.getTitle());
        titleTv.setTextSize(14f);
        titleTv.setTypeface(null, Typeface.BOLD);
        titleTv.setTextColor(Color.parseColor("#0F172A"));
        titleTv.setGravity(Gravity.CENTER);
        titleTv.setPadding(0, 0, 0, 8);
        card.addView(titleTv);

        // Mark / Unmark button
        Button markBtn = new Button(this);
        markBtn.setText(item.isMarked() ? "Marked ★" : "Mark ☆");
        markBtn.setTextSize(12f);
        markBtn.setAllCaps(false);
        markBtn.setOnClickListener(v -> {
            item.setMarked(!item.isMarked());
            savePhotosToStorage();
            renderTwoGridGallery();
        });
        card.addView(markBtn);

        // Delete button
        Button deleteBtn = new Button(this);
        deleteBtn.setText("Delete");
        deleteBtn.setTextSize(12f);
        deleteBtn.setAllCaps(false);
        deleteBtn.setTextColor(Color.parseColor("#B91C1C"));
        deleteBtn.setOnClickListener(v -> {
            deletePhotoFileIfPresent(item.getFilePath());
            allPhotos.remove(item);
            savePhotosToStorage();
            renderTwoGridGallery();
            Toast.makeText(this, "Photo deleted", Toast.LENGTH_SHORT).show();
        });
        card.addView(deleteBtn);

        return card;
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