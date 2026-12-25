package com.pipinha.society.memory.client;

import com.google.common.collect.ForwardingMap;
import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

// The pack ships over 1500 eating models and animations (assets/food), and GeckoLib keeps all of them parsed.
// Only their names are kept here; each one is parsed the first time it is asked for.
public final class LazyFoodModels<T> extends ForwardingMap<ResourceLocation, T> {
    public static final LazyFoodModels<Object> MODELS = new LazyFoodModels<>("models");
    public static final LazyFoodModels<Object> ANIMATIONS = new LazyFoodModels<>("animations");
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NAMESPACE = "food";

    private record Section<T>(Set<ResourceLocation> known, Map<ResourceLocation, T> parsed, Function<ResourceLocation, T> loader) {
    }

    private final String name;
    private volatile Section<T> section = new Section<>(Set.of(), Map.of(), id -> null);
    private volatile Map<ResourceLocation, T> eager = Map.of();

    private LazyFoodModels(String name) {
        this.name = name;
    }

    public interface Load<T> {
        CompletableFuture<Void> run(Function<ResourceLocation, T> loader, BiConsumer<ResourceLocation, T> map);
    }

    // The section of the previous reload answers until the new one is complete.
    public CompletableFuture<Void> load(Function<ResourceLocation, T> loader, BiConsumer<ResourceLocation, T> map, Load<T> original) {
        Section<T> next = new Section<>(ConcurrentHashMap.newKeySet(), new ConcurrentHashMap<>(), loader);
        return original.run(id -> isFood(id) ? null : loader.apply(id), (id, value) -> {
            if (isFood(id)) {
                next.known.add(id);
            } else {
                map.accept(id, value);
            }
        }).thenRun(() -> {
            section = next;
            LOGGER.info("[memFix] GeckoLib: {} food {} parsed on demand", next.known.size(), name);
        });
    }

    public LazyFoodModels<T> over(Map<ResourceLocation, T> current) {
        eager = current;
        return this;
    }

    private static boolean isFood(ResourceLocation id) {
        return id.getNamespace().equals(NAMESPACE);
    }

    @Override
    protected Map<ResourceLocation, T> delegate() {
        return eager;
    }

    @Override
    public T get(Object key) {
        T value = eager.get(key);
        Section<T> current = section;
        if (value != null || !(key instanceof ResourceLocation id) || !current.known.contains(id)) {
            return value;
        }
        return current.parsed.computeIfAbsent(id, missing -> {
            try {
                return current.loader.apply(missing);
            } catch (RuntimeException e) {
                LOGGER.error("[memFix] GeckoLib: could not load {}", missing, e);
                return null;
            }
        });
    }

    @Override
    public boolean containsKey(Object key) {
        return eager.containsKey(key) || section.known.contains(key);
    }
}
