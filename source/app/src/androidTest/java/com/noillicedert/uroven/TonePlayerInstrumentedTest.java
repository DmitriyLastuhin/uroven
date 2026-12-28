package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.media.AudioTrack;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Регрессия: тон «Ровно» не должен оставаться в очереди после отклонения. */
@RunWith(AndroidJUnit4.class)
public class TonePlayerInstrumentedTest {
    private static final String TAG = "UrovenToneTest";

    @Test
    public void levelToneIsDiscardedPromptlyOnDeviation() throws Exception {
        TonePlayer player = new TonePlayer();
        try {
            player.setState(true, 0f);
            player.start();

            AudioTrack track = waitForPlayingTrack(player);
            assertNotNull("AudioTrack не запустился", track);
            int bufferFrames = track.getBufferSizeInFrames();
            Log.i(TAG, "bufferFrames=" + bufferFrames + " ("
                    + (bufferFrames * 1000L / 48000L) + " мс)");
            assertTrue("Буфер аудиодорожки хранит слишком длинный сигнал: "
                            + bufferFrames + " кадров",
                    bufferFrames > 0 && bufferFrames <= 48000);

            // Даём непрерывному тону заполнить буфер и заблокировать поток записи.
            Thread.sleep(400);
            int flushedBefore = player.getDiscardedToneTransitionsForTest();
            long changedAt = System.nanoTime();
            player.setState(false, 5f);
            while (player.getDiscardedToneTransitionsForTest() == flushedBefore
                    && System.nanoTime() - changedAt < 1_000_000_000L) {
                Thread.sleep(5);
            }
            long elapsedMs = (System.nanoTime() - changedAt) / 1_000_000L;
            assertEquals("Переход в режим щелчков не сбросил очередь тона",
                    flushedBefore + 1, player.getDiscardedToneTransitionsForTest());
            Log.i(TAG, "tone discarded after " + elapsedMs + " мс");
            assertTrue("Очередь тона сброшена слишком поздно: " + elapsedMs + " мс",
                    elapsedMs < 1000);
            Thread.sleep(150);
            assertTrue("Звуковой движок должен продолжать работать в режиме щелчков",
                    player.isRunning());
            assertEquals("После сброса дорожка должна снова играть",
                    AudioTrack.PLAYSTATE_PLAYING,
                    player.getActiveTrackForTest().getPlayState());
        } finally {
            player.stop();
        }
    }

    private static AudioTrack waitForPlayingTrack(TonePlayer player) throws Exception {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (System.nanoTime() < deadline) {
            AudioTrack track = player.getActiveTrackForTest();
            if (track != null && track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING
                    && track.getBufferSizeInFrames() > 0) {
                return track;
            }
            Thread.sleep(10);
        }
        return null;
    }
}
