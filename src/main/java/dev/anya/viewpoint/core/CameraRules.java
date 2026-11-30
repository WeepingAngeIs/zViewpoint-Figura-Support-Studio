package dev.anya.viewpoint.core;

import java.util.ArrayList;
import java.util.List;

/** Pure limits shared by configuration, network policy and the render path. */
public final class CameraRules {
    public static final double CLOSE_DISTANCE = 0.25;
    public static final double MAX_DISTANCE = 32.0;
    private CameraRules() { }
    public static double bounded(double value, double minimum, double maximum, double fallback) {
        return Double.isFinite(value) ? Math.max(minimum, Math.min(maximum, value)) : fallback;
    }
    public static double receivedCap(double value) {
        return bounded(value, CLOSE_DISTANCE, MAX_DISTANCE, CLOSE_DISTANCE);
    }
    public static List<CameraMode> cycle(List<CameraMode> source) {
        List<CameraMode> result = new ArrayList<>();
        if (source != null) for (CameraMode mode : source)
            if (mode != null && !result.contains(mode)) result.add(mode);
        // Always retain an exit to ordinary first person, even for a hand-edited file.
        if (!result.contains(CameraMode.FIRST_PERSON)) result.add(0, CameraMode.FIRST_PERSON);
        return result;
    }
    public static CameraMode next(CameraMode current, List<CameraMode> source) {
        List<CameraMode> modes = cycle(source);
        return modes.get((modes.indexOf(current) + 1) % modes.size());
    }
    public static double smoothingAlpha(double elapsedSeconds, double duration) {
        if (duration <= 0) return 1;
        return 1.0 - Math.exp(-Math.min(0.1, Math.max(0, elapsedSeconds)) / duration);
    }
}
