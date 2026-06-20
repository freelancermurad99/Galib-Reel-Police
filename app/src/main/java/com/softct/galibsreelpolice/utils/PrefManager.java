package com.softct.galibsreelpolice.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefManager {
    private SharedPreferences pref;
    private SharedPreferences.Editor editor;
    private static final String PREF_NAME = "ReelPolicePrefs";
    
    private static final String KEY_IS_SERVICE_RUNNING = "is_service_running";
    private static final String KEY_APP_LIMIT = "app_limit_";
    
    public PrefManager(Context context) {
        pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }
    
    public void setServiceRunning(boolean isRunning) {
        editor.putBoolean(KEY_IS_SERVICE_RUNNING, isRunning);
        editor.apply();
    }
    
    public boolean isServiceRunning() {
        return pref.getBoolean(KEY_IS_SERVICE_RUNNING, false);
    }
    
    public void setAppLimit(String packageName, long limitInMillis) {
        editor.putLong(KEY_APP_LIMIT + packageName, limitInMillis);
        editor.apply();
    }
    
    public long getAppLimit(String packageName) {
        // Default limit is 30 minutes
        return pref.getLong(KEY_APP_LIMIT + packageName, 30 * 60 * 1000);
    }
    
    public void setCustomMessage(int stage, String message) {
        editor.putString("custom_msg_" + stage, message);
        editor.apply();
    }
    
    public void setMaxWarnings(int count) {
        editor.putInt("max_warnings", count);
        editor.apply();
    }
    
    public int getMaxWarnings() {
        return pref.getInt("max_warnings", 3);
    }
    
    public void setSnoozeTime(int minutes) {
        editor.putInt("snooze_time", minutes);
        editor.apply();
    }
    
    public int getSnoozeTime() {
        return pref.getInt("snooze_time", 1);
    }
    
    public void setWarningCount(String packageName, int count) {
        editor.putInt("warning_count_" + packageName, count);
        editor.apply();
    }
    
    public int getWarningCount(String packageName) {
        // Reset count if a new day (simple approach: we rely on usageToday resetting, so we should actually check date or just reset if usage is low)
        // For now, we return the count. To be perfect, we should clear it at midnight.
        return pref.getInt("warning_count_" + packageName, 0);
    }
    
    public void setLastCooldown(String packageName, long timeInMillis) {
        editor.putLong("last_cooldown_" + packageName, timeInMillis);
        editor.apply();
    }
    
    public long getLastCooldown(String packageName) {
        return pref.getLong("last_cooldown_" + packageName, 0);
    }

    public String getRawCustomMessage(int stage) {
        return pref.getString("custom_msg_" + stage, "");
    }
    
    public String getCustomMessage(int stage) {
        String msg = pref.getString("custom_msg_" + stage, "");
        if (msg.isEmpty()) {
            java.util.Random rnd = new java.util.Random();
            String[] s1 = {"ওস্তাদ, একটু ব্রেক নাও!", "রেস্ট নাও ভাই!", "আর কতক্ষণ? একটু থামো!", "চোখ ব্যথা করবে তো!"};
            String[] s2 = {"ভার্চুয়াল থাপ্পড় খাও!", "এখনো দেখছো? কান ধরো!", "বন্ধ করো ভাই!", "আর রিলস না!"};
            String[] s3 = {"লাথি মোড অন!", "খবর আছে এবার!", "মোবাইল ছুঁড়ে ফেলো!", "আর মাত্র কয়েক সেকেন্ড!"};
            String[] s4 = {"Galib হতাশ! আজকের সময় শেষ!", "অ্যাপ ব্লক করা হলো!", "যাও ঘুমিয়ে পড়ো!", "আজকের মত ছুটি!"};
            
            switch (stage) {
                case 1: return s1[rnd.nextInt(s1.length)];
                case 2: return s2[rnd.nextInt(s2.length)];
                case 3: return s3[rnd.nextInt(s3.length)];
                case 4: return s4[rnd.nextInt(s4.length)];
            }
        }
        return msg;
    }
    
    public void setCustomGifPath(String path) {
        editor.putString("custom_gif_path", path);
        editor.apply();
    }
    
    public String getCustomGifPath() {
        return pref.getString("custom_gif_path", "");
    }
    
    public void setCustomSoundPath(String path) {
        editor.putString("custom_sound_path", path);
        editor.apply();
    }
    
    public String getCustomSoundPath() {
        return pref.getString("custom_sound_path", "");
    }
}
