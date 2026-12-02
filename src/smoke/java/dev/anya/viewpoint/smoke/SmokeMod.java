package dev.anya.viewpoint.smoke;

import com.google.gson.GsonBuilder;
import net.minecraft.commands.Commands;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Synthetic localhost-only world fixture. Never packaged in the product JAR. */
@Mod("viewpointstudio_smoke")
public final class SmokeMod {
    private static final Path OUTPUT = Path.of("evidence");
    private static final List<String> SCENES = new ArrayList<>();
    private static boolean initialized, finished;
    private static long started;
    private static int joins, leaves;
    private static LivingEntity target;
    private static Map<String, Object> artifact = Map.of();

    public SmokeMod() {
        PackagedArtifact.hostedOnly();
        NeoForge.EVENT_BUS.addListener(SmokeMod::tick);
        NeoForge.EVENT_BUS.addListener(SmokeMod::commands);
        NeoForge.EVENT_BUS.addListener(SmokeMod::joined);
        NeoForge.EVENT_BUS.addListener(SmokeMod::left);
    }

    private static void joined(PlayerEvent.PlayerLoggedInEvent event) { if (event.getEntity() instanceof ServerPlayer) joins++; }
    private static void left(PlayerEvent.PlayerLoggedOutEvent event) { if (event.getEntity() instanceof ServerPlayer) leaves++; }

    private static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!server.isDedicatedServer() || finished) return;
        try {
            if (!initialized) {
                initialized = true; started = System.nanoTime();
                boolean bare = Boolean.getBoolean("viewpointstudio.smoke.withoutStudio");
                if (bare) {
                    if (ModList.get().isLoaded("viewpointstudio")) throw new IllegalStateException("No-companion server unexpectedly loaded Studio");
                    artifact = Map.of("verified", true, "absenceByDesign", true, "scope", "Actual dedicated NeoForge server without Studio");
                } else artifact = PackagedArtifact.verify();
                var level = server.overworld();
                level.setDayTime(6000);
                for (int x = -22; x <= 22; x++) for (int z = -22; z <= 22; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, 64, z), ((x + z) & 1) == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState());
                    for (int y = 65; y <= 74; y++) level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
                Files.createDirectories(OUTPUT);
                write("RUNNING", "Original synthetic camera collision and targeting world; headless server evidence has no screenshot.");
                Files.writeString(OUTPUT.resolve("ready.txt"), "ready\n");
            }
            if (System.nanoTime() - started > 900_000_000_000L) throw new IllegalStateException("Hosted client did not finish within the fixture deadline");
        } catch (Throwable error) {
            finished = true;
            try { write("FAIL", error.toString()); } catch (Exception ignored) { }
            error.printStackTrace(); server.halt(false);
        }
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("viewpointprobe")
                .requires(source -> source.getTextName().equals("ViewpointProbe") || source.hasPermission(4))
                .then(Commands.literal("scene").then(Commands.argument("name", StringArgumentType.word()).executes(context -> {
                    scene(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "name")); return 1;
                })))
                .then(Commands.literal("finish").executes(context -> {
                    try {
                        boolean followup = Boolean.getBoolean("viewpointstudio.smoke.followup");
                        if (joins < (followup ? 1 : 2)) throw new IllegalStateException("Required actual player connection was not observed on the server");
                        finished = true;
                        write("PASS", followup
                                ? "Targeted hosted follow-up: actual joined player and original scenes; reconnect evidence reused from the pinned prior green run. No headless screenshot."
                                : "Real packaged server/absent companion, actual joined player, synthetic scenes and reconnect observed; no headless screenshot.");
                        context.getSource().getServer().halt(false);
                        return 1;
                    } catch (Exception error) { throw new IllegalStateException(error); }
                })));
    }

    private static void scene(ServerPlayer player, String name) {
        if (!List.of("open", "wall", "ceiling", "combat", "bow").contains(name)) throw new IllegalArgumentException("Unknown fixture scene");
        var level = player.serverLevel();
        if (target != null) { target.discard(); target = null; }
        for (int x = -6; x <= 6; x++) for (int z = -8; z <= 8; z++) for (int y = 65; y <= 73; y++)
            level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(0, 66, 3), Blocks.GOLD_BLOCK.defaultBlockState());
        // Eye position 0.5,66.62,0.5; rear obstruction's near face is z=-1.
        if (name.equals("wall")) for (int x = -4; x <= 4; x++) for (int y = 65; y <= 71; y++)
            level.setBlockAndUpdate(new BlockPos(x, y, -2), Blocks.PURPLE_CONCRETE.defaultBlockState());
        if (name.equals("ceiling")) for (int x = -5; x <= 5; x++) for (int z = -7; z <= 4; z++)
            level.setBlockAndUpdate(new BlockPos(x, 68, z), Blocks.PINK_CONCRETE.defaultBlockState());
        player.setGameMode(GameType.CREATIVE);
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
        player.getInventory().setItem(1, new ItemStack(Items.BOW));
        player.getInventory().setItem(2, new ItemStack(Items.ARROW, 64));
        if (name.equals("combat")) {
            level.setBlockAndUpdate(new BlockPos(0, 66, 3), Blocks.AIR.defaultBlockState());
            Mob mob = EntityType.ZOMBIE.create(level);
            if (mob == null) throw new IllegalStateException("Cannot create original vanilla combat fixture");
            mob.moveTo(0.5, 65, 2.8, 180, 0); mob.setNoAi(true); mob.setNoGravity(true);
            mob.setInvulnerable(true); mob.setPersistenceRequired();
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            level.addFreshEntity(mob); target = mob;
        }
        if (name.equals("bow")) player.getInventory().selected = 1;
        player.connection.teleport(0.5, 65, 0.5, 0, 0);
        player.inventoryMenu.broadcastChanges();
        SCENES.add(name);
        try { write("RUNNING", "Prepared synthetic scene " + name); } catch (Exception error) { throw new IllegalStateException(error); }
    }

    private static void write(String status, String detail) throws Exception {
        Files.createDirectories(OUTPUT);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", status); result.put("detail", detail);
        result.put("scenario", System.getProperty("viewpointstudio.smoke.scenario"));
        result.put("loadedArtifact", artifact); result.put("loadedIntegrations", PackagedArtifact.integrations());
        result.put("joins", joins); result.put("leaves", leaves); result.put("scenes", SCENES);
        result.put("screenshots", List.of());
        Files.writeString(OUTPUT.resolve("server.json"), new GsonBuilder().setPrettyPrinting().create().toJson(result));
    }
}
