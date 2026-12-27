package com.noillicedert.uroven;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelDetectorTest {
    @Test
    public void levelNeedsThreeNearSamples() {
        LevelDetector detector = new LevelDetector();
        assertFalse(detector.update(0.1f));
        assertFalse(detector.update(0.1f));
        assertTrue(detector.update(0.1f));
        assertTrue(detector.isLevel());
        assertFalse(detector.update(0.1f));
    }

    @Test
    public void singleNearSampleDoesNotTriggerLevel() {
        LevelDetector detector = new LevelDetector();
        assertFalse(detector.update(0.1f));
        assertFalse(detector.update(0.1f));
        assertFalse(detector.update(1f));
        assertFalse(detector.update(0.1f));
        assertFalse(detector.update(0.1f));
        assertFalse(detector.isLevel());
    }

    @Test
    public void hysteresisKeepsLevelUntilExitThreshold() {
        LevelDetector detector = new LevelDetector();
        detector.update(0.1f);
        detector.update(0.1f);
        assertTrue(detector.update(0.1f));

        assertFalse(detector.update(0.25f));
        assertTrue(detector.isLevel());
        assertFalse(detector.update(0.30f));
        assertTrue(detector.isLevel());
        assertFalse(detector.update(0.31f));
        assertFalse(detector.isLevel());
    }

    @Test
    public void levelCanBeConfirmedAgainAfterLeaving() {
        LevelDetector detector = new LevelDetector();
        detector.update(0.1f);
        detector.update(0.1f);
        assertTrue(detector.update(0.1f));
        detector.update(1f);

        assertFalse(detector.update(0.1f));
        assertFalse(detector.update(0.1f));
        assertTrue(detector.update(0.1f));
        assertTrue(detector.isLevel());
    }

    @Test
    public void resetAndNaNClearState() {
        LevelDetector detector = new LevelDetector();
        detector.update(0.1f);
        detector.update(0.1f);
        detector.update(0.1f);
        assertTrue(detector.isLevel());

        detector.reset();
        assertFalse(detector.isLevel());

        detector.update(0.1f);
        detector.update(0.1f);
        detector.update(Float.NaN);
        assertFalse(detector.isLevel());
        assertFalse(detector.update(0.1f));
    }
}
