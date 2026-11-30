package dev.anya.viewpoint.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionPolicyTest {
    @Test
    void ordinaryLocalUseNeedsNoServerPolicy() {
        ConnectionPolicy policy = new ConnectionPolicy();
        assertTrue(policy.cap().isEmpty());
        assertEquals(CameraRules.MAX_DISTANCE, policy.maximum());
        assertFalse(policy.accept(new Object(), true, 2));
        assertFalse(policy.accept(null, true, 2));
        assertTrue(policy.cap().isEmpty());
    }

    @Test
    void loweringOrDisablingACapTakesEffectImmediatelyForTheSameConnection() {
        Object server = new Object();
        ConnectionPolicy policy = new ConnectionPolicy();
        policy.begin(server);
        assertTrue(policy.accept(server, true, 15));
        assertEquals(15, policy.maximum());
        assertTrue(policy.accept(server, true, 0.5));
        assertEquals(0.5, policy.maximum());
        assertTrue(policy.accept(server, false, Double.NaN));
        assertTrue(policy.cap().isEmpty());
        assertEquals(CameraRules.MAX_DISTANCE, policy.maximum());
    }

    @Test
    void nonFiniteEnabledPacketUsesTheConservativeMinimumRatherThanUnlockingZoom() {
        Object server = new Object();
        ConnectionPolicy policy = new ConnectionPolicy();
        policy.begin(server);
        for (double invalid : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertTrue(policy.accept(server, true, invalid));
            assertTrue(policy.cap().isPresent());
            assertEquals(CameraRules.CLOSE_DISTANCE, policy.maximum());
        }
    }

    @Test
    void leavingClearsThePolicyAndRejectsQueuedPacketsFromTheDepartedServer() {
        Object server = new Object();
        ConnectionPolicy policy = new ConnectionPolicy();
        policy.begin(server);
        policy.accept(server, true, 2);
        policy.clear();
        assertTrue(policy.cap().isEmpty());
        assertFalse(policy.accept(server, true, 0.25));
        assertFalse(policy.accept(server, false, 0));
        assertEquals(CameraRules.MAX_DISTANCE, policy.maximum());
    }

    @Test
    void reconnectDoesNotInheritTheOldCapOrAcceptAnOldQueuedPacket() {
        // Equal descriptions must not substitute for actual network connection identity.
        Object firstConnection = new String("same-server-address");
        Object secondConnection = new String("same-server-address");
        assertEquals(firstConnection, secondConnection);
        assertNotSame(firstConnection, secondConnection);

        ConnectionPolicy policy = new ConnectionPolicy();
        policy.begin(firstConnection);
        assertTrue(policy.accept(firstConnection, true, 1));
        policy.begin(secondConnection);
        assertTrue(policy.cap().isEmpty(), "Reconnecting starts with no stale policy");
        assertFalse(policy.accept(firstConnection, true, 0.25));
        assertTrue(policy.cap().isEmpty());
        assertTrue(policy.accept(secondConnection, true, 6));
        assertFalse(policy.accept(firstConnection, false, 0), "An old disable packet must not clear the new server's cap");
        assertFalse(policy.accept(firstConnection, true, 32), "An old increase packet must not relax the new server's cap");
        assertEquals(6, policy.maximum());
    }

    @Test
    void explicitNewConnectionLifecycleClearsEvenAReusedIdentity() {
        Object server = new Object();
        ConnectionPolicy policy = new ConnectionPolicy();
        policy.begin(server);
        policy.accept(server, true, 3);
        policy.begin(server);
        assertTrue(policy.cap().isEmpty());
        assertFalse(policy.accept(null, true, 4));
        assertEquals(CameraRules.MAX_DISTANCE, policy.maximum());
    }
}
