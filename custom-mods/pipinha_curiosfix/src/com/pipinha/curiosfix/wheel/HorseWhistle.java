package com.pipinha.curiosfix.wheel;

import com.mojang.logging.LogUtils;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import io.github.mortuusars.horseman.world.LessWanderingHorse;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Horse whistle: brings the player's last tamed horse to the exact spot where the player stands.
 * The last horse is remembered per player in overworld saved data and loaded through a region ticket if needed.
 */
public final class HorseWhistle {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_WAIT_TICKS = 100;
    private static final int TICKET_RADIUS = 2;
    private static final String DATA_NAME = "pipinha_horse_whistle";
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("pipinha_horse_whistle", Comparator.comparingLong(ChunkPos::toLong));
    private static final SavedData.Factory<HorseWhistleData> FACTORY =
            new SavedData.Factory<>(HorseWhistleData::new, HorseWhistleData::load);
    /** Whistles waiting for a horse chunk to load, keyed by player UUID. */
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private HorseWhistle() {}

    /** Last known horse of a player: horse UUID, dimension and block position. */
    public record Entry(UUID horse, ResourceKey<Level> dim, BlockPos pos) {}

    private record Pending(UUID player, UUID horse, ServerLevel level, ChunkPos chunk, int ticks) {
        Pending next() {
            return new Pending(player, horse, level, chunk, ticks + 1);
        }
    }

    /** Called by the whistle payload on the server thread. */
    public static void call(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        HorseWhistleData data = data(server);
        Entry entry = data.get(player.getUUID());
        if (entry != null && player.getVehicle() != null && player.getVehicle().getUUID().equals(entry.horse())) {
            LOGGER.info("[HorseWhistle] player {} already rides horse {}, nothing to do", player.getName().getString(), entry.horse());
            return;
        }
        if (PENDING.containsKey(player.getUUID())) {
            LOGGER.info("[HorseWhistle] player {} whistled again while a call is pending, ignored", player.getName().getString());
            return;
        }
        player.serverLevel().playSound((Player) null, player.getX(), player.getY(), player.getZ(),
                WheelSounds.WHISTLE.get(), SoundSource.PLAYERS);
        if (entry == null) {
            callNearest(player);
            return;
        }
        AbstractHorse loaded = findLoaded(server, entry.horse());
        if (loaded != null) {
            LOGGER.info("[HorseWhistle] record {} loaded, bringing it", entry.horse());
            arrive(player, loaded);
            return;
        }
        ServerLevel level = server.getLevel(entry.dim());
        if (level == null) {
            LOGGER.info("[HorseWhistle] record {} points to a missing dimension {}", entry.horse(), entry.dim().location());
            notFound(player);
            return;
        }
        ChunkPos chunk = new ChunkPos(entry.pos());
        level.getChunkSource().addRegionTicket(TICKET, chunk, TICKET_RADIUS, chunk);
        PENDING.put(player.getUUID(), new Pending(player.getUUID(), entry.horse(), level, chunk, 0));
        LOGGER.info("[HorseWhistle] record {} not loaded, loading chunk {} in {}", entry.horse(), chunk, entry.dim().location());
    }

    private static void callNearest(ServerPlayer player) {
        AbstractHorse horse = nearestOwned(player, player.serverLevel());
        for (ServerLevel level : player.getServer().getAllLevels()) {
            if (horse != null) {
                break;
            }
            if (level != player.serverLevel()) {
                horse = nearestOwned(player, level);
            }
        }
        if (horse == null) {
            LOGGER.info("[HorseWhistle] no record and no owned horse for player {}", player.getName().getString());
            player.displayClientMessage(Component.translatable("message.pipinha_curiosfix.whistle.no_horse"), true);
            return;
        }
        LOGGER.info("[HorseWhistle] no record, nearest owned horse {} found", horse.getUUID());
        bring(player, horse);
    }

    private static AbstractHorse nearestOwned(ServerPlayer player, ServerLevel level) {
        AbstractHorse best = null;
        double bestDist = Double.MAX_VALUE;
        for (AbstractHorse horse : level.getEntities(EntityTypeTest.forClass(AbstractHorse.class),
                h -> h.isAlive() && h.isTamed() && !(h instanceof Llama) && player.getUUID().equals(h.getOwnerUUID()))) {
            double dist = horse.distanceToSqr(player);
            if (dist < bestDist) {
                best = horse;
                bestDist = dist;
            }
        }
        return best;
    }

    private static AbstractHorse findLoaded(MinecraftServer server, UUID horseId) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(horseId) instanceof AbstractHorse horse) {
                return horse;
            }
        }
        return null;
    }

    /** Brings the horse if it is alive, otherwise reports that it was not found. */
    private static void arrive(ServerPlayer player, AbstractHorse horse) {
        if (horse.isAlive()) {
            bring(player, horse);
        } else {
            LOGGER.info("[HorseWhistle] horse {} is dead", horse.getUUID());
            notFound(player);
        }
    }

    private static void bring(ServerPlayer player, AbstractHorse horse) {
        for (Entity passenger : horse.getPassengers()) {
            if (passenger instanceof Player other && other != player) {
                LOGGER.info("[HorseWhistle] horse {} is ridden by another player, refused", horse.getUUID());
                player.displayClientMessage(Component.translatable("message.pipinha_curiosfix.whistle.ridden"), true);
                return;
            }
        }
        UUID horseId = horse.getUUID();
        horse.ejectPassengers();
        if (horse.isLeashed()) {
            horse.dropLeash(true, true);
        }
        horse.getNavigation().stop();
        horse.setDeltaMovement(Vec3.ZERO);
        horse.fallDistance = 0.0F;
        ServerLevel target = player.serverLevel();
        horse.teleportTo(target, player.getX(), player.getY(), player.getZ(), Set.of(), horse.getYRot(), horse.getXRot());
        // Cross-dimension teleports replace the entity instance; the UUID is kept, so look it up again.
        if (!(target.getEntity(horseId) instanceof AbstractHorse arrived)) {
            LOGGER.info("[HorseWhistle] horse {} not found after teleport", horseId);
            notFound(player);
            return;
        }
        arrived.setDeltaMovement(Vec3.ZERO);
        if (ModList.get().isLoaded("horseman")) {
            HorsemanAnchor.moveTo(arrived);
        }
        record(player, arrived);
        LOGGER.info("[HorseWhistle] horse {} arrived at player {}", horseId, player.getName().getString());
    }

    private static void notFound(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.pipinha_curiosfix.whistle.not_found"), true);
    }

    private static void record(ServerPlayer player, AbstractHorse horse) {
        data(player.getServer()).put(player.getUUID(), new Entry(horse.getUUID(), horse.level().dimension(), horse.blockPosition()));
        LOGGER.info("[HorseWhistle] record player {} horse {} at {}", player.getName().getString(), horse.getUUID(), horse.blockPosition());
    }

    private static void finish(Pending pending) {
        PENDING.remove(pending.player());
        pending.level().getChunkSource().removeRegionTicket(TICKET, pending.chunk(), TICKET_RADIUS, pending.chunk());
        LOGGER.info("[HorseWhistle] released chunk ticket {}", pending.chunk());
    }

    private static HorseWhistleData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (Pending pending : List.copyOf(PENDING.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(pending.player());
            if (player == null) {
                finish(pending);
                LOGGER.info("[HorseWhistle] player left while waiting, call cancelled");
                continue;
            }
            AbstractHorse horse = findLoaded(server, pending.horse());
            if (horse != null) {
                finish(pending);
                arrive(player, horse);
            } else if (pending.ticks() + 1 >= MAX_WAIT_TICKS) {
                finish(pending);
                LOGGER.info("[HorseWhistle] horse {} not found after {} ticks", pending.horse(), MAX_WAIT_TICKS);
                // Horseman's copper horn replaces the horse by a copy with another UUID.
                AbstractHorse other = nearestOwned(player, player.serverLevel());
                if (other != null) {
                    bring(player, other);
                } else {
                    notFound(player);
                }
            } else {
                PENDING.put(pending.player(), pending.next());
            }
        }
    }

    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.isCanceled() || event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntityBeingMounted() instanceof AbstractHorse horse) || !horse.isTamed()) {
            return;
        }
        if (!(event.getEntityMounting() instanceof ServerPlayer player)) {
            return;
        }
        UUID owner = horse.getOwnerUUID();
        if (owner != null && !owner.equals(player.getUUID())) {
            return;
        }
        record(player, horse);
    }

    @SubscribeEvent
    public static void onLeaveLevel(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof AbstractHorse horse) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Entity.RemovalReason reason = horse.getRemovalReason();
        if (reason != Entity.RemovalReason.UNLOADED_TO_CHUNK && reason != Entity.RemovalReason.UNLOADED_WITH_PLAYER
                && reason != Entity.RemovalReason.CHANGED_DIMENSION) {
            return;
        }
        refresh(level, horse);
    }

    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof AbstractHorse horse)
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        refresh(level, horse);
    }

    private static void refresh(ServerLevel level, AbstractHorse horse) {
        HorseWhistleData data = data(level.getServer());
        if (data.moveHorse(horse.getUUID(), horse.level().dimension(), horse.blockPosition())) {
            LOGGER.info("[HorseWhistle] recorded horse {} moved to {} at {}", horse.getUUID(), horse.level().dimension().location(), horse.blockPosition());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof AbstractHorse horse) || !(horse.level() instanceof ServerLevel level)) {
            return;
        }
        if (data(level.getServer()).removeHorse(horse.getUUID())) {
            LOGGER.info("[HorseWhistle] recorded horse {} died, record removed", horse.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && PENDING.get(player.getUUID()) instanceof Pending pending) {
            finish(pending);
            LOGGER.info("[HorseWhistle] player logged out, call cancelled");
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Pending pending : List.copyOf(PENDING.values())) {
            finish(pending);
        }
        LOGGER.info("[HorseWhistle] server stopping, all chunk tickets released");
    }

    /** Horseman keeps saddled horses near an anchor; without this the horse would walk back to the old one. */
    private static final class HorsemanAnchor {
        static void moveTo(AbstractHorse horse) {
            if (horse instanceof LessWanderingHorse wanderer && wanderer.horseman$getWanderAnchor() != null) {
                wanderer.horseman$setWanderAnchor(horse.position());
            }
        }
    }

    /** Overworld saved data: last horse per player, plus a reverse index of recorded horses. */
    static final class HorseWhistleData extends SavedData {
        private final Map<UUID, Entry> byPlayer = new HashMap<>();
        private final Map<UUID, UUID> playerByHorse = new HashMap<>();

        HorseWhistleData() {}

        static HorseWhistleData load(CompoundTag tag, HolderLookup.Provider lookup) {
            HorseWhistleData data = new HorseWhistleData();
            ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag t = list.getCompound(i);
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim")));
                data.link(t.getUUID("player"), new Entry(t.getUUID("horse"), dim, BlockPos.of(t.getLong("pos"))));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            ListTag list = new ListTag();
            for (Map.Entry<UUID, Entry> e : byPlayer.entrySet()) {
                CompoundTag t = new CompoundTag();
                t.putUUID("player", e.getKey());
                t.putUUID("horse", e.getValue().horse());
                t.putString("dim", e.getValue().dim().location().toString());
                t.putLong("pos", e.getValue().pos().asLong());
                list.add(t);
            }
            tag.put("entries", list);
            return tag;
        }

        Entry get(UUID player) {
            return byPlayer.get(player);
        }

        void put(UUID player, Entry entry) {
            link(player, entry);
            setDirty();
        }

        /** Updates the location of a recorded horse. Returns false when the horse is not recorded. */
        boolean moveHorse(UUID horse, ResourceKey<Level> dim, BlockPos pos) {
            UUID player = playerByHorse.get(horse);
            if (player == null) {
                return false;
            }
            put(player, new Entry(horse, dim, pos));
            return true;
        }

        /** Removes the record of a horse. Returns false when the horse is not recorded. */
        boolean removeHorse(UUID horse) {
            UUID player = playerByHorse.remove(horse);
            if (player == null) {
                return false;
            }
            byPlayer.remove(player);
            setDirty();
            return true;
        }

        private void link(UUID player, Entry entry) {
            Entry old = byPlayer.put(player, entry);
            if (old != null && !old.horse().equals(entry.horse())) {
                playerByHorse.remove(old.horse());
            }
            playerByHorse.put(entry.horse(), player);
        }
    }
}
