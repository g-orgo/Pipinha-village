package com.pipinha.society.memory.client;

import com.mojang.logging.LogUtils;
import com.pipinha.society.mixin.memory.EmiStackAccessor;
import com.pipinha.society.mixin.memory.ListEmiIngredientAccessor;
import com.pipinha.society.mixin.memory.TagEmiIngredientAccessor;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ItemEmiStack;
import dev.emi.emi.api.stack.ListEmiIngredient;
import dev.emi.emi.api.stack.TagEmiIngredient;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;

// EMI builds a new stack for every item of a tag in every recipe that uses the tag (5.7 million objects here).
// When a recipe is added, its ingredients are finished, so equal plain stacks and equal lists become one object.
// Stacks a recipe customized (amount, chance, remainder, comparison, components) are left alone.
public final class EmiStackPool {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<Object, EmiStack> STACKS = new IdentityHashMap<>();
    private static final Map<ListKey, List<EmiStack>> LISTS = new HashMap<>();
    private static long seen;
    private static long kept;

    private EmiStackPool() {
    }

    public static synchronized void share(EmiRecipe recipe) {
        try {
            recipe.getInputs().forEach(EmiStackPool::share);
            recipe.getCatalysts().forEach(EmiStackPool::share);
        } catch (RuntimeException e) {
            LOGGER.debug("[memFix] EMI recipe {} left as it is", recipe.getId(), e);
        }
    }

    // The pool is only needed while recipes are being added; the recipes keep the shared objects.
    public static synchronized void finish() {
        LOGGER.info("[memFix] EMI: {} ingredient stacks, {} kept in memory, {} lists", seen, kept + STACKS.size(), LISTS.size());
        reset();
    }

    public static synchronized void reset() {
        STACKS.clear();
        LISTS.clear();
        seen = 0;
        kept = 0;
    }

    @SuppressWarnings("unchecked")
    private static void share(EmiIngredient ingredient) {
        if (ingredient instanceof TagEmiIngredient tag) {
            TagEmiIngredientAccessor access = (TagEmiIngredientAccessor) tag;
            access.pipinha$setStacks(pooled(tag.getEmiStacks()));
        } else if (ingredient instanceof ListEmiIngredient list) {
            ListEmiIngredientAccessor access = (ListEmiIngredientAccessor) list;
            List<? extends EmiIngredient> parts = list.getIngredients();
            if (parts.stream().allMatch(EmiStack.class::isInstance)) {
                access.pipinha$setIngredients(pooled((List<EmiStack>) parts));
            } else {
                parts.forEach(EmiStackPool::share);
            }
            access.pipinha$setFullList(pooled(list.getEmiStacks()));
        }
    }

    private static List<EmiStack> pooled(List<EmiStack> stacks) {
        EmiStack[] shared = new EmiStack[stacks.size()];
        for (int i = 0; i < shared.length; i++) {
            EmiStack stack = stacks.get(i);
            seen++;
            if (isPlain(stack)) {
                shared[i] = STACKS.computeIfAbsent(stack.getKey(), key -> stack);
            } else {
                shared[i] = stack;
                kept++;
            }
        }
        return LISTS.computeIfAbsent(new ListKey(shared), key -> List.of(shared));
    }

    private static boolean isPlain(EmiStack stack) {
        return stack.getClass() == ItemEmiStack.class
            && stack.getAmount() == 1
            && stack.getChance() == 1
            && stack.getRemainder() == EmiStack.EMPTY
            && ((EmiStackAccessor) stack).pipinha$getComparison() == Comparison.DEFAULT_COMPARISON
            && stack.getComponentChanges().isEmpty();
    }

    // Same objects in the same order; EmiStack.equals ignores amounts, so it cannot be used here.
    private static final class ListKey {
        private final EmiStack[] stacks;
        private final int hash;

        ListKey(EmiStack[] stacks) {
            this.stacks = stacks;
            this.hash = Arrays.stream(stacks).mapToInt(System::identityHashCode).reduce(1, (a, b) -> 31 * a + b);
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof ListKey key) || key.stacks.length != stacks.length) {
                return false;
            }
            for (int i = 0; i < stacks.length; i++) {
                if (key.stacks[i] != stacks[i]) {
                    return false;
                }
            }
            return true;
        }
    }
}
