package com.pipinha.society.season.client;

import com.pipinha.society.season.SeasonPlan;
import com.pipinha.society.season.SeasonPlans;
import net.minecraft.client.Minecraft;

public final class ClientSeasonPlan {

    private ClientSeasonPlan() {
    }

    public static void receive(SeasonPlan plan) {
        Minecraft minecraft = Minecraft.getInstance();
        // In singleplayer the server shares this memory and has already set the plan.
        if (!minecraft.hasSingleplayerServer()) {
            SeasonPlans.setCurrent(plan);
        }
        if (minecraft.level != null) {
            // Grass and leaves are tinted by season.
            minecraft.levelRenderer.allChanged();
        }
    }
}
