package com.pipinha.society.season;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** The plan of a world, saved with the overworld. */
final class SeasonPlanData extends SavedData {

    private static final String ID = "pipinha_season_plan";
    private SeasonPlan plan;

    private SeasonPlanData(SeasonPlan plan) {
        this.plan = plan;
    }

    /** Null when the world has no plan yet. */
    static SeasonPlan read(ServerLevel overworld) {
        SeasonPlanData data = overworld.getDataStorage().get(factory(), ID);
        return data == null ? null : data.plan;
    }

    static void write(ServerLevel overworld, SeasonPlan plan) {
        SeasonPlanData data = overworld.getDataStorage().computeIfAbsent(factory(), ID);
        data.plan = plan;
        data.setDirty();
    }

    private static Factory<SeasonPlanData> factory() {
        return new Factory<>(() -> new SeasonPlanData(SeasonPlan.DEFAULT),
                (tag, lookup) -> new SeasonPlanData(SeasonPlan.of(tag.getString("Region"), tag.getInt("Days"))), null);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putString("Region", plan.region().id);
        tag.putInt("Days", plan.days());
        return tag;
    }
}
