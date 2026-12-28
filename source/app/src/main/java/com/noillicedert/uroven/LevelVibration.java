package com.noillicedert.uroven;

/**
 * Один непрерывный вибрационный сигнал для ровного положения.
 * Цикл состоит из нулевой задержки и включённого участка; повтор с нулевого
 * индекса сразу запускает следующий участок без паузы.
 */
final class LevelVibration {
    static final long CYCLE_MS = 1000L;
    static final int AMPLITUDE = 255;
    static final int REPEAT_FROM_START = 0;

    private LevelVibration() {
    }

    static long[] timings() {
        return new long[]{0L, CYCLE_MS};
    }

    static int[] amplitudes() {
        return new int[]{0, AMPLITUDE};
    }
}
