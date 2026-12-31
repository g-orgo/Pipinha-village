package com.pipinha.skybound.shipmap.mixin;

import com.leclowndu93150.create_aeronautics_ftb_chunks.client.map.ShipMapIcon;
import com.leclowndu93150.create_aeronautics_ftb_chunks.network.ShipMapDataPacket.ShipData;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.ftb.mods.ftbchunks.api.client.icon.MapType;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Contraptions show on the large map only, and one without an owner has no owner line. */
@Mixin(value = ShipMapIcon.class, remap = false)
public abstract class ShipMapIconMixin {
    @Shadow
    private ShipData data;

    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true)
    private void pipinha$largeMapOnly(MapType type, double distance, boolean outsideVisibleArea,
            CallbackInfoReturnable<Boolean> cir) {
        if (type.isMinimap()) {
            cir.setReturnValue(false);
        }
    }

    /** The second line of the tooltip is the owner. */
    @WrapWithCondition(method = "addTooltip", at = @At(value = "INVOKE", ordinal = 1,
            target = "Ldev/ftb/mods/ftblibrary/util/TooltipList;add(Lnet/minecraft/network/chat/Component;)V"))
    private boolean pipinha$hideBlankOwner(TooltipList tooltip, Component line) {
        return !data.ownerName().isBlank();
    }
}
