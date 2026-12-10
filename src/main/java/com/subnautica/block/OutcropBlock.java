package com.subnautica.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * A mineral outcrop: the thing a diver swims up to, hits once, and swims away from with a material.
 *
 * <p>
 * This is Subnautica's gathering model rather than Minecraft's. There is no vein to follow and
 * no ore block to smelt: the outcrop is a small, weak lump on the seafloor, and what it yields is
 * decided by its loot table. Which material comes out is a property of the rock — limestone gives
 * one set, shale another — so a diver learns to read the seafloor instead of digging into it.
 *
 * <p>
 * A block rather than an entity, which {@code subanuticaafterzero} does and P3 weighed. An ocean
 * carries thousands of these; blocks cost nothing per tick, drop through loot tables, and place
 * through worldgen features. Entities would buy free placement and rotation for a per-entity tick,
 * their own persistence and their own renderer, which is the wrong trade for the layer every later
 * phase stands on.
 */
public class OutcropBlock extends Block
{
    /**
     * Soft on purpose: an outcrop is gathered, not mined. It breaks in roughly a second by hand,
     * because a diver's air is the real cost of taking it, and a tool requirement would make the
     * first material unreachable before the first tool.
     */
    private static final float HARDNESS = 0.6F;

    public OutcropBlock(MapColor colour)
    {
        super(BlockBehaviour.Properties.of().mapColor(colour).strength(HARDNESS).sound(SoundType.STONE)
            // It sits on the seafloor and is not structural: pushing it with a piston should
            // break it off rather than carry it, as a lump of rock would behave.
            .pushReaction(PushReaction.DESTROY));
    }
}
