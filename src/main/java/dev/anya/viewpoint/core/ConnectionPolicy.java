package dev.anya.viewpoint.core;

import java.util.OptionalDouble;

/** Connection identity prevents an old queued packet from applying to a new server. */
public final class ConnectionPolicy {
    private Object connection;
    private Double cap;
    public void begin(Object identity) { connection = identity; cap = null; }
    public void clear() { connection = null; cap = null; }
    public boolean accept(Object identity, boolean enabled, double distance) {
        if (identity == null || identity != connection) return false;
        cap = enabled ? CameraRules.receivedCap(distance) : null;
        return true;
    }
    public OptionalDouble cap() { return cap == null ? OptionalDouble.empty() : OptionalDouble.of(cap); }
    public double maximum() { return cap == null ? CameraRules.MAX_DISTANCE : cap; }
}
