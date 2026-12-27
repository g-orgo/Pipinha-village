package com.pipinha.curiosfix.glide;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Client to server: the jump key was pressed or released. Vanilla only tells the server while riding. */
public record GlideJumpPayload(boolean held) implements CustomPacketPayload {

    public static final Type<GlideJumpPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("pipinha_curiosfix", "glide_jump"));
    public static final StreamCodec<ByteBuf, GlideJumpPayload> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(GlideJumpPayload::new, GlideJumpPayload::held);

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "pipinha_curiosfix");

    /** Not saved: the client sends the state again for every new player entity. */
    private static final AttachmentType<Boolean> HELD = AttachmentType.builder(() -> false).build();

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register("glide_jump_held", () -> HELD);
        ATTACHMENTS.register(modBus);
    }

    static boolean isHeld(Player player) {
        return player.getData(HELD);
    }

    @Override
    public Type<GlideJumpPayload> type() {
        return TYPE;
    }

    /** Runs on the server thread (the registrar default). */
    public void handle(IPayloadContext context) {
        context.player().setData(HELD, held);
    }
}
