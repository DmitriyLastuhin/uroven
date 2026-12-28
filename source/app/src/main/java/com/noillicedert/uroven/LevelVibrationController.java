package com.noillicedert.uroven;

/**
 * Вибрация включается только при входе в подтверждённый нуль и выключается
 * при первом же выходе из него или при принудительной остановке. Задержки
 * после подтверждения нуля нет.
 */
final class LevelVibrationController {
    enum Action { NONE, START, STOP }

    private boolean active;

    Action update(boolean isLevel) {
        if (active) {
            if (isLevel) {
                return Action.NONE;
            }
            active = false;
            return Action.STOP;
        }
        if (!isLevel) {
            return Action.NONE;
        }
        active = true;
        return Action.START;
    }

    /** Пауза, смена режима, сброс, потеря показаний или уход с экрана. */
    Action stop() {
        boolean wasActive = active;
        active = false;
        return wasActive ? Action.STOP : Action.NONE;
    }

    boolean isActive() {
        return active;
    }
}
