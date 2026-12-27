package com.pipinha.skybound;

import com.pipinha.skybound.kinetic.ContraptionStress;
import com.pipinha.skybound.npc.NpcsAboard;
import com.pipinha.skybound.npc.client.NpcAvatar;
import com.pipinha.skybound.stamina.VesselStamina;
import com.pipinha.skybound.voidfog.VoidFogConfig;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(PipinhaSkybound.ID)
public class PipinhaSkybound {
    public static final String ID = "pipinha_skybound";

    private static final ResourceKey<CreativeModeTab> FUNCTIONAL_BLOCKS = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("functional_blocks"));

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);

    public static final DeferredBlock<SkyboundAnchorBlock> SKYBOUND_ANCHOR = BLOCKS.registerBlock("skybound_anchor",
            SkyboundAnchorBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER).lightLevel(state -> 6));
    public static final DeferredItem<BlockItem> SKYBOUND_ANCHOR_ITEM = ITEMS.registerSimpleBlockItem(SKYBOUND_ANCHOR);
    public static final Supplier<BlockEntityType<SkyboundAnchorBlockEntity>> SKYBOUND_ANCHOR_ENTITY =
            BLOCK_ENTITIES.register("skybound_anchor", () -> BlockEntityType.Builder
                    .of(SkyboundAnchorBlockEntity::new, SKYBOUND_ANCHOR.get()).build(null));

    public PipinhaSkybound(IEventBus bus, ModContainer container) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        bus.addListener(PipinhaSkybound::addToCreativeTab);
        ContraptionChunkLoader.init();
        ContraptionStress.init();
        if (ModList.get().isLoaded("easy_npc")) {
            NpcsAboard.init(bus);
            if (FMLEnvironment.dist.isClient()) {
                NpcAvatar.init();
            }
        }
        if (ModList.get().isLoaded("parcool") && ModList.get().isLoaded("paraglider")) {
            VesselStamina.init();
        }
        container.registerConfig(ModConfig.Type.COMMON, SkyboundConfig.SPEC);
        if (FMLEnvironment.dist.isClient()) {
            VoidFogConfig.register(container);
        }
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == FUNCTIONAL_BLOCKS) {
            event.accept(SKYBOUND_ANCHOR_ITEM);
        }
    }
}
