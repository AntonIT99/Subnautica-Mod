package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.block.GatewayShape;
import com.subnautica.block.PrecursorGatewayBlock;
import com.subnautica.registry.ModBlocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * The gateway's shape check, which is the part a player can get wrong.
 *
 * <p>
 * Travel between dimensions is not exercised here: a game test runs in one level, and standing a
 * second one up to watch a player cross would test the harness more than the mod. What these
 * hold is the rule that decides whether an opening is a gateway at all, in both answers.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GatewayTests
{
    /** Room for a four-by-five frame with air around it, inside the nine-wide template. */
    private static final BlockPos CORNER = new BlockPos(1, 1, 4);

    private GatewayTests()
    {}

    /** Builds a frame whose opening is {@code width} by {@code height}, running east. */
    private static void frame(GameTestHelper helper, int width, int height, BlockPos skip)
    {
        for (int x = -1; x <= width; x++)
        {
            for (int y = -1; y <= height; y++)
            {
                boolean edge = x == -1 || x == width || y == -1 || y == height;
                BlockPos at = CORNER.offset(x, y, 0);
                if (!edge)
                {
                    helper.setBlock(at, Blocks.AIR);
                }
                else if (!at.equals(skip))
                {
                    helper.setBlock(at, ModBlocks.PRECURSOR_GATEWAY_FRAME.get());
                }
                else
                {
                    helper.setBlock(at, Blocks.AIR);
                }
            }
        }
    }

    @GameTest(template = "basin")
    public static void aFinishedFrameOpens(GameTestHelper helper)
    {
        frame(helper, 2, 3, null);
        BlockPos inside = CORNER;
        Optional<GatewayShape> shape = GatewayShape.at(helper.getLevel(), helper.absolutePos(inside));
        helper.assertTrue(shape.isPresent(), "a complete frame was not recognised");
        shape.get().light(helper.getLevel());

        helper.assertBlockPresent(ModBlocks.PRECURSOR_GATEWAY.get(), inside);
        helper.assertBlockPresent(ModBlocks.PRECURSOR_GATEWAY.get(), inside.offset(1, 2, 0));
        helper.assertTrue(helper.getBlockState(inside).getValue(PrecursorGatewayBlock.AXIS) == Direction.Axis.X, "the opening faces the wrong way");
        helper.succeed();
    }

    /**
     * One missing block along an edge, not a corner: corners are allowed to be absent, as they are
     * on a nether portal, so leaving one out would prove nothing.
     */
    @GameTest(template = "basin")
    public static void aGapInTheEdgeStaysShut(GameTestHelper helper)
    {
        frame(helper, 2, 3, CORNER.offset(0, -1, 0));
        helper.assertTrue(GatewayShape.at(helper.getLevel(), helper.absolutePos(CORNER)).isEmpty(), "a frame with a hole in its floor was treated as finished");
        helper.succeed();
    }

    /**
     * The water bucket lights it, and is spent doing so.
     *
     * <p>
     * This posts the interaction the handler listens for rather than calling the handler, so the
     * wiring is under test as well as the rule: a listener registered on the wrong bus looks
     * exactly like a gateway that will not light.
     */
    @GameTest(template = "basin")
    public static void aBucketOfWaterLightsIt(GameTestHelper helper)
    {
        frame(helper, 2, 3, null);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));

        // Aimed at the frame below the opening, from above: the opening is the block the aim
        // steps into, which is how a player lights it.
        BlockPos floor = helper.absolutePos(CORNER.below());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false);
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, floor, hit));

        helper.assertBlockPresent(ModBlocks.PRECURSOR_GATEWAY.get(), CORNER);
        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET), "the water bucket was not spent on lighting the gateway");
        helper.succeed();
    }

    /**
     * Water running past a lit gateway leaves it whole. Vanilla lets water into any block an
     * entity can walk through, which is what used to eat holes in a large opening.
     */
    @GameTest(template = "basin")
    public static void waterDoesNotWashItOut(GameTestHelper helper)
    {
        frame(helper, 2, 3, null);
        GatewayShape.at(helper.getLevel(), helper.absolutePos(CORNER)).orElseThrow().light(helper.getLevel());
        helper.setBlock(CORNER.offset(0, 2, -1), Blocks.WATER);
        helper.runAfterDelay(30, () ->
        {
            for (int x = 0; x < 2; x++)
            {
                for (int y = 0; y < 3; y++)
                {
                    helper.assertBlockPresent(ModBlocks.PRECURSOR_GATEWAY.get(), CORNER.offset(x, y, 0));
                }
            }
            helper.succeed();
        });
    }

    /**
     * A gateway far above or below the arrival point is still found. The two ends of a pair stand
     * at ground height and at sea level, and a search that missed the other end built a new
     * gateway on every crossing.
     */
    @GameTest(template = "basin")
    public static void aGatewayFarBelowIsFound(GameTestHelper helper)
    {
        frame(helper, 2, 3, null);
        GatewayShape.at(helper.getLevel(), helper.absolutePos(CORNER)).orElseThrow().light(helper.getLevel());
        BlockPos above = helper.absolutePos(CORNER).above(100);
        Optional<BlockPos> found = PrecursorGatewayBlock.findGateway(helper.getLevel(), above);
        helper.assertTrue(found.isPresent(), "a lit gateway a hundred blocks down was not found");
        helper.assertTrue(found.get().equals(helper.absolutePos(CORNER)), "the arrival is not the bottom of the gateway: " + found.get());
        helper.succeed();
    }

    /** An opening narrower than the rule allows is not a gateway either. */
    @GameTest(template = "basin")
    public static void aSingleColumnIsTooNarrow(GameTestHelper helper)
    {
        frame(helper, 1, 3, null);
        helper.assertTrue(GatewayShape.at(helper.getLevel(), helper.absolutePos(CORNER)).isEmpty(), "a one-wide opening was treated as a gateway");
        helper.succeed();
    }
}
