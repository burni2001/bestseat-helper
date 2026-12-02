package tv.bestseat.helper;

import android.accessibilityservice.AccessibilityService;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Hide USB screen at start: closes the full-screen "USB storage missing" message
 * (com.android.tv.settings NewStorageActivity) that the TV shows after wake or boot while the
 * stick with the apps is briefly gone.
 *
 * Event driven: the accessibility service reports the window, the helper performs Back on it.
 * No polling, no usage stats and no adb connection, so nothing runs during wake-up apart from
 * the one event (the old launcher version polled every 350 ms through adb for up to 45 s).
 */
final class HideUsbNoticeHelper extends Helper {

    private static final String SETTINGS_PKG = "com.android.tv.settings";
    private static final String NOTICE_CLASS = "NewStorageActivity";
    private static final long MIN_GAP_MS = 1500;
    private static final int MAX_PRESSES = 4;

    private long lastBack;
    private int presses;

    @Override
    String id() {
        return "hide_usb_notice";
    }

    @Override
    String title() {
        return "Hide fullscreen system messages";
    }

    private static final Setting USB_RECONNECTED = new Setting("usb_reconnected", "USB-Stick reconnected", true,
            "Close the full-screen “USB storage missing” message the TV shows when the stick is back.",
            "Leave the “USB storage missing” message alone.");

    @Override
    List<Setting> settings() {
        List<Setting> list = new ArrayList<>();
        list.add(USB_RECONNECTED);
        return list;
    }

    @Override
    boolean showsStatus() {
        return false;
    }

    @Override
    String description() {
        return "Close the full-screen “USB storage missing” message right away.";
    }

    @Override
    int icon() {
        return android.R.drawable.ic_menu_close_clear_cancel;
    }

    @Override
    boolean needsAccessibility() {
        return true;
    }

    @Override
    void start() {
        presses = 0;
    }

    @Override
    void stop() {
    }

    @Override
    void onScreenChanged(boolean on) {
        if (on) {
            presses = 0;
        }
    }

    @Override
    int accessibilityEventTypes() {
        return AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
    }

    @Override
    String[] accessibilityPackages() {
        return new String[]{SETTINGS_PKG};
    }

    @Override
    void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                || event.getClassName() == null
                || !event.getClassName().toString().endsWith(NOTICE_CLASS)) {
            return;
        }
        if (!Prefs.setting(Hub.app, this, USB_RECONNECTED)) {
            return;
        }
        long now = android.os.SystemClock.elapsedRealtime();
        if (presses >= MAX_PRESSES || now - lastBack < MIN_GAP_MS) {
            return;
        }
        HostAccessibilityService service = Hub.accessibility();
        if (service == null) {
            return;
        }
        lastBack = now;
        presses++;
        boolean ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
        Log.i(Hub.TAG, "Hide USB screen: Back " + (ok ? "sent" : "failed") + " (" + presses + ")");
    }
}
