package cn.zzydd.mcmod.rick_technology.portal;

import cn.zzydd.mcmod.rick_technology.advancement.ModAdvancements;
import cn.zzydd.mcmod.rick_technology.config.ServerConfig;
import cn.zzydd.mcmod.rick_technology.registry.ModSoundEvents;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class PortalEntity extends Entity {
    public static final float PASSAGE_RADIUS = 1.5F;
    public static final float OUTER_RADIUS = 1.65F;
    public static final int PHASE_OPENING = 0;
    public static final int PHASE_STABLE = 1;
    public static final int PHASE_CLOSING = 2;

    private static final EntityDataAccessor<Integer> STYLE =
            SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Direction> NORMAL =
            SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS =
            SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TRANSMISSION_ENABLED =
            SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerId = new UUID(0L, 0L);
    private UUID pairId = new UUID(0L, 0L);
    private UUID partnerId = new UUID(0L, 0L);
    private ResourceLocation partnerDimension = Level.OVERWORLD.location();
    private int lifetimeTicks;
    private boolean ticketHeld;
    private boolean ticketValidated;
    private boolean awaitingPartner;
    private int clientVisualPhase = -1;
    private float clientVisualTicks;

    public PortalEntity(EntityType<? extends PortalEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        blocksBuilding = true;
    }

    public void configure(UUID ownerId, UUID pairId, UUID partnerId, ResourceLocation partnerDimension,
                          PortalStyle style, Direction normal, Vec3 center) {
        this.ownerId = ownerId;
        this.pairId = pairId;
        this.partnerId = partnerId;
        this.partnerDimension = partnerDimension;
        entityData.set(STYLE, style.ordinal());
        entityData.set(NORMAL, normal);
        entityData.set(PHASE, PHASE_OPENING);
        entityData.set(PHASE_TICKS, 0);
        entityData.set(TRANSMISSION_ENABLED, false);
        setPos(center.x, center.y, center.z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STYLE, PortalStyle.GREEN.ordinal());
        builder.define(NORMAL, Direction.SOUTH);
        builder.define(PHASE, PHASE_OPENING);
        builder.define(PHASE_TICKS, 0);
        builder.define(TRANSMISSION_ENABLED, false);
    }

    @Override
    public boolean isAlwaysTicking() {
        // A packed section can point at a different chunk. Keep only this fixed
        // endpoint tracked on the server and ticking on the client in that case.
        long section = SectionPos.asLong(blockPosition());
        ChunkPos chunk = chunkPosition();
        return SectionPos.x(section) != chunk.x || SectionPos.z(section) != chunk.z;
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide) {
            int syncedPhase = phase();
            if (clientVisualPhase != syncedPhase) {
                clientVisualPhase = syncedPhase;
                clientVisualTicks = Math.max(0, phaseTicks());
            } else {
                clientVisualTicks += 1.0F;
            }
        }
        // PortalPairService.tickPortals owns the server lifecycle, including
        // endpoints whose chunks are still being prepared.
    }

    /** Server-side lifecycle, driven once per server tick by {@link PortalPairService#tickPortals}. */
    public void tickServerLifecycle() {
        if (level().isClientSide || isRemoved()) return;
        // NeoForge persists portal tickets, but the entity NBT and the saved
        // ticket set can get out of sync after a dimension/world reload. On the
        // first live server tick, replace the saved entries with the exact
        // footprint this portal currently needs.
        if (!ticketValidated) {
            if (phase() == PHASE_CLOSING) ticketValidated = true;
            else acquireChunkTickets();
        }
        int phase = phase();
        int phaseTicks = phaseTicks();
        if (phase != PHASE_STABLE) {
            phaseTicks++;
            entityData.set(PHASE_TICKS, phaseTicks);
        }
        if (!awaitingPartner) lifetimeTicks++;

        if (phase == PHASE_OPENING && phaseTicks >= cn.zzydd.mcmod.rick_technology.config.ServerConfig.portalOpenTicks()) {
            entityData.set(PHASE, PHASE_STABLE);
            entityData.set(PHASE_TICKS, 0);
        } else if (phase == PHASE_STABLE && !awaitingPartner
                && lifetimeTicks >= ServerConfig.maxPortalOpenTicks()) {
            PortalPairService.beginClosing(this, null);
        } else if (phase == PHASE_CLOSING && phaseTicks >= cn.zzydd.mcmod.rick_technology.config.ServerConfig.portalCloseTicks()) {
            discard();
        }
        // Refresh transmission from BOTH ends. The vanilla arrangement refreshed
        // only from the smaller-UUID endpoint, but an endpoint in a not yet fully
        // loaded extreme chunk is never entity-ticked, so a pair whose refresh
        // side is that endpoint would stay transmission-disabled forever (an
        // impenetrable wall). refreshTransmissionState is idempotent and computes
        // the same value on both sides. Use game time rather than the entity
        // tickCount because a frozen extreme chunk never advances the entity
        // tick counter.
        long gameTime = level().getGameTime();
        if (phase() == PHASE_STABLE && gameTime % 5 == 0) {
            PortalPairService.refreshTransmissionState(this);
        }
    }

    public void beginClosing(@Nullable LivingEntity closer) {
        if (phase() == PHASE_CLOSING || isRemoved()) return;
        // The closing animation no longer needs cross-dimensional access.
        // Release the temporary footprint immediately instead of retaining it
        // until the entity is discarded at the end of the animation.
        releaseTicket();
        entityData.set(PHASE, PHASE_CLOSING);
        entityData.set(PHASE_TICKS, 0);
        if (ServerConfig.portalClosingDamageMode() != cn.zzydd.mcmod.rick_technology.config.PortalClosingDamageMode.OFF) {
            severIntersectingEntities(closer);
        }
        level().playSound(null, blockPosition(), ModSoundEvents.PORTAL_CLOSE.get(),
                SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    private void severIntersectingEntities(@Nullable LivingEntity closer) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        var damageType = serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ModDamageTypes.PORTAL_SEVERANCE);
        var source = new PortalSeveranceDamageSource(damageType, closer);
        for (LivingEntity living : serverLevel.getEntitiesOfClass(
                LivingEntity.class, getBoundingBox().inflate(0.08),
                living -> living.isAlive()
                        && ServerConfig.portalClosingDamageMode().canSever(living)
                        && intersectsPassageCircle(living.getBoundingBox()))) {
            if (living instanceof net.minecraft.server.level.ServerPlayer player) {
                ModAdvancements.grant(player, ModAdvancements.SEASON_9_EPISODE_6);
            }
            living.hurt(source, Float.MAX_VALUE);
        }
    }

    private boolean intersectsPassageCircle(AABB box) {
        double first;
        double second;
        switch (normal().getAxis()) {
            case X -> {
                first = axisDistance(getY(), box.minY, box.maxY);
                second = axisDistance(getZ(), box.minZ, box.maxZ);
            }
            case Y -> {
                first = axisDistance(getX(), box.minX, box.maxX);
                second = axisDistance(getZ(), box.minZ, box.maxZ);
            }
            case Z -> {
                first = axisDistance(getX(), box.minX, box.maxX);
                second = axisDistance(getY(), box.minY, box.maxY);
            }
            default -> throw new IllegalStateException("Unexpected portal axis");
        }
        return first * first + second * second <= PASSAGE_RADIUS * PASSAGE_RADIUS;
    }

    private static double axisDistance(double center, double min, double max) {
        return center < min ? min - center : center > max ? center - max : 0.0;
    }

    public boolean blocksEntities() {
        return phase() != PHASE_CLOSING && !transmissionEnabled() && !isRemoved();
    }

    public double signedPlaneDistance(Vec3 point) {
        return point.subtract(position()).dot(Vec3.atLowerCornerOf(normal().getNormal()));
    }

    public boolean crossedPassage(Entity entity) {
        Vec3 previous = new Vec3(entity.xo, entity.yo + entity.getBbHeight() * 0.5, entity.zo);
        Vec3 current = entity.getBoundingBox().getCenter();
        double before = signedPlaneDistance(previous);
        double after = signedPlaneDistance(current);
        boolean crossesPlane = Math.abs(before - after) > 1.0E-6
                && (before == 0.0 || after == 0.0 || Math.signum(before) != Math.signum(after));
        boolean touchesSurface = getBoundingBox().intersects(entity.getBoundingBox());
        if (!crossesPlane && !touchesSurface) return false;

        Vec3 intersection;
        if (crossesPlane) {
            double denominator = before - after;
            double progress = Math.abs(denominator) < 1.0E-6
                    ? 1.0 : Mth.clamp(before / denominator, 0.0, 1.0);
            intersection = previous.lerp(current, progress);
        } else {
            intersection = current.subtract(Vec3.atLowerCornerOf(normal().getNormal()).scale(after));
        }
        double first;
        double second;
        switch (normal().getAxis()) {
            case X -> {
                first = intersection.y - getY();
                second = intersection.z - getZ();
            }
            case Y -> {
                first = intersection.x - getX();
                second = intersection.z - getZ();
            }
            case Z -> {
                first = intersection.x - getX();
                second = intersection.y - getY();
            }
            default -> throw new IllegalStateException("Unexpected portal axis");
        }
        return first * first + second * second <= PASSAGE_RADIUS * PASSAGE_RADIUS;
    }

    public boolean intersectsPassage(Entity entity) {
        return getBoundingBox().intersects(entity.getBoundingBox())
                && intersectsPassageCircle(entity.getBoundingBox());
    }

    public boolean holdsExitLock(Entity entity) {
        AABB box = entity.getBoundingBox();
        Vec3 center = box.getCenter();
        double normalExtent = switch (normal().getAxis()) {
            case X -> box.getXsize() * 0.5;
            case Y -> box.getYsize() * 0.5;
            case Z -> box.getZsize() * 0.5;
        };
        if (Math.abs(signedPlaneDistance(center)) > normalExtent + 0.75) return false;

        double first;
        double second;
        switch (normal().getAxis()) {
            case X -> {
                first = center.y - getY();
                second = center.z - getZ();
            }
            case Y -> {
                first = center.x - getX();
                second = center.z - getZ();
            }
            case Z -> {
                first = center.x - getX();
                second = center.y - getY();
            }
            default -> throw new IllegalStateException("Unexpected portal axis");
        }
        double radialAllowance = Math.min(0.45, entity.getBbWidth() * 0.5);
        double radius = OUTER_RADIUS + radialAllowance;
        return first * first + second * second <= radius * radius;
    }

    public void resolveRigidCollision(Entity entity) {
        AABB wall = getBoundingBox();
        AABB box = entity.getBoundingBox();
        // Also used when the pair is active but this entity has no safe exit.
        // In that case the portal surface must fall back to a rigid wall.
        if (phase() == PHASE_CLOSING || isRemoved() || !wall.intersects(box)
                || !intersectsPassageCircle(box)) return;

        double[] shifts = {
                wall.minX - box.maxX, wall.maxX - box.minX,
                wall.minY - box.maxY, wall.maxY - box.minY,
                wall.minZ - box.maxZ, wall.maxZ - box.minZ
        };
        int best = 0;
        for (int i = 1; i < shifts.length; i++) {
            if (Math.abs(shifts[i]) < Math.abs(shifts[best])) best = i;
        }

        Vec3 correction = switch (best / 2) {
            case 0 -> new Vec3(shifts[best], 0.0, 0.0);
            case 1 -> new Vec3(0.0, shifts[best], 0.0);
            default -> new Vec3(0.0, 0.0, shifts[best]);
        };
        double correctedX = entity.getX() + correction.x;
        double correctedY = entity.getY() + correction.y;
        double correctedZ = entity.getZ() + correction.z;
        if (entity instanceof ServerPlayer player) {
            player.connection.teleport(correctedX, correctedY, correctedZ, player.getYRot(), player.getXRot());
        } else {
            entity.setPos(correctedX, correctedY, correctedZ);
        }

        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(switch (best / 2) {
            case 0 -> new Vec3(0.0, motion.y, motion.z);
            case 1 -> new Vec3(motion.x, 0.0, motion.z);
            default -> new Vec3(motion.x, motion.y, 0.0);
        });
        if (best == 3) entity.fallDistance = 0.0F;
    }

    public float visualScale(float partialTick) {
        float ticks = level().isClientSide && clientVisualPhase == phase()
                ? clientVisualTicks + partialTick
                : phaseTicks() + partialTick;
        if (phase() == PHASE_OPENING) {
            float progress = Math.clamp(ticks / cn.zzydd.mcmod.rick_technology.config.ServerConfig.portalOpenTicks(), 0.0F, 1.0F);
            return progress * progress * (3.0F - 2.0F * progress);
        }
        if (phase() == PHASE_CLOSING) {
            float progress = Math.clamp(ticks / cn.zzydd.mcmod.rick_technology.config.ServerConfig.portalCloseTicks(), 0.0F, 1.0F);
            return 1.0F - progress * progress;
        }
        return 1.0F + (float)Math.sin((tickCount + partialTick) * 0.12F) * 0.006F;
    }

    public PortalStyle style() {
        return PortalStyle.byId(entityData.get(STYLE));
    }

    public Direction normal() {
        return entityData.get(NORMAL);
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    public int phaseTicks() {
        return entityData.get(PHASE_TICKS);
    }

    public boolean transmissionEnabled() {
        return entityData.get(TRANSMISSION_ENABLED);
    }

    public void setAwaitingPartner(boolean awaitingPartner) {
        this.awaitingPartner = awaitingPartner;
        if (!awaitingPartner) lifetimeTicks = 0;
    }

    /**
     * Links the other endpoint after it has been created by a deferred background
     * preparation (external-save mounting or remote chunk generation).
     */
    public void setPartner(UUID partnerId, ResourceLocation partnerDimension) {
        this.partnerId = partnerId;
        this.partnerDimension = partnerDimension;
    }

    public void setTransmissionEnabled(boolean enabled) {
        entityData.set(TRANSMISSION_ENABLED, enabled);
    }

    public UUID ownerId() {
        return ownerId;
    }

    public UUID pairId() {
        return pairId;
    }

    public UUID partnerId() {
        return partnerId;
    }

    public ResourceLocation partnerDimension() {
        return partnerDimension;
    }

    public boolean acquireChunkTickets() {
        if (!(level() instanceof ServerLevel serverLevel) || isRemoved()) return false;
        Set<ChunkPos> chunks = ticketChunks();
        PortalTicketLedger ledger = PortalTicketLedger.get(serverLevel);
        ledger.add(getUUID());

        // Removing first makes this operation idempotent and repairs a stale
        // persisted ticket instead of mistaking "already present" for failure.
        for (ChunkPos chunk : chunks) {
            ModChunkTickets.PORTALS.forceChunk(serverLevel, this, chunk.x, chunk.z, false, true);
        }

        Set<ChunkPos> acquired = new LinkedHashSet<>();
        for (ChunkPos chunk : chunks) {
            if (!ModChunkTickets.PORTALS.forceChunk(serverLevel, this, chunk.x, chunk.z, true, true)) {
                for (ChunkPos rollback : acquired) {
                    ModChunkTickets.PORTALS.forceChunk(serverLevel, this, rollback.x, rollback.z, false, true);
                }
                ticketHeld = false;
                ticketValidated = true;
                ledger.remove(getUUID());
                return false;
            }
            acquired.add(chunk);
        }
        ticketHeld = true;
        ticketValidated = true;
        return true;
    }

    @Override
    protected AABB makeBoundingBox() {
        double radius = OUTER_RADIUS;
        double thickness = 0.12;
        return switch (normal().getAxis()) {
            case X -> new AABB(getX() - thickness, getY() - radius, getZ() - radius,
                    getX() + thickness, getY() + radius, getZ() + radius);
            case Y -> new AABB(getX() - radius, getY() - thickness, getZ() - radius,
                    getX() + radius, getY() + thickness, getZ() + radius);
            case Z -> new AABB(getX() - radius, getY() - radius, getZ() - thickness,
                    getX() + radius, getY() + radius, getZ() + thickness);
        };
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (NORMAL.equals(key)) setBoundingBox(makeBoundingBox());
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return blocksEntities();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) {
            releaseTicket();
        }
        super.remove(reason);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level() instanceof ServerLevel serverLevel) {
            ModChunkTickets.confirmPortalLoaded(serverLevel, getUUID());
            PortalPairService.registerLoaded(this);
        }
    }

    @Override
    public void onRemovedFromLevel() {
        if (!level().isClientSide) PortalPairService.unregister(this);
        super.onRemovedFromLevel();
    }

    public void releaseTicket() {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        if (ticketHeld) {
            for (ChunkPos chunk : ticketChunks()) {
                ModChunkTickets.PORTALS.forceChunk(serverLevel, this, chunk.x, chunk.z, false, true);
            }
        }
        PortalTicketLedger.get(serverLevel).remove(getUUID());
        ticketHeld = false;
        ticketValidated = true;
    }

    private Set<ChunkPos> ticketChunks() {
        // Keep every chunk touched by the visible portal and its immediate exit
        // clearance loaded. Usually this is one chunk, or four at a border.
        AABB area = getBoundingBox().inflate(0.75, 0.0, 0.75);
        int minX = Mth.floor(area.minX) >> 4;
        int maxX = Mth.floor(area.maxX) >> 4;
        int minZ = Mth.floor(area.minZ) >> 4;
        int maxZ = Mth.floor(area.maxZ) >> 4;
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) chunks.add(new ChunkPos(x, z));
        }
        return chunks;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
        if (tag.hasUUID("Pair")) pairId = tag.getUUID("Pair");
        if (tag.hasUUID("Partner")) partnerId = tag.getUUID("Partner");
        ResourceLocation parsed = ResourceLocation.tryParse(tag.getString("PartnerDimension"));
        if (parsed != null) partnerDimension = parsed;
        entityData.set(STYLE, Math.clamp(tag.getInt("Style"), 0, PortalStyle.values().length - 1));
        entityData.set(NORMAL, Direction.from3DDataValue(tag.getInt("Normal")));
        entityData.set(PHASE, Math.clamp(tag.getInt("Phase"), PHASE_OPENING, PHASE_CLOSING));
        entityData.set(PHASE_TICKS, Math.max(0, tag.getInt("PhaseTicks")));
        lifetimeTicks = Math.max(0, tag.getInt("Lifetime"));
        ticketHeld = tag.getBoolean("TicketHeld");
        ticketValidated = false;
        entityData.set(TRANSMISSION_ENABLED, tag.getBoolean("TransmissionEnabled"));
        setBoundingBox(makeBoundingBox());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putUUID("Owner", ownerId);
        tag.putUUID("Pair", pairId);
        tag.putUUID("Partner", partnerId);
        tag.putString("PartnerDimension", partnerDimension.toString());
        tag.putInt("Style", entityData.get(STYLE));
        tag.putInt("Normal", normal().get3DDataValue());
        tag.putInt("Phase", phase());
        tag.putInt("PhaseTicks", phaseTicks());
        tag.putInt("Lifetime", lifetimeTicks);
        tag.putBoolean("TicketHeld", ticketHeld);
        tag.putBoolean("TransmissionEnabled", transmissionEnabled());
    }
}
