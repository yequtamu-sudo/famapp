package com.example.myapplication;

import org.json.JSONException;
import org.json.JSONObject;

public class PhotoItem {

    private final String id;
    private final String title;
    private final String category;
    private final String filePath;
    private final int fallbackResId;
    private boolean marked;
    private String note;

    public PhotoItem(String id, String title, String category, String filePath, int fallbackResId, boolean marked) {
        this(id, title, category, filePath, fallbackResId, marked, "");
    }

    public PhotoItem(String id, String title, String category, String filePath, int fallbackResId, boolean marked, String note) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.filePath = filePath;
        this.fallbackResId = fallbackResId;
        this.marked = marked;
        this.note = note != null ? note : "";
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getFilePath() {
        return filePath;
    }

    public int getFallbackResId() {
        return fallbackResId;
    }

    public boolean isMarked() {
        return marked;
    }

    public void setMarked(boolean marked) {
        this.marked = marked;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note != null ? note : "";
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("title", title);
        obj.put("category", category);
        obj.put("filePath", filePath);
        obj.put("fallbackResId", fallbackResId);
        obj.put("marked", marked);
        obj.put("note", note);
        return obj;
    }

    public static PhotoItem fromJson(JSONObject obj) throws JSONException {
        return new PhotoItem(
                obj.optString("id", ""),
                obj.optString("title", "Photo"),
                obj.optString("category", "Mom & Dad"),
                obj.optString("filePath", ""),
                obj.optInt("fallbackResId", R.drawable.ic_launcher_foreground),
                obj.optBoolean("marked", false),
                obj.optString("note", "")
        );
    }
}