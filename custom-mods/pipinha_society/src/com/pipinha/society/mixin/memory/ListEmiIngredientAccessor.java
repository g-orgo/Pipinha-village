package com.pipinha.society.mixin.memory;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ListEmiIngredient;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ListEmiIngredient.class, remap = false)
public interface ListEmiIngredientAccessor {
    @Mutable
    @Accessor("ingredients")
    void pipinha$setIngredients(List<? extends EmiIngredient> ingredients);

    @Mutable
    @Accessor("fullList")
    void pipinha$setFullList(List<EmiStack> stacks);
}
