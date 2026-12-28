package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelVibrationTest {
    @Test
    public void oneConstantAmplitudeSegmentRepeatsWithoutPause() {
        long[] timings = LevelVibration.timings();
        int[] amplitudes = LevelVibration.amplitudes();
        assertEquals(2, timings.length);
        assertEquals(timings.length, amplitudes.length);
        assertEquals("первый участок — нулевая задержка перед стартом",
                0L, timings[0]);
        assertEquals("второй участок — включённая вибрация", 1000L, timings[1]);
        assertEquals(0, amplitudes[0]);
        assertEquals(255, amplitudes[1]);
        assertEquals("цикл повторяется с первого участка",
                LevelVibration.REPEAT_FROM_START, 0);
        assertEquals("одна амплитуда на всём включённом участке",
                amplitudes[1], LevelVibration.AMPLITUDE);
        assertTrue(timings[1] > 0L);
    }

    @Test
    public void thereAreNoShortPulsesOrGapsInsideLevelSignal() {
        long[] timings = LevelVibration.timings();
        int[] amplitudes = LevelVibration.amplitudes();
        int enabledSegments = 0;
        for (int amplitude : amplitudes) {
            if (amplitude > 0) {
                enabledSegments++;
            }
        }
        assertEquals("включён ровно один непрерывный участок", 1, enabledSegments);
        assertEquals("он занимает весь повторяющийся цикл", timings[1],
                LevelVibration.CYCLE_MS);
    }
}
