package com.danilotavares.vlrspikemod;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class ModDefuser {
    private static final ResourceKey<Item> KEY =
            ResourceKey.create(Registries.ITEM, Vlrspike_mod.id("defuser"));

    public static final Item DEFUSER = Registry.register(BuiltInRegistries.ITEM, KEY,
            new DefuserItem(new Item.Properties().setId(KEY).stacksTo(1)));

    public static void init() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(aba -> aba.accept(DEFUSER));
    }
}