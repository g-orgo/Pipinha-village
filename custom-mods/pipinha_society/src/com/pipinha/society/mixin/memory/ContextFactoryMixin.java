package com.pipinha.society.mixin.memory;

import com.pipinha.society.memory.SharedClassTable;
import dev.latvian.mods.rhino.ContextFactory;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = ContextFactory.class, remap = false)
public abstract class ContextFactoryMixin implements SharedClassTable {
    @Unique
    private final Map<Class<?>, Object> pipinha$classTable = new ConcurrentHashMap<>();

    @Override
    public Map<Class<?>, Object> pipinha$classTable() {
        return pipinha$classTable;
    }
}
