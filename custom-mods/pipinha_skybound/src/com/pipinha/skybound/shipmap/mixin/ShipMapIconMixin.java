package com.pipinha.skybound.shipmap.mixin;

import com.leclowndu93150.create_aeronautics_ftb_chunks.client.map.ShipMapIcon;
import com.leclowndu93150.create_aeronautics_ftb_chunks.network.ShipMapDataPacket.ShipData;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.pipinha.skybound.shipmap.client.ShipDrawings;
import dev.ftb.mods.ftbchunks.api.client.icon.MapType;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The contraption itself is drawn in the place of the icon: by MapIconWidgetMixin on the large map, by MinimapMixin on the
 * minimap. One without an owner has no owner line in its description.
 */
@Mixin(value = ShipMapIcon.class, remap = false)
public abstract class ShipMapIconMixin {
    @Shadow
    private ShipData data;

    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true)
    private void pipinha$noMinimapIcon(MapType type, double distance, boolean outsideVisibleArea,
            CallbackInfoReturnable<Boolean> cir) {
        if (type.isMinimap()) {
            cir.setReturnValue(false);
        }
    }

    /** The middle of the drawing. The mod uses the center of mass, and Create turns around its bearing. */
    @Inject(method = "getPos", at = @At("HEAD"), cancellable = true)
    private void pipinha$middleOfDrawing(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        ShipDrawings.Area area = ShipDrawings.areaOf(data.subLevelId());
        if (area != null) {
            cir.setReturnValue(new Vec3(area.middleX(), data.y(), area.middleZ()));
        }
    }

    /** The size the map gives to the widget: 1 is 4 blocks. A widget that is off the screen is not drawn. */
    @Inject(method = "getIconScale", at = @At("HEAD"), cancellable = true)
    private void pipinha$sizeOfDrawing(MapType type, CallbackInfoReturnable<Double> cir) {
        ShipDrawings.Area area = ShipDrawings.areaOf(data.subLevelId());
        if (area != null) {
            cir.setReturnValue(Math.max(area.width(), area.height()) / 4.0);
        }
    }

    /** Like the terrain, below every icon. */
    @Inject(method = "getPriority", at = @At("HEAD"), cancellable = true)
    private void pipinha$belowIcons(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(-1000);
    }

    /** The second line of the tooltip is the owner. */
    @WrapWithCondition(method = "addTooltip", at = @At(value = "INVOKE", ordinal = 1,
            target = "Ldev/ftb/mods/ftblibrary/util/TooltipList;add(Lnet/minecraft/network/chat/Component;)V"))
    private boolean pipinha$hideBlankOwner(TooltipList tooltip, Component line) {
        return !data.ownerName().isBlank();
    }
}
