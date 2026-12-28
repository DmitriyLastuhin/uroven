package com.noillicedert.uroven;

import android.content.Context;
import android.content.SharedPreferences;

/** Небольшое хранилище настроек приложения. */
public final class Prefs {
    private static final String FILE = "uroven_prefs";
    private static final String KEY_LOW_VISION = "low_vision";
    private static final String KEY_SOUND = "sound_enabled";
    private static final String KEY_DIRECTION_HINTS = "direction_hints";
    private static final String KEY_MODE = "mode";
    private static final String KEY_CALIBRATION_X = "calibration_x";
    private static final String KEY_CALIBRATION_Y = "calibration_y";
    private static final String KEY_CALIBRATION_Z = "calibration_z";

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

    public static boolean areDirectionHintsEnabled(Context context) {
        return prefs(context).getBoolean(KEY_DIRECTION_HINTS, false);
    }

    public static void setDirectionHintsEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_DIRECTION_HINTS, enabled).apply();
    }

    /** @return сохранённый опорный вектор или null, если калибровка выключена. */
    public static float[] getCalibrationReference(Context context) {
        SharedPreferences store = prefs(context);
        if (!store.contains(KEY_CALIBRATION_X)) {
            return null;
        }
        return new float[]{
                store.getFloat(KEY_CALIBRATION_X, 0f),
                store.getFloat(KEY_CALIBRATION_Y, 0f),
                store.getFloat(KEY_CALIBRATION_Z, 1f)
        };
    }

    public static void setCalibrationReference(Context context, float x, float y, float z) {
        prefs(context).edit()
                .putFloat(KEY_CALIBRATION_X, x)
                .putFloat(KEY_CALIBRATION_Y, y)
                .putFloat(KEY_CALIBRATION_Z, z)
                .apply();
    }

    public static void clearCalibrationReference(Context context) {
        prefs(context).edit()
                .remove(KEY_CALIBRATION_X)
                .remove(KEY_CALIBRATION_Y)
                .remove(KEY_CALIBRATION_Z)
                .apply();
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
