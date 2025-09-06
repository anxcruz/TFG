package com.example.etiquetaemotions;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.*;

import java.util.*;

public class EmotionManager {
    private static final String PREF_NAME = "EmotionsPrefs";
    private static final String DEFAULT_KEY = "general";

    public static final Map<String, int[]> DEFAULT_EMOTIONS = new HashMap<>();

    static {
        DEFAULT_EMOTIONS.put("felicidad", new int[]{255, 255, 0});
        DEFAULT_EMOTIONS.put("tristeza", new int[]{0, 0, 180});
        DEFAULT_EMOTIONS.put("enfado", new int[]{255, 0, 0});
        DEFAULT_EMOTIONS.put("sorpresa", new int[]{255, 200, 0});
    }

    public static Map<String, int[]> getAllEmotions(Context ctx) {
        Map<String, int[]> emotions = new HashMap<>(DEFAULT_EMOTIONS);
        emotions.putAll(getCustomEmotions(ctx));
        return emotions;
    }

    public static Map<String, int[]> getCustomEmotions(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String key = (StartActivity.currentProfile != null) ? StartActivity.currentProfile : DEFAULT_KEY;
        String json = prefs.getString(key, "{}");

        Map<String, int[]> result = new LinkedHashMap<>();
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String name = keys.next();
                JSONArray colorArr = obj.getJSONArray(name);
                result.put(name, new int[]{
                        colorArr.getInt(0),
                        colorArr.getInt(1),
                        colorArr.getInt(2)
                });
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return result;
    }

    public static void saveCustomEmotion(Context ctx, String name, int[] rgb) {
        Map<String, int[]> emotions = getCustomEmotions(ctx);
        if (emotions.size() >= 6) return;

        emotions.put(name, rgb);
        saveEmotionsToPrefs(ctx, emotions);
    }

    public static void removeCustomEmotion(Context ctx, String name) {
        Map<String, int[]> emotions = getCustomEmotions(ctx);
        emotions.remove(name);
        saveEmotionsToPrefs(ctx, emotions);
    }

    private static void saveEmotionsToPrefs(Context ctx, Map<String, int[]> data) {
        JSONObject json = new JSONObject();
        try {
            for (String name : data.keySet()) {
                int[] rgb = data.get(name);
                json.put(name, new JSONArray(rgb));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }

        SharedPreferences prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String key = (StartActivity.currentProfile != null) ? StartActivity.currentProfile : DEFAULT_KEY;
        prefs.edit().putString(key, json.toString()).apply();
    }
}
