package app.morphe.extension.youtube.videoplayer;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Handler;
import android.os.Looper;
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

    private static final long CHECK_INTERVAL_MS = 150;
    private static final long VERIFY_DELAY_MS = 500;
    private static final int MAX_CHECKS = 40;

    private static final Handler handler = new Handler(Looper.getMainLooper());

    /**
     * Incremented on every tap, so older waiting loops stop when the button is tapped again.
     */
    private static int pendingToken;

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

            final int token = ++pendingToken;
            PlayerType type = PlayerType.getCurrent();
            if (type == PlayerType.WATCH_WHILE_FULLSCREEN) {
                // The first back press leaves fullscreen. The second one is sent from
                // a handler that does not depend on the button view, since that view
                // is removed when fullscreen is left.
                sendBack(activity);
                poll(activity, token, 0, 0);
            } else if (type == PlayerType.WATCH_WHILE_MAXIMIZED) {
                sendBack(activity);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onTap failure", ex);
        }
    }

    private static void poll(Activity activity, int token, int checks, int backsAfterMaximized) {
        handler.postDelayed(() -> {
            try {
                if (token != pendingToken) return;

                PlayerType type = PlayerType.getCurrent();
                if (type == PlayerType.WATCH_WHILE_MAXIMIZED) {
                    if (backsAfterMaximized >= 2) return;

                    sendBack(activity);
                    poll(activity, token, checks + 1, backsAfterMaximized + 1);
                } else if (backsAfterMaximized == 0 && checks < MAX_CHECKS) {
                    poll(activity, token, checks + 1, 0);
                }
            } catch (Exception ex) {
                Logger.printException(() -> "poll failure", ex);
            }
        }, backsAfterMaximized == 0 ? CHECK_INTERVAL_MS : VERIFY_DELAY_MS);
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
