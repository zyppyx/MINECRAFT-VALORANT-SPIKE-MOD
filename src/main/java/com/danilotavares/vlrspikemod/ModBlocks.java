package com.danilotavares.vlrspikemod;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

public class ModBlocks {
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("vlrspike_mod", "spike");
    private static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, ID);
    private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, ID);

    public static final Block SPIKE = Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY,
            new SpikeBlock(BlockBehaviour.Properties.of().setId(BLOCK_KEY).strength(-1.0F, 3600000.0F).pushReaction(PushReaction.BLOCK).noLootTable().noOcclusion()));

    public static final Item SPIKE_ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
            new SpikeItem(SPIKE, new Item.Properties().setId(ITEM_KEY).useBlockDescriptionPrefix()));

    public static void initialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> entries.accept(SPIKE_ITEM));
    }
}
