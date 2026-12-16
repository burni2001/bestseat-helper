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
 * no low-memory state, free memory clearly above the kill threshold and a 1-minute load below the
 * number of CPU cores. If it stays busy, it starts anyway after {@link #MAX_EXTRA_MS}.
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
        double load = loadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        if (load >= cores) {
            return String.format(Locale.US, "load %.1f on %d cores", load, cores);
        }
        return null;
    }

    /** 1-minute load average, or -1 if /proc/loadavg can't be read. */
    private static double loadAverage() {
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/loadavg"))) {
            String line = r.readLine();
            return line == null ? -1 : Double.parseDouble(line.trim().split("\\s+")[0]);
        } catch (Exception e) {
            return -1;
        }
    }
}
