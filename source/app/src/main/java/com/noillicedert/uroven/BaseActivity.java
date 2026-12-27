package com.noillicedert.uroven;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Общая основа экранов: тема, крупный шрифт для слабовидящих и отступы
 * под системные панели Android 15 и новее.
 */
public abstract class BaseActivity extends AppCompatActivity {
    private boolean appliedLowVision;

    @Override
    protected void attachBaseContext(Context newBase) {
        if (Prefs.isLowVision(newBase)) {
            Configuration cfg = new Configuration(newBase.getResources().getConfiguration());
            cfg.fontScale = Math.max(cfg.fontScale, 1.32f);
            super.attachBaseContext(newBase.createConfigurationContext(cfg));
        } else {
            super.attachBaseContext(newBase);
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        boolean lowVision = Prefs.isLowVision(this);
        setTheme(lowVision ? R.style.Theme_Uroven_HighContrast : R.style.Theme_Uroven);
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        appliedLowVision = lowVision;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (appliedLowVision != Prefs.isLowVision(this)) {
            recreate();
        }
    }

    /** Нужен экранам, чтобы не продолжать работу после запущенного пересоздания. */
    protected boolean isLowVisionApplied() {
        return appliedLowVision;
    }

    /** Вызывается после setContentView: отступы системных панелей и цвет их значков. */
    protected void setUpScreen() {
        final View root = findViewById(R.id.root);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                        | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
            ViewCompat.requestApplyInsets(root);
        }
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        boolean darkBars = Prefs.isLowVision(this) || Ui.isNight(this);
        controller.setAppearanceLightStatusBars(!darkBars);
        controller.setAppearanceLightNavigationBars(!darkBars);
    }
}
