package com.noillicedert.uroven;

import android.content.Context;
import android.content.SharedPreferences;

/** Небольшое хранилище настроек приложения. */
public final class Prefs {
    private static final String FILE = "uroven_prefs";
    private static final String KEY_LOW_VISION = "low_vision";
    private static final String KEY_SOUND = "sound_enabled";
    private static final String KEY_MODE = "mode";

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean isLowVision(Context context) {
        return prefs(context).getBoolean(KEY_LOW_VISION, false);
    }

    public static void setLowVision(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_LOW_VISION, enabled).apply();
    }

    public static boolean isSoundEnabled(Context context) {
        return prefs(context).getBoolean(KEY_SOUND, false);
    }

    public static void setSoundEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_SOUND, enabled).apply();
    }

    public static LevelMath.Mode getMode(Context context) {
        String value = prefs(context).getString(KEY_MODE, "horizontal");
        if ("vertical".equals(value)) {
            return LevelMath.Mode.VERTICAL;
        }
        if ("side".equals(value)) {
            return LevelMath.Mode.SIDE;
        }
        return LevelMath.Mode.HORIZONTAL;
    }

    public static void setMode(Context context, LevelMath.Mode mode) {
        String value;
        if (mode == LevelMath.Mode.VERTICAL) {
            value = "vertical";
        } else if (mode == LevelMath.Mode.SIDE) {
            value = "side";
        } else {
            value = "horizontal";
        }
        prefs(context).edit().putString(KEY_MODE, value).apply();
    }
}
