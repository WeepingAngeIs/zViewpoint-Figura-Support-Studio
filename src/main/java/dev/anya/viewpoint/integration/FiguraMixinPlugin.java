package dev.anya.viewpoint.integration;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.util.List;
import java.util.Set;

/** Does not load any client or Figura class on a dedicated server. */
public final class FiguraMixinPlugin implements IMixinConfigPlugin {
    private static boolean applied;

    public static boolean wasApplied() { return applied; }
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (FMLEnvironment.dist != Dist.CLIENT || LoadingModList.get() == null) return false;
        String version = LoadingModList.get().getMods().stream()
                .filter(mod -> mod.getModId().equals("figura"))
                .map(mod -> mod.getVersion().toString()).findFirst().orElse("");
        if (!(version.equals("0.1.6") || version.startsWith("0.1.6+"))) return false;
        try {
            ClassNode target = MixinService.getService().getBytecodeProvider().getClassNode(targetClassName);
            return target.methods.stream().anyMatch(method -> method.name.equals("renderPart")
                    && method.desc.equals("(Lorg/figuramc/figura/model/FiguraModelPart;[IZ)Z"));
        } catch (Exception | LinkageError ignored) {
            return false;
        }
    }

    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String name, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String name, ClassNode node, String mixin, IMixinInfo info) { applied = true; }
}
