package com.noillicedert.uroven;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.button.MaterialButton;

/** Главный и единственный рабочий экран уровня. */
public final class MainActivity extends BaseActivity implements SensorEventListener {
    /** Новый отсчёт TYPE_GRAVITY уже сглажен системой; лишь немного успокаиваем шум. */
    private static final float GRAVITY_FILTER = 0.30f;
    /** Сырой акселерометр содержит линейное ускорение, поэтому фильтр сильнее. */
    private static final float ACCELEROMETER_FILTER = 0.12f;

    private TextView screenTitle;
    private TextView modeHeading;
    private RadioGroup modeGroup;
    private TextView instructionText;
    private TextView angleReadout;
    private TextView hintText;
    private MaterialButton speakButton;
    private SwitchCompat soundSwitch;
    private TextView soundHint;
    private SwitchCompat lowVisionSwitch;
    private MaterialButton helpButton;

    private SensorManager sensorManager;
    private Sensor sensor;
    private boolean sensorRegistered;
    private boolean accelerometerFallback;
    private boolean gravityInitialized;
    private final float[] gravity = new float[3];

    private LevelMath.Mode mode = LevelMath.Mode.HORIZONTAL;
    private final LevelDetector levelDetector = new LevelDetector();
    private LevelMath.Reading lastReading;
    private boolean hasReading;
    private boolean resumed;
    private boolean soundEnabled;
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

        soundEnabled = sensor != null && Prefs.isSoundEnabled(this);
        soundSwitch.setChecked(soundEnabled);
        if (sensor == null) {
            soundSwitch.setEnabled(false);
            showSensorUnavailable();
        } else {
            showWaiting();
        }
        lowVisionSwitch.setChecked(Prefs.isLowVision(this));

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
        lowVisionSwitch = findViewById(R.id.lowVisionSwitch);
        helpButton = findViewById(R.id.helpButton);
    }

    private void prepareAccessibility() {
        Ui.markAsAccessibilityHeading(screenTitle);
        Ui.markAsAccessibilityHeading(modeHeading);
        Ui.makeActiveText(instructionText);
        Ui.makeActiveText(angleReadout);
        Ui.makeActiveText(hintText);
        Ui.makeActiveText(soundHint);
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

        speakButton.setOnClickListener(v -> speakCurrentReading());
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
        hasReading = false;
        lastReading = null;
        gravityInitialized = false;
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
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (sensor == null || sensorManager == null) {
            showSensorUnavailable();
            return;
        }
        gravityInitialized = false;
        levelDetector.reset();
        hasReading = false;
        lastReading = null;
        showWaiting();
        sensorRegistered = sensorManager.registerListener(
                this, sensor, SensorManager.SENSOR_DELAY_UI);
        if (!sensorRegistered) {
            showSensorUnavailable();
        }
    }

    @Override
    protected void onPause() {
        resumed = false;
        if (tonePlayer != null) {
            tonePlayer.stop();
        }
        if (sensorRegistered && sensorManager != null) {
            sensorManager.unregisterListener(this);
            sensorRegistered = false;
        }
        hasReading = false;
        lastReading = null;
        gravityInitialized = false;
        levelDetector.reset();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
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
        if (!gravityInitialized) {
            gravity[0] = event.values[0];
            gravity[1] = event.values[1];
            gravity[2] = event.values[2];
            gravityInitialized = true;
        } else {
            float alpha = type == Sensor.TYPE_ACCELEROMETER
                    ? ACCELEROMETER_FILTER : GRAVITY_FILTER;
            gravity[0] += (event.values[0] - gravity[0]) * alpha;
            gravity[1] += (event.values[1] - gravity[1]) * alpha;
            gravity[2] += (event.values[2] - gravity[2]) * alpha;
        }

        LevelMath.Reading reading = LevelMath.analyze(mode, gravity[0], gravity[1], gravity[2]);
        if (!reading.hasAngle()) {
            return;
        }
        lastReading = reading;
        hasReading = true;
        boolean justEntered = levelDetector.update(reading.angleDeg);
        boolean isLevel = levelDetector.isLevel();

        setTextIfChanged(angleReadout, LevelText.readout(reading.angleDeg));
        setTextIfChanged(hintText, LevelText.hint(reading, isLevel));

        if (soundEnabled && resumed) {
            tonePlayer.setState(isLevel, reading.angleDeg);
            if (!tonePlayer.isRunning()) {
                tonePlayer.start();
            }
        }
        if (justEntered) {
            announce(getString(R.string.level_reached));
            vibrateLevel();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Показаниям достаточно системной калибровки.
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

    @SuppressWarnings("deprecation")
    private void vibrateLevel() {
        Vibrator vibrator;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager manager =
                    (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = manager == null ? null : manager.getDefaultVibrator();
        } else {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(
                    60, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }
}
