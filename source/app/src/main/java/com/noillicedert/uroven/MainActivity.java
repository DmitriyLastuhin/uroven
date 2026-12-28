package com.noillicedert.uroven;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.button.MaterialButton;

/** Главный и единственный рабочий экран уровня. */
public final class MainActivity extends BaseActivity implements SensorEventListener {
    private static final long VOLUME_FEEDBACK_MS = 35L;

    private TextView screenTitle;
    private TextView modeHeading;
    private RadioGroup modeGroup;
    private TextView instructionText;
    private TextView angleReadout;
    private TextView hintText;
    private MaterialButton speakButton;
    private SwitchCompat soundSwitch;
    private TextView soundHint;
    private SwitchCompat directionHintsSwitch;
    private TextView directionHintsHint;
    private SwitchCompat lowVisionSwitch;
    private MaterialButton calibrateButton;
    private MaterialButton resetCalibrationButton;
    private MaterialButton helpButton;

    private SensorManager sensorManager;
    private Sensor sensor;
    private boolean sensorRegistered;
    private boolean accelerometerFallback;
    private final GravityFilter gravityFilter = new GravityFilter();
    private final TiltCalibration calibration = new TiltCalibration();
    private final DirectionCue directionCue = new DirectionCue();
    private final VolumeKeyGesture volumeKeyGesture = new VolumeKeyGesture();
    private final Handler volumeKeyHandler = new Handler(Looper.getMainLooper());
    private final Runnable volumeHoldRunnable = this::onVolumeHoldElapsed;

    private LevelMath.Mode mode = LevelMath.Mode.HORIZONTAL;
    private final LevelDetector levelDetector = new LevelDetector();
    private LevelMath.Reading lastReading;
    private boolean hasReading;
    private boolean resumed;
    private boolean soundEnabled;
    private boolean directionHintsEnabled;
    private final LevelVibrationController levelVibration = new LevelVibrationController();
    private TonePlayer tonePlayer;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setUpScreen();
        bindViews();
        prepareAccessibility();

        tonePlayer = new TonePlayer();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
            if (sensor == null) {
                sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                accelerometerFallback = sensor != null;
            }
        }

        mode = Prefs.getMode(this);
        if (mode == LevelMath.Mode.VERTICAL) {
            modeGroup.check(R.id.modeVertical);
        } else if (mode == LevelMath.Mode.SIDE) {
            modeGroup.check(R.id.modeSide);
        } else {
            modeGroup.check(R.id.modeHorizontal);
        }
        updateInstruction();
        float[] calibrationReference = Prefs.getCalibrationReference(this);
        if (calibrationReference != null && !calibration.setReference(
                calibrationReference[0], calibrationReference[1], calibrationReference[2])) {
            Prefs.clearCalibrationReference(this);
        }

        soundEnabled = sensor != null && Prefs.isSoundEnabled(this);
        soundSwitch.setChecked(soundEnabled);
        if (sensor == null) {
            soundSwitch.setEnabled(false);
            showSensorUnavailable();
        } else {
            showWaiting();
        }
        directionHintsEnabled = Prefs.areDirectionHintsEnabled(this);
        directionHintsSwitch.setChecked(directionHintsEnabled);
        lowVisionSwitch.setChecked(Prefs.isLowVision(this));
        updateCalibrationControls();

        attachListeners();
    }

    private void bindViews() {
        screenTitle = findViewById(R.id.screenTitle);
        modeHeading = findViewById(R.id.modeHeading);
        modeGroup = findViewById(R.id.modeGroup);
        instructionText = findViewById(R.id.instructionText);
        angleReadout = findViewById(R.id.angleReadout);
        hintText = findViewById(R.id.hintText);
        speakButton = findViewById(R.id.speakButton);
        soundSwitch = findViewById(R.id.soundSwitch);
        soundHint = findViewById(R.id.soundHint);
        directionHintsSwitch = findViewById(R.id.directionHintsSwitch);
        directionHintsHint = findViewById(R.id.directionHintsHint);
        lowVisionSwitch = findViewById(R.id.lowVisionSwitch);
        calibrateButton = findViewById(R.id.calibrateButton);
        resetCalibrationButton = findViewById(R.id.resetCalibrationButton);
        helpButton = findViewById(R.id.helpButton);
    }

    private void prepareAccessibility() {
        Ui.markAsAccessibilityHeading(screenTitle);
        Ui.markAsAccessibilityHeading(modeHeading);
        Ui.makeActiveText(instructionText);
        Ui.makeActiveText(angleReadout);
        Ui.makeActiveText(hintText);
        Ui.makeActiveText(soundHint);
        Ui.makeActiveText(directionHintsHint);
    }

    private void attachListeners() {
        modeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            LevelMath.Mode next;
            if (checkedId == R.id.modeVertical) {
                next = LevelMath.Mode.VERTICAL;
            } else if (checkedId == R.id.modeSide) {
                next = LevelMath.Mode.SIDE;
            } else {
                next = LevelMath.Mode.HORIZONTAL;
            }
            if (next == mode) {
                return;
            }
            mode = next;
            Prefs.setMode(this, mode);
            updateInstruction();
            updateCalibrationControls();
            resetReading();
        });

        soundSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked == soundEnabled) {
                return;
            }
            soundEnabled = isChecked;
            Prefs.setSoundEnabled(this, isChecked);
            if (!isChecked) {
                tonePlayer.stop();
            } else if (resumed && hasReading && lastReading != null) {
                tonePlayer.setState(levelDetector.isLevel(), lastReading.angleDeg);
                tonePlayer.start();
            }
        });

        lowVisionSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked == Prefs.isLowVision(this)) {
                return;
            }
            Prefs.setLowVision(this, isChecked);
            recreate();
        });

        directionHintsSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked == directionHintsEnabled) {
                return;
            }
            directionHintsEnabled = isChecked;
            Prefs.setDirectionHintsEnabled(this, isChecked);
            directionCue.reset();
        });

        speakButton.setOnClickListener(v -> speakCurrentReading());
        calibrateButton.setOnClickListener(v -> calibrateZero());
        resetCalibrationButton.setOnClickListener(v -> resetCalibration());
        helpButton.setOnClickListener(v ->
                startActivity(new Intent(this, HelpActivity.class)));
    }

    private void updateInstruction() {
        int text;
        if (mode == LevelMath.Mode.VERTICAL) {
            text = R.string.mode_vertical_instruction;
        } else if (mode == LevelMath.Mode.SIDE) {
            text = R.string.mode_side_instruction;
        } else {
            text = R.string.mode_horizontal_instruction;
        }
        setTextIfChanged(instructionText, getString(text));
    }

    private void resetReading() {
        stopLevelVibration();
        hasReading = false;
        lastReading = null;
        gravityFilter.reset();
        directionCue.reset();
        levelDetector.reset();
        if (tonePlayer != null) {
            tonePlayer.stop();
        }
        if (sensor == null) {
            showSensorUnavailable();
        } else {
            showWaiting();
        }
    }

    private void showWaiting() {
        setTextIfChanged(angleReadout, getString(R.string.readout_waiting));
        setTextIfChanged(hintText, getString(R.string.waiting_for_sensor));
    }

    private void showSensorUnavailable() {
        setTextIfChanged(angleReadout, getString(R.string.readout_unavailable));
        setTextIfChanged(hintText, getString(R.string.sensor_unavailable));
    }

    private static void setTextIfChanged(TextView view, CharSequence text) {
        if (!TextUtils.equals(view.getText(), text)) {
            view.setText(text);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isLowVisionApplied() != Prefs.isLowVision(this)) {
            return;
        }
        resumed = true;
        stopLevelVibration();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (sensor == null || sensorManager == null) {
            showSensorUnavailable();
            return;
        }
        gravityFilter.reset();
        directionCue.reset();
        levelDetector.reset();
        hasReading = false;
        lastReading = null;
        showWaiting();
        sensorRegistered = sensorManager.registerListener(
                this, sensor, SensorManager.SENSOR_DELAY_GAME);
        if (!sensorRegistered) {
            showSensorUnavailable();
        }
    }

    @Override
    protected void onPause() {
        resumed = false;
        cancelVolumeHold();
        stopLevelVibration();
        if (tonePlayer != null) {
            tonePlayer.stop();
        }
        if (sensorRegistered && sensorManager != null) {
            sensorManager.unregisterListener(this);
            sensorRegistered = false;
        }
        hasReading = false;
        lastReading = null;
        gravityFilter.reset();
        levelDetector.reset();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        volumeKeyHandler.removeCallbacks(volumeHoldRunnable);
        stopLevelVibration();
        if (tonePlayer != null) {
            tonePlayer.stop();
        }
        super.onDestroy();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!resumed || event.values.length < 3) {
            return;
        }
        int type = event.sensor.getType();
        if (type != Sensor.TYPE_GRAVITY && type != Sensor.TYPE_ACCELEROMETER) {
            return;
        }
        gravityFilter.add(event.values[0], event.values[1], event.values[2],
                type == Sensor.TYPE_ACCELEROMETER);

        float gx = gravityFilter.x();
        float gy = gravityFilter.y();
        float gz = gravityFilter.z();
        if (calibration.isActive()) {
            float cx = calibration.x(gx, gy, gz);
            float cy = calibration.y(gx, gy, gz);
            float cz = calibration.z(gx, gy, gz);
            gx = cx;
            gy = cy;
            gz = cz;
        }
        LevelMath.Reading reading = LevelMath.analyze(mode, gx, gy, gz);
        if (!reading.hasAngle()) {
            directionCue.reset();
            stopLevelVibration();
            return;
        }
        lastReading = reading;
        hasReading = true;
        boolean justEntered = levelDetector.update(reading.angleDeg);
        boolean isLevel = levelDetector.isLevel();

        setTextIfChanged(angleReadout, LevelText.readout(reading.angleDeg));
        setTextIfChanged(hintText, LevelText.hint(reading, isLevel));
        updateLevelVibration(isLevel, reading.angleDeg);

        if (soundEnabled && resumed) {
            tonePlayer.setState(isLevel, reading.angleDeg);
            if (!tonePlayer.isRunning()) {
                tonePlayer.start();
            }
        }
        if (directionHintsEnabled) {
            LevelMath.Hint cue = directionCue.update(
                    reading.hint, isLevel, SystemClock.uptimeMillis());
            if (cue != null) {
                announce(LevelText.hint(reading, false));
            }
        }
        if (justEntered) {
            announce(getString(R.string.level_reached));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Показаниям достаточно системной калибровки.
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return super.dispatchKeyEvent(event);
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() == 0) {
                int direction = keyCode == KeyEvent.KEYCODE_VOLUME_UP
                        ? VolumeKeyGesture.DIRECTION_UP : VolumeKeyGesture.DIRECTION_DOWN;
                volumeKeyHandler.removeCallbacks(volumeHoldRunnable);
                volumeKeyGesture.press(direction, SystemClock.uptimeMillis());
                volumeKeyHandler.postDelayed(volumeHoldRunnable, VolumeKeyGesture.HOLD_MS);
            }
            return true;
        }
        if (event.getAction() == KeyEvent.ACTION_UP) {
            finishVolumeHold();
            return true;
        }
        return true;
    }

    private void onVolumeHoldElapsed() {
        if (volumeKeyGesture.fire(SystemClock.uptimeMillis())
                == VolumeKeyGesture.Action.SPEAK) {
            if (!levelVibration.isActive()) {
                vibrateVolumeHoldConfirmation();
            }
            speakCurrentReading();
        }
    }

    private void finishVolumeHold() {
        volumeKeyHandler.removeCallbacks(volumeHoldRunnable);
        VolumeKeyGesture.Action action = volumeKeyGesture.release();
        if (action == VolumeKeyGesture.Action.VOLUME_UP) {
            adjustMediaVolume(AudioManager.ADJUST_RAISE);
        } else if (action == VolumeKeyGesture.Action.VOLUME_DOWN) {
            adjustMediaVolume(AudioManager.ADJUST_LOWER);
        }
    }

    private void cancelVolumeHold() {
        volumeKeyHandler.removeCallbacks(volumeHoldRunnable);
        volumeKeyGesture.cancel();
    }

    private void adjustMediaVolume(int direction) {
        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (audioManager != null) {
            audioManager.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
        }
    }

    private void updateCalibrationControls() {
        boolean canCalibrate = sensor != null && mode == LevelMath.Mode.HORIZONTAL;
        calibrateButton.setVisibility(canCalibrate ? View.VISIBLE : View.GONE);
        resetCalibrationButton.setVisibility(
                calibration.isActive() ? View.VISIBLE : View.GONE);
    }

    private void calibrateZero() {
        if (mode != LevelMath.Mode.HORIZONTAL || sensor == null) {
            return;
        }
        if (!hasReading) {
            announce(getString(R.string.sensor_waiting_announcement));
            return;
        }
        float gx = gravityFilter.x();
        float gy = gravityFilter.y();
        float gz = gravityFilter.z();
        if (!calibration.setReference(gx, gy, gz)) {
            announce(getString(R.string.calibration_too_steep));
            return;
        }
        Prefs.setCalibrationReference(this, gx, gy, gz);
        resetReading();
        updateCalibrationControls();
        announce(getString(R.string.calibration_saved));
    }

    private void resetCalibration() {
        calibration.reset();
        Prefs.clearCalibrationReference(this);
        resetReading();
        updateCalibrationControls();
        announce(getString(R.string.calibration_reset));
    }

    private void speakCurrentReading() {
        if (sensor == null) {
            announce(getString(R.string.sensor_unavailable));
            return;
        }
        if (!hasReading || lastReading == null) {
            announce(getString(R.string.sensor_waiting_announcement));
            return;
        }
        announce(LevelText.spoken(lastReading, levelDetector.isLevel()));
    }

    /**
     * Короткое разовое сообщение с результатом измерения. Метод объявления
     * помечен deprecated в API 36, но TalkBack на проверенном Android 17
     * по-прежнему доставляет TYPE_ANNOUNCEMENT; для разового результата
     * кнопки это точнее, чем делать всю подсказку live region.
     */
    @SuppressWarnings("deprecation")
    private void announce(CharSequence text) {
        View root = findViewById(R.id.root);
        if (root != null) {
            root.announceForAccessibility(text);
        }
    }

    /** Один и тот же непрерывный сигнал для всех режимов и сторон телефона. */
    private void updateLevelVibration(boolean isLevel, float angleDeg) {
        LevelVibrationController.Action action = levelVibration.update(
                isLevel, angleDeg, SystemClock.uptimeMillis());
        if (action == LevelVibrationController.Action.START) {
            Vibrator vibrator = defaultVibrator();
            if (vibrator != null) {
                vibrator.vibrate(VibrationEffect.createWaveform(
                        LevelVibration.timings(),
                        LevelVibration.amplitudes(),
                        LevelVibration.REPEAT_FROM_START));
            }
        } else if (action == LevelVibrationController.Action.STOP) {
            cancelLevelVibration();
        }
    }

    private void stopLevelVibration() {
        if (levelVibration.stop() == LevelVibrationController.Action.STOP) {
            cancelLevelVibration();
        }
    }

    private void cancelLevelVibration() {
        Vibrator vibrator = defaultVibrator();
        if (vibrator != null) {
            vibrator.cancel();
        }
    }

    /** Короткое подтверждение только для удержания кнопки громкости. */
    private void vibrateVolumeHoldConfirmation() {
        Vibrator vibrator = defaultVibrator();
        if (vibrator != null) {
            vibrator.vibrate(VibrationEffect.createOneShot(
                    VOLUME_FEEDBACK_MS, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    @SuppressWarnings("deprecation")
    private Vibrator defaultVibrator() {
        Vibrator vibrator;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager manager =
                    (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = manager == null ? null : manager.getDefaultVibrator();
        } else {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }
        return vibrator != null && vibrator.hasVibrator() ? vibrator : null;
    }
}
