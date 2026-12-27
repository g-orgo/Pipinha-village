package com.pipinha.curiosfix.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Hangs a lantern worn in a Curios slot at the front of the belt. No mod in the pack draws it. */
public final class LanternRenderer implements ICurioRenderer {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final float SCALE = 0.4F;
    /** Half the width of a lantern block, already scaled. */
    private static final float HALF_WIDTH = 3.0F / 16.0F * SCALE;
    /** Left hip, at the height of the belt, in the space of the body part. */
    private static final float X = 2.5F / 16.0F;
    private static final float Y = 9.5F / 16.0F;

    private static boolean logged;

    /** Every lantern block of every mod. Curios builds the renderers later, when it adds its layer. */
    public static void register() {
        LanternRenderer renderer = new LanternRenderer();
        int count = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof BlockItem block && block.getBlock() instanceof LanternBlock) {
                CuriosRendererRegistry.register(item, () -> renderer);
                count++;
            }
        }
        LOGGER.info("[CuriosFix/Accessory] renderer registered for {} lantern(s)", count);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext context,
            PoseStack poseStack, RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light, float limbSwing,
            float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        LivingEntity entity = context.entity();
        if (entity.isInvisible() || !(parent.getModel() instanceof HumanoidModel<?> model)
                || !(stack.getItem() instanceof BlockItem item)) {
            return;
        }
        if (!logged) {
            logged = true;
            LOGGER.info("[CuriosFix/Accessory] drawing {} at the belt (first time)", stack);
        }
        BlockState state = item.getBlock().defaultBlockState().setValue(LanternBlock.HANGING, true);
        poseStack.pushPose();
        model.body.translateAndRotate(poseStack);
        poseStack.translate(X, Y, -(AccessoryDepth.front(entity, false) + HALF_WIDTH));
        poseStack.scale(SCALE, -SCALE, -SCALE);
        // The top center of the block, where its chain starts, hangs from the belt.
        poseStack.translate(-0.5F, -1.0F, -0.5F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, poseStack, buffer,
                LightTexture.pack(Math.max(LightTexture.block(light), state.getLightEmission()), LightTexture.sky(light)),
                OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
