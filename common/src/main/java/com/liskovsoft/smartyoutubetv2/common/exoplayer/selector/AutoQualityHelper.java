package com.liskovsoft.smartyoutubetv2.common.exoplayer.selector;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import com.google.android.exoplayer2.upstream.DefaultBandwidthMeter;

/**
 * 3DY-Tube: "Auto" video quality, chosen once at playback start from the last measured bandwidth
 * (SmartTube keeps a fixed track per video; adaptive switching is intentionally disabled).
 */
public final class AutoQualityHelper {
    private static final String PREFS = "tdy_auto_quality";
    private static final String KEY_BITRATE = "bitrate_bps";
    private static final String KEY_MIGRATED = "auto_default_migrated";
    // Required bandwidth (bits/s) per quality, ~1.5x the typical YouTube VP9 bitrate
    private static final long BPS_4K = 35_000_000;
    private static final long BPS_1440 = 20_000_000;
    private static final long BPS_1080 = 10_000_000;
    private static final long BPS_720 = 5_000_000;
    private static final FormatItem VIDEO_QHD_VP9_60 = ExoFormatItem.fromVideoSpec("2560,1440,60,vp9", false);
    private static final FormatItem VIDEO_HD_VP9_60 = ExoFormatItem.fromVideoSpec("1280,720,60,vp9", false);
    private static final FormatItem VIDEO_SD_VP9_30 = ExoFormatItem.fromVideoSpec("854,480,30,vp9", false);
    private static boolean sListenerAdded;

    private AutoQualityHelper() {
    }

    /** "Auto" = no resolution imposed. */
    public static boolean isAuto(FormatItem format) {
        return format != null && format.getType() == FormatItem.TYPE_VIDEO && format.getHeight() <= 0;
    }

    /** Remember each bandwidth sample, so the next video starts at a suitable quality. */
    public static synchronized void listen(Context context, DefaultBandwidthMeter meter) {
        if (sListenerAdded || meter == null || context == null) {
            return;
        }
        final Context appContext = context.getApplicationContext();
        meter.addEventListener(new Handler(Looper.getMainLooper()), (elapsedMs, bytesTransferred, bitrateEstimate) -> {
            if (bitrateEstimate > 0) {
                prefs(appContext).edit().putLong(KEY_BITRATE, bitrateEstimate).apply();
            }
        });
        sListenerAdded = true;
    }

    /** One-time switch of the saved video format to Auto (keeps the rest of the user data). */
    public static boolean shouldMigrateToAuto(Context context) {
        SharedPreferences prefs = prefs(context);
        if (prefs.getBoolean(KEY_MIGRATED, false)) {
            return false;
        }
        prefs.edit().putBoolean(KEY_MIGRATED, true).apply();
        return true;
    }

    /**
     * @param deviceMax best format the device can decode
     */
    public static FormatItem resolve(Context context, FormatItem deviceMax) {
        if (deviceMax == null || deviceMax.getHeight() <= 0) {
            return deviceMax;
        }

        long bps = prefs(context).getLong(KEY_BITRATE, -1);

        FormatItem chosen;
        if (bps <= 0) {
            chosen = FormatItem.VIDEO_FHD_VP9_60; // no measurement yet: safe start
        } else if (bps >= BPS_4K) {
            chosen = FormatItem.VIDEO_4K_VP9_60;
        } else if (bps >= BPS_1440) {
            chosen = VIDEO_QHD_VP9_60;
        } else if (bps >= BPS_1080) {
            chosen = FormatItem.VIDEO_FHD_VP9_60;
        } else if (bps >= BPS_720) {
            chosen = VIDEO_HD_VP9_60;
        } else {
            chosen = VIDEO_SD_VP9_30;
        }

        // Never above what the device can decode (e.g. no VP9 -> device default)
        return chosen.getHeight() > deviceMax.getHeight() || !isVp9(deviceMax) ? deviceMax : chosen;
    }

    private static boolean isVp9(FormatItem format) {
        String s = String.valueOf(format).toLowerCase();
        return s.contains("vp9") || s.contains("vp09");
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
