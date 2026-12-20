package com.pipinha.cinematictoms.mixin;

import dev.dyslexic.cinematic.client.Scene;
import java.util.Set;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "org.tastytrash.spatialGUI.client.SpatialGUIClient", remap = false)
public abstract class SpatialGuiMixin {
    // Windows of the stations that have a Cinematic scene. While a scene runs its camera rules, so
    // Spatial GUI stays out; when no scene could start (a table on an airship, a blocked spot, a
    // portable table) the window opens on its own and Spatial GUI shows it like any other container.
    @Unique
    private static final Set<String> PIPINHA_STATION_SCREENS = Set.of(
            "net.minecraft.client.gui.screens.inventory.CraftingScreen",
            "net.minecraft.client.gui.screens.inventory.FurnaceScreen",
            "net.minecraft.client.gui.screens.inventory.SmokerScreen",
            "net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen",
            "net.minecraft.client.gui.screens.inventory.EnchantmentScreen",
            "net.minecraft.client.gui.screens.inventory.AnvilScreen",
            "net.minecraft.client.gui.screens.inventory.GrindstoneScreen",
            "net.minecraft.client.gui.screens.inventory.SmithingScreen",
            "net.minecraft.client.gui.screens.inventory.StonecutterScreen",
            "net.minecraft.client.gui.screens.inventory.LoomScreen",
            "net.minecraft.client.gui.screens.inventory.CartographyTableScreen",
            "net.minecraft.client.gui.screens.inventory.BrewingStandScreen",
            "net.minecraft.client.gui.screens.inventory.CrafterScreen",
            "net.minecraft.client.gui.screens.inventory.LecternScreen",
            "net.minecraft.client.gui.screens.inventory.BeaconScreen",
            "vectorwing.farmersdelight.client.gui.CookingPotScreen",
            "com.sammy.minersdelight.content.block.copper_pot.CopperPotScreen",
            "com.baisylia.culturaldelights.screens.OvenScreen",
            "com.baisylia.culturaldelights.screens.VatScreen",
            "com.tom.storagemod.screen.StorageTerminalScreen",
            "com.tom.storagemod.screen.CraftingTerminalScreen");

    @Inject(method = "shouldHookScreen", at = @At("HEAD"), cancellable = true)
    private static void pipinha$sceneFirst(Screen screen, CallbackInfoReturnable<Boolean> cir) {
        if (screen != null && Scene.phase != Scene.Phase.NONE && PIPINHA_STATION_SCREENS.contains(screen.getClass().getName())) {
            cir.setReturnValue(false);
        }
    }
}
