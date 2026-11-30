package app.morphe.extension.youtube.videoplayer;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;

import androidx.annotation.Nullable;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.youtube.patches.LegacyPlayerControlsPatch;
import app.morphe.extension.youtube.settings.Settings;
import app.morphe.extension.youtube.shared.PlayerType;

@SuppressWarnings("unused")
public class MinimizeButton {

    private static final long SECOND_BACK_DELAY_MS = 600;

    /**
     * Injection point.
     */
    public static void initializeButton(View controlsView) {
        try {
            if (LegacyPlayerControlsPatch.RESTORE_OLD_PLAYER_BUTTONS
                    || !Settings.MINIMIZE_BUTTON.get()) {
                return;
            }

            PlayerOverlayButton.addButton(
                    controlsView,
                    getIconName(),
                    MinimizeButton::onTap,
                    null
            );
        } catch (Exception ex) {
            Logger.printException(() -> "initializeButton failure", ex);
        }
    }

    /**
     * Injection point.
     */
    public static void initializeLegacyButton(View controlsView) {
        try {
            if (!LegacyPlayerControlsPatch.RESTORE_OLD_PLAYER_BUTTONS) {
                return;
            }

            new LegacyPlayerControlButton(
                    controlsView,
                    "morphe_minimize_button",
                    null,
                    getIconName(),
                    Settings.MINIMIZE_BUTTON,
                    MinimizeButton::onTap,
                    null
            );
        } catch (Exception ex) {
            Logger.printException(() -> "initializeLegacyButton failure", ex);
        }
    }

    private static void onTap(View view) {
        try {
            Activity activity = findActivity(view.getContext());
            if (activity == null) {
                Logger.printDebug(() -> "Minimize button: no activity found");
                return;
            }

            PlayerType type = PlayerType.getCurrent();
            if (type == PlayerType.WATCH_WHILE_FULLSCREEN) {
                // The first back press leaves fullscreen, the second one minimizes the player.
                sendBack(activity);
                view.postDelayed(() -> {
                    if (PlayerType.getCurrent() == PlayerType.WATCH_WHILE_MAXIMIZED) {
                        sendBack(activity);
                    }
                }, SECOND_BACK_DELAY_MS);
            } else if (type == PlayerType.WATCH_WHILE_MAXIMIZED) {
                sendBack(activity);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onTap failure", ex);
        }
    }

    private static void sendBack(Activity activity) {
        final long now = SystemClock.uptimeMillis();
        activity.dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0));
        activity.dispatchKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0));
    }

    @Nullable
    private static Activity findActivity(Context context) {
        while (context instanceof ContextWrapper wrapper) {
            if (wrapper instanceof Activity activity) {
                return activity;
            }
            context = wrapper.getBaseContext();
        }
        return null;
    }

    private static String getIconName() {
        return PlayerIcons.name("morphe_minimize_button_off");
    }
}
