package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;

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
}
