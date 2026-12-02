package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Local, account-independent storage for named timestamp bookmarks.
 * The library is deliberately stored on-device and does not upload viewing data.
 */
public final class VideoBookmarkStore {
    private static final String PREFS_NAME = "reaction_mashup_bookmarks";
    private static final String KEY_BOOKMARKS = "items";
    private static VideoBookmarkStore sInstance;

    public static final class Bookmark {
        public final String id;
        public final String videoId;
        public final String videoTitle;
        public final long positionMs;
        public final String name;
        public final String description;
        public final long createdAtMs;

        private Bookmark(String id, String videoId, String videoTitle, long positionMs,
                         String name, String description, long createdAtMs) {
            this.id = id;
            this.videoId = videoId;
            this.videoTitle = videoTitle;
            this.positionMs = positionMs;
            this.name = name;
            this.description = description;
            this.createdAtMs = createdAtMs;
        }
    }

    private final SharedPreferences mPreferences;

    private VideoBookmarkStore(Context context) {
        mPreferences = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized VideoBookmarkStore instance(Context context) {
        if (sInstance == null) {
            sInstance = new VideoBookmarkStore(context);
        }
        return sInstance;
    }

    public synchronized Bookmark add(String videoId, String videoTitle, long positionMs,
                                      String name, String description) {
        if (videoId == null || videoId.trim().isEmpty() || positionMs < 0
                || name == null || name.trim().isEmpty()) {
            return null;
        }

        List<Bookmark> items = getAll();
        long now = System.currentTimeMillis();
        String id = videoId + "_" + positionMs + "_" + now;
        Bookmark bookmark = new Bookmark(id, videoId, videoTitle, positionMs,
                name.trim(), description == null ? "" : description.trim(), now);
        items.add(0, bookmark);
        persist(items);
        return bookmark;
    }

    public synchronized List<Bookmark> getAll() {
        String raw = mPreferences.getString(KEY_BOOKMARKS, "[]");
        List<Bookmark> result = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                String id = item.optString("id", "");
                String videoId = item.optString("videoId", "");
                long positionMs = item.optLong("positionMs", -1);
                String name = item.optString("name", "");
                if (id.isEmpty() || videoId.isEmpty() || positionMs < 0 || name.isEmpty()) {
                    continue;
                }
                result.add(new Bookmark(id, videoId, item.optString("videoTitle", ""),
                        positionMs, name, item.optString("description", ""),
                        item.optLong("createdAtMs", 0)));
            }
        } catch (JSONException ignored) {
            // A corrupt local library should not prevent normal video playback.
        }
        return result;
    }

    public synchronized List<Bookmark> getForVideo(String videoId) {
        if (videoId == null) {
            return Collections.emptyList();
        }
        List<Bookmark> result = new ArrayList<>();
        for (Bookmark bookmark : getAll()) {
            if (videoId.equals(bookmark.videoId)) {
                result.add(bookmark);
            }
        }
        return result;
    }

    public synchronized boolean remove(String bookmarkId) {
        if (bookmarkId == null) {
            return false;
        }
        List<Bookmark> items = getAll();
        boolean removed = false;
        for (int i = items.size() - 1; i >= 0; i--) {
            if (bookmarkId.equals(items.get(i).id)) {
                items.remove(i);
                removed = true;
            }
        }
        if (removed) {
            persist(items);
        }
        return removed;
    }

    public synchronized void clear() {
        mPreferences.edit().remove(KEY_BOOKMARKS).apply();
    }

    private void persist(List<Bookmark> items) {
        JSONArray array = new JSONArray();
        try {
            for (Bookmark bookmark : items) {
                JSONObject item = new JSONObject();
                item.put("id", bookmark.id);
                item.put("videoId", bookmark.videoId);
                item.put("videoTitle", bookmark.videoTitle);
                item.put("positionMs", bookmark.positionMs);
                item.put("name", bookmark.name);
                item.put("description", bookmark.description);
                item.put("createdAtMs", bookmark.createdAtMs);
                array.put(item);
            }
            mPreferences.edit().putString(KEY_BOOKMARKS, array.toString()).apply();
        } catch (JSONException ignored) {
            // Leave the last valid library intact if serialization fails.
        }
    }
}
