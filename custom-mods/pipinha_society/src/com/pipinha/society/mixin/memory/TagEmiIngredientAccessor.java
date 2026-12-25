package com.pipinha.society.mixin.memory;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.TagEmiIngredient;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = TagEmiIngredient.class, remap = false)
public interface TagEmiIngredientAccessor {
    @Accessor("stacks")
    void pipinha$setStacks(List<EmiStack> stacks);
}
