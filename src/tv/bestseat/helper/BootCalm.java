package tv.bestseat.helper;

import android.app.ActivityManager;
import android.content.Context;
import android.os.SystemClock;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;

/**
 * Is the TV still busy with its cold start?
 *
 * After a cold start the TV needs a lot of memory and CPU for minutes (its own services, Google
 * services, the launcher). Apps started on top of that made lmkd kill processes and the TV
 * sometimes restarted. So Autostart waits after a cold start until the TV has run for the chosen
 * time (uptime, not time since BOOT_COMPLETED, which can itself come late) and the system is quiet:
 * no low-memory state, free memory clearly above the kill threshold and a load that no longer
 * rises (1-minute load not above the 5-minute load). The absolute load is useless: on the Philips it
 * sits at about 26 on 4 cores all the time (stuck kernel threads) while the CPU is 70 % idle. If it stays busy, it starts anyway after {@link #MAX_EXTRA_MS}.
 */
final class BootCalm {

    /** Up to this uptime a start counts as a cold start. */
    static final long COLD_START_MS = 10 * 60 * 1000L;
    /** Longest extra wait for a quiet system after the chosen delay. */
    static final long MAX_EXTRA_MS = 5 * 60 * 1000L;
    /** Free memory needed above the system's low-memory threshold. */
    private static final long MEM_MARGIN = 150L << 20;

    private BootCalm() {
    }

    static long uptime() {
        return SystemClock.elapsedRealtime();
    }

    static boolean coldStart() {
        return uptime() < COLD_START_MS;
    }

    /** Why the system is still busy, or null if it is quiet. */
    static String busyReason(Context c) {
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            if (mi.lowMemory) {
                return "low memory";
            }
            if (mi.availMem < mi.threshold + MEM_MARGIN) {
                return "only " + (mi.availMem >> 20) + " MB free";
            }
        } catch (RuntimeException e) {
            // Then judge by load only.
        }
        double[] load = loadAverage();
        if (load != null && load[0] > load[1] * 1.1 + 1) {
            return String.format(Locale.US, "load still rising (%.1f, 5 min %.1f)", load[0], load[1]);
        }
        return null;
    }

    /** 1- and 5-minute load average, or null if /proc/loadavg can't be read. */
    private static double[] loadAverage() {
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/loadavg"))) {
            String line = r.readLine();
            if (line == null) {
                return null;
            }
            String[] f = line.trim().split("\\s+");
            return new double[] {Double.parseDouble(f[0]), Double.parseDouble(f[1])};
        } catch (Exception e) {
            return null;
        }
    }
}
