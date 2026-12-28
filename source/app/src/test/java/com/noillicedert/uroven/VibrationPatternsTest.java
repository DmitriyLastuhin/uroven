package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VibrationPatternsTest {
    @Test
    public void screenDownUsesTwoLongerPulses() {
        long[] timings = VibrationPatterns.screenDownTimings();
        int[] amplitudes = VibrationPatterns.screenDownAmplitudes();
        assertEquals(4, timings.length);
        assertEquals(timings.length, amplitudes.length);
        assertTrue("каждый импульс длиннее обычного",
                VibrationPatterns.SCREEN_DOWN_PULSE_MS
                        > VibrationPatterns.REGULAR_PULSE_MS);
        long total = 0L;
        int pulses = 0;
        for (int i = 0; i < timings.length; i++) {
            total += timings[i];
            if (amplitudes[i] > 0) {
                pulses++;
            }
        }
        assertEquals(2, pulses);
        assertEquals(360L, total);
        assertTrue("два импульса заметно длиннее обычного",
                timings[1] + timings[3] > VibrationPatterns.REGULAR_PULSE_MS);
        assertEquals(VibrationPatterns.SCREEN_DOWN_AMPLITUDE, amplitudes[1]);
        assertEquals(VibrationPatterns.SCREEN_DOWN_AMPLITUDE, amplitudes[3]);
    }

    @Test
    public void screenDownPatternOnlyForHorizontalBelowZero() {
        assertTrue(VibrationPatterns.useScreenDownPattern(
                LevelMath.Mode.HORIZONTAL, -9.8f));
        assertFalse(VibrationPatterns.useScreenDownPattern(
                LevelMath.Mode.HORIZONTAL, 9.8f));
        assertFalse(VibrationPatterns.useScreenDownPattern(LevelMath.Mode.VERTICAL, -9.8f));
        assertFalse(VibrationPatterns.useScreenDownPattern(LevelMath.Mode.SIDE, -9.8f));
        assertFalse(VibrationPatterns.useScreenDownPattern(LevelMath.Mode.HORIZONTAL, 0f));
    }
}
