package com.pipinha.skybound.shipmap.mixin;

import com.leclowndu93150.create_aeronautics_ftb_chunks.ShipMapSyncManager;
import com.leclowndu93150.create_aeronautics_ftb_chunks.network.ShipMapDataPacket.ShipData;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.pipinha.skybound.shipmap.UnclaimedShips;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The mod drops contraptions without a claim block before sending the map data. */
@Mixin(value = ShipMapSyncManager.class, remap = false)
public abstract class ShipMapSyncManagerMixin {
    @Shadow
    private static int countForceLoadedChunks(ServerLevel level, ServerSubLevel ship) {
        throw new AssertionError();
    }

    /** collectShips runs only on the ticks that sync, so this follows the mod's own interval. */
    @Inject(method = "collectShips", at = @At("HEAD"))
    private static void pipinha$collectUnclaimed(MinecraftServer server, CallbackInfoReturnable<List<?>> cir) {
        UnclaimedShips.collect(server, (level, ship) -> countForceLoadedChunks(level, ship));
    }

    @ModifyExpressionValue(method = "tick",
            at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"))
    private static List<ShipData> pipinha$addUnclaimed(List<ShipData> claimed, @Local ServerPlayer player) {
        return UnclaimedShips.appendTo(claimed, player);
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private static void pipinha$resetUnclaimed(CallbackInfo ci) {
        UnclaimedShips.reset();
    }
}
