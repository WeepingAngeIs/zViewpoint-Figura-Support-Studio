package dev.anya.viewpoint.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CameraRulesTest {
    static Stream<Arguments> receivedCaps() {
        return Stream.of(
                Arguments.of(Double.NaN, CameraRules.CLOSE_DISTANCE),
                Arguments.of(Double.POSITIVE_INFINITY, CameraRules.CLOSE_DISTANCE),
                Arguments.of(Double.NEGATIVE_INFINITY, CameraRules.CLOSE_DISTANCE),
                Arguments.of(-Double.MAX_VALUE, CameraRules.CLOSE_DISTANCE),
                Arguments.of(-1.0, CameraRules.CLOSE_DISTANCE),
                Arguments.of(0.0, CameraRules.CLOSE_DISTANCE),
                Arguments.of(0.1, CameraRules.CLOSE_DISTANCE),
                Arguments.of(0.25, 0.25),
                Arguments.of(0.5, 0.5),
                Arguments.of(2.75, 2.75),
                Arguments.of(15.0, 15.0),
                Arguments.of(32.0, 32.0),
                Arguments.of(Double.MAX_VALUE, CameraRules.MAX_DISTANCE)
        );
    }

    @ParameterizedTest(name = "received cap {0} safely resolves to {1}")
    @MethodSource("receivedCaps")
    void untrustedServerCapIsFiniteBoundedAndPreservesCloseZoom(double received, double expected) {
        double cap = CameraRules.receivedCap(received);
        assertAll(
                () -> assertTrue(Double.isFinite(cap)),
                () -> assertEquals(expected, cap),
                () -> assertTrue(cap >= CameraRules.CLOSE_DISTANCE),
                () -> assertTrue(cap <= CameraRules.MAX_DISTANCE)
        );
    }

    @Test
    void customCycleRetainsTheUsersOrderAndWraps() {
        List<CameraMode> cycle = List.of(CameraMode.SHOULDER, CameraMode.FIRST_PERSON, CameraMode.FRONT);
        assertEquals(cycle, CameraRules.cycle(cycle));
        assertEquals(CameraMode.FIRST_PERSON, CameraRules.next(CameraMode.SHOULDER, cycle));
        assertEquals(CameraMode.FRONT, CameraRules.next(CameraMode.FIRST_PERSON, cycle));
        assertEquals(CameraMode.SHOULDER, CameraRules.next(CameraMode.FRONT, cycle));
    }

    @Test
    void malformedCycleStillOffersAFirstPersonExitWithoutMutatingTheInput() {
        List<CameraMode> source = new ArrayList<>(Arrays.asList(
                CameraMode.FRONT, null, CameraMode.SHOULDER, CameraMode.FRONT));
        List<CameraMode> before = new ArrayList<>(source);
        assertEquals(List.of(CameraMode.FIRST_PERSON, CameraMode.FRONT, CameraMode.SHOULDER),
                CameraRules.cycle(source));
        assertEquals(before, source, "Sanitizing must not rewrite a caller's list");
        assertEquals(CameraMode.FIRST_PERSON, CameraRules.next(CameraMode.SHOULDER, source));
    }

    @Test
    void absentEmptyAndAllInvalidCyclesCannotTrapThePlayer() {
        for (List<CameraMode> source : Arrays.asList(null, List.<CameraMode>of(), Arrays.<CameraMode>asList(null, null))) {
            assertEquals(List.of(CameraMode.FIRST_PERSON), CameraRules.cycle(source));
            assertEquals(CameraMode.FIRST_PERSON, CameraRules.next(CameraMode.FIRST_PERSON, source));
            assertEquals(CameraMode.FIRST_PERSON, CameraRules.next(CameraMode.SHOULDER, source));
        }
    }

    @Test
    void switchingFromAnExcludedModeReentersTheConfiguredCycle() {
        List<CameraMode> cycle = List.of(CameraMode.FIRST_PERSON, CameraMode.FRONT);
        assertEquals(CameraMode.FIRST_PERSON, CameraRules.next(CameraMode.SHOULDER, cycle));
        assertEquals(CameraMode.FIRST_PERSON, CameraRules.next(null, cycle));
    }

    @Test
    void smoothingDoesNotMoveBackwardsOrOvershootAfterAFramePause() {
        assertEquals(0, CameraRules.smoothingAlpha(-1, 0.16));
        assertEquals(0, CameraRules.smoothingAlpha(0, 0.16));
        double normal = CameraRules.smoothingAlpha(1.0 / 60.0, 0.16);
        double paused = CameraRules.smoothingAlpha(10, 0.16);
        assertTrue(normal > 0 && normal < 1);
        assertTrue(paused >= normal && paused < 1, "A long pause must not teleport an outward transition");
        assertEquals(CameraRules.smoothingAlpha(0.1, 0.16), paused);
        assertEquals(1, CameraRules.smoothingAlpha(1.0 / 60.0, 0), "Reduced motion takes effect immediately");
    }
}
