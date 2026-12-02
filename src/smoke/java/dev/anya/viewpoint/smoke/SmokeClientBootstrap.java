package dev.anya.viewpoint.smoke;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/** Register exactly one driver; absent-Studio controls must not reflect over legacy Studio-typed callbacks. */
@Mod(value = "viewpointstudio_smoke", dist = Dist.CLIENT)
public final class SmokeClientBootstrap {
    public SmokeClientBootstrap() {
        PackagedArtifact.hostedOnly();
        if (Boolean.getBoolean("viewpointstudio.smoke.uiVisibility")) NeoForge.EVENT_BUS.register(UiVisibilityClient.class);
        else if (Boolean.getBoolean("viewpointstudio.smoke.followup")) NeoForge.EVENT_BUS.register(FollowupClient.class);
        else NeoForge.EVENT_BUS.register(ClientSmoke.class);
    }
}
