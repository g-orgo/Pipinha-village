package com.pipinha.skybound.shipmap.mixin;

import com.leclowndu93150.create_aeronautics_ftb_chunks.client.map.ClientShipMapManager;
import com.leclowndu93150.create_aeronautics_ftb_chunks.client.map.ShipMapIcon;
import java.util.Map;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ClientShipMapManager.class, remap = false)
public interface ShipIconsAccessor {
    @Accessor("icons")
    static Map<UUID, ShipMapIcon> pipinha$icons() {
        throw new AssertionError();
    }
}
