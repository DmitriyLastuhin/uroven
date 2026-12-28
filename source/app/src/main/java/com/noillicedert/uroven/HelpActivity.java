package com.noillicedert.uroven;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.widget.TextView;

import androidx.annotation.Nullable;

/** Одна прокручиваемая страница справки, разбитая на разделы. */
public final class HelpActivity extends BaseActivity {
    private static final int[] HEADING_IDS = {
            R.id.howHeading,
            R.id.horizontalHeading,
            R.id.verticalHeading,
            R.id.sideHeading,
            R.id.soundHeading,
            R.id.directionHeading,
            R.id.accuracyHeading,
            R.id.calibrationHeading,
            R.id.lowVisionHeading,
            R.id.aboutHeading,
            R.id.licenseHeading
    };

    private static final int[] BODY_IDS = {
            R.id.howBody,
            R.id.horizontalBody,
            R.id.verticalBody,
            R.id.sideBody,
            R.id.soundBody,
            R.id.directionBody,
            R.id.accuracyBody,
            R.id.calibrationBody,
            R.id.lowVisionBody,
            R.id.aboutBody,
            R.id.licenseBody
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help);
        setUpScreen();

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        Ui.markAsAccessibilityHeading((TextView) findViewById(R.id.helpTitle));
        TextView aboutBody = findViewById(R.id.aboutBody);
        aboutBody.setText(getString(R.string.help_about_body, versionName()));
        for (int id : HEADING_IDS) {
            Ui.markAsAccessibilityHeading((TextView) findViewById(id));
        }
        for (int id : BODY_IDS) {
            Ui.makeActiveText((TextView) findViewById(id));
        }
        // URLSpan из строки лицензии уже создан ресурсами. MovementMethod
        // превращает касание ссылки в открытие браузера и даёт TalkBack
        // отдельные действия для ссылок.
        TextView licenseBody = findViewById(R.id.licenseBody);
        licenseBody.setMovementMethod(LinkMovementMethod.getInstance());
    }

    @SuppressWarnings("deprecation")
    private String versionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName == null ? "неизвестна" : info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "неизвестна";
        }
    }
}
