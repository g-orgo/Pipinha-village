package com.pipinha.society.season;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;

/** The same choices of the seasons screen, for servers. */
public final class SeasonCommand {

    private SeasonCommand() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pipinha_seasons").requires(source -> source.hasPermission(2))
                .executes(context -> show(context.getSource()))
                .then(Commands.literal("region").then(Commands.argument("id", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                Arrays.stream(SeasonRegion.values()).map(region -> region.id), builder))
                        .executes(context -> region(context.getSource(), StringArgumentType.getString(context, "id")))))
                .then(Commands.literal("days").then(Commands.argument("days", IntegerArgumentType.integer(1))
                        .executes(context -> days(context.getSource(), IntegerArgumentType.getInteger(context, "days"))))));
    }

    private static int show(CommandSourceStack source) {
        source.sendSuccess(() -> SeasonText.current(source.getServer().overworld()), true);
        return 1;
    }

    private static int region(CommandSourceStack source, String id) {
        SeasonRegion region = SeasonRegion.byId(id);
        if (!region.id.equals(id)) {
            source.sendFailure(Component.literal(String.join(", ",
                    Arrays.stream(SeasonRegion.values()).map(value -> value.id).toList())));
            return 0;
        }
        SeasonPlan old = SeasonPlans.current();
        int days = old.region().tropical == region.tropical ? old.days() : region.defaultDays();
        SeasonPlans.apply(source.getServer(), SeasonPlan.of(region, days));
        return show(source);
    }

    private static int days(CommandSourceStack source, int days) {
        SeasonRegion region = SeasonPlans.current().region();
        if (days < SeasonPlan.MIN_DAYS || days > region.maxDays()) {
            source.sendFailure(Component.translatable("pipinha.season.days_limit", SeasonPlan.MIN_DAYS, region.maxDays()));
            return 0;
        }
        SeasonPlans.apply(source.getServer(), SeasonPlan.of(region, days));
        return show(source);
    }
}
