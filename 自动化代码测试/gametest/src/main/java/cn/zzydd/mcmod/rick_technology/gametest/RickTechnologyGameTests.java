package cn.zzydd.mcmod.rick_technology.gametest;

import cn.zzydd.mcmod.rick_technology.block.entity.AetherCrystalGeneratorBlockEntity;
import cn.zzydd.mcmod.rick_technology.block.entity.EmitterTier;
import cn.zzydd.mcmod.rick_technology.block.entity.SubAetherEmitterBlockEntity;
import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.history.PortalHistoryStore;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunData;
import cn.zzydd.mcmod.rick_technology.item.gun.PortalGunTier;
import cn.zzydd.mcmod.rick_technology.network.FirePortalPayload;
import cn.zzydd.mcmod.rick_technology.network.ModNetworking;
import cn.zzydd.mcmod.rick_technology.portal.PortalEntity;
import cn.zzydd.mcmod.rick_technology.portal.PortalPairService;
import cn.zzydd.mcmod.rick_technology.portal.PortalTeleportService;
import cn.zzydd.mcmod.rick_technology.registry.ModBlocks;
import cn.zzydd.mcmod.rick_technology.registry.ModEntities;
import cn.zzydd.mcmod.rick_technology.registry.ModItems;
import cn.zzydd.mcmod.rick_technology.waypoint.PortalWaypointStore;
import com.mojang.authlib.GameProfile;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * GameTest integration tests for core server-side behaviour. Executed by the
 * runGameTestServer Gradle run (namespace rick_technology), no GUI needed.
 * Forge 1.20.1 discovers test classes annotated with @GameTestHolder during
 * mod scanning. Each test gets its own batch so tests run serially (the
 * GameTestServer runs batches in order; PortalPairService is server-global).
 */
@GameTestHolder("rick_technology")
public final class RickTechnologyGameTests {

    private static final AABB CLEANUP_AREA = new AABB(-1000, -1000, -1000, 1000, 1000, 1000);

    /**
     * A real ServerPlayer without a network connection. The GameTestServer
     * cannot produce connected players, so:
     * - displayClientMessage is a no-op (null connection would NPE),
     * - getAdvancements returns a stub whose award/revoke are no-ops,
     * - getCooldowns returns the plain ItemCooldowns (ServerItemCooldowns
     *   sends a cooldown packet over the null connection).
     */
    private static final class TestPlayer extends ServerPlayer {
        private PlayerAdvancements stubAdvancements;
        private final ItemCooldowns cooldowns = new ItemCooldowns();

        private TestPlayer(MinecraftServer server, ServerLevel level, GameProfile profile) {
            super(server, level, profile);
        }

        @Override
        public void displayClientMessage(Component message, boolean actionBar) {
            // no-op: test server has no network connection
        }

        @Override
        public ItemCooldowns getCooldowns() {
            return cooldowns;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            // Test player takes no damage: dying would trigger the respawn
            // flow that needs a network connection.
            return false;
        }

        @Override
        public PlayerAdvancements getAdvancements() {
            if (stubAdvancements == null) {
                MinecraftServer server = getServer();
                stubAdvancements = new PlayerAdvancements(server.getFixerUpper(), server.getPlayerList(),
                        server.getAdvancements(),
                        server.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR)
                                .resolve(getStringUUID() + ".json"), this) {
                    @Override
                    public boolean award(Advancement advancement, String criterionKey) {
                        return false;
                    }

                    @Override
                    public boolean revoke(Advancement advancement, String criterionKey) {
                        return false;
                    }
                };
            }
            return stubAdvancements;
        }
    }

    /** Closes every live portal in the level (cross-test isolation). */
    private static void closeAllPortals(ServerLevel level) {
        List<PortalEntity> portals = level.getEntitiesOfClass(PortalEntity.class, CLEANUP_AREA, p -> !p.isRemoved());
        for (PortalEntity portal : portals) {
            PortalPairService.beginClosing(portal, null);
        }
    }

    private static int livePortalCount(ServerLevel level) {
        return level.getEntitiesOfClass(PortalEntity.class, CLEANUP_AREA, p -> !p.isRemoved()).size();
    }

    private static TestPlayer makePlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = new TestPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "RickTest"));
        // Stand at the world spawn: that chunk is always fully generated and
        // stable, unlike the freshly created GameTest structure chunks.
        BlockPos spawn = level.getSharedSpawnPos();
        player.moveTo(spawn.getX() + 0.5, spawn.getY() + 1.0, spawn.getZ() + 0.5, 0.0F, 0.0F);
        return player;
    }

    /** Arms a gun with the given tier/resources/target and fires it. */
    private static ItemStack fireGun(TestPlayer player, ServerLevel level, PortalGunTier tier,
                                     int energy, int fluid) {
        BlockPos base = player.blockPosition();
        // Synchronously generate the FULL chunks the portals will occupy: the
        // open takes the synchronous path only when the target chunks already
        // exist, and on a freshly created GameTest world they may be absent.
        forceFullChunk(level, base);
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0F);
        forceFullChunk(level, BlockPos.containing(eye.add(view.scale(5.0))));
        forceFullChunk(level, new BlockPos(base.getX() + 2, base.getY() + 1, base.getZ() + 2));
        ItemStack gun = new ItemStack(tier == PortalGunTier.PROTOTYPE ? ModItems.PROTOTYPE_PORTAL_GUN.get()
                : tier == PortalGunTier.RICK ? ModItems.RICK_PORTAL_GUN.get()
                : ModItems.EVIL_MORTY_PORTAL_GUN.get());
        PortalGunData.setEnergy(gun, energy, tier);
        PortalGunData.setFluid(gun, fluid, tier);
        PortalGunData.setTarget(gun, new PortalGunData.Target(
                base.getX() + 2, base.getY() + 1, base.getZ() + 2,
                level.dimension().location(), false));
        PortalGunData.setSourcePortalDistance(gun, 5);
        player.getInventory().setItem(0, gun);
        ModNetworking.fire(new FirePortalPayload(InteractionHand.MAIN_HAND), player);
        return gun;
    }

    private static void forceFullChunk(ServerLevel level, BlockPos pos) {
        try {
            level.getChunkSource().getChunkFuture(
                            pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, true)
                    .get(15, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new RuntimeException("failed to generate chunk at " + pos, e);
        }
    }

    /**
     * Emitter energy cost formula against the default configuration
     * (calculationMode = EXPONENT, Sub-Aether standard = 32 FE/t @16 blocks,
     * Super-Aether standard = 64 FE/t @16 blocks).
     */
    @GameTest(template = "empty", batch = "rt_formula")
    public void emitterEnergyCostFormula(GameTestHelper helper) {
        int standard = ServerConfig.emitterStandardPerTickFE(EmitterTier.SUB_AETHER);
        if (standard != 32) {
            helper.fail("Sub-Aether standard FE should be 32, got " + standard);
            return;
        }
        helper.assertTrue(EmitterTier.SUB_AETHER.energyCost(16) == 32,
                "radius 16 EXPONENT cost must be 32");
        helper.assertTrue(EmitterTier.SUB_AETHER.energyCost(32) == 128,
                "radius 32 EXPONENT cost must be 128 (x4)");
        helper.assertTrue(EmitterTier.SUB_AETHER.energyCost(64) == 512,
                "radius 64 EXPONENT cost must be 512 (x16)");
        int superStandard = ServerConfig.emitterStandardPerTickFE(EmitterTier.SUPER_AETHER);
        if (superStandard != 64) {
            helper.fail("Super-Aether standard FE should be 64, got " + superStandard);
            return;
        }
        helper.assertTrue(EmitterTier.SUPER_AETHER.energyCost(128) == 4096,
                "radius 128 Super-Aether EXPONENT cost must be 4096");
        helper.assertTrue(EmitterTier.SUPER_AETHER.energyCost(16) == 64,
                "radius 16 Super-Aether EXPONENT cost must be 64");
        helper.assertTrue(EmitterTier.SUB_AETHER.energyCost(1) >= 1,
                "cost must never drop below 1");
        helper.succeed();
    }

    /**
     * Opening a Prototype portal pair deducts exactly one shot of FE
     * (default 1000) and one portal-fluid use.
     */
    @GameTest(template = "empty", batch = "rt_open_blue", setupTicks = 100, timeoutTicks = 600)
    public void openPortalBlueDeductsResources(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        ItemStack gun = fireGun(player, level, PortalGunTier.PROTOTYPE, 10_000, 10);
        helper.succeedWhen(() -> {
            helper.assertTrue(PortalPairService.hasLoadedPortals(level),
                    "a portal pair should be registered after firing");
            helper.assertTrue(PortalGunData.energy(gun) == 9_000,
                    "energy should drop by 1000, got " + PortalGunData.energy(gun));
            helper.assertTrue(PortalGunData.fluid(gun) == 9,
                    "fluid should drop by 1, got " + PortalGunData.fluid(gun));
            closeAllPortals(level);
        });
    }

    /** Opening with the Rick gun deducts 500 FE and one use. */
    @GameTest(template = "empty", batch = "rt_open_green", setupTicks = 100, timeoutTicks = 600)
    public void openPortalGreenDeductsResources(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        ItemStack gun = fireGun(player, level, PortalGunTier.RICK, 500_000, 100);
        helper.succeedWhen(() -> {
            helper.assertTrue(PortalPairService.hasLoadedPortals(level), "green pair should open");
            helper.assertTrue(PortalGunData.energy(gun) == 499_500,
                    "energy should drop by 500, got " + PortalGunData.energy(gun));
            helper.assertTrue(PortalGunData.fluid(gun) == 99,
                    "fluid should drop by 1, got " + PortalGunData.fluid(gun));
            closeAllPortals(level);
        });
    }

    /** Opening with the Evil Morty gun deducts 1500 FE and one use. */
    @GameTest(template = "empty", batch = "rt_open_gold", setupTicks = 100, timeoutTicks = 600)
    public void openPortalGoldDeductsResources(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        ItemStack gun = fireGun(player, level, PortalGunTier.EVIL_MORTY, 1_000_000, 150);
        helper.succeedWhen(() -> {
            helper.assertTrue(PortalPairService.hasLoadedPortals(level), "gold pair should open");
            helper.assertTrue(PortalGunData.energy(gun) == 998_500,
                    "energy should drop by 1500, got " + PortalGunData.energy(gun));
            helper.assertTrue(PortalGunData.fluid(gun) == 149,
                    "fluid should drop by 1, got " + PortalGunData.fluid(gun));
            closeAllPortals(level);
        });
    }

    /** Firing with too little energy must be rejected without spawning portals. */
    @GameTest(template = "empty", batch = "rt_reject_energy")
    public void fireWithLowEnergyRejected(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        ItemStack gun = fireGun(player, level, PortalGunTier.PROTOTYPE, 999, 10);
        helper.runAfterDelay(80, () -> {
            helper.assertFalse(PortalPairService.hasLoadedPortals(level),
                    "no portal should open with insufficient energy");
            helper.assertTrue(PortalGunData.energy(gun) == 999, "energy must not be consumed");
            closeAllPortals(level);
            helper.succeed();
        });
    }

    /** Firing with no portal fluid must be rejected without spawning portals. */
    @GameTest(template = "empty", batch = "rt_reject_fluid")
    public void fireWithEmptyFluidRejected(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        ItemStack gun = fireGun(player, level, PortalGunTier.PROTOTYPE, 10_000, 0);
        helper.runAfterDelay(80, () -> {
            helper.assertFalse(PortalPairService.hasLoadedPortals(level),
                    "no portal should open with empty fluid");
            helper.assertTrue(PortalGunData.energy(gun) == 10_000, "energy must not be consumed");
            closeAllPortals(level);
            helper.succeed();
        });
    }

    /** Firing without any target must be rejected without spawning portals. */
    @GameTest(template = "empty", batch = "rt_reject_target")
    public void fireWithoutTargetRejected(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        ItemStack gun = new ItemStack(ModItems.PROTOTYPE_PORTAL_GUN.get());
        PortalGunData.setEnergy(gun, 10_000, PortalGunTier.PROTOTYPE);
        PortalGunData.setFluid(gun, 10, PortalGunTier.PROTOTYPE);
        player.getInventory().setItem(0, gun);
        ModNetworking.fire(new FirePortalPayload(InteractionHand.MAIN_HAND), player);
        helper.runAfterDelay(80, () -> {
            helper.assertFalse(PortalPairService.hasLoadedPortals(level),
                    "no portal should exist without a target");
            helper.assertTrue(PortalGunData.energy(gun) == 10_000, "energy must not be consumed");
            helper.assertTrue(PortalGunData.fluid(gun) == 10, "fluid must not be consumed");
            closeAllPortals(level);
            helper.succeed();
        });
    }

    /** A new pair replaces the previous one: after the closing animation only the new pair remains. */
    @GameTest(template = "empty", batch = "rt_replace", setupTicks = 100, timeoutTicks = 600)
    public void newPairReplacesOld(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        fireGun(player, level, PortalGunTier.PROTOTYPE, 10_000, 10);
        // Let pair A stabilize, then open with a different gun type (avoids the
        // item cooldown); the same player owns both pairs, so the old one must
        // close and only the new pair remains after the closing animation.
        helper.runAfterDelay(20, () -> {
            fireGun(player, level, PortalGunTier.RICK, 500_000, 100);
            helper.succeedWhen(() -> {
                int live = livePortalCount(level);
                boolean indexed = PortalPairService.hasLoadedPortals(level);
                helper.assertTrue(live == 2,
                        "old pair should be replaced, live portals = " + live
                                + " indexed=" + indexed);
                closeAllPortals(level);
            });
        });
    }

    /** A successful open records a history entry for the player. */
    @GameTest(template = "empty", batch = "rt_history", setupTicks = 100, timeoutTicks = 600)
    public void historyRecordedOnOpen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        fireGun(player, level, PortalGunTier.PROTOTYPE, 10_000, 10);
        helper.succeedWhen(() -> {
            helper.assertTrue(PortalPairService.hasLoadedPortals(level), "pair should open");
            helper.assertFalse(PortalHistoryStore.get(player).isEmpty(),
                    "history should be recorded after opening");
            closeAllPortals(level);
        });
    }

    /** The generator burns a crystal and produces energy. */
    @GameTest(template = "empty", batch = "rt_generator")
    public void generatorGeneratesEnergy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, ModBlocks.AETHER_CRYSTAL_GENERATOR.get().defaultBlockState());
        helper.runAfterDelay(5, () -> {
            if (level.getBlockState(pos).getBlock() != ModBlocks.AETHER_CRYSTAL_GENERATOR.get()) {
                helper.fail("generator block not placed at " + pos);
                return;
            }
            AetherCrystalGeneratorBlockEntity generator =
                    (AetherCrystalGeneratorBlockEntity) level.getBlockEntity(pos);
            if (generator == null) {
                helper.fail("generator block entity missing at " + pos);
                return;
            }
            generator.items().insertItem(0, new ItemStack(ModItems.AETHER_CRYSTAL.get()), false);
            helper.runAfterDelay(40, () -> {
                AetherCrystalGeneratorBlockEntity g =
                        (AetherCrystalGeneratorBlockEntity) level.getBlockEntity(pos);
                helper.assertTrue(g != null && g.getEnergyStored() > 0,
                        "generator should produce energy, got " + (g == null ? "null" : g.getEnergyStored()));
                helper.succeed();
            });
        });
    }

    /** Waypoint create/get/delete round-trip. */
    @GameTest(template = "empty", batch = "rt_waypoint")
    public void waypointCrud(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestPlayer player = makePlayer(helper);
        ResourceLocation dim = level.dimension().location();
        helper.assertTrue(PortalWaypointStore.create(player, "基地", 10, 64, 20, dim, false, 3),
                "create should succeed");
        helper.assertTrue(PortalWaypointStore.get(player).size() == 1,
                "one waypoint should be stored");
        UUID id = PortalWaypointStore.get(player).get(0).id();
        helper.assertTrue(PortalWaypointStore.delete(player, id), "delete should succeed");
        helper.assertTrue(PortalWaypointStore.get(player).isEmpty(),
                "waypoints should be empty after delete");
        helper.succeed();
    }

    /** Core registries are present at runtime. */
    @GameTest(template = "empty", batch = "rt_registry")
    public void registryPresence(GameTestHelper helper) {
        helper.assertTrue(ModItems.PROTOTYPE_PORTAL_GUN.get() != null
                        && ModItems.RICK_PORTAL_GUN.get() != null
                        && ModItems.EVIL_MORTY_PORTAL_GUN.get() != null,
                "three portal guns must be registered");
        helper.assertTrue(ModBlocks.SUB_AETHER_EMITTER.get() != null
                        && ModBlocks.SUPER_AETHER_EMITTER.get() != null
                        && ModBlocks.AETHER_CRYSTAL_GENERATOR.get() != null,
                "machines must be registered");
        helper.assertTrue(ModEntities.PORTAL.get() != null, "portal entity must be registered");
        helper.succeed();
    }

    /** A Prototype overload (target beyond 2000 blocks) clears resources and opens no portal. */
    @GameTest(template = "empty", batch = "rt_overload")
    public void prototypeOverloadClearsResources(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        ItemStack gun = new ItemStack(ModItems.PROTOTYPE_PORTAL_GUN.get());
        PortalGunData.setEnergy(gun, 10_000, PortalGunTier.PROTOTYPE);
        PortalGunData.setFluid(gun, 10, PortalGunTier.PROTOTYPE);
        BlockPos base = player.blockPosition();
        PortalGunData.setTarget(gun, new PortalGunData.Target(
                base.getX() + 5000, base.getY(), base.getZ(),
                level.dimension().location(), false));
        player.getInventory().setItem(0, gun);
        ModNetworking.fire(new FirePortalPayload(InteractionHand.MAIN_HAND), player);
        helper.runAfterDelay(80, () -> {
            helper.assertFalse(PortalPairService.hasLoadedPortals(level),
                    "no portal should open on overload");
            helper.assertTrue(PortalGunData.energy(gun) == 0,
                    "energy should be cleared on overload, got " + PortalGunData.energy(gun));
            helper.assertTrue(PortalGunData.fluid(gun) == 0,
                    "fluid should be cleared on overload, got " + PortalGunData.fluid(gun));
            closeAllPortals(level);
            helper.succeed();
        });
    }

    /** Closing a portal severs an entity standing in its face (NORMAL mode kills mobs). */
    @GameTest(template = "empty", batch = "rt_sever", setupTicks = 100, timeoutTicks = 600)
    public void severanceKillsOnClose(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        fireGun(player, level, PortalGunTier.PROTOTYPE, 10_000, 10);
        helper.runAfterDelay(40, () -> {
            List<PortalEntity> portals = level.getEntitiesOfClass(
                    PortalEntity.class, CLEANUP_AREA, p -> !p.isRemoved());
            if (portals.size() != 2) {
                helper.fail("expected 2 portals, got " + portals.size());
                return;
            }
            PortalEntity source = portals.get(0);
            Vec3 normal = Vec3.atLowerCornerOf(source.normal().getNormal());
            Chicken chicken = helper.spawn(EntityType.CHICKEN,
                    BlockPos.containing(source.position().add(normal.scale(0.5))));
            chicken.moveTo(source.position().x, source.position().y, source.position().z);
            chicken.setNoAi(true);
            chicken.setNoGravity(true);
            chicken.xo = chicken.getX();
            chicken.yo = chicken.getY();
            chicken.zo = chicken.getZ();
            // Close on the same tick: the stable portal wall would otherwise push
            // the chicken off its face before the severance scan runs.
            closeAllPortals(level);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(chicken.isRemoved() || chicken.getHealth() <= 0,
                        "chicken should be severed on close; health=" + chicken.getHealth()
                                + " removed=" + chicken.isRemoved()
                                + " pos=" + chicken.position());
                helper.succeed();
            });
        });
    }

    /** A stable portal pair teleports an entity to the partner endpoint. */
    @GameTest(template = "empty", batch = "rt_travel", setupTicks = 100, timeoutTicks = 600)
    public void portalTravelTeleportsEntity(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        TestPlayer player = makePlayer(helper);
        fireGun(player, level, PortalGunTier.PROTOTYPE, 10_000, 10);
        helper.runAfterDelay(100, () -> {
            List<PortalEntity> portals = level.getEntitiesOfClass(
                    PortalEntity.class, CLEANUP_AREA, p -> !p.isRemoved());
            if (portals.size() != 2) {
                helper.fail("expected 2 portals, got " + portals.size());
                return;
            }
            PortalEntity source = portals.get(0);
            if (!source.transmissionEnabled()) {
                helper.fail("portal transmission should be enabled once stable");
                return;
            }
            Vec3 normal = Vec3.atLowerCornerOf(source.normal().getNormal());
            Chicken chicken = helper.spawn(EntityType.CHICKEN,
                    BlockPos.containing(source.position().add(normal.scale(-2.0))));
            chicken.xo = chicken.getX();
            chicken.yo = chicken.getY();
            chicken.zo = chicken.getZ();
            Vec3 before = chicken.position();
            PortalTeleportService.TraversalResult result = PortalTeleportService.tryTeleport(chicken, source);
            helper.assertTrue(result == PortalTeleportService.TraversalResult.TELEPORTED,
                    "entity should teleport, got " + result);
            helper.assertTrue(chicken.position().distanceToSqr(before) > 1.0,
                    "entity should have moved, from " + before + " to " + chicken.position());
            closeAllPortals(level);
            helper.succeed();
        });
    }

    /** An active Sub-Aether emitter blocks an ordinary gun from firing in range. */
    @GameTest(template = "empty", batch = "rt_interference")
    public void subAetherInterferenceBlocksFire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        closeAllPortals(level);
        // Emitter next to the world spawn where the test player stands.
        BlockPos emitterPos = level.getSharedSpawnPos().offset(4, 1, 0);
        level.setBlockAndUpdate(emitterPos, ModBlocks.SUB_AETHER_EMITTER.get().defaultBlockState());
        helper.runAfterDelay(5, () -> {
            if (level.getBlockState(emitterPos).getBlock() != ModBlocks.SUB_AETHER_EMITTER.get()) {
                helper.fail("emitter block not placed at " + emitterPos);
                return;
            }
            SubAetherEmitterBlockEntity emitter =
                    (SubAetherEmitterBlockEntity) level.getBlockEntity(emitterPos);
            if (emitter == null) {
                helper.fail("emitter block entity missing at " + emitterPos);
                return;
            }
            emitter.getCapability(ForgeCapabilities.ENERGY, null).ifPresent(
                    storage -> storage.receiveEnergy(2_000_000, false));
            helper.runAfterDelay(10, () -> {
                TestPlayer player = makePlayer(helper);
                ItemStack gun = fireGun(player, level, PortalGunTier.PROTOTYPE, 10_000, 10);
                helper.runAfterDelay(80, () -> {
                    helper.assertFalse(PortalPairService.hasLoadedPortals(level),
                            "interference should block the portal from opening");
                    helper.assertTrue(PortalGunData.energy(gun) == 10_000,
                            "energy must not be consumed when blocked");
                    // Remove the emitter so later tests at the world spawn are
                    // not silently blocked by this leftover interference.
                    level.setBlockAndUpdate(emitterPos, Blocks.AIR.defaultBlockState());
                    closeAllPortals(level);
                    helper.succeed();
                });
            });
        });
    }
}
