package app.morphe.extension.youtube.videoplayer;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.Utils;
import app.morphe.extension.youtube.patches.LegacyPlayerControlsPatch;
import app.morphe.extension.youtube.settings.Settings;
import app.morphe.extension.youtube.shared.PlayerType;

@SuppressWarnings("unused")
public class LockScreenButton {

    private static final long UNLOCK_BUTTON_VISIBLE_MS = 3000;

    private static boolean locked;

    @Nullable
    private static LegacyPlayerControlButton legacy;

    private static WeakReference<ImageView> overlayButtonRef = new WeakReference<>(null);

    @Nullable
    private static FrameLayout lockOverlay;

    @Nullable
    private static ImageView unlockButton;

    private static final Runnable hideUnlockButton = () -> {
        ImageView button = unlockButton;
        if (button != null) {
            button.setVisibility(View.GONE);
        }
    };

    /**
     * @return If the screen is locked by this button.
     */
    public static boolean isLocked() {
        return locked;
    }

    /**
     * Injection point.
     */
    public static void initializeButton(View controlsView) {
        try {
            if (LegacyPlayerControlsPatch.RESTORE_OLD_PLAYER_BUTTONS
                    || !Settings.LOCK_SCREEN_BUTTON.get()) {
                return;
            }

            overlayButtonRef = new WeakReference<>(PlayerOverlayButton.addButton(
                    controlsView,
                    getIconName(),
                    LockScreenButton::onTap,
                    null
            ));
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

            legacy = new LegacyPlayerControlButton(
                    controlsView,
                    "morphe_lock_screen_button",
                    null,
                    getIconName(),
                    Settings.LOCK_SCREEN_BUTTON,
                    LockScreenButton::onTap,
                    null
            );
        } catch (Exception ex) {
            Logger.printException(() -> "initializeLegacyButton failure", ex);
        }
    }

    /**
     * Injection point.
     * <p>
     * The screen is unlocked when a new video starts.
     */
    public static void resetLockButton() {
        if (!locked) return;

        Utils.runOnMainThread(() -> {
            try {
                unlock();
            } catch (Exception ex) {
                Logger.printException(() -> "resetLockButton failure", ex);
            }
        });
    }

    private static void onTap(View view) {
        try {
            if (locked) {
                unlock();
                return;
            }

            Activity activity = findActivity(view.getContext());
            if (activity == null) {
                Logger.printDebug(() -> "Lock button: no activity found");
                return;
            }
            lock(activity);
        } catch (Exception ex) {
            Logger.printException(() -> "onTap failure", ex);
        }
    }

    private static void lock(Activity activity) {
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        final float density = activity.getResources().getDisplayMetrics().density;
        final int buttonSize = (int) (40 * density);
        final int margin = (int) (32 * density);
        final int padding = (int) (8 * density);

        FrameLayout overlay = new FrameLayout(activity);
        overlay.setClickable(true);
        overlay.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                showUnlockButton();
            }
            return true;
        });

        ImageView button = new ImageView(activity);
        button.setImageResource(PlayerIcons.id("morphe_lock_screen_button_on"));
        button.setPadding(padding, padding, padding, padding);
        button.setVisibility(View.GONE);
        button.setOnClickListener(v -> unlock());

        FrameLayout.LayoutParams buttonParams = new FrameLayout.LayoutParams(buttonSize, buttonSize);
        positionUnlockButton(decor, buttonParams, buttonSize, margin);
        overlay.addView(button, buttonParams);

        decor.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        lockOverlay = overlay;
        unlockButton = button;
        locked = true;
        updateButtonIcon();
        showUnlockButton();
    }

    /**
     * In a portrait window with the player on top, the button is placed on the video.
     * Otherwise it is placed in the middle of the left edge.
     */
    private static void positionUnlockButton(ViewGroup decor, FrameLayout.LayoutParams params,
                                             int buttonSize, int margin) {
        final int width = decor.getWidth();
        final int height = decor.getHeight();
        final boolean portraitPlayer = width > 0 && width < height
                && PlayerType.getCurrent() != PlayerType.WATCH_WHILE_FULLSCREEN;

        if (portraitPlayer) {
            Rect frame = new Rect();
            decor.getWindowVisibleDisplayFrame(frame);
            final int playerHeight = width * 9 / 16;
            params.gravity = Gravity.TOP | Gravity.START;
            params.setMargins(margin, frame.top + (playerHeight - buttonSize) / 2, 0, 0);
        } else {
            params.gravity = Gravity.CENTER_VERTICAL | Gravity.START;
            params.setMargins(margin, 0, 0, 0);
        }
    }

    private static void unlock() {
        locked = false;

        FrameLayout overlay = lockOverlay;
        if (overlay != null) {
            overlay.removeCallbacks(hideUnlockButton);
            ViewParent parent = overlay.getParent();
            if (parent instanceof ViewGroup group) {
                group.removeView(overlay);
            }
        }
        lockOverlay = null;
        unlockButton = null;
        updateButtonIcon();
    }

    private static void showUnlockButton() {
        FrameLayout overlay = lockOverlay;
        ImageView button = unlockButton;
        if (overlay == null || button == null) return;

        button.setVisibility(View.VISIBLE);
        overlay.removeCallbacks(hideUnlockButton);
        overlay.postDelayed(hideUnlockButton, UNLOCK_BUTTON_VISIBLE_MS);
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

    private static void updateButtonIcon() {
        Utils.verifyOnMainThread();

        final int icon = PlayerIcons.id(getIconBaseName());

        ImageView overlayButton = overlayButtonRef.get();
        if (overlayButton != null) {
            overlayButton.setImageResource(icon);
        }

        if (legacy != null) {
            legacy.setIcon(icon);
        }
    }

    private static String getIconName() {
        return PlayerIcons.name(getIconBaseName());
    }

    private static String getIconBaseName() {
        return locked
                ? "morphe_lock_screen_button_on"
                : "morphe_lock_screen_button_off";
    }
}
