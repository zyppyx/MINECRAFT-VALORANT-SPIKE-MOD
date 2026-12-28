package com.danilotavares.vlrspikemod;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Registries for block data that must persist and be synchronised to clients. */
public final class ModBlockEntities {
    private ModBlockEntities() {
    }

    public static final BlockEntityType<SpikeBlockEntity> SPIKE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, ModBlocks.ID),
            FabricBlockEntityTypeBuilder.create(SpikeBlockEntity::new, ModBlocks.SPIKE).build());

    /** Chamar no onInitialize: carrega a classe e faz o registro acima na hora certa. */
    public static void initialize() {
    }
}
