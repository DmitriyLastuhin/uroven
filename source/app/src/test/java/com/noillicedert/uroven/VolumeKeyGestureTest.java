package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class VolumeKeyGestureTest {
    @Test
    public void longHoldRequestsSpeechAndConsumesRelease() {
        VolumeKeyGesture gesture = new VolumeKeyGesture();
        gesture.press(VolumeKeyGesture.DIRECTION_UP, 1000L);
        assertEquals(VolumeKeyGesture.Action.NONE, gesture.fire(1649L));
        assertEquals(VolumeKeyGesture.Action.SPEAK, gesture.fire(1650L));
        assertEquals(VolumeKeyGesture.Action.NONE, gesture.release());
    }

    @Test
    public void shortHoldStillAdjustsMediaVolume() {
        VolumeKeyGesture gesture = new VolumeKeyGesture();
        gesture.press(VolumeKeyGesture.DIRECTION_DOWN, 1000L);
        assertEquals(VolumeKeyGesture.Action.NONE, gesture.fire(1100L));
        assertEquals(VolumeKeyGesture.Action.VOLUME_DOWN, gesture.release());
        assertEquals(VolumeKeyGesture.Action.NONE, gesture.release());

        gesture.press(VolumeKeyGesture.DIRECTION_UP, 2000L);
        assertEquals(VolumeKeyGesture.Action.VOLUME_UP, gesture.release());
    }

    @Test
    public void repeatedDownAndCancelDoNotDoubleFire() {
        VolumeKeyGesture gesture = new VolumeKeyGesture();
        gesture.press(VolumeKeyGesture.DIRECTION_UP, 1000L);
        gesture.press(VolumeKeyGesture.DIRECTION_DOWN, 1200L);
        assertEquals(VolumeKeyGesture.Action.SPEAK, gesture.fire(1650L));
        assertEquals(VolumeKeyGesture.Action.NONE, gesture.fire(1700L));

        gesture.cancel();
        assertEquals(VolumeKeyGesture.Action.NONE, gesture.fire(3000L));
        assertEquals(VolumeKeyGesture.Action.NONE, gesture.release());
    }
}
