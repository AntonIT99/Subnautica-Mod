package com.subnautica.block;

import com.mojang.serialization.MapCodec;
import com.subnautica.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The fabricator: right-click to open it, break it and it gives back whatever was inside. */
public class FabricatorBlock extends BaseEntityBlock
{
    public static final MapCodec<FabricatorBlock> CODEC = simpleCodec(FabricatorBlock::new);

    public FabricatorBlock(Properties properties)
    {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state)
    {
        return new FabricatorBlockEntity(position, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player, BlockHitResult hit)
    {
        if (!level.isClientSide() && level.getBlockEntity(position) instanceof MenuProvider provider)
        {
            player.openMenu(provider);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Materials left inside are the player's, so breaking the machine hands them back. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos position, BlockState replacement, boolean moved)
    {
        if (!state.is(replacement.getBlock()) && level.getBlockEntity(position) instanceof Container container)
        {
            Containers.dropContents(level, position, container);
        }
        super.onRemove(state, level, position, replacement, moved);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
    {
        // Fabrication is decided on the server; the client only ever draws the progress it is sent.
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.FABRICATOR.get(), FabricatorBlockEntity::serverTick);
    }
}
