package com.pipinha.society;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * With "no hostile spawns" on, Maria (the shepherd) warns in chat about what the player loses: when a wither skull is
 * placed on soul sand, and when the player gets within 10 blocks of a portal to the End. Only her face and the text
 * are shown, so her villager does not need to be in the world.
 */
public final class HostileNotices {

    private static final int PORTAL_RANGE = 10;
    /** The portal warning comes back only after the player has gone this far away. */
    private static final int PORTAL_RESET_RANGE = 16;
    private static final int CHECK_TICKS = 20;
    private static final ResourceLocation FACES = ResourceLocation.fromNamespaceAndPath("society", "npc_faces");
    private static final String MARIA_FACE = "\uE004";
    private static final Set<UUID> NEAR_PORTAL = new HashSet<>();

    private HostileNotices() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
                || !HostileSpawnGuard.isOff(player.getServer())) {
            return;
        }
        BlockState placed = event.getPlacedBlock();
        if (!placed.is(Blocks.WITHER_SKELETON_SKULL) && !placed.is(Blocks.WITHER_SKELETON_WALL_SKULL)) {
            return;
        }
        // Any side: the wither can also be built lying down or upside down.
        for (Direction side : Direction.values()) {
            if (event.getLevel().getBlockState(event.getPos().relative(side)).is(BlockTags.WITHER_SUMMON_BASE_BLOCKS)) {
                say(player, Component.translatable("sunlit.hostile_notice.wither", modeName()));
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
                || player.tickCount % CHECK_TICKS != 0) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (level.dimension() == Level.END || !HostileSpawnGuard.isOff(player.getServer())) {
            NEAR_PORTAL.remove(player.getUUID());
            return;
        }
        boolean warned = NEAR_PORTAL.contains(player.getUUID());
        boolean near = portalWithin(level, player, warned ? PORTAL_RESET_RANGE : PORTAL_RANGE);
        if (!near) {
            NEAR_PORTAL.remove(player.getUUID());
        } else if (!warned) {
            NEAR_PORTAL.add(player.getUUID());
            say(player, Component.translatable("sunlit.hostile_notice.dragon", modeName()));
            if (exitPortalClosed(player)) {
                say(player, Component.translatable("sunlit.hostile_notice.dragon_exit"));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NEAR_PORTAL.remove(event.getEntity().getUUID());
    }

    /** The way out of the End only opens once the dragon has been killed. */
    private static boolean exitPortalClosed(ServerPlayer player) {
        ServerLevel end = player.getServer().getLevel(Level.END);
        EndDragonFight fight = end == null ? null : end.getDragonFight();
        return fight != null && !fight.hasPreviouslyKilledDragon();
    }

    /** Looks at loaded chunks only, and skips every 16x16x16 section that has no portal block at all. */
    private static boolean portalWithin(ServerLevel level, ServerPlayer player, int range) {
        BlockPos center = player.blockPosition();
        int minY = Math.max(center.getY() - range, level.getMinBuildHeight());
        int maxY = Math.min(center.getY() + range, level.getMaxBuildHeight() - 1);
        for (int cx = SectionPos.blockToSectionCoord(center.getX() - range); cx <= SectionPos.blockToSectionCoord(center.getX() + range); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(center.getZ() - range); cz <= SectionPos.blockToSectionCoord(center.getZ() + range); cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (int sy = SectionPos.blockToSectionCoord(minY); sy <= SectionPos.blockToSectionCoord(maxY); sy++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                    if (section.hasOnlyAir() || !section.maybeHas(HostileNotices::isPortal)) {
                        continue;
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(cx << 4, sy << 4, cz << 4, (cx << 4) + 15, (sy << 4) + 15, (cz << 4) + 15)) {
                        if (pos.closerThan(center, range + 0.5) && isPortal(section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** The frame counts too, so the warning comes before the player spends the eyes of ender. */
    private static boolean isPortal(BlockState state) {
        return state.is(Blocks.END_PORTAL) || state.is(Blocks.END_PORTAL_FRAME);
    }

    private static Component modeName() {
        return Component.translatable("sunlit.hostile_spawns.off").withStyle(ChatFormatting.GOLD);
    }

    private static void say(ServerPlayer player, MutableComponent text) {
        player.sendSystemMessage(Component.empty()
                .append(Component.literal(MARIA_FACE).withStyle(Style.EMPTY.withFont(FACES).withColor(ChatFormatting.WHITE)))
                .append(" ")
                .append(Component.translatable("dialog.npc.shepherd.name").withStyle(ChatFormatting.GREEN))
                .append(Component.literal(" » ").withStyle(ChatFormatting.GRAY))
                .append(text.withStyle(ChatFormatting.WHITE)));
    }
}
