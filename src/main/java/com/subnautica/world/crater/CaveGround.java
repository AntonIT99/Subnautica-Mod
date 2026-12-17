package com.subnautica.world.crater;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.HashMap;
import java.util.Map;

/**
 * Lays each cave biome's ground on the floors of flooded caves, which the surface rules miss.
 *
 * <p>
 * Vanilla's surface pass counts how deep a block lies under the last open space, and only air
 * starts the count again: water does not. In a sea, the seabed is therefore the only floor it ever
 * sees, and every cave under it - the Lost River, the Inactive Lava Zone - kept a floor of plain
 * stone. The blocks are the ones the surface rules name, written to {@code ground.txt} by
 * {@code scripts/make-crater-noise.py} from the same table.
 */
public final class CaveGround
{
    /** How many blocks of the lower material lie under the top one, as the surface rules lay them. */
    private static final int UNDER = 3;

    private static final Map<ResourceLocation, Ground> GROUNDS = read();

    private CaveGround()
    {}

    /** Covers every floor of bare stone that stands in water. The seabed has its ground already and is left. */
    public static void lay(ChunkAccess chunk)
    {
        for (int index = 0; index < chunk.getSectionsCount(); index++)
        {
            LevelChunkSection section = chunk.getSection(index);
            if (!section.maybeHas(state -> state.is(Blocks.WATER)))
            {
                continue;
            }
            // A section of nothing but water has a floor under its lowest layer or none at all.
            int layers = section.maybeHas(state -> !state.is(Blocks.WATER)) ? LevelChunkSection.SECTION_HEIGHT : 1;
            int bottom = chunk.getMinBuildHeight() + index * LevelChunkSection.SECTION_HEIGHT;
            for (int y = bottom; y < bottom + layers; y++)
            {
                layer(chunk, y);
            }
        }
    }

    private static void layer(ChunkAccess chunk, int y)
    {
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos().getMaxBlockX(); x++)
        {
            for (int z = chunk.getPos().getMinBlockZ(); z <= chunk.getPos().getMaxBlockZ(); z++)
            {
                if (chunk.getBlockState(position.set(x, y, z)).is(Blocks.WATER) && chunk.getBlockState(position.set(x, y - 1, z)).is(Blocks.STONE))
                {
                    floor(chunk, position);
                }
            }
        }
    }

    private static void floor(ChunkAccess chunk, BlockPos.MutableBlockPos position)
    {
        Holder<Biome> biome = chunk.getNoiseBiome(QuartPos.fromBlock(position.getX()), QuartPos.fromBlock(position.getY()), QuartPos.fromBlock(position.getZ()));
        Ground ground = biome.unwrapKey().map(ResourceKey::location).map(GROUNDS::get).orElse(null);
        if (ground == null)
        {
            return;
        }
        chunk.setBlockState(position, ground.top(), false);
        for (int depth = 0; depth < UNDER; depth++)
        {
            position.move(0, -1, 0);
            if (!chunk.getBlockState(position).is(Blocks.STONE))
            {
                return;
            }
            chunk.setBlockState(position, ground.under(), false);
        }
    }

    private static Map<ResourceLocation, Ground> read()
    {
        Map<ResourceLocation, Ground> grounds = new HashMap<>();
        for (String line : CraterMap.lines("ground.txt"))
        {
            String[] names = line.split(" ");
            grounds.put(ResourceLocation.parse(names[0]), new Ground(block(names[1]), block(names[2])));
        }
        return grounds;
    }

    private static BlockState block(String name)
    {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(name)).orElseThrow(() -> new IllegalStateException("ground.txt names a block there is none of: " + name)).defaultBlockState();
    }

    private record Ground(BlockState top, BlockState under)
    {}
}
