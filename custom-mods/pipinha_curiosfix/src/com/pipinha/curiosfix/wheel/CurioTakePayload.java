package com.pipinha.curiosfix.wheel;

import com.pipinha.curiosfix.glide.GlideJumpPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: use the item of one Curios slot from the selected hotbar slot. */
public record CurioTakePayload(String slotId, int index) implements CustomPacketPayload {

    public static final Type<CurioTakePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("pipinha_curiosfix", "curio_take"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CurioTakePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CurioTakePayload::slotId,
            ByteBufCodecs.VAR_INT, CurioTakePayload::index,
            CurioTakePayload::new);

    @Override
    public Type<CurioTakePayload> type() {
        return TYPE;
    }

    /** Registers the wheel payloads and the glide one. */
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(TYPE, STREAM_CODEC, CurioTakePayload::handle)
                .playToServer(CurioReturnPayload.TYPE, CurioReturnPayload.STREAM_CODEC, CurioReturnPayload::handle)
                .playToServer(HorseWhistlePayload.TYPE, HorseWhistlePayload.STREAM_CODEC, HorseWhistlePayload::handle)
                .playToServer(GlideJumpPayload.TYPE, GlideJumpPayload.STREAM_CODEC, GlideJumpPayload::handle);
    }

    /** Runs on the server thread (the registrar default). */
    private void handle(IPayloadContext context) {
        if (canUseWheel(context.player())) {
            HandLinks.take(context.player(), slotId, index);
        }
    }

    static boolean canUseWheel(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem() && !player.isSleeping()
                && player.containerMenu == player.inventoryMenu;
    }
}
