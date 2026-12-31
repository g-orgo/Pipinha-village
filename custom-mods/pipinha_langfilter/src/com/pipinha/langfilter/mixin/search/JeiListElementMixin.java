package com.pipinha.langfilter.mixin.search;

import com.pipinha.langfilter.search.EnglishNames;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.gui.ingredients.IListElement;
import mezz.jei.gui.ingredients.ListElementInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// JEI item list. The English name goes last because the list is sorted by the first name.
@Mixin(value = ListElementInfo.class, remap = false)
public abstract class JeiListElementMixin {
    @Shadow
    @Final
    private IListElement<?> element;

    @Shadow
    @Final
    @Mutable
    private List<String> names;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void pipinha_langfilter$addEnglish(CallbackInfo ci) {
        Object ingredient = this.element.getTypedIngredient().getIngredient();
        Component name = null;
        if (ingredient instanceof ItemStack stack) {
            name = stack.getHoverName();
        } else if (ingredient instanceof FluidStack fluid) {
            name = fluid.getHoverName();
        }
        String text = EnglishNames.lowercase(name);
        if (text != null) {
            List<String> all = new ArrayList<>(this.names);
            all.add(text);
            this.names = all;
        }
    }
}
