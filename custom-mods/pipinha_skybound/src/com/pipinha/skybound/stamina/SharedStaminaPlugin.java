package com.pipinha.skybound.stamina;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;
import tictim.paraglider.api.plugin.ParagliderPlugin;
import tictim.paraglider.api.stamina.Stamina;
import tictim.paraglider.api.stamina.StaminaFactory;
import tictim.paraglider.api.stamina.StaminaPlugin;

/** Found by Paraglider through the annotation. Makes the ParCool bar the only stamina of the pack. */
@ParagliderPlugin
public class SharedStaminaPlugin implements StaminaPlugin {
    @Override
    public StaminaFactory getStaminaFactory() {
        return ModList.get().isLoaded("parcool") ? new Factory() : null;
    }

    @Override
    public boolean removeStaminaWheel() {
        return ModList.get().isLoaded("parcool");
    }

    private static final class Factory implements StaminaFactory {
        @Override
        public Stamina createServerInstance(ServerPlayer player) {
            return new ParCoolBackedStamina(player);
        }

        @Override
        public Stamina createRemoteInstance(Player player) {
            return new ParCoolBackedStamina(player);
        }

        @OnlyIn(Dist.CLIENT)
        @Override
        public Stamina createLocalClientInstance(LocalPlayer player) {
            return new ParCoolBackedStamina(player);
        }
    }
}
