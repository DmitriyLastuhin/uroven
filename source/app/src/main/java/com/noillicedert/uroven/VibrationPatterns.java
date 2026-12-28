package com.noillicedert.uroven;

/** Длительности вибрации, не требующие Android API для проверки. */
final class VibrationPatterns {
    static final long BRIEF_MS = 35L;
    static final long REGULAR_PULSE_MS = 60L;
    static final long SCREEN_DOWN_PULSE_MS = 140L;
    static final long SCREEN_DOWN_GAP_MS = 80L;
    static final int SCREEN_DOWN_AMPLITUDE = 255;

    private VibrationPatterns() {
    }

    static boolean useScreenDownPattern(LevelMath.Mode mode, float gravityZ) {
        return mode == LevelMath.Mode.HORIZONTAL && gravityZ < 0f;
    }

    /** Два длинных импульса с короткой паузой вместо одного короткого. */
    static long[] screenDownTimings() {
        return new long[]{0L, SCREEN_DOWN_PULSE_MS, SCREEN_DOWN_GAP_MS,
                SCREEN_DOWN_PULSE_MS};
    }

    static int[] screenDownAmplitudes() {
        return new int[]{0, SCREEN_DOWN_AMPLITUDE, 0, SCREEN_DOWN_AMPLITUDE};
    }
}
