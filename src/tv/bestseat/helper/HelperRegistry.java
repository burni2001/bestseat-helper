package tv.bestseat.helper;

import java.util.Arrays;
import java.util.List;

/** All helpers in UI order. New helper = one line here. */
final class HelperRegistry {

    static final AppKeysHelper APP_KEYS = new AppKeysHelper();
    static final RefreshHelper REFRESH = new RefreshHelper();
    static final AccessibilityGuardHelper GUARD = new AccessibilityGuardHelper();
    static final SystemAppsHelper SYSTEM_APPS = new SystemAppsHelper();
    static final AutostartHelper AUTOSTART = new AutostartHelper();
    static final HideUsbNoticeHelper HIDE_USB = new HideUsbNoticeHelper();

    static final List<Helper> ALL = Arrays.asList(APP_KEYS, GUARD, AUTOSTART, REFRESH, SYSTEM_APPS, HIDE_USB);

    private HelperRegistry() {
    }

    static Helper byId(String id) {
        for (Helper h : ALL) {
            if (h.id().equals(id)) {
                return h;
            }
        }
        return null;
    }
}
