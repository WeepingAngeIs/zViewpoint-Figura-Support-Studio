package dev.anya.viewpoint.core;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClientConfigTest {
    @Test
    void malformedNumericSettingsRecoverToFiniteDefaultsWithoutChangingPreferences() {
        ClientConfig config = new ClientConfig();
        config.schemaVersion = Integer.MAX_VALUE;
        config.enabled = false;
        config.visibleBody = true;
        config.rightShoulder = false;
        config.requestedDistance = Double.NaN;
        config.shoulderOffset = Double.POSITIVE_INFINITY;
        config.verticalOffset = Double.NEGATIVE_INFINITY;
        config.transitionSeconds = Double.NaN;
        config.zoomSpeed = Double.POSITIVE_INFINITY;
        config.normalize();
        assertAll(
                () -> assertEquals(1, config.schemaVersion),
                () -> assertEquals(4, config.requestedDistance),
                () -> assertEquals(0.65, config.shoulderOffset),
                () -> assertEquals(0.15, config.verticalOffset),
                () -> assertEquals(0.16, config.transitionSeconds),
                () -> assertEquals(4, config.zoomSpeed),
                () -> assertFalse(config.enabled),
                () -> assertTrue(config.visibleBody),
                () -> assertFalse(config.rightShoulder)
        );
    }

    @Test
    void handEditedExtremeValuesCannotCreateUnboundedOrNegativeCameraOffsets() {
        ClientConfig config = new ClientConfig();
        config.requestedDistance = Double.MAX_VALUE;
        config.shoulderOffset = -100;
        config.verticalOffset = -100;
        config.transitionSeconds = 100;
        config.zoomSpeed = -100;
        config.normalize();
        assertEquals(CameraRules.MAX_DISTANCE, config.requestedDistance);
        assertEquals(0, config.shoulderOffset);
        assertEquals(-1.5, config.verticalOffset);
        assertEquals(0.8, config.transitionSeconds);
        assertEquals(0.5, config.zoomSpeed);

        config.requestedDistance = -100;
        config.shoulderOffset = 100;
        config.verticalOffset = 100;
        config.transitionSeconds = -100;
        config.zoomSpeed = 100;
        config.normalize();
        assertEquals(CameraRules.CLOSE_DISTANCE, config.requestedDistance);
        assertEquals(2, config.shoulderOffset);
        assertEquals(1.5, config.verticalOffset);
        assertEquals(0, config.transitionSeconds);
        assertEquals(16, config.zoomSpeed);
    }

    @Test
    void malformedJsonEnumEntriesAreDiscardedWithoutLosingTheFirstPersonExit() {
        ClientConfig config = new Gson().fromJson("""
                {"schemaVersion":999,"cycle":["REAR","FUTURE_CAMERA",null,"FRONT","REAR"]}
                """, ClientConfig.class);
        config.normalize();
        assertEquals(List.of(CameraMode.FIRST_PERSON, CameraMode.REAR, CameraMode.FRONT), config.cycle);
        assertEquals(1, config.schemaVersion);
        assertEquals(CameraMode.FIRST_PERSON, CameraRules.next(CameraMode.FRONT, config.cycle));
    }

    @Test
    void absentCycleAndOnlyInvalidEntriesResolveToUsableFirstPerson() {
        ClientConfig config = new ClientConfig();
        config.cycle = null;
        config.normalize();
        assertEquals(List.of(CameraMode.FIRST_PERSON), config.cycle);
        config.cycle = new ArrayList<>(Arrays.asList(null, null));
        config.normalize();
        assertEquals(List.of(CameraMode.FIRST_PERSON), config.cycle);
    }

    @Test
    void vanillaResetReturnsIndependentThreeViewConfigurationAndDisablesVisibilityChanges() {
        ClientConfig reset = ClientConfig.vanilla();
        reset.normalize();
        assertFalse(reset.enabled);
        assertFalse(reset.visibleBody);
        assertFalse(reset.figuraFiltering);
        assertEquals(List.of(CameraMode.FIRST_PERSON, CameraMode.REAR, CameraMode.FRONT), reset.cycle);
        assertEquals(CameraMode.REAR, CameraRules.next(CameraMode.FIRST_PERSON, reset.cycle));
        assertEquals(CameraMode.FRONT, CameraRules.next(CameraMode.REAR, reset.cycle));
        assertEquals(CameraMode.FIRST_PERSON, CameraRules.next(CameraMode.FRONT, reset.cycle));
        reset.cycle.clear();
        assertEquals(3, ClientConfig.vanilla().cycle.size(), "Reset settings must not share a mutable global cycle");
    }

    @Test
    void repeatedNormalizationDoesNotDriftValidPersonalSettings() {
        ClientConfig config = new ClientConfig();
        config.requestedDistance = 0.5;
        config.shoulderOffset = 0.95;
        config.verticalOffset = -0.3;
        config.transitionSeconds = 0;
        config.zoomSpeed = 2.5;
        config.cycle = new ArrayList<>(List.of(CameraMode.FRONT, CameraMode.FIRST_PERSON, CameraMode.SHOULDER));
        for (int i = 0; i < 3; i++) config.normalize();
        assertEquals(0.5, config.requestedDistance);
        assertEquals(0.95, config.shoulderOffset);
        assertEquals(-0.3, config.verticalOffset);
        assertEquals(0, config.transitionSeconds);
        assertEquals(2.5, config.zoomSpeed);
        assertEquals(List.of(CameraMode.FRONT, CameraMode.FIRST_PERSON, CameraMode.SHOULDER), config.cycle);
    }
}
