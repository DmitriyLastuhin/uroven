package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.util.Log;
import android.util.TypedValue;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Проверка контракта доступности на живом дереве представлений. */
@RunWith(AndroidJUnit4.class)
public class AccessibilityContractTest {
    private static final String TAG = "UrovenA11yTest";
    private Instrumentation instrumentation;
    private Context context;

    @Before
    public void setUp() {
        instrumentation = InstrumentationRegistry.getInstrumentation();
        context = instrumentation.getTargetContext();
        Prefs.setLowVision(context, false);
        Prefs.setSoundEnabled(context, false);
        Prefs.setMode(context, LevelMath.Mode.HORIZONTAL);
    }

    @After
    public void tearDown() {
        Prefs.setLowVision(context, false);
        Prefs.setSoundEnabled(context, false);
        Prefs.setMode(context, LevelMath.Mode.HORIZONTAL);
    }

    private MainActivity launchMain() {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        MainActivity activity = (MainActivity) instrumentation.startActivitySync(intent);
        instrumentation.waitForIdleSync();
        return activity;
    }

    private void finish(MainActivity activity) {
        instrumentation.runOnMainSync(activity::finish);
        instrumentation.waitForIdleSync();
    }

    @Test
    public void mainScreenHeadingsAreNotControls() {
        MainActivity activity = launchMain();
        try {
            instrumentation.runOnMainSync(() -> {
                TextView title = activity.findViewById(R.id.screenTitle);
                TextView heading = activity.findViewById(R.id.modeHeading);
                for (TextView view : new TextView[]{title, heading}) {
                    assertTrue(view.getText() + " must be a heading", view.isAccessibilityHeading());
                    assertTrue(view.isScreenReaderFocusable());
                    assertFalse(view.isClickable());
                    assertFalse(view.isFocusable());
                    assertNull(view.getContentDescription());
                    AccessibilityNodeInfo info = view.createAccessibilityNodeInfo();
                    assertTrue(info.isHeading());
                    assertFalse(info.isClickable());
                }
            });
        } finally {
            finish(activity);
        }
    }

    @Test
    public void mainScreenTextAndControlsHaveAccessibleRoles() {
        MainActivity activity = launchMain();
        try {
            instrumentation.runOnMainSync(() -> {
                int[] activeTextIds = {
                        R.id.instructionText, R.id.angleReadout, R.id.hintText, R.id.soundHint
                };
                for (int id : activeTextIds) {
                    TextView view = activity.findViewById(id);
                    assertTrue(view.isClickable());
                    assertTrue(view.isFocusable());
                    assertTrue(view.isScreenReaderFocusable());
                    assertFalse(view.isAccessibilityHeading());
                    assertTrue(view.getHeight() >= Ui.dp(activity, 48));
                    assertNull(view.getContentDescription());
                    assertEquals(0, view.getVisibility());
                }

                RadioButton horizontal = activity.findViewById(R.id.modeHorizontal);
                RadioButton vertical = activity.findViewById(R.id.modeVertical);
                RadioButton side = activity.findViewById(R.id.modeSide);
                AccessibilityNodeInfo horizontalInfo = horizontal.createAccessibilityNodeInfo();
                AccessibilityNodeInfo verticalInfo = vertical.createAccessibilityNodeInfo();
                AccessibilityNodeInfo sideInfo = side.createAccessibilityNodeInfo();
                assertTrue(horizontalInfo.isCheckable());
                assertTrue(verticalInfo.isCheckable());
                assertTrue(sideInfo.isCheckable());
                assertTrue(horizontal.isChecked());
                assertFalse(vertical.isChecked());
                assertFalse(side.isChecked());
                assertTrue(horizontal.getHeight() >= Ui.dp(activity, 48));
                assertTrue(vertical.getHeight() >= Ui.dp(activity, 48));
                assertTrue(side.getHeight() >= Ui.dp(activity, 48));
                assertEquals("На боку", side.getText().toString());

                Button speak = activity.findViewById(R.id.speakButton);
                Button help = activity.findViewById(R.id.helpButton);
                assertEquals("Назвать наклон", speak.getText().toString());
                assertEquals("Помощь", help.getText().toString());
                assertTrue(speak.getHeight() >= Ui.dp(activity, 56));
                assertTrue(help.getHeight() >= Ui.dp(activity, 56));
                assertNull(speak.getContentDescription());
                assertNull(help.getContentDescription());

                SwitchCompat sound = activity.findViewById(R.id.soundSwitch);
                SwitchCompat lowVision = activity.findViewById(R.id.lowVisionSwitch);
                assertTrue(sound.createAccessibilityNodeInfo().isCheckable());
                assertTrue(lowVision.createAccessibilityNodeInfo().isCheckable());
                assertFalse(sound.isChecked());
                assertFalse(lowVision.isChecked());
                assertTrue(sound.getHeight() >= Ui.dp(activity, 48));
                assertTrue(lowVision.getHeight() >= Ui.dp(activity, 48));
                assertEquals("Звуковое наведение", sound.getText().toString());
                assertEquals("Режим для слабовидящих", lowVision.getText().toString());
                assertNull(sound.getContentDescription());
                assertNull(lowVision.getContentDescription());
            });
        } finally {
            finish(activity);
        }
    }

    @Test
    public void sideModeCanBeSelectedAndShowsItsInstruction() {
        MainActivity activity = launchMain();
        try {
            RadioButton side = activity.findViewById(R.id.modeSide);
            instrumentation.runOnMainSync(side::performClick);
            instrumentation.waitForIdleSync();
            instrumentation.runOnMainSync(() -> {
                assertTrue(side.isChecked());
                assertEquals(LevelMath.Mode.SIDE, Prefs.getMode(context));
                TextView instruction = activity.findViewById(R.id.instructionText);
                assertEquals(context.getString(R.string.mode_side_instruction),
                        instruction.getText().toString());
            });
        } finally {
            finish(activity);
            Prefs.setMode(context, LevelMath.Mode.HORIZONTAL);
        }
    }

    @Test
    public void normalModeUsesSystemFontScale() {
        MainActivity activity = launchMain();
        try {
            instrumentation.runOnMainSync(() -> {
                TextView title = activity.findViewById(R.id.screenTitle);
                TextView instruction = activity.findViewById(R.id.instructionText);
                TextView hint = activity.findViewById(R.id.hintText);
                Button speak = activity.findViewById(R.id.speakButton);
                SwitchCompat lowVisionSwitch = activity.findViewById(R.id.lowVisionSwitch);
                float density = activity.getResources().getDisplayMetrics().density;
                float fontScale = activity.getResources().getConfiguration().fontScale;
                float expected = 30f * density * fontScale;
                Log.i(TAG, "normal textSize=" + title.getTextSize() + " expected=" + expected
                        + " density=" + density + " fontScale=" + fontScale
                        + " scaledDensity=" + activity.getResources().getDisplayMetrics().scaledDensity
                        + " instruction=" + instruction.getTextSize()
                        + " hint=" + hint.getTextSize()
                        + " speak=" + speak.getTextSize()
                        + " lowVision=" + lowVisionSwitch.getTextSize());
                assertEquals("обычный заголовок должен следовать системному масштабу",
                        expected, title.getTextSize(), 0.5f);
                assertEquals(1.0f, activity.getResources().getConfiguration().fontScale, 0.001f);
            });
        } finally {
            finish(activity);
        }
    }

    @Test
    public void lowVisionModeEnlargesAllKeyTextAndUsesHighContrastTheme() {
        Prefs.setLowVision(context, true);
        MainActivity activity = launchMain();
        try {
            instrumentation.runOnMainSync(() -> {
                float fontScale = activity.getResources().getConfiguration().fontScale;
                assertTrue("шрифт не меньше 1,32: " + fontScale, fontScale >= 1.32f);
                TypedValue background = new TypedValue();
                assertTrue(activity.getTheme().resolveAttribute(
                        android.R.attr.colorBackground, background, true));
                assertEquals(Color.BLACK, background.data);

                TextView title = activity.findViewById(R.id.screenTitle);
                TextView readout = activity.findViewById(R.id.angleReadout);
                TextView instruction = activity.findViewById(R.id.instructionText);
                TextView hint = activity.findViewById(R.id.hintText);
                Button speak = activity.findViewById(R.id.speakButton);
                SwitchCompat lowVisionSwitch = activity.findViewById(R.id.lowVisionSwitch);
                float density = activity.getResources().getDisplayMetrics().density;
                Log.i(TAG, "lowVision title=" + title.getTextSize()
                        + " readout=" + readout.getTextSize()
                        + " density=" + density + " fontScale=" + fontScale
                        + " scaledDensity=" + activity.getResources().getDisplayMetrics().scaledDensity
                        + " instruction=" + instruction.getTextSize()
                        + " hint=" + hint.getTextSize()
                        + " speak=" + speak.getTextSize()
                        + " lowVision=" + lowVisionSwitch.getTextSize());
                // С Android 14 системный sp масштабируется нелинейно: мелкий текст растёт
                // сильнее крупного. Поэтому проверяем рост основного текста и scaledDensity,
                // а не умножение всех размеров на fontScale.
                assertEquals("scaledDensity должен учитывать fontScale",
                        density * fontScale,
                        activity.getResources().getDisplayMetrics().scaledDensity, 0.01f);
                float baseInstruction = 18f * density;
                assertTrue("основной текст должен вырасти: " + instruction.getTextSize()
                                + " против " + baseInstruction,
                        instruction.getTextSize() > baseInstruction);
                assertTrue("рост не должен превышать линейный",
                        instruction.getTextSize() <= baseInstruction * fontScale + 0.75f);
                assertTrue("подпись угла должна оставаться крупной",
                        readout.getTextSize() >= baseInstruction);
                assertTrue(activity.findViewById(R.id.soundSwitch) instanceof SwitchCompat);
                assertTrue(activity.findViewById(R.id.lowVisionSwitch) instanceof SwitchCompat);

                assertTrue(lowVisionSwitch.isChecked());
            });
        } finally {
            finish(activity);
        }
    }

    @Test
    public void helpScreenHasHeadingAndActiveBodyPairs() throws Exception {
        Intent intent = new Intent(context, HelpActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        HelpActivity activity = (HelpActivity) instrumentation.startActivitySync(intent);
        instrumentation.waitForIdleSync();
        String version = context.getPackageManager()
                .getPackageInfo(context.getPackageName(), 0).versionName;
        try {
            instrumentation.runOnMainSync(() -> {
                TextView title = activity.findViewById(R.id.helpTitle);
                assertTrue(title.isAccessibilityHeading());
                assertFalse(title.isClickable());
                assertEquals("Помощь", title.getText().toString());
                assertTrue(activity.findViewById(R.id.backButton).isClickable());

                int[] headings = {R.id.howHeading, R.id.horizontalHeading, R.id.verticalHeading,
                        R.id.sideHeading, R.id.soundHeading, R.id.accuracyHeading,
                        R.id.lowVisionHeading, R.id.aboutHeading, R.id.licenseHeading};
                int[] bodies = {R.id.howBody, R.id.horizontalBody, R.id.verticalBody,
                        R.id.sideBody, R.id.soundBody, R.id.accuracyBody, R.id.lowVisionBody,
                        R.id.aboutBody, R.id.licenseBody};
                for (int id : headings) {
                    TextView view = activity.findViewById(id);
                    assertTrue(view.getText() + " must be a heading", view.isAccessibilityHeading());
                    assertFalse(view.isClickable());
                    assertFalse(view.isFocusable());
                    assertTrue(view.isScreenReaderFocusable());
                }
                for (int id : bodies) {
                    TextView view = activity.findViewById(id);
                    assertFalse(view.isAccessibilityHeading());
                    assertTrue(view.isClickable());
                    assertTrue(view.isFocusable());
                    assertTrue(view.isScreenReaderFocusable());
                    assertTrue(view.getHeight() >= Ui.dp(activity, 48));
                    assertNull(view.getContentDescription());
                    assertFalse(view.getText().toString().isEmpty());
                }
                assertTrue("В справке должна быть версия установленного пакета",
                        ((TextView) activity.findViewById(R.id.aboutBody)).getText().toString()
                                .startsWith("«Уровень», версия " + version + "."));
            });
        } finally {
            instrumentation.runOnMainSync(activity::finish);
            instrumentation.waitForIdleSync();
        }
    }
}
