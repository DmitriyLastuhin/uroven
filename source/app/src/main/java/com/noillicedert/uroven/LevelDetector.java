package com.noillicedert.uroven;

/**
 * Гистерезис ровного положения: вход при 0,20°, выход при 0,30°.
 * Вход подтверждается тремя последовательными отсчётами, чтобы шум датчика
 * не вызывал ложных объявлений «Ровно».
 */
public final class LevelDetector {
    private static final int CONFIRM_SAMPLES = 3;
    private boolean level;
    private int nearCount;

    /** @return true ровно в тот отсчёт, когда подтвердился вход в ровное положение. */
    public boolean update(float angleDeg) {
        if (Float.isNaN(angleDeg)) {
            level = false;
            nearCount = 0;
            return false;
        }
        if (level) {
            if (angleDeg > LevelMath.EXIT_LEVEL_DEG) {
                level = false;
                nearCount = 0;
            }
            return false;
        }
        if (angleDeg <= LevelMath.ENTER_LEVEL_DEG) {
            nearCount++;
            if (nearCount >= CONFIRM_SAMPLES) {
                level = true;
                nearCount = 0;
                return true;
            }
        } else {
            nearCount = 0;
        }
        return false;
    }

    public boolean isLevel() {
        return level;
    }

    public void reset() {
        level = false;
        nearCount = 0;
    }
}
