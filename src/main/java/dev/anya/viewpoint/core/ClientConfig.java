package dev.anya.viewpoint.core;

import java.util.ArrayList;
import java.util.List;

public final class ClientConfig {
    public int schemaVersion = 1;
    public boolean enabled = true;
    public boolean visibleBody = false;
    public boolean figuraFiltering = true;
    /** Project the existing crosshair onto the native picked point without rotating the camera. */
    public boolean alignShoulderCrosshair = true;
    public boolean rightShoulder = true;
    public double requestedDistance = 4.0;
    public double shoulderOffset = 0.65;
    public double verticalOffset = 0.15;
    public double transitionSeconds = 0.16;
    public double zoomSpeed = 4.0;
    public List<CameraMode> cycle = new ArrayList<>(List.of(CameraMode.values()));

    public void normalize() {
        schemaVersion = 1;
        requestedDistance = CameraRules.bounded(requestedDistance, CameraRules.CLOSE_DISTANCE, CameraRules.MAX_DISTANCE, 4);
        shoulderOffset = CameraRules.bounded(shoulderOffset, 0, 2, 0.65);
        verticalOffset = CameraRules.bounded(verticalOffset, -1.5, 1.5, 0.15);
        transitionSeconds = CameraRules.bounded(transitionSeconds, 0, 0.8, 0.16);
        zoomSpeed = CameraRules.bounded(zoomSpeed, 0.5, 16, 4);
        cycle = CameraRules.cycle(cycle);
    }
    public static ClientConfig vanilla() {
        ClientConfig config = new ClientConfig();
        config.enabled = false;
        config.figuraFiltering = false;
        config.visibleBody = false;
        config.cycle = new ArrayList<>(List.of(CameraMode.FIRST_PERSON, CameraMode.REAR, CameraMode.FRONT));
        return config;
    }
}
