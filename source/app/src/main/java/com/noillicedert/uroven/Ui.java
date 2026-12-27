package com.noillicedert.uroven;

import android.content.Context;
import android.content.res.Configuration;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

/** Небольшие помощники доступности для TextView. */
public final class Ui {
    private Ui() {
    }

    /** Заголовок остаётся доступным TalkBack, но не становится кнопкой. */
    public static void markAsAccessibilityHeading(TextView view) {
        view.setAccessibilityHeading(true);
        view.setScreenReaderFocusable(true);
        view.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setHeading(true);
            }
        });
    }

    /**
     * Текстовый блок, который TalkBack обходит как отдельный элемент.
     * Ripple и тактильный отклик есть, а собственного действия по нажатию нет.
     */
    public static void makeActiveText(TextView view) {
        if (view.isAccessibilityHeading()) {
            return;
        }
        TypedValue background = new TypedValue();
        if (view.getContext().getTheme().resolveAttribute(
                android.R.attr.selectableItemBackground, background, true)) {
            view.setBackgroundResource(background.resourceId);
        }
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setMinHeight(dp(view.getContext(), 48));
        view.setFocusable(true);
        view.setClickable(true);
        view.setScreenReaderFocusable(true);
    }

    public static int dp(Context context, int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    public static boolean isNight(Context context) {
        int mode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }
}
