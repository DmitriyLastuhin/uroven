package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

public class DirectionCueTest {
    private static final LevelMath.Hint TOP = LevelMath.Hint.HORIZONTAL_RAISE_TOP;
    private static final LevelMath.Hint BOTTOM = LevelMath.Hint.HORIZONTAL_RAISE_BOTTOM;

    @Test
    public void hintIsAnnouncedOnlyAfterStablePeriod() {
        DirectionCue cues = new DirectionCue();
        assertNull(cues.update(TOP, false, 0L));
        assertNull(cues.update(TOP, false, 349L));
        assertSame(TOP, cues.update(TOP, false, 350L));
    }

    @Test
    public void sameStableDirectionIsNotRepeated() {
        DirectionCue cues = new DirectionCue();
        cues.update(TOP, false, 0L);
        assertSame(TOP, cues.update(TOP, false, 350L));
        assertNull(cues.update(TOP, false, 500L));
        assertNull(cues.update(TOP, false, 5000L));
    }

    @Test
    public void levelResetsSoNextExitAnnouncesDirectionAgain() {
        DirectionCue cues = new DirectionCue();
        cues.update(TOP, false, 0L);
        assertSame(TOP, cues.update(TOP, false, 350L));
        assertNull(cues.update(TOP, true, 400L));
        assertNull(cues.update(TOP, false, 500L));
        assertSame(TOP, cues.update(TOP, false, 850L));
    }

    @Test
    public void shortFlickerDoesNotAnnounceOrForgetLastDirection() {
        DirectionCue cues = new DirectionCue();
        assertNull(cues.update(TOP, false, 0L));
        assertNull(cues.update(BOTTOM, false, 200L));
        assertNull(cues.update(TOP, false, 300L));
        assertNull(cues.update(TOP, false, 649L));
        assertSame(TOP, cues.update(TOP, false, 650L));
        assertNull("после короткой вспышки прежнее направление не повторяется",
                cues.update(TOP, false, 1000L));
    }

    @Test
    public void differentDirectionRespectsMinimumInterval() {
        DirectionCue cues = new DirectionCue();
        cues.update(TOP, false, 0L);
        assertSame(TOP, cues.update(TOP, false, 350L));
        assertNull(cues.update(BOTTOM, false, 360L));
        assertNull(cues.update(BOTTOM, false, 710L));
        assertNull(cues.update(BOTTOM, false, 1249L));
        assertSame(BOTTOM, cues.update(BOTTOM, false, 1250L));
    }

    @Test
    public void invalidHintBreaksStableDirection() {
        DirectionCue cues = new DirectionCue();
        assertNull(cues.update(TOP, false, 0L));
        assertNull(cues.update(LevelMath.Hint.HORIZONTAL_STEEP, false, 300L));
        assertNull(cues.update(TOP, false, 400L));
        assertNull(cues.update(TOP, false, 749L));
        assertSame(TOP, cues.update(TOP, false, 750L));
    }

    @Test
    public void onlyActionableDirectionsAreAnnounced() {
        assertEquals(true, DirectionCue.isDirectionHint(TOP));
        assertEquals(true, DirectionCue.isDirectionHint(LevelMath.Hint.HORIZONTAL_RAISE_LEFT));
        assertEquals(true, DirectionCue.isDirectionHint(LevelMath.Hint.HORIZONTAL_RAISE_RIGHT));
        assertEquals(true, DirectionCue.isDirectionHint(
                LevelMath.Hint.HORIZONTAL_RAISE_TOP_LEFT));
        assertEquals(true, DirectionCue.isDirectionHint(
                LevelMath.Hint.HORIZONTAL_RAISE_TOP_RIGHT));
        assertEquals(true, DirectionCue.isDirectionHint(
                LevelMath.Hint.HORIZONTAL_RAISE_BOTTOM_LEFT));
        assertEquals(true, DirectionCue.isDirectionHint(
                LevelMath.Hint.HORIZONTAL_RAISE_BOTTOM_RIGHT));
        assertEquals(true, DirectionCue.isDirectionHint(LevelMath.Hint.SIDE_RAISE_BOTTOM));
        assertEquals(true, DirectionCue.isDirectionHint(
                LevelMath.Hint.VERTICAL_TILT_TOWARD_SELF));
        assertEquals(false, DirectionCue.isDirectionHint(LevelMath.Hint.HORIZONTAL_STEEP));
        assertEquals(false, DirectionCue.isDirectionHint(LevelMath.Hint.VERTICAL_INVERTED));
        assertEquals(false, DirectionCue.isDirectionHint(LevelMath.Hint.NO_SIGNAL));
        assertEquals(false, DirectionCue.isDirectionHint(null));
    }
}
