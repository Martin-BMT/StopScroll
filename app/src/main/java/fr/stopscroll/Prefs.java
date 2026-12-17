package fr.stopscroll;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String BLOCK_REELS = "block_reels";
    static final String BLOCK_SHORTS = "block_shorts";
    static final String ALLOW_DM_REELS = "allow_dm_reels";
    static final String COUNT_REELS = "count_reels";
    static final String COUNT_SHORTS = "count_shorts";

    private Prefs() { }

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("stopscroll", Context.MODE_PRIVATE);
    }

    static void increment(Context c, String key) {
        SharedPreferences p = get(c);
        p.edit().putInt(key, p.getInt(key, 0) + 1).apply();
    }
}
