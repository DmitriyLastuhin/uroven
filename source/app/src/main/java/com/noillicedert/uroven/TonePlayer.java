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
    /** Плавное нарастание и затухание тона, чтобы не было щелчков на краях. */
    static final int LEVEL_FADE_FRAMES = SAMPLE_RATE * 15 / 1000;
    /** Впереди держим лишь малую часть буфера: затухание не ждёт его целиком. */
    private static final int LEVEL_LOOKAHEAD_FRAMES = SAMPLE_RATE * 20 / 1000;
    private static final int LEVEL_WRITE_BLOCK_FRAMES = SAMPLE_RATE * 4 / 1000;
    /** Запас на задержку вывода перед тем, как очистить очередь после затухания. */
    private static final long LEVEL_RELEASE_MARGIN_NS = 30_000_000L;
    private static final float CLICK_FREQUENCY_HZ = 1320f;
    private static final float LEVEL_FREQUENCY_HZ = 880f;
    private static final float CLICK_AMPLITUDE = 0.45f;
    private static final float LEVEL_AMPLITUDE = 0.22f;

    private final short[] clickSamples;
    private final Object lock = new Object();

    private volatile boolean running;
    private volatile boolean levelMode;
    private volatile int intervalMs = LevelMath.MAX_CLICK_INTERVAL_MS;
    private Thread thread;
    private volatile AudioTrack activeTrack;
    private volatile int discardedToneTransitions;

    public TonePlayer() {
        clickSamples = createClick();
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

            LevelToneGenerator tone = new LevelToneGenerator();
            long toneStartedNs = 0L;
            long nextClickNs = System.nanoTime();
            boolean wasLevel = false;
            boolean writeOk = true;
            while (running && writeOk) {
                if (levelMode) {
                    if (!wasLevel) {
                        wasLevel = true;
                        tone.beginTone();
                        toneStartedNs = System.nanoTime();
                    }
                    writeOk = pumpLevelTone(track, tone, toneStartedNs);
                    nextClickNs = System.nanoTime();
                } else {
                    if (wasLevel) {
                        // pause + flush немедленно выбрасывает ещё не проигранный
                        // тон. Перед этим короткое затухание доводит волну до нуля,
                        // иначе срез на середине амплитуды слышен как щелчок.
                        if (!finishLevelTone(track, tone, toneStartedNs)) {
                            writeOk = false;
                            continue;
                        }
                        wasLevel = false;
                        if (!discardQueuedAudio(track)) {
                            writeOk = false;
                            continue;
                        }
                        discardedToneTransitions++;
                        nextClickNs = System.nanoTime();
                    }
                    long now = System.nanoTime();
                    if (now >= nextClickNs) {
                        int written = writeBlocking(track, clickSamples);
                        if (written < 0) {
                            writeOk = false;
                        } else {
                            nextClickNs = now + intervalMs * 1_000_000L;
                        }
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
            if (wasLevel && writeOk) {
                finishLevelTone(track, tone, toneStartedNs);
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

    /**
     * Пишем непрерывный тон небольшими блоками по часам, поддерживая короткую
     * очередь около 20 мс. Так при выходе из нуля остаётся немного уже
     * записанного тона, за которым успевает встать плавное затухание.
     */
    private boolean pumpLevelTone(AudioTrack track, LevelToneGenerator tone, long toneStartedNs)
            throws InterruptedException {
        while (running && levelMode) {
            long elapsedNs = System.nanoTime() - toneStartedNs;
            long budgetFrames = elapsedNs * SAMPLE_RATE / 1_000_000_000L
                    + LEVEL_LOOKAHEAD_FRAMES;
            long toWrite = budgetFrames - tone.framesGenerated();
            if (toWrite <= 0L) {
                Thread.sleep(1L);
                continue;
            }
            int frames = (int) Math.min(LEVEL_WRITE_BLOCK_FRAMES, toWrite);
            short[] block = new short[frames];
            tone.fillNext(block);
            int written = writeBlocking(track, block);
            if (written != frames) {
                return false;
            }
        }
        return true;
    }

    /** Дописываем затухание после последнего полного отсчёта и даём ему прозвучать. */
    private static boolean finishLevelTone(AudioTrack track, LevelToneGenerator tone,
                                           long toneStartedNs)
            throws InterruptedException {
        if (!tone.isReleasing()) {
            tone.beginRelease();
        }
        long remaining = tone.releaseRemaining();
        if (remaining <= 0L) {
            return true;
        }
        short[] tail = new short[(int) remaining];
        tone.fillNext(tail);
        if (writeBlocking(track, tail) != tail.length) {
            return false;
        }
        // Последний запланированный отсчёт огибающей равен нулю. Ждём его
        // воспроизведения с небольшим запасом на задержку вывода и только потом
        // очищаем очередь; так среза волны на ненулевой амплитуде нет.
        long finishNs = toneStartedNs
                + tone.framesGenerated() * 1_000_000_000L / SAMPLE_RATE
                + LEVEL_RELEASE_MARGIN_NS;
        while (System.nanoTime() < finishNs) {
            Thread.sleep(1L);
        }
        return true;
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

    private static int writeBlocking(AudioTrack track, short[] samples) {
        return track.write(samples, 0, samples.length, AudioTrack.WRITE_BLOCKING);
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

    /**
     * Непрерывная синусоида с плавным нарастанием при входе в нуль и плавным
     * затуханием до нуля перед очисткой очереди. Огибающая — половина
     * косинуса: и значение, и наклон на её краях нулевые. Фаза синуса
     * непрерывна между любыми блоками записи.
     */
    static final class LevelToneGenerator {
        private long frameIndex;
        private long releaseStartFrame = -1L;
        private double releaseStartGain = 1.0;

        void beginTone() {
            frameIndex = 0L;
            releaseStartFrame = -1L;
            releaseStartGain = 1.0;
        }

        boolean isReleasing() {
            return releaseStartFrame >= 0L;
        }

        void beginRelease() {
            if (isReleasing()) {
                return;
            }
            releaseStartFrame = frameIndex;
            releaseStartGain = attackGain(frameIndex);
        }

        long releaseRemaining() {
            if (!isReleasing()) {
                return 0L;
            }
            long end = releaseStartFrame + LEVEL_FADE_FRAMES + 1L;
            return Math.max(0L, end - frameIndex);
        }

        long framesGenerated() {
            return frameIndex;
        }

        private static double attackGain(long frame) {
            if (frame >= LEVEL_FADE_FRAMES) {
                return 1.0;
            }
            return 0.5 - 0.5 * Math.cos(Math.PI * frame / (double) LEVEL_FADE_FRAMES);
        }

        void fillNext(short[] out) {
            for (int i = 0; i < out.length; i++) {
                double gain = 1.0;
                if (isReleasing()) {
                    long elapsed = frameIndex - releaseStartFrame;
                    if (elapsed >= LEVEL_FADE_FRAMES) {
                        gain = 0.0;
                    } else {
                        gain = releaseStartGain
                                * (0.5 + 0.5 * Math.cos(
                                        Math.PI * elapsed / (double) LEVEL_FADE_FRAMES));
                    }
                } else {
                    gain = attackGain(frameIndex);
                }
                double phase = 2.0 * Math.PI * LEVEL_FREQUENCY_HZ
                        * frameIndex / (double) SAMPLE_RATE;
                double value = Math.sin(phase) * gain;
                out[i] = (short) Math.round(value * LEVEL_AMPLITUDE * Short.MAX_VALUE);
                frameIndex++;
            }
        }
    }
}
