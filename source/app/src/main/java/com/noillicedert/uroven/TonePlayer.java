package com.noillicedert.uroven;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;
import android.util.Log;

/**
 * Синтезирует звук наведения прямо в PCM и проигрывает его через AudioTrack.
 *
 * Далеко от ровного положения — частые короткие щелчки. По мере выравнивания
 * интервал между щелчками растёт. При ровном положении звучит непрерывный тон.
 * Громкость — мультимедийная (USAGE_MEDIA).
 */
public final class TonePlayer {
    private static final String TAG = "UrovenTone";
    private static final int SAMPLE_RATE = 48000;
    private static final int PCM_BYTES_PER_SAMPLE = 2;
    private static final int BUFFER_DURATION_MS = 100;
    private static final int CLICK_DURATION_MS = 35;
    private static final int LEVEL_CHUNK_MS = 50;
    private static final float CLICK_FREQUENCY_HZ = 1320f;
    private static final float LEVEL_FREQUENCY_HZ = 880f;
    private static final float CLICK_AMPLITUDE = 0.45f;
    private static final float LEVEL_AMPLITUDE = 0.22f;

    private final short[] clickSamples;
    private final short[] levelSamples;
    private final Object lock = new Object();

    private volatile boolean running;
    private volatile boolean levelMode;
    private volatile int intervalMs = LevelMath.MAX_CLICK_INTERVAL_MS;
    private Thread thread;
    private volatile AudioTrack activeTrack;
    private volatile int discardedToneTransitions;

    public TonePlayer() {
        clickSamples = createClick();
        levelSamples = createLevelChunk();
    }

    public void setState(boolean level, float angleDegrees) {
        levelMode = level;
        intervalMs = LevelMath.clickIntervalMs(angleDegrees);
    }

    public void start() {
        synchronized (lock) {
            if (running) {
                return;
            }
            running = true;
            Thread t = new Thread(this::runLoop, "Uroven-tone");
            t.setDaemon(true);
            thread = t;
            t.start();
        }
    }

    public void stop() {
        Thread t;
        synchronized (lock) {
            running = false;
            t = thread;
            thread = null;
        }
        if (t != null && t != Thread.currentThread()) {
            try {
                t.join(700);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public boolean isRunning() {
        return running;
    }

    private void runLoop() {
        AudioTrack track = null;
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
            int minBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            int bufferBytes = guidanceBufferBytes(Math.max(0, minBuffer));

            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            AudioFormat format = new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build();
            track = new AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build();
            activeTrack = track;
            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                return;
            }
            track.play();

            long nextClickNs = System.nanoTime();
            boolean wasLevel = false;
            boolean writeOk = true;
            while (running && writeOk) {
                if (levelMode) {
                    wasLevel = true;
                    writeOk = writeBlocking(track, levelSamples);
                    nextClickNs = System.nanoTime();
                } else {
                    if (wasLevel) {
                        wasLevel = false;
                        // pause + flush немедленно выбрасывает ещё не проигранный
                        // непрерывный тон. Без этого он звучал бы из очереди
                        // AudioTrack уже после отклонения от ровного положения.
                        if (!discardQueuedAudio(track)) {
                            writeOk = false;
                            continue;
                        }
                        discardedToneTransitions++;
                        nextClickNs = System.nanoTime();
                    }
                    long now = System.nanoTime();
                    if (now >= nextClickNs) {
                        writeOk = writeBlocking(track, clickSamples);
                        nextClickNs = now + intervalMs * 1_000_000L;
                    } else {
                        long sleepMs = (nextClickNs - now) / 1_000_000L;
                        sleepMs = Math.max(1L, Math.min(20L, sleepMs));
                        try {
                            Thread.sleep(sleepMs);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
            }
            stopImmediately(track);
        } catch (Throwable error) {
            // Звук — вспомогательная функция: молчание не должно ронять экран.
            Log.w(TAG, "Tone guidance failed", error);
        } finally {
            running = false;
            activeTrack = null;
            if (track != null) {
                try {
                    track.release();
                } catch (Throwable ignored) {
                    // Ничего дополнительного сделать нельзя.
                }
            }
        }
    }

    /** Пакетный доступ для инструментальной проверки звукового движка. */
    AudioTrack getActiveTrackForTest() {
        return activeTrack;
    }

    int getDiscardedToneTransitionsForTest() {
        return discardedToneTransitions;
    }

    /**
     * Буфер нужен лишь как запас против недополнения между записями: 100 мс.
     * Раньше здесь получалось 100 секунд, и тон продолжал играть из очереди
     * после отклонения. Минимальный размер, требуемый устройством, соблюдаем.
     */
    static int guidanceBufferBytes(int minBuffer) {
        int target = SAMPLE_RATE * PCM_BYTES_PER_SAMPLE * BUFFER_DURATION_MS / 1000;
        return Math.max(minBuffer, target);
    }

    /** Играем дальше с пустой очереди, начиная со следующего щелчка. */
    private static boolean discardQueuedAudio(AudioTrack track) {
        try {
            track.pause();
            track.flush();
            track.play();
            return true;
        } catch (IllegalStateException error) {
            return false;
        }
    }

    private static void stopImmediately(AudioTrack track) {
        try {
            track.pause();
            track.flush();
            track.stop();
        } catch (IllegalStateException ignored) {
            // Дорожка уже остановлена или не была запущена.
        }
    }

    private static boolean writeBlocking(AudioTrack track, short[] samples) {
        return track.write(samples, 0, samples.length, AudioTrack.WRITE_BLOCKING) >= 0;
    }

    private static short[] createClick() {
        int count = SAMPLE_RATE * CLICK_DURATION_MS / 1000;
        short[] samples = new short[count];
        double duration = count / (double) SAMPLE_RATE;
        for (int i = 0; i < count; i++) {
            double t = i / (double) SAMPLE_RATE;
            double attack = Math.min(1.0, t / 0.001);
            double decay = Math.exp(-t / 0.006);
            double tail = Math.min(1.0, (duration - t) / 0.005);
            double envelope = attack * decay * tail;
            double value = Math.sin(2.0 * Math.PI * CLICK_FREQUENCY_HZ * t) * envelope;
            samples[i] = (short) Math.round(value * CLICK_AMPLITUDE * Short.MAX_VALUE);
        }
        return samples;
    }

    private static short[] createLevelChunk() {
        int count = SAMPLE_RATE * LEVEL_CHUNK_MS / 1000;
        short[] samples = new short[count];
        for (int i = 0; i < count; i++) {
            double t = i / (double) SAMPLE_RATE;
            double value = Math.sin(2.0 * Math.PI * LEVEL_FREQUENCY_HZ * t);
            samples[i] = (short) Math.round(value * LEVEL_AMPLITUDE * Short.MAX_VALUE);
        }
        return samples;
    }
}
