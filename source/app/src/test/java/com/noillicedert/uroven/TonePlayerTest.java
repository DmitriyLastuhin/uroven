package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TonePlayerTest {
    @Test
    public void guidanceBufferHoldsOnlyOneHundredMilliseconds() {
        int bytes = TonePlayer.guidanceBufferBytes(0);
        assertEquals(9600, bytes);
        int durationMs = bytes * 1000 / (48000 * 2);
        assertEquals(100, durationMs);
    }

    @Test
    public void guidanceBufferKeepsDeviceMinimumWhenItIsLarger() {
        assertEquals(50000, TonePlayer.guidanceBufferBytes(50000));
    }

    @Test
    public void levelToneStartsFromSilenceAndSmoothlyReachesFullAmplitude() {
        assertEquals("плавное нарастание 15 мс при 48 кГц", 720, TonePlayer.LEVEL_FADE_FRAMES);
        TonePlayer.LevelToneGenerator tone = new TonePlayer.LevelToneGenerator();
        tone.beginTone();
        short[] attack = new short[TonePlayer.LEVEL_FADE_FRAMES + 1];
        tone.fillNext(attack);

        assertEquals("первый отсчёт тона должен быть нулевым", 0, attack[0]);
        int earlyPeak = peak(attack, 0, TonePlayer.LEVEL_FADE_FRAMES / 6);
        int fullPeak = peak(attack, TonePlayer.LEVEL_FADE_FRAMES / 2, attack.length);
        assertTrue("в начале громкость должна плавно нарастать", earlyPeak > 0);
        assertTrue("к концу атаки амплитуда должна быть близка к рабочей",
                fullPeak > 6500);
        assertTrue("атака должна быть градуальной, а не ступенькой",
                fullPeak > earlyPeak * 5);
        assertTrue("даже на краю атаки нет резкого скачка между отсчётами",
                maxStep(attack) < 900);
    }

    @Test
    public void levelToneFadesOutToSilenceWithoutCuttingAWave() {
        TonePlayer.LevelToneGenerator tone = new TonePlayer.LevelToneGenerator();
        tone.beginTone();
        // 100 мс и ещё 14 кадров: к моменту обрыва фаза далека и от нуля, и от
        // максимума. Именно такой срез раньше давал щелчок.
        short[] steady = new short[4800 + 14];
        tone.fillNext(steady);
        tone.beginRelease();
        assertEquals(TonePlayer.LEVEL_FADE_FRAMES + 1, tone.releaseRemaining());
        short[] tail = new short[(int) tone.releaseRemaining()];
        tone.fillNext(tail);

        assertTrue("затухание должно начинаться с текущей амплитуды волны, а не с нуля",
                Math.abs(tail[0]) > 6000);
        assertEquals("последний отсчёт затухания должен быть ровно нулевым", 0,
                tail[TonePlayer.LEVEL_FADE_FRAMES]);
        int quietEnd = peak(tail, 650, tail.length);
        assertTrue("к концу затухания амплитуда должна быть мала", quietEnd < 300);
        assertTrue("затухание не должно содержать ступеньки или щелчка",
                maxStep(tail) < 900);
        assertEquals("после затухания новых отсчётов тона нет", 0L,
                tone.releaseRemaining());
    }

    @Test
    public void tonePhaseAndEnvelopeDoNotDependOnWriteBlockBoundaries() {
        short[] whole = new short[4814];
        TonePlayer.LevelToneGenerator one = new TonePlayer.LevelToneGenerator();
        one.beginTone();
        one.fillNext(whole);

        short[] split = new short[whole.length];
        TonePlayer.LevelToneGenerator many = new TonePlayer.LevelToneGenerator();
        many.beginTone();
        int[] sizes = {1, 7, 113, 240, 721, 373};
        int offset = 0;
        int index = 0;
        while (offset < split.length) {
            int count = Math.min(sizes[index++ % sizes.length], split.length - offset);
            short[] block = new short[count];
            many.fillNext(block);
            System.arraycopy(block, 0, split, offset, count);
            offset += count;
        }
        assertArrayEquals("разбиение записи не должно менять волну и огибающую", whole, split);

        one.beginRelease();
        many.beginRelease();
        short[] wholeTail = new short[(int) one.releaseRemaining()];
        short[] splitTail = new short[wholeTail.length];
        one.fillNext(wholeTail);
        offset = 0;
        while (offset < splitTail.length) {
            int count = Math.min(194, splitTail.length - offset);
            short[] block = new short[count];
            many.fillNext(block);
            System.arraycopy(block, 0, splitTail, offset, count);
            offset += count;
        }
        assertArrayEquals(wholeTail, splitTail);
    }

    private static int peak(short[] samples, int from, int to) {
        int result = 0;
        for (int i = from; i < to; i++) {
            result = Math.max(result, Math.abs((int) samples[i]));
        }
        return result;
    }

    private static int maxStep(short[] samples) {
        int result = 0;
        for (int i = 1; i < samples.length; i++) {
            result = Math.max(result, Math.abs((int) samples[i] - samples[i - 1]));
        }
        return result;
    }
}
