package com.pipinha.skybound.rope.mixin;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.pipinha.skybound.rope.MultiRopeHolder;
import com.pipinha.skybound.rope.RopeHelper;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem;
import dev.simulated_team.simulated.config.server.blocks.SimBlockConfigs;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.blocks.rope.strand.client.ClientLevelRopeManager;
import dev.simulated_team.simulated.content.blocks.rope.strand.client.ClientRopePoint;
import dev.simulated_team.simulated.content.blocks.rope.strand.client.ClientRopeStrand;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachment;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachmentPoint;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerLevelRopeManager;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;
import dev.simulated_team.simulated.index.SimItems;
import dev.simulated_team.simulated.network.packets.rope.ClientboundRopeDataPacket;
import dev.simulated_team.simulated.service.SimConfigService;
import foundry.veil.api.network.VeilPacketManager;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RopeStrandHolderBehavior.class)
public abstract class RopeStrandHolderBehaviorMixin extends BlockEntityBehaviour implements MultiRopeHolder {
    @Shadow
    @Nullable
    private UUID attachedRopeID;
    @Shadow
    private boolean strandOwner;
    @Shadow
    @Nullable
    private ServerRopeStrand ownedServerStrand;
    @Shadow
    private boolean queuedLevelAddition;
    @Shadow
    @Nullable
    private ClientRopeStrand ownedClientStrand;

    @Shadow
    public abstract SubLevelPhysicsSystem getPhysicsSystem();

    @Shadow
    public abstract Vec3 getAttachmentPoint();

    @Shadow
    public abstract List<ServerPlayer> getStrandTrackingPlayers();

    @Unique
    private List<UUID> pipinha$ropeIds;
    @Unique
    private List<UUID> pipinha$ownedIds;
    @Unique
    private Map<UUID, ServerRopeStrand> pipinha$serverStrands;
    @Unique
    private Map<UUID, ClientRopeStrand> pipinha$clientStrands;
    @Unique
    private Set<UUID> pipinha$queuedIds;

    private RopeStrandHolderBehaviorMixin(SmartBlockEntity be) {
        super(be);
    }

    @Override
    public List<UUID> pipinha$ropeIds() {
        if (this.pipinha$ropeIds == null) {
            this.pipinha$ropeIds = new ArrayList<>();
        }
        return this.pipinha$ropeIds;
    }

    @Override
    public List<UUID> pipinha$ownedIds() {
        if (this.pipinha$ownedIds == null) {
            this.pipinha$ownedIds = new ArrayList<>();
        }
        return this.pipinha$ownedIds;
    }

    @Override
    public Map<UUID, ServerRopeStrand> pipinha$serverStrands() {
        if (this.pipinha$serverStrands == null) {
            this.pipinha$serverStrands = new LinkedHashMap<>();
        }
        return this.pipinha$serverStrands;
    }

    @Override
    public Map<UUID, ClientRopeStrand> pipinha$clientStrands() {
        if (this.pipinha$clientStrands == null) {
            this.pipinha$clientStrands = new LinkedHashMap<>();
        }
        return this.pipinha$clientStrands;
    }

    @Override
    public Set<UUID> pipinha$queuedIds() {
        if (this.pipinha$queuedIds == null) {
            this.pipinha$queuedIds = new HashSet<>();
        }
        return this.pipinha$queuedIds;
    }

    @Override
    public void pipinha$syncLegacy() {
        List<UUID> ids = this.pipinha$ropeIds();
        List<UUID> owned = this.pipinha$ownedIds();
        this.strandOwner = !owned.isEmpty();
        this.attachedRopeID = ids.isEmpty() ? null : ids.get(0);
        ServerRopeStrand firstServer = null;
        for (UUID id : owned) {
            firstServer = this.pipinha$serverStrands().get(id);
            if (firstServer != null) {
                break;
            }
        }
        if (firstServer == null && !this.pipinha$serverStrands().isEmpty()) {
            firstServer = this.pipinha$serverStrands().values().iterator().next();
        }
        this.ownedServerStrand = firstServer;
        ClientRopeStrand firstClient = null;
        for (UUID id : owned) {
            firstClient = this.pipinha$clientStrands().get(id);
            if (firstClient != null) {
                break;
            }
        }
        if (firstClient == null && !this.pipinha$clientStrands().isEmpty()) {
            firstClient = this.pipinha$clientStrands().values().iterator().next();
        }
        this.ownedClientStrand = firstClient;
        this.queuedLevelAddition = !this.pipinha$queuedIds().isEmpty();
    }

    @Override
    public List<ServerRopeStrand> pipinha$ownedServerStrandList() {
        List<ServerRopeStrand> list = new ArrayList<>();
        for (UUID id : this.pipinha$ownedIds()) {
            ServerRopeStrand strand = this.pipinha$serverStrands().get(id);
            if (strand != null && !list.contains(strand)) {
                list.add(strand);
            }
        }
        for (ServerRopeStrand strand : this.pipinha$serverStrands().values()) {
            if (!list.contains(strand)) {
                list.add(strand);
            }
        }
        return list;
    }

    @Override
    public List<ClientRopeStrand> pipinha$ownedClientStrandList() {
        List<ClientRopeStrand> list = new ArrayList<>();
        for (UUID id : this.pipinha$ownedIds()) {
            ClientRopeStrand strand = this.pipinha$clientStrands().get(id);
            if (strand != null && !list.contains(strand)) {
                list.add(strand);
            }
        }
        for (ClientRopeStrand strand : this.pipinha$clientStrands().values()) {
            if (!list.contains(strand)) {
                list.add(strand);
            }
        }
        return list;
    }

    @Override
    public void pipinha$clearState() {
        this.pipinha$ropeIds().clear();
        this.pipinha$ownedIds().clear();
        this.pipinha$serverStrands().clear();
        this.pipinha$clientStrands().clear();
        this.pipinha$queuedIds().clear();
        this.pipinha$syncLegacy();
    }

    @Override
    public void pipinha$restoreState(List<UUID> ropeIds, List<UUID> ownedIds, List<ServerRopeStrand> strands) {
        this.pipinha$ropeIds().clear();
        this.pipinha$ropeIds().addAll(ropeIds);
        this.pipinha$ownedIds().clear();
        this.pipinha$ownedIds().addAll(ownedIds);
        this.pipinha$serverStrands().clear();
        this.pipinha$queuedIds().clear();
        for (ServerRopeStrand strand : strands) {
            this.pipinha$serverStrands().put(strand.getUUID(), strand);
            this.pipinha$queuedIds().add(strand.getUUID());
            if (!this.pipinha$ownedIds().contains(strand.getUUID())) {
                this.pipinha$ownedIds().add(strand.getUUID());
            }
            if (!this.pipinha$ropeIds().contains(strand.getUUID())) {
                this.pipinha$ropeIds().add(strand.getUUID());
            }
        }
        this.pipinha$syncLegacy();
    }

    @Override
    public void pipinha$addAttachedId(UUID id) {
        if (id == null) {
            return;
        }
        if (!this.pipinha$ropeIds().contains(id)) {
            this.pipinha$ropeIds().add(id);
        }
        this.pipinha$syncLegacy();
    }

    @Override
    public void pipinha$detachStrand(UUID id) {
        if (id == null) {
            return;
        }
        ClientRopeStrand removedClient = this.pipinha$clientStrands().remove(id);
        if (removedClient != null) {
            Level level = this.blockEntity.getLevel();
            if (level != null) {
                ClientLevelRopeManager manager = ClientLevelRopeManager.getOrCreate(level);
                if (manager != null) {
                    manager.removeStrand(id);
                }
            }
        }
        this.pipinha$ropeIds().remove(id);
        this.pipinha$ownedIds().remove(id);
        this.pipinha$serverStrands().remove(id);
        this.pipinha$queuedIds().remove(id);
        this.pipinha$syncLegacy();
    }

    @Unique
    private void pipinha$addServerStrand(ServerRopeStrand strand) {
        UUID id = strand.getUUID();
        this.pipinha$serverStrands().put(id, strand);
        if (!this.pipinha$ownedIds().contains(id)) {
            this.pipinha$ownedIds().add(id);
        }
        if (!this.pipinha$ropeIds().contains(id)) {
            this.pipinha$ropeIds().add(id);
        }
        this.pipinha$queuedIds().remove(id);
        Level level = this.blockEntity.getLevel();
        if (level != null) {
            ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
            if (manager != null) {
                manager.addStrand(strand);
            }
        }
        this.pipinha$syncLegacy();
    }

    @Unique
    private void pipinha$removeOwnedStrand(ServerRopeStrand strand) {
        Level level = this.blockEntity.getLevel();
        if (strand.isActive()) {
            strand.updatePose();
        }
        if (level != null) {
            SubLevelPhysicsSystem system = this.getPhysicsSystem();
            if (system != null) {
                system.removeObject(strand);
            }
            ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
            if (manager != null) {
                manager.removeStrand(strand.getUUID());
            }
        }
        this.pipinha$serverStrands().remove(strand.getUUID());
        this.pipinha$queuedIds().remove(strand.getUUID());
    }

    @Unique
    private void pipinha$removeAllClientStrands() {
        Level level = this.blockEntity.getLevel();
        ClientLevelRopeManager manager = level == null ? null : ClientLevelRopeManager.getOrCreate(level);
        for (UUID id : new ArrayList<>(this.pipinha$clientStrands().keySet())) {
            if (manager != null) {
                manager.removeStrand(id);
            }
        }
        this.pipinha$clientStrands().clear();
        this.pipinha$syncLegacy();
    }

    @Unique
    @Nullable
    private Vec3 pipinha$attachmentPointAt(@Nullable BlockPos attachment) {
        if (attachment == null) {
            return null;
        }
        Level level = this.blockEntity.getLevel();
        if (level == null) {
            return null;
        }
        if (level.getBlockEntity(attachment) instanceof SmartBlockEntity smart) {
            RopeStrandHolderBehavior holder = smart.getBehaviour(RopeStrandHolderBehavior.TYPE);
            return holder == null ? null : holder.getAttachmentPoint();
        }
        return null;
    }

    @Unique
    private void pipinha$tickStrandTrackingPlayers() {
        Level level = this.blockEntity.getLevel();
        if (level == null) {
            return;
        }
        List<ServerPlayer> players = this.getStrandTrackingPlayers();
        for (ServerRopeStrand strand : new ArrayList<>(this.pipinha$serverStrands().values())) {
            if (!strand.isActive()) {
                continue;
            }
            Set<UUID> already = strand.getTrackingPlayers();
            Iterator<UUID> iter = already.iterator();
            while (iter.hasNext()) {
                UUID uuid = iter.next();
                ServerPlayer player = (ServerPlayer) level.getPlayerByUUID(uuid);
                if (player == null || !players.contains(player)) {
                    iter.remove();
                }
            }
            for (ServerPlayer player : players) {
                UUID uuid = player.getUUID();
                if (already.add(uuid)) {
                    strand.updatePose();
                    VeilPacketManager.player(player).sendPacket(new CustomPacketPayload[]{
                            this.pipinha$makeUpdatePacket(strand)});
                }
            }
        }
    }

    @Unique
    private void pipinha$destroyBrokenAttachments() {
        ServerLevel level = (ServerLevel) this.blockEntity.getLevel();
        if (level == null) {
            return;
        }
        for (UUID id : new ArrayList<>(this.pipinha$ownedIds())) {
            if (!this.pipinha$ownedIds().contains(id)) {
                continue;
            }
            ServerRopeStrand strand = this.pipinha$serverStrands().get(id);
            if (strand == null) {
                continue;
            }
            if (!strand.areAttachmentsLoaded(level)) {
                continue;
            }
            RopeAttachment endAttachment = strand.getAttachment(RopeAttachmentPoint.END);
            boolean tileDrops = level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS);
            if (endAttachment == null) {
                this.pipinha$destroyStrand(null, id, this.getAttachmentPoint(), tileDrops);
                continue;
            }
            BlockPos blockAttachment = endAttachment.blockAttachment();
            BlockEntity blockEntity = level.getBlockEntity(blockAttachment);
            if (blockEntity == null) {
                this.pipinha$destroyStrand(null, id, blockAttachment.getCenter(), tileDrops);
            } else if (blockEntity instanceof SmartBlockEntity smart) {
                RopeStrandHolderBehavior holder = smart.getBehaviour(RopeStrandHolderBehavior.TYPE);
                if (holder == null) {
                    this.pipinha$destroyStrand(null, id, blockAttachment.getCenter(), tileDrops);
                }
            } else {
                this.pipinha$destroyStrand(null, id, blockAttachment.getCenter(), tileDrops);
            }
        }
    }

    @Overwrite
    public void tick() {
        super.tick();
        Level level = this.blockEntity.getLevel();
        if (!this.pipinha$serverStrands().isEmpty()) {
            SubLevelPhysicsSystem system = this.getPhysicsSystem();
            ServerLevel serverLevel = system.getLevel();
            ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(serverLevel);
            for (ServerRopeStrand strand : new ArrayList<>(this.pipinha$serverStrands().values())) {
                if (this.pipinha$queuedIds().contains(strand.getUUID())) {
                    if (manager != null) {
                        manager.addStrand(strand);
                    }
                    this.pipinha$queuedIds().remove(strand.getUUID());
                }
                boolean attachmentsLoaded = strand.areAttachmentsLoaded(serverLevel);
                if (!strand.isActive() && attachmentsLoaded && system.getTicketManager().wouldBeLoaded(serverLevel, strand)) {
                    system.addObject(strand);
                }
                if (strand.isActive()) {
                    strand.updatePose();
                }
            }
            this.pipinha$tickStrandTrackingPlayers();
            this.pipinha$destroyBrokenAttachments();
            this.blockEntity.setChanged();
            this.pipinha$syncLegacy();
        }
        if (!this.pipinha$clientStrands().isEmpty() && level != null) {
            ClientLevelRopeManager manager = ClientLevelRopeManager.getOrCreate(level);
            if (manager != null) {
                for (ClientRopeStrand strand : new ArrayList<>(this.pipinha$clientStrands().values())) {
                    manager.addStrand(strand);
                }
            }
        }
    }

    @Overwrite
    @Nullable
    public ClientboundRopeDataPacket makeUpdatePacket() {
        ServerRopeStrand strand = this.getOwnedStrand();
        if (strand == null) {
            return null;
        }
        return this.pipinha$makeUpdatePacket(strand);
    }

    @Override
    public ClientboundRopeDataPacket pipinha$makeUpdatePacket(ServerRopeStrand strand) {
        ServerSubLevelContainer container = (ServerSubLevelContainer) SubLevelContainer.getContainer(this.blockEntity.getLevel());
        SubLevelTrackingSystem trackingSystem = container.trackingSystem();
        RopeAttachment startAttachment = strand.getAttachment(RopeAttachmentPoint.START);
        RopeAttachment endAttachment = strand.getAttachment(RopeAttachmentPoint.END);
        return new ClientboundRopeDataPacket(
                trackingSystem.getInterpolationTick(),
                this.blockEntity.getBlockPos(),
                strand.getUUID(),
                new ObjectArrayList<>(strand.getPoints()),
                startAttachment != null ? startAttachment.blockAttachment() : null,
                endAttachment != null ? endAttachment.blockAttachment() : null);
    }

    @Overwrite
    public boolean createRope(RopeStrandHolderBehavior target, boolean dropItem) {
        if (target == null || target == (Object) this) {
            return false;
        }
        MultiRopeHolder targetMulti = (MultiRopeHolder) (Object) target;
        if (this.pipinha$ropeIds().size() >= MAX_ROPES || targetMulti.pipinha$ropeIds().size() >= MAX_ROPES) {
            return false;
        }
        ServerLevel level = (ServerLevel) this.blockEntity.getLevel();
        Vec3 localRopeStart = this.getAttachmentPoint();
        Vec3 localRopeTarget = target.getAttachmentPoint();
        SubLevel subLevelStart = Sable.HELPER.getContaining(level, localRopeStart);
        SubLevel subLevelTarget = Sable.HELPER.getContaining(level, localRopeTarget);
        Vec3 ropeStart = Sable.HELPER.projectOutOfSubLevel(level, localRopeStart);
        Vec3 ropeTarget = Sable.HELPER.projectOutOfSubLevel(level, localRopeTarget);
        SimBlockConfigs blockConfig = SimConfigService.INSTANCE.server().blocks;
        double maxRopeRange = (Double) blockConfig.maxRopeRange.get();
        if (!ropeTarget.closerThan(ropeStart, maxRopeRange)) {
            return false;
        }
        double distance = ropeTarget.distanceTo(ropeStart);
        // A shorter rest length over the same distance starts the rope as taut as its neighbours.
        double stretch = Math.max(RopeHelper.stretch(level, (RopeStrandHolderBehavior) (Object) this),
                RopeHelper.stretch(level, target));
        double restLength = distance / stretch;
        int oneLongSegments = Mth.floor(restLength);
        int points = Math.max(1, oneLongSegments + 1);
        Vec3 diff = ropeTarget.subtract(ropeStart).normalize();
        List<Vector3d> pointList = new ObjectArrayList<>();
        pointList.add(JOMLConversion.toJOML(ropeStart));
        double shortSegmentLength = restLength - oneLongSegments;
        for (int i = 0; i < points; i++) {
            pointList.add(JOMLConversion.toJOML(ropeStart.add(diff.scale((i + shortSegmentLength) * stretch))));
        }
        ServerRopeStrand strand = new ServerRopeStrand(UUID.randomUUID(), pointList);
        strand.updateFirstSegmentExtension(shortSegmentLength);
        strand.addAttachment(
                level,
                RopeAttachmentPoint.START,
                new RopeAttachment(
                        RopeAttachmentPoint.START,
                        Optional.ofNullable(subLevelStart).map(SubLevel::getUniqueId).orElse(null),
                        this.blockEntity.getBlockPos()));
        strand.addAttachment(
                level,
                RopeAttachmentPoint.END,
                new RopeAttachment(
                        RopeAttachmentPoint.END,
                        Optional.ofNullable(subLevelTarget).map(SubLevel::getUniqueId).orElse(null),
                        target.blockEntity.getBlockPos()));
        this.pipinha$addServerStrand(strand);
        targetMulti.pipinha$addAttachedId(strand.getUUID());
        this.blockEntity.notifyUpdate();
        target.blockEntity.notifyUpdate();
        return true;
    }

    @Overwrite
    public void unload() {
        Level level = this.blockEntity.getLevel();
        if (level == null) {
            return;
        }
        if (!this.pipinha$serverStrands().isEmpty()) {
            ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
            for (ServerRopeStrand strand : new ArrayList<>(this.pipinha$serverStrands().values())) {
                if (strand.isActive()) {
                    strand.updatePose();
                }
                SubLevelPhysicsSystem system = this.getPhysicsSystem();
                if (system != null) {
                    system.removeObject(strand);
                }
                if (manager != null) {
                    manager.removeStrand(strand.getUUID());
                }
            }
            this.pipinha$serverStrands().clear();
            this.pipinha$queuedIds().clear();
            this.pipinha$syncLegacy();
        }
        if (level.isClientSide) {
            this.pipinha$removeAllClientStrands();
        }
    }

    @Overwrite
    public void destroyRope(@Nullable ServerPlayer player, @Nullable Vec3 ropeDropPos, boolean returnItem) {
        for (UUID id : new ArrayList<>(this.pipinha$ownedIds())) {
            this.pipinha$destroyStrand(player, id, ropeDropPos, returnItem);
        }
    }

    @Override
    public void pipinha$destroyStrand(
            @Nullable ServerPlayer player, UUID id, @Nullable Vec3 ropeDropPos, boolean returnItem) {
        if (id == null) {
            return;
        }
        Level level = this.blockEntity.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        if (!this.pipinha$ownedIds().contains(id) && !this.pipinha$serverStrands().containsKey(id)) {
            return;
        }
        ServerRopeStrand strand = this.pipinha$serverStrands().get(id);
        ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
        if (strand == null && manager != null) {
            strand = manager.getStrand(id);
        }
        if (strand != null) {
            RopeAttachment target = strand.getAttachment(RopeAttachmentPoint.END);
            if (target != null) {
                BlockPos targetBlockPos = target.blockAttachment();
                if (level.getBlockEntity(targetBlockPos) instanceof SmartBlockEntity be) {
                    RopeStrandHolderBehavior behaviour = be.getBehaviour(RopeStrandHolderBehavior.TYPE);
                    if (behaviour != null) {
                        ((MultiRopeHolder) (Object) behaviour).pipinha$detachStrand(id);
                        behaviour.blockEntity.notifyUpdate();
                    }
                }
            }
            List<Vector3d> points = strand.getPoints();
            Vector3d middlePointPos = new Vector3d((Vector3dc) points.get(points.size() / 2));
            if (returnItem) {
                ItemStack stack = new ItemStack(SimItems.ROPE_COUPLING.get());
                if (player != null) {
                    if (!player.hasInfiniteMaterials() || !player.getInventory().contains(stack)) {
                        player.getInventory().placeItemBackInInventory(stack);
                    }
                } else {
                    if (ropeDropPos != null) {
                        middlePointPos.set(ropeDropPos.x, ropeDropPos.y, ropeDropPos.z);
                    }
                    level.addFreshEntity(new ItemEntity(
                            level, middlePointPos.x, middlePointPos.y, middlePointPos.z, stack));
                }
            }
            for (Vector3d position : points) {
                level.playSound(null, position.x, position.y, position.z, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.5F, 1.0F);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(
                            new BlockParticleOption(ParticleTypes.BLOCK, AllBlocks.ROPE.getDefaultState()),
                            position.x, position.y, position.z, 10, 0.1, 0.1, 0.1, 0.1);
                }
            }
            this.pipinha$removeOwnedStrand(strand);
        }
        this.pipinha$ownedIds().remove(id);
        this.pipinha$ropeIds().remove(id);
        this.pipinha$serverStrands().remove(id);
        this.pipinha$queuedIds().remove(id);
        this.pipinha$syncLegacy();
        this.blockEntity.notifyUpdate();
    }

    @Overwrite
    @Nullable
    public ServerRopeStrand getOwnedStrand() {
        return this.ownedServerStrand;
    }

    @Overwrite
    @Nullable
    public ServerRopeStrand getAttachedStrand() {
        ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(this.blockEntity.getLevel());
        UUID id = this.pipinha$ropeIds().isEmpty() ? null : this.pipinha$ropeIds().get(0);
        return manager != null && id != null ? manager.getStrand(id) : null;
    }

    @Overwrite
    public void write(CompoundTag nbt, Provider registries, boolean clientPacket) {
        super.write(nbt, registries, clientPacket);
        List<UUID> ids = this.pipinha$ropeIds();
        List<UUID> owned = this.pipinha$ownedIds();
        nbt.putBoolean("OwnStrand", !owned.isEmpty());
        if (!ids.isEmpty()) {
            nbt.putUUID("HasRopeAttached", ids.get(0));
        }
        nbt.put("PipinhaRopeIds", this.pipinha$writeIds(ids));
        nbt.put("PipinhaOwnedIds", this.pipinha$writeIds(owned));
        if (!clientPacket) {
            ListTag strandsTag = new ListTag();
            for (ServerRopeStrand strand : this.pipinha$serverStrands().values()) {
                Tag encoded = ServerRopeStrand.CODEC.encodeStart(NbtOps.INSTANCE, strand).result().orElse(null);
                if (encoded instanceof CompoundTag compound) {
                    strandsTag.add(compound);
                }
            }
            if (!strandsTag.isEmpty()) {
                nbt.put("PipinhaStrands", strandsTag);
            }
            if (this.pipinha$serverStrands().size() == 1) {
                ServerRopeStrand only = this.pipinha$serverStrands().values().iterator().next();
                Tag legacy = ServerRopeStrand.CODEC.encodeStart(NbtOps.INSTANCE, only).result().orElse(null);
                if (legacy != null) {
                    nbt.put("Strand", legacy);
                }
            }
        }
    }

    @Overwrite
    public void read(CompoundTag nbt, Provider registries, boolean clientPacket) {
        super.read(nbt, registries, clientPacket);
        List<UUID> ids = this.pipinha$ropeIds();
        List<UUID> owned = this.pipinha$ownedIds();
        boolean hasNewIds = nbt.contains("PipinhaRopeIds") || nbt.contains("PipinhaOwnedIds");
        if (hasNewIds) {
            ids.clear();
            owned.clear();
            if (nbt.contains("PipinhaRopeIds")) {
                ids.addAll(this.pipinha$readIds(nbt.getList("PipinhaRopeIds", Tag.TAG_STRING)));
            }
            if (nbt.contains("PipinhaOwnedIds")) {
                owned.addAll(this.pipinha$readIds(nbt.getList("PipinhaOwnedIds", Tag.TAG_STRING)));
            }
            for (UUID id : owned) {
                if (!ids.contains(id)) {
                    ids.add(id);
                }
            }
            if (clientPacket) {
                this.pipinha$pruneClientStrands();
                this.pipinha$syncLegacy();
                return;
            }
            this.pipinha$serverStrands().clear();
            this.pipinha$queuedIds().clear();
            if (nbt.contains("PipinhaStrands")) {
                ListTag strandsTag = nbt.getList("PipinhaStrands", Tag.TAG_COMPOUND);
                for (int i = 0; i < strandsTag.size(); i++) {
                    this.pipinha$loadServerStrand(strandsTag.getCompound(i));
                }
            } else if (nbt.contains("Strand")) {
                this.pipinha$loadServerStrand(nbt.getCompound("Strand"));
            }
            this.pipinha$syncLegacy();
            return;
        }
        boolean legacyOwner = nbt.getBoolean("OwnStrand");
        UUID legacyId = nbt.contains("HasRopeAttached") ? nbt.getUUID("HasRopeAttached") : null;
        ids.clear();
        owned.clear();
        if (legacyId != null) {
            ids.add(legacyId);
            if (legacyOwner) {
                owned.add(legacyId);
            }
        }
        if (clientPacket) {
            this.pipinha$pruneClientStrands();
        } else if (legacyOwner && nbt.contains("Strand")) {
            this.pipinha$loadServerStrand(nbt.getCompound("Strand"));
        }
        this.pipinha$syncLegacy();
    }

    @Unique
    private ListTag pipinha$writeIds(List<UUID> ids) {
        ListTag tag = new ListTag();
        for (UUID id : ids) {
            tag.add(StringTag.valueOf(id.toString()));
        }
        return tag;
    }

    @Unique
    private List<UUID> pipinha$readIds(ListTag tag) {
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < tag.size(); i++) {
            try {
                ids.add(UUID.fromString(tag.getString(i)));
            } catch (IllegalArgumentException ignored) {
                // skip malformed entry
            }
        }
        return ids;
    }

    @Unique
    private void pipinha$loadServerStrand(CompoundTag tag) {
        if (this.pipinha$serverStrands().containsKey(pipinha$decodeStrandUuid(tag))) {
            return;
        }
        DataResult<Pair<ServerRopeStrand, Tag>> result = ServerRopeStrand.CODEC.decode(NbtOps.INSTANCE, tag);
        Pair<ServerRopeStrand, Tag> pair = result.result().orElse(null);
        if (pair == null) {
            return;
        }
        ServerRopeStrand strand = pair.getFirst();
        this.pipinha$serverStrands().put(strand.getUUID(), strand);
        this.pipinha$queuedIds().add(strand.getUUID());
        if (!this.pipinha$ownedIds().contains(strand.getUUID())) {
            this.pipinha$ownedIds().add(strand.getUUID());
        }
        if (!this.pipinha$ropeIds().contains(strand.getUUID())) {
            this.pipinha$ropeIds().add(strand.getUUID());
        }
    }

    @Unique
    @Nullable
    private static UUID pipinha$decodeStrandUuid(CompoundTag tag) {
        if (tag.contains("uuid", Tag.TAG_STRING)) {
            try {
                return UUID.fromString(tag.getString("uuid"));
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    @Unique
    private void pipinha$pruneClientStrands() {
        Level level = this.blockEntity.getLevel();
        ClientLevelRopeManager manager = level == null ? null : ClientLevelRopeManager.getOrCreate(level);
        for (UUID id : new ArrayList<>(this.pipinha$clientStrands().keySet())) {
            if (!this.pipinha$ownedIds().contains(id) || !this.pipinha$ropeIds().contains(id)) {
                this.pipinha$clientStrands().remove(id);
                if (manager != null) {
                    manager.removeStrand(id);
                }
            }
        }
    }

    @Overwrite
    public void receiveClientStrand(
            int interpolationTick,
            List<Vector3d> incomingPoints,
            UUID uuid,
            @Nullable BlockPos startAttachmentPos,
            @Nullable BlockPos endAttachmentPos) {
        ClientRopeStrand strand = this.pipinha$clientStrands().get(uuid);
        if (strand == null) {
            strand = new ClientRopeStrand(uuid);
            this.pipinha$clientStrands().put(uuid, strand);
        }
        if (!this.pipinha$ropeIds().contains(uuid)) {
            this.pipinha$ropeIds().add(uuid);
        }
        if (!this.pipinha$ownedIds().contains(uuid)) {
            this.pipinha$ownedIds().add(uuid);
        }
        Level level = this.blockEntity.getLevel();
        if (level != null) {
            ClientLevelRopeManager manager = ClientLevelRopeManager.getOrCreate(level);
            if (manager != null) {
                manager.addStrand(strand);
            }
        }
        Vec3 startAttachmentPoint = this.pipinha$attachmentPointAt(startAttachmentPos);
        Vec3 endAttachmentPoint = this.pipinha$attachmentPointAt(endAttachmentPos);
        if (startAttachmentPoint != null) {
            strand.startAttachment = startAttachmentPoint;
        }
        if (endAttachmentPoint != null) {
            strand.endAttachment = endAttachmentPoint;
        }
        ObjectArrayList<ClientRopePoint> points = strand.getPoints();
        strand.setStopped(false);
        while (points.size() < incomingPoints.size()) {
            Vector3dc position = incomingPoints.get(incomingPoints.size() - points.size() - 1);
            points.addFirst(new ClientRopePoint(
                    new Vector3d(position), new Vector3d(position), new ObjectArrayList<>()));
        }
        while (points.size() > incomingPoints.size()) {
            points.removeFirst();
        }
        for (int i = 0; i < incomingPoints.size(); i++) {
            Vector3d incomingPoint = incomingPoints.get(i);
            points.get(i).snapshots().add(new ClientRopePoint.Snapshot(interpolationTick, incomingPoint));
        }
        this.pipinha$syncLegacy();
    }

    @Overwrite
    public void destroy() {
        Level level = this.blockEntity.getLevel();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            this.pipinha$removeAllClientStrands();
            return;
        }
        boolean tileDrops = level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS);
        for (UUID id : new ArrayList<>(this.pipinha$ropeIds())) {
            if (this.pipinha$ownedIds().contains(id)) {
                this.pipinha$destroyStrand(null, id, this.getAttachmentPoint(), tileDrops);
            } else {
                ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
                ServerRopeStrand strand = manager == null ? null : manager.getStrand(id);
                if (strand != null) {
                    RopeAttachment start = strand.getAttachment(RopeAttachmentPoint.START);
                    RopeStrandHolderBehavior owner = null;
                    if (start != null) {
                        BlockEntity startBe = level.getBlockEntity(start.blockAttachment());
                        if (startBe instanceof SmartBlockEntity smart) {
                            owner = smart.getBehaviour(RopeStrandHolderBehavior.TYPE);
                        }
                    }
                    if (owner != null) {
                        ((MultiRopeHolder) (Object) owner).pipinha$destroyStrand(null, id, this.getAttachmentPoint(), tileDrops);
                    } else {
                        if (strand.isActive()) {
                            strand.updatePose();
                        }
                        SubLevelPhysicsSystem system = this.getPhysicsSystem();
                        if (system != null) {
                            system.removeObject(strand);
                        }
                        if (manager != null) {
                            manager.removeStrand(id);
                        }
                        this.pipinha$detachStrand(id);
                    }
                } else {
                    this.pipinha$detachStrand(id);
                }
            }
        }
        this.pipinha$ropeIds().clear();
        this.pipinha$ownedIds().clear();
        this.pipinha$serverStrands().clear();
        this.pipinha$queuedIds().clear();
        this.pipinha$syncLegacy();
    }

    @Overwrite
    public boolean isAttached() {
        return !this.pipinha$ropeIds().isEmpty();
    }

    @Overwrite
    public boolean ownsRope() {
        return !this.pipinha$ownedIds().isEmpty();
    }

    @Overwrite
    public void detachRope() {
        this.pipinha$clearState();
    }

    @Overwrite
    @Nullable
    public ClientRopeStrand getClientStrand() {
        return this.ownedClientStrand;
    }

    @Overwrite
    public void giveFakeClientStrand(ClientRopeStrand strand) {
        if (strand == null) {
            return;
        }
        UUID id = strand.getUuid();
        this.pipinha$clientStrands().put(id, strand);
        if (!this.pipinha$ropeIds().contains(id)) {
            this.pipinha$ropeIds().add(id);
        }
        if (!this.pipinha$ownedIds().contains(id)) {
            this.pipinha$ownedIds().add(id);
        }
        this.pipinha$syncLegacy();
    }

    @Overwrite
    public void giveFakeClientStrand(UUID ropeUUID) {
        if (ropeUUID == null) {
            return;
        }
        if (!this.pipinha$ropeIds().contains(ropeUUID)) {
            this.pipinha$ropeIds().add(ropeUUID);
        }
        this.pipinha$syncLegacy();
    }

    @Overwrite
    public void takeOwnedStrand(ServerRopeStrand ownedStrand) {
        if (ownedStrand == null) {
            return;
        }
        UUID id = ownedStrand.getUUID();
        this.pipinha$serverStrands().put(id, ownedStrand);
        if (!this.pipinha$ownedIds().contains(id)) {
            this.pipinha$ownedIds().add(id);
        }
        if (!this.pipinha$ropeIds().contains(id)) {
            this.pipinha$ropeIds().add(id);
        }
        this.pipinha$syncLegacy();
    }

    @Overwrite
    public void receiveClientStrandStopped() {
        for (ClientRopeStrand strand : this.pipinha$clientStrands().values()) {
            strand.setStopped(true);
        }
    }
}
