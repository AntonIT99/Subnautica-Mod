package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.FaunaVariant;
import com.subnautica.entity.GhostLeviathan;
import com.subnautica.entity.GhostLeviathanVariant;
import com.subnautica.entity.LavaSpit;
import com.subnautica.entity.Leviathan;
import com.subnautica.entity.ReaperLeviathan;
import com.subnautica.entity.ReaperLeviathanVariant;
import com.subnautica.entity.ReefbackLeviathan;
import com.subnautica.entity.SeaDragonLeviathan;
import com.subnautica.entity.SeaTreaderHerdGoal;
import com.subnautica.entity.SeaTreaderLeviathan;
import com.subnautica.entity.Trail;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModEntities;
import com.subnautica.world.crater.LeviathanPlacements;
import com.subnautica.world.crater.LeviathanPlacements.Placement;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The leviathans, checked on the server: where the game puts them, how their bodies are laid out,
 * and what each does to something in its reach.
 *
 * <p>
 * Every one here is shrunk to a quarter, as {@code docs/porting-creatures.md} says to for an animal
 * longer than the arena, and stood still with its AI off: what is tested is the arithmetic of a
 * body and a bite, which is the same at any size. An iron golem stands in for a diver, since a
 * game test has no player to give one, and it has the hundred health to take a bite and show it.
 * What a leviathan looks like is not tested here and cannot be: that is a look in a client.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LeviathanTests
{
    private static final float QUARTER = 0.25F;
    private static final double CLOSE_ENOUGH = 0.01D;

    private LeviathanTests()
    {}

    /** The game places 121 leviathans, and every one of them is an animal this mod has. */
    @GameTest(template = "empty")
    public static void everyPlacementIsALeviathanOfOurs(GameTestHelper helper)
    {
        Map<String, Integer> count = new HashMap<>();
        for (Placement placement : LeviathanPlacements.all())
        {
            count.merge(placement.species(), 1, Integer::sum);
            String id = placement.species().replace("_juvenile", "").replace("_baby", "");
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(Subnautica.id(id));
            helper.assertTrue(type.create(helper.getLevel()) instanceof Leviathan, placement.species() + " is placed and is not a leviathan of ours");
        }
        helper.assertValueEqual(count.get("reaper_leviathan"), 25, "Reaper Leviathans placed");
        helper.assertValueEqual(count.get("ghost_leviathan"), 3, "grown Ghost Leviathans placed");
        helper.assertValueEqual(count.get("ghost_leviathan_juvenile"), 3, "juvenile Ghost Leviathans placed");
        helper.assertValueEqual(count.get("sea_dragon_leviathan"), 3, "Sea Dragon Leviathans placed");
        helper.assertValueEqual(count.get("sea_treader_leviathan"), 34, "Sea Treader Leviathans placed");
        helper.assertValueEqual(count.get("reefback_leviathan"), 30, "grown Reefback Leviathans placed");
        helper.assertValueEqual(count.get("reefback_leviathan_baby"), 23, "young Reefback Leviathans placed");
        helper.succeed();
    }

    /**
     * A placement is in the game's coordinates turned into ours, and each copy of the map has its
     * own: the same animal 4 096 blocks on is another animal, with another key.
     */
    @GameTest(template = "empty")
    public static void aPlacementRepeatsWithTheMap(GameTestHelper helper)
    {
        Placement first = LeviathanPlacements.all().get(0);
        BlockPos here = first.in(0, 0);
        BlockPos next = first.in(1, -1);
        helper.assertValueEqual(next.getX() - here.getX(), 4096, "a copy east");
        helper.assertValueEqual(next.getZ() - here.getZ(), -4096, "a copy north");
        helper.assertTrue(first.key(0, 0) != first.key(1, -1), "two copies of one placement share a key, so one would never be put down");
        helper.assertValueEqual(LeviathanPlacements.copyOf(here.getX()), 0, "the copy a placement of the first map is in");
        helper.assertValueEqual(LeviathanPlacements.copyOf(2048), 1, "the copy just past the first map's edge");
        helper.succeed();
    }

    /** The body is a row of parts along the heading, as long as the animal, and a blow to one is a blow to it. */
    @GameTest(template = "empty")
    public static void aLeviathansBodyIsAsLongAsItIs(GameTestHelper helper)
    {
        ReaperLeviathan reaper = still(helper, ModEntities.REAPER_LEVIATHAN, new Vec3(4.5, 3.0, 4.5));
        reaper.tick();
        PartEntity<?>[] parts = reaper.getParts();
        helper.assertTrue(reaper.isMultipartEntity() && parts.length >= 2, "a Reaper Leviathan is one box");
        double spanned = parts[0].position().distanceTo(parts[parts.length - 1].position());
        double expected = reaper.length() * (parts.length - 1) / parts.length;
        helper.assertTrue(Math.abs(spanned - expected) < CLOSE_ENOUGH, "its parts span " + spanned + " blocks of a body " + reaper.length() + " long");
        helper.assertTrue(Math.abs(reaper.length() - 55.0 * QUARTER) < CLOSE_ENOUGH, "a Reaper Leviathan at a quarter is " + reaper.length() + " blocks long");

        float before = reaper.getHealth();
        parts[0].hurt(helper.getLevel().damageSources().generic(), 5.0F);
        helper.assertTrue(reaper.getHealth() < before, "a blow to its tail did nothing to it");
        helper.succeed();
    }

    /** A Reaper bites what is at its mouth for the game's eighty of a hundred, and not what is at its middle. */
    @GameTest(template = "empty")
    public static void aReaperBitesWithItsHead(GameTestHelper helper)
    {
        ReaperLeviathan reaper = still(helper, ModEntities.REAPER_LEVIATHAN, new Vec3(4.5, 3.0, 1.5));
        IronGolem atMouth = golemAt(helper, reaper.head());
        helper.assertTrue(reaper.reaches(atMouth), "what is at a Reaper's mouth is out of its reach");

        IronGolem astern = golemAt(helper, reaper.position().subtract(reaper.heading().scale(reaper.length() / 2.0)));
        helper.assertFalse(reaper.reaches(astern), "a Reaper bites with its tail");

        float before = atMouth.getHealth();
        helper.assertTrue(reaper.strike(atMouth), "the bite did not land");
        helper.assertValueEqual(before - atMouth.getHealth(), 16.0F, "what a Reaper's bite takes");
        helper.succeed();
    }

    /** A juvenile Ghost is the game's 67 metres of a grown one's 107, and bites for 55 of a hundred rather than 84. */
    @GameTest(template = "empty")
    public static void aJuvenileGhostIsSmallerAndBitesLess(GameTestHelper helper)
    {
        GhostLeviathan grown = still(helper, ModEntities.GHOST_LEVIATHAN, new Vec3(2.5, 3.0, 1.5));
        GhostLeviathan juvenile = still(helper, ModEntities.GHOST_LEVIATHAN, new Vec3(6.5, 3.0, 1.5));
        // Measured at full size: a creature has a smallest size, and a quarter is it.
        grown.setSize(1.0F);
        juvenile.setSize(1.0F);
        juvenile.setJuvenile();
        helper.assertTrue(Math.abs(juvenile.length() / grown.length() - 67.0 / 107.0) < CLOSE_ENOUGH, "a juvenile is " + juvenile.length() + " to a grown one's " + grown.length());
        grown.setSize(QUARTER);
        juvenile.setSize(QUARTER);

        IronGolem bitten = golemAt(helper, grown.head());
        float before = bitten.getHealth();
        grown.strike(bitten);
        helper.assertValueEqual(before - bitten.getHealth(), 17.0F, "what a grown Ghost's bite takes");

        IronGolem nipped = golemAt(helper, juvenile.head());
        before = nipped.getHealth();
        juvenile.strike(nipped);
        helper.assertValueEqual(before - nipped.getHealth(), 11.0F, "what a juvenile Ghost's bite takes");
        helper.assertTrue(juvenile.isJuvenile() && !grown.isJuvenile(), "the wrong one is the juvenile");
        helper.succeed();
    }

    /** A Sea Dragon swallows what is at its mouth and swats what is beside it; the two are different places. */
    @GameTest(template = "empty")
    public static void aSeaDragonSwallowsAtItsMouthAndSwatsAtItsFlank(GameTestHelper helper)
    {
        SeaDragonLeviathan dragon = still(helper, ModEntities.SEA_DRAGON_LEVIATHAN, new Vec3(4.5, 3.0, 1.5));
        IronGolem beside = golemAt(helper, dragon.position().add(3.0, 1.0, 0.0));
        helper.assertTrue(dragon.isBesideBody(beside), "something against a Sea Dragon's flank is not beside it");
        float before = beside.getHealth();
        dragon.swat(beside);
        helper.assertValueEqual(before - beside.getHealth(), 8.0F, "what a Sea Dragon's swat takes");

        IronGolem atMouth = golemAt(helper, dragon.head());
        helper.assertFalse(dragon.isBesideBody(atMouth), "what is in a Sea Dragon's mouth is also swatted");
        dragon.strike(atMouth);
        helper.assertFalse(atMouth.isAlive(), "something lived through being swallowed by a Sea Dragon");
        helper.succeed();
    }

    /**
     * A mouth attack is measured from the mouth.
     *
     * <p>
     * The point of {@code fromMouth}: on an animal this long the middle of the body and the teeth
     * are nowhere near each other, so something beside its ribs is far from being in front of it.
     * Measuring a thrown fireball by {@code distanceTo} would have it spat backwards over its own
     * shoulder at a diver it cannot see.
     */
    @GameTest(template = "empty")
    public static void aSeaDragonAimsFromItsMouthAndNotItsMiddle(GameTestHelper helper)
    {
        SeaDragonLeviathan dragon = still(helper, ModEntities.SEA_DRAGON_LEVIATHAN, new Vec3(4.5, 3.0, 1.5));
        IronGolem beside = golemAt(helper, dragon.position().add(2.0, 1.0, 0.0));

        double fromMiddle = dragon.distanceTo(beside);
        double fromMouth = dragon.fromMouth(beside);
        helper.assertTrue(fromMouth > fromMiddle + dragon.length() / 4.0, "a Sea Dragon's mouth is no further from its flank than its middle is: " + fromMouth + " against " + fromMiddle);

        IronGolem ahead = golemAt(helper, dragon.head());
        helper.assertTrue(dragon.fromMouth(ahead) < 1.0, "something at the mouth is not at the mouth");
        helper.succeed();
    }

    /**
     * The Fire Breath is many small ones and then it stops.
     *
     * <p>
     * The breath is started by hand, as the swat and the swallow are in the test above, because
     * the deciding in {@code tick} asks for line of sight and a mob with its AI off never has
     * any: {@code Sensing} is refreshed from the AI step a game test skips. What is checked is
     * what the attack does once it starts - that it is a barrage and not one rock, and that it
     * ends on its own. The fireballs do not travel here, since only the level ticks them, so they
     * are all still at the mouth at the end and are cleared away afterwards.
     */
    @GameTest(template = "empty")
    public static void aSeaDragonsBreathIsABurstAndThenStops(GameTestHelper helper)
    {
        SeaDragonLeviathan dragon = still(helper, ModEntities.SEA_DRAGON_LEVIATHAN, new Vec3(2.5, 3.0, 1.5));
        IronGolem diver = golemAt(helper, dragon.head().add(dragon.heading().scale(6.0)));
        helper.assertFalse(dragon.reaches(diver), "the stand-in is close enough to be swallowed, so it would never be breathed at");

        dragon.setTarget(diver);
        dragon.openWide();
        helper.assertTrue(dragon.isBreathing(), "a Sea Dragon that has opened its mouth wide is not breathing");
        for (int tick = 0; tick < 70; tick++)
        {
            dragon.tick();
        }

        List<Entity> fireballs = helper.getLevel().getEntities(dragon, dragon.getBoundingBox().inflate(64.0), entity -> entity instanceof LavaSpit);
        helper.assertTrue(fireballs.size() >= 5, "a Sea Dragon's breath threw " + fireballs.size() + " fireballs, which is not a barrage");
        helper.assertFalse(dragon.isBreathing(), "a Sea Dragon is still breathing fire after the breath should have ended");
        fireballs.forEach(Entity::discard);
        helper.succeed();
    }

    /** What a Sea Treader puts its foot on is hurt, and not again on the very next step. */
    @GameTest(template = "empty")
    public static void aSeaTreaderTreadsOnWhatIsUnderIt(GameTestHelper helper)
    {
        SeaTreaderLeviathan treader = still(helper, ModEntities.SEA_TREADER_LEVIATHAN, new Vec3(2.5, 3.0, 1.5));
        IronGolem underfoot = golemAt(helper, treader.position().add(0.0, 0.5, 0.0));

        float before = underfoot.getHealth();
        treader.tread();
        helper.assertTrue(underfoot.getHealth() < before, "a Sea Treader trod on something and it was unharmed");

        float trodden = underfoot.getHealth();
        treader.tread();
        helper.assertValueEqual(underfoot.getHealth(), trodden, "what a second tread in the same moment takes");
        helper.succeed();
    }

    /**
     * A Sea Treader's shale comes up, stands, and sinks back leaving water.
     *
     * <p>
     * The floor is laid by hand beside the arena, because a lump needs ground under it and these
     * leviathans stand outside their own three-block arena; it is taken up again at the end. The
     * steps are called directly rather than walked, for the reason the Sea Dragon's breath is.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aSeaTreadersShaleSinksBackAgain(GameTestHelper helper)
    {
        SeaTreaderLeviathan treader = still(helper, ModEntities.SEA_TREADER_LEVIATHAN, new Vec3(2.5, 4.0, 1.5));
        BlockPos stood = treader.blockPosition();
        List<BlockPos> floor = new ArrayList<>();
        for (int x = -3; x <= 3; x++)
        {
            for (int z = -3; z <= 3; z++)
            {
                BlockPos under = stood.offset(x, -1, z);
                floor.add(under);
                helper.getLevel().setBlockAndUpdate(under, Blocks.STONE.defaultBlockState());
                helper.getLevel().setBlockAndUpdate(under.above(), Blocks.WATER.defaultBlockState());
            }
        }

        for (int step = 0; step < 60 && treader.shaleStanding() == 0; step++)
        {
            treader.turnUpShale();
        }
        int standing = treader.shaleStanding();
        helper.assertTrue(standing > 0, "sixty steps of a Sea Treader turned up no shale at all");
        helper.assertTrue(standing <= 6, "a Sea Treader is holding " + standing + " lumps of shale, which is over its own limit");

        BlockPos lump = floor.stream().map(BlockPos::above).filter(at -> helper.getLevel().getBlockState(at).is(ModBlocks.SHALE_OUTCROP.get())).findFirst()
            .orElseThrow(() -> new GameTestAssertException("a Sea Treader counts shale it has not placed"));

        for (int tick = 0; tick < 620; tick++)
        {
            treader.tick();
        }
        helper.assertValueEqual(treader.shaleStanding(), 0, "the lumps a Sea Treader still holds after they should have sunk");
        helper.assertTrue(helper.getLevel().getBlockState(lump).is(Blocks.WATER),
            "a Sea Treader's shale sank and left " + helper.getLevel().getBlockState(lump) + " rather than the water it displaced");

        floor.forEach(at -> helper.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
        floor.forEach(at -> helper.getLevel().setBlockAndUpdate(at.above(), Blocks.AIR.defaultBlockState()));
        helper.succeed();
    }

    /**
     * A herd has exactly one animal at its head, and closes up only when it is spread out.
     *
     * <p>
     * The rule tested rather than the walking, since a creature with its AI off never runs a
     * goal: each treader follows the nearest one with a lower id, so the first of them follows
     * nobody and cannot be caught in two animals walking at each other for ever.
     */
    @GameTest(template = "empty")
    public static void aSeaTreaderHerdHasOneAtItsHead(GameTestHelper helper)
    {
        SeaTreaderLeviathan first = still(helper, ModEntities.SEA_TREADER_LEVIATHAN, new Vec3(1.5, 3.0, 1.5));
        SeaTreaderLeviathan second = still(helper, ModEntities.SEA_TREADER_LEVIATHAN, new Vec3(1.5, 3.0, 1.5));
        Vec3 away = first.position().add(30.0, 0.0, 0.0);
        second.moveTo(away.x, away.y, away.z, 0.0F, 0.0F);

        helper.assertTrue(new SeaTreaderHerdGoal(second, 0.9D).canUse(), "a Sea Treader thirty blocks from the herd is not closing up");
        helper.assertFalse(new SeaTreaderHerdGoal(first, 0.9D).canUse(), "the treader at the head of the herd is following one behind it, which is how a herd walks on the spot");

        Vec3 beside = first.position().add(10.0, 0.0, 0.0);
        second.moveTo(beside.x, beside.y, beside.z, 0.0F, 0.0F);
        helper.assertFalse(new SeaTreaderHerdGoal(second, 0.9D).canUse(), "a Sea Treader already with the herd is still walking towards it");
        helper.succeed();
    }

    /** A young Reefback is a quarter of a grown one, and a Reefback's mouth harms nothing. */
    @GameTest(template = "empty")
    public static void aReefbackHarmsNothing(GameTestHelper helper)
    {
        ReefbackLeviathan grown = still(helper, ModEntities.REEFBACK_LEVIATHAN, new Vec3(2.5, 3.0, 1.5));
        ReefbackLeviathan young = still(helper, ModEntities.REEFBACK_LEVIATHAN, new Vec3(6.5, 3.0, 1.5));
        grown.setSize(1.0F);
        young.setYoung();
        helper.assertTrue(Math.abs(young.length() / grown.length() - 0.25) < CLOSE_ENOUGH, "a young Reefback is " + young.length() + " to a grown one's " + grown.length());

        IronGolem nearby = golemAt(helper, young.head());
        float before = nearby.getHealth();
        young.strike(nearby);
        helper.assertValueEqual(nearby.getHealth(), before, "the health of something a Reefback bumped");
        helper.succeed();
    }

    /**
     * A variant is only as good as its files. Until a leviathan's model has been imported it is
     * not put down in the world, and this is the question the spawner asks.
     */
    @GameTest(template = "empty")
    public static void aVariantKnowsWhetherItsModelIsThere(GameTestHelper helper)
    {
        helper.assertTrue(Leviathan.isImported(com.subnautica.entity.BonesharkVariant.FLOW), "the boneshark's model, which is in the mod, reads as missing");
        helper.assertFalse(Leviathan.isImported(null), "no variant at all reads as imported");
        helper.succeed();
    }

    /**
     * Ember draws its Reaper and its Ghost as a head with segments behind, and the numbers that lay
     * them out have to add up to the animal: six segments and fourteen, the head and its row inside
     * the species' length, and a skin named for every segment.
     */
    @GameTest(template = "empty")
    public static void emberDrawsTheReaperAndTheGhostInPieces(GameTestHelper helper)
    {
        Trail reaper = ReaperLeviathanVariant.EMBER.trail();
        Trail ghost = GhostLeviathanVariant.EMBER.trail();
        helper.assertTrue(reaper != null && ghost != null, "Ember's Reaper or Ghost has lost its segments");
        helper.assertValueEqual(reaper.segments(), 6, "the segments behind Ember's Reaper");
        helper.assertValueEqual(ghost.segments(), 14, "the segments behind Ember's Ghost");
        helper.assertTrue(reaper.reach() > 40.0F && reaper.reach() < 55.0F, "Ember's Reaper reaches " + reaper.reach() + " blocks from nose to last segment, of 55");
        helper.assertTrue(ghost.reach() > 80.0F && ghost.reach() < 107.0F, "Ember's Ghost reaches " + ghost.reach() + " blocks from nose to last segment, of 107");
        helper.assertValueEqual(reaper.skin(0), "reaper_leviathan_ember_segment_1", "the skin of the segment behind a Reaper's head");
        helper.assertValueEqual(ghost.skin(13), "ghost_leviathan_ember_segment_7", "the skin of a Ghost's last segment");
        helper.assertTrue(ReaperLeviathanVariant.FLOW.trail() == null, "a variant drawn whole has segments");
        helper.succeed();
    }

    /**
     * A body drawn as a head with segments follows the head round a turn: every part keeps its
     * distance from the one ahead, and after a quarter turn the tail is no longer straight behind
     * the nose. One drawn as a single model stays a straight line, so its boxes match its drawing.
     */
    @GameTest(template = "empty")
    public static void aTrailedBodyBendsAndAWholeOneDoesNot(GameTestHelper helper)
    {
        ReaperLeviathan trailed = still(helper, ModEntities.REAPER_LEVIATHAN, new Vec3(4.5, 3.0, 4.5));
        wear(trailed, ReaperLeviathanVariant.EMBER.ordinal());
        ReaperLeviathan whole = still(helper, ModEntities.REAPER_LEVIATHAN, new Vec3(4.5, 5.0, 4.5));
        wear(whole, ReaperLeviathanVariant.FLOW.ordinal());
        helper.assertTrue(trailed.isTrailed() && !whole.isTrailed(), "the wrong Reaper is the one in pieces");
        for (ReaperLeviathan reaper : new ReaperLeviathan[]{trailed, whole})
        {
            reaper.tick();
            reaper.setYRot(90.0F);
            reaper.tick();
        }

        PartEntity<?>[] parts = trailed.getParts();
        double link = trailed.length() / parts.length;
        for (int index = 1; index < parts.length; index++)
        {
            double apart = parts[index].position().distanceTo(parts[index - 1].position());
            helper.assertTrue(Math.abs(apart - link) < CLOSE_ENOUGH, "part " + index + " of a trailed body is " + apart + " from the one ahead, not " + link);
        }
        helper.assertTrue(offLine(trailed) > 1.0, "a trailed body swung round behind its head like a plank");
        helper.assertTrue(offLine(whole) < CLOSE_ENOUGH, "a body drawn as one model bent, " + offLine(whole) + " blocks off its own line");

        Vec3 nose = trailed.bodyPoint(0.0, 1.0F);
        helper.assertTrue(nose.distanceTo(parts[0].position()) < link, "the body's line does not start at its nose");
        helper.succeed();
    }

    /** Ember's Ghost is roused for as long as it has something to hunt, and its Reaper shows a roar. */
    @GameTest(template = "empty")
    public static void aLeviathanShowsWhatItIsDoing(GameTestHelper helper)
    {
        ReaperLeviathan reaper = still(helper, ModEntities.REAPER_LEVIATHAN, new Vec3(4.5, 3.0, 1.5));
        helper.assertFalse(reaper.isRoused() || reaper.isRoaring(), "a Reaper at rest is shown hunting or roaring");
        reaper.showRoar();
        helper.assertTrue(reaper.isRoaring(), "a Reaper told to roar does not show it");

        IronGolem prey = golemAt(helper, reaper.head());
        reaper.setTarget(prey);
        reaper.tick();
        helper.assertTrue(reaper.isRoused(), "a Reaper with something to hunt is not roused");
        reaper.setTarget(null);
        reaper.tick();
        helper.assertFalse(reaper.isRoused(), "a Reaper with nothing to hunt stays roused");

        helper.assertTrue(GhostLeviathanVariant.EMBER.roused() != null && GhostLeviathanVariant.EMBER.strike() == null, "Ember's Ghost has a bite and no hunting loop; its head has the loop");
        helper.assertTrue(ReaperLeviathanVariant.EMBER.roar() != null, "Ember's Reaper has lost its roar");
        helper.assertValueEqual(GhostLeviathanVariant.EMBER.finish(), FaunaVariant.Finish.GHOSTLY, "how Ember's Ghost is finished");
        helper.assertValueEqual(GhostLeviathanVariant.FLOW.finish(), FaunaVariant.Finish.SOLID, "how Flow's Ghost is finished");
        helper.succeed();
    }

    /**
     * A Reaper seizes what its bite would kill: the prey rides at its jaws and cannot get off, is
     * held for the game's second and the pull, and dies. What a bite would not kill is only bitten.
     */
    @GameTest(template = "empty")
    public static void aReaperSeizesWhatItsBiteWouldKill(GameTestHelper helper)
    {
        ReaperLeviathan reaper = still(helper, ModEntities.REAPER_LEVIATHAN, new Vec3(4.5, 3.0, 1.5));
        IronGolem hale = golemAt(helper, reaper.head());
        reaper.strike(hale);
        helper.assertFalse(reaper.isHolding() || hale.isPassenger(), "a Reaper seized something its bite would not kill");

        IronGolem spent = golemAt(helper, reaper.head());
        spent.setHealth(10.0F);
        helper.assertTrue(reaper.wouldKill(spent), "ten health outlasts a bite of sixteen");
        reaper.strike(spent);
        helper.assertTrue(reaper.isHolding() && spent.getVehicle() == reaper, "a Reaper bit what it should have seized");
        helper.assertValueEqual(spent.getHealth(), 10.0F, "the health of something only just seized");

        spent.stopRiding();
        helper.assertTrue(spent.getVehicle() == reaper, "something got out of a Reaper's jaws by asking");

        for (int tick = 0; tick < 45 && spent.isAlive(); tick++)
        {
            reaper.tick();
            helper.assertTrue(tick >= 38 || spent.isAlive(), "a Reaper killed what it held after " + tick + " ticks, without the pause");
        }
        helper.assertFalse(spent.isAlive(), "something lived through a Reaper's jaws");
        helper.assertFalse(reaper.isHolding(), "a Reaper still holds what it has killed");
        helper.succeed();
    }

    /** A segment of a body that dives points down: the body's direction is one in three dimensions. */
    @GameTest(template = "empty")
    public static void aTrailedBodyPointsDownADive(GameTestHelper helper)
    {
        ReaperLeviathan reaper = still(helper, ModEntities.REAPER_LEVIATHAN, new Vec3(4.5, 30.0, 4.5));
        wear(reaper, ReaperLeviathanVariant.EMBER.ordinal());
        reaper.tick();
        helper.assertTrue(Math.abs(reaper.bodyDirection(20.0, 1.0F).y) < CLOSE_ENOUGH, "a level body points up or down");
        for (int tick = 0; tick < 12; tick++)
        {
            reaper.setPos(reaper.getX(), reaper.getY() - 2.0, reaper.getZ());
            reaper.tick();
        }
        double down = reaper.bodyDirection(20.0, 1.0F).y;
        helper.assertTrue(down < -0.3, "twenty blocks behind the nose of a diving body it points " + down + ", not down");
        helper.succeed();
    }

    /** How far a body's last part lies from the straight line behind its nose on its heading. */
    private static double offLine(Leviathan leviathan)
    {
        PartEntity<?>[] parts = leviathan.getParts();
        Vec3 nose = parts[0].position();
        Vec3 tail = parts[parts.length - 1].position();
        Vec3 straight = nose.subtract(leviathan.heading().scale(nose.distanceTo(tail)));
        return straight.distanceTo(tail);
    }

    /** Gives a creature a variant, the way a spawn egg does: through what it saves. */
    private static void wear(Leviathan leviathan, int variant)
    {
        CompoundTag tag = new CompoundTag();
        leviathan.addAdditionalSaveData(tag);
        tag.putInt("Variant", variant);
        leviathan.readAdditionalSaveData(tag);
    }

    /** A leviathan at a quarter of its size, heading south, standing where it is put. */
    private static <T extends Leviathan> T still(GameTestHelper helper, Supplier<EntityType<T>> type, Vec3 at)
    {
        T leviathan = type.get().create(helper.getLevel());
        Vec3 absolute = helper.absoluteVec(at);
        leviathan.moveTo(absolute.x, absolute.y, absolute.z, 0.0F, 0.0F);
        leviathan.setNoAi(true);
        leviathan.setNoGravity(true);
        leviathan.setSize(QUARTER);
        helper.getLevel().addFreshEntity(leviathan);
        return leviathan;
    }

    /** An iron golem with its middle at a point, standing still. */
    private static IronGolem golemAt(GameTestHelper helper, Vec3 middle)
    {
        IronGolem golem = EntityType.IRON_GOLEM.create(helper.getLevel());
        golem.moveTo(middle.x, middle.y - golem.getBbHeight() / 2.0, middle.z, 0.0F, 0.0F);
        golem.setNoAi(true);
        golem.setNoGravity(true);
        helper.getLevel().addFreshEntity(golem);
        return golem;
    }
}
