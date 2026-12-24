package com.pipinha.society;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

// Registers the "society" mod id so the KubeJS items under that namespace show "Society" as their
// mod name (EMI, JEI, Jade, mod list), as the 1.20.1 society jar did, the hostile spawn guard and
// its chat warnings.
@Mod("society")
public class Society {

    public Society() {
        NeoForge.EVENT_BUS.register(HostileSpawnGuard.class);
        NeoForge.EVENT_BUS.register(HostileNotices.class);
    }
}
