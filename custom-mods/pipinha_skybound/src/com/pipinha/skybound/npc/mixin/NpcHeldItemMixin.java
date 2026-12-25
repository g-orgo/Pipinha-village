package com.pipinha.skybound.npc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.skybound.npc.client.NpcAvatar;
import de.markusbordihn.easynpc.client.renderer.entity.layers.EasyNPCItemAttachmentLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The tool in the hand of an NPC follows the animation, as the one of a player does. */
@Mixin(EasyNPCItemAttachmentLayer.class)
public abstract class NpcHeldItemMixin {
    @Inject(method = "renderVanillaHandItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem("
                    + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void skybound$moveItem(ArmedModel armed, PoseStack stack, MultiBufferSource buffers, int light,
            LivingEntity entity, ItemStack item, ItemDisplayContext context, boolean rightHand, CallbackInfo ci) {
        NpcAvatar avatar = armed instanceof EntityModel<?> model ? NpcAvatar.of(entity, model) : null;
        if (avatar != null) {
            avatar.moveItem(stack, !rightHand, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
        }
    }
}
