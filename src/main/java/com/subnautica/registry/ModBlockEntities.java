package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.block.FabricatorBlockEntity;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/** Block entities: the blocks that have to remember something between ticks. */
public final class ModBlockEntities
{
    public static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Subnautica.MOD_ID);

    public static final Supplier<BlockEntityType<FabricatorBlockEntity>> FABRICATOR = REGISTER.register("fabricator",
        () -> BlockEntityType.Builder.of(FabricatorBlockEntity::new, ModBlocks.FABRICATOR.get()).build(null));

    private ModBlockEntities()
    {}
}
