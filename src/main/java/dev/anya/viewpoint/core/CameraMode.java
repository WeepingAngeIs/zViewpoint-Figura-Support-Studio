package dev.anya.viewpoint.core;

public enum CameraMode {
    FIRST_PERSON("First person"), REAR("Rear third person"), FRONT("Front-facing third person"), SHOULDER("Over the shoulder");
    private final String label;
    CameraMode(String label) { this.label = label; }
    public String label() { return label; }
}
