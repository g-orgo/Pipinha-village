package com.pipinha.skybound.stamina;

import com.alrex.parcool.api.ParCoolAttributes;
import com.pipinha.skybound.PipinhaSkybound;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import tictim.paraglider.api.vessel.VesselContainer;
import tictim.paraglider.config.Cfg;

/** Stamina Vessels used to enlarge Paraglider's own bar. They now enlarge the shared one. */
public final class VesselStamina {
    private static final ResourceLocation MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "stamina_vessels");
    private static final int CHECK_INTERVAL = 20;

    private VesselStamina() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(VesselStamina::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        AttributeInstance maxStamina = player.getAttribute(ParCoolAttributes.MAX_STAMINA);
        if (maxStamina == null) {
            return;
        }
        Cfg config = Cfg.get();
        double bonus = (config.maxStamina(VesselContainer.get(player).staminaVessel()) - config.maxStamina(0))
                * ParCoolBackedStamina.PARCOOL_PER_PARAGLIDER;
        AttributeModifier current = maxStamina.getModifier(MODIFIER_ID);
        if ((current == null ? 0.0 : current.amount()) == bonus) {
            return;
        }
        maxStamina.removeModifier(MODIFIER_ID);
        if (bonus > 0.0) {
            maxStamina.addTransientModifier(
                    new AttributeModifier(MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
