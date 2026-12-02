package dev.anya.viewpoint.smoke;

import net.neoforged.fml.ModList;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/** Runtime loader-file proof; this class is never shipped in the Studio JAR. */
final class PackagedArtifact {
    static Map<String, Object> verify() {
        try {
            Path expected = Path.of(System.getProperty("viewpointstudio.smoke.expectedJar")).toRealPath();
            var info = ModList.get().getModFileById("viewpointstudio");
            if (info == null) throw new IllegalStateException("Studio is absent from the real loader");
            Path loaded = info.getFile().getFilePath();
            if (!Files.isRegularFile(loaded) || !loaded.getFileName().toString().endsWith(".jar"))
                throw new IllegalStateException("Studio loaded from a directory rather than the packaged JAR: " + loaded);
            loaded = loaded.toRealPath();
            if (!Files.isSameFile(expected, loaded)) throw new IllegalStateException("Runtime selected a different Studio artifact: " + loaded);
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(loaded)));
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("verified", true);
            result.put("filename", loaded.getFileName().toString());
            result.put("sha256", digest);
            result.put("bytes", Files.size(loaded));
            result.put("loaderSelectedPath", loaded.toString());
            result.put("minecraft", ModList.get().getModContainerById("minecraft").orElseThrow().getModInfo().getVersion().toString());
            result.put("neoforge", ModList.get().getModContainerById("neoforge").orElseThrow().getModInfo().getVersion().toString());
            result.put("java", System.getProperty("java.runtime.version"));
            result.put("scope", "Packaged production JAR loaded through the NeoForge development launcher with a separate excluded fixture mod");
            return result;
        } catch (Exception error) { throw new IllegalStateException("Cannot establish packaged runtime identity", error); }
    }

    static Map<String, String> integrations() {
        Map<String, String> result = new LinkedHashMap<>();
        for (String id : new String[]{"figura", "bettercombat", "playeranimator", "figura_bettercombatpal_compat", "cloth_config", "architectury", "shouldersurfing", "ssrcamerafixes", "zume"})
            ModList.get().getModContainerById(id).ifPresent(mod -> result.put(id, mod.getModInfo().getVersion().toString()));
        return result;
    }

    static void hostedOnly() {
        if (!Boolean.getBoolean("viewpointstudio.smoke") || !"true".equals(System.getenv("GITHUB_ACTIONS"))
                || !"github-hosted".equals(System.getenv("RUNNER_ENVIRONMENT")))
            throw new IllegalStateException("The separate test fixture is restricted to standard GitHub-hosted Actions");
    }
}
