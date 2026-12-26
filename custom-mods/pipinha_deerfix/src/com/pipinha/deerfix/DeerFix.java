package com.pipinha.deerfix;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod("pipinha_deerfix")
public class DeerFix {
    public DeerFix() {
        NeoForge.EVENT_BUS.register(PetFollow.class);
    }
}
