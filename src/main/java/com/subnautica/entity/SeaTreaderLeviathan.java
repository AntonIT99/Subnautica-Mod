package com.subnautica.entity;

import com.subnautica.block.OutcropBlock;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Sea Treader Leviathan, which walks the seabed in herds and hunts nothing.
 *
 * <p>
 * The game has herds of them follow set paths through the Sea Treader's Path and along the edge
 * of the Grand Reef, pausing to graze. The game places thirty-four, and each is put where the game
 * has it; from there it strolls the floor round its home rather than following the game's route,
 * which is not in the data this mod reads. It walks as the crawlers do: on the ground, at walking
 * pace through water, sinking back to the floor if it leaves it.
 *
 * <p>
 * Twenty metres is an estimate of how tall it stands; the wiki gives no figure. The game's treader
 * turns up shale outcrops with its steps and harms a diver it treads on, and both are here. A
 * step in three brings up none to two lumps of shale within a couple of blocks of its feet, which
 * sink back after half a minute, because the game's "slowly sink back into the ground after a
 * short amount of time" - and because a herd that paved the Path with permanent shale would be a
 * quarry rather than an animal. It takes back only its own lumps, so a diver who builds where one
 * stood keeps what they built, and it holds at most six at a time. Its
 * It walks in herds, as the game's do, though not on the game's routes: see {@link SeaTreaderHerdGoal}.
 *
 * <p>
 * Its steps are heard from much further off than a crawler's: the pack recorded a near
 * and a far take for them, which is the only footstep here that has one.
 */
public class SeaTreaderLeviathan extends Leviathan
{
    private static final double METRES = 20.0D;
    /** How far from home it strolls, in blocks. */
    private static final int RANGE = 48;
    /** How much of its weight it sinks with, as {@link Crawler} does and for the same reason. */
    private static final double SINK = 0.5D;
    /** What a step may turn up, as the game's "0-3 Shale Outcrops" does. */
    private static final int SHALE_MOST = 2;
    /** How often a step turns anything up at all: one in this many. */
    private static final int SHALE_ODDS = 3;
    /** How long a lump stands before it sinks back, in ticks. */
    private static final int SHALE_STANDS = 600;
    /** How many of its own may stand at once, so that a herd does not pave the Path. */
    private static final int SHALE_AT_ONCE = 6;
    /** How far from its feet a lump may come up, in blocks. */
    private static final int SHALE_SPREAD = 2;
    /** What being trodden on costs, and how long before it can cost again. */
    private static final float TREAD = 6.0F;
    private static final int TREAD_PAUSE = 20;

    /** Where its own shale stands, and how long each lump has left. */
    private final Map<BlockPos, Integer> shale = new LinkedHashMap<>();
    private int treadPause;

    public SeaTreaderLeviathan(EntityType<? extends SeaTreaderLeviathan> type, Level level)
    {
        super(type, level, METRES);
        this.moveControl = new MoveControl(this);
        this.lookControl = new LookControl(this);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 500.0D).add(Attributes.MOVEMENT_SPEED, 0.25D).add(Attributes.STEP_HEIGHT, 2.0D).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // Company first, grazing second: a treader that has lost the herd closes the gap before
        // it goes back to wandering, which is what keeps a herd a herd.
        this.goalSelector.addGoal(2, new SeaTreaderHerdGoal(this, 0.9D));
        this.goalSelector.addGoal(3, new RandomStrollGoal(this, 0.8D));
    }

    @Override
    public void setHome(BlockPos home)
    {
        super.setHome(home);
        restrictTo(home, RANGE);
    }

    @Override
    protected PathNavigation createNavigation(Level level)
    {
        return new GroundPathNavigation(this, level);
    }

    @Override
    protected float biteDamage(LivingEntity target)
    {
        return 0.0F;
    }

    @Override
    public Vec3 getFluidFallingAdjustedMovement(double gravity, boolean falling, Vec3 movement)
    {
        return gravity == 0.0D ? movement : new Vec3(movement.x, movement.y - gravity * SINK, movement.z);
    }

    /** It breathes water and stands in it; a walker's air never runs down. */
    @Override
    protected void handleAirSupply(int airSupply)
    {
        setAirSupply(getMaxAirSupply());
    }

    /**
     * Its own step, heard across a reef.
     *
     * <p>
     * Not at vanilla's step volume, which the crawlers use and which carries about two blocks.
     * This one goes out per listener through {@link CreatureVoices}, so a diver near it hears the
     * near take and a diver across the Sea Treader's Path hears the far one - which is how the
     * game's herds announce themselves before they come over the ridge.
     */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state)
    {
        CreatureVoices.callOut(this, ModSounds.SEA_TREADER_STEP);
        if (!level().isClientSide())
        {
            tread();
            turnUpShale();
        }
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            return;
        }
        if (this.treadPause > 0)
        {
            this.treadPause--;
        }
        sinkShale();
    }

    /**
     * Hurts whatever it has put a foot on.
     *
     * <p>
     * A pause between treads, because a step is not rare and a diver caught under one should be
     * hurt rather than deleted. Other treaders are spared: a herd walks close together and the
     * game's do not trample each other.
     */
    public void tread()
    {
        if (this.treadPause > 0)
        {
            return;
        }
        AABB feet = new AABB(getX() - getBbWidth(), getY() - 0.5D, getZ() - getBbWidth(), getX() + getBbWidth(), getY() + 1.0D, getZ() + getBbWidth());
        for (LivingEntity underfoot : level().getEntitiesOfClass(LivingEntity.class, feet, victim -> victim != this && !(victim instanceof SeaTreaderLeviathan) && !victim.isSpectator()))
        {
            this.treadPause = TREAD_PAUSE;
            underfoot.hurt(damageSources().mobAttack(this), TREAD);
        }
    }

    /** Brings up what the step loosened, if anything. Public so a test can call the step's work. */
    public void turnUpShale()
    {
        if (this.random.nextInt(SHALE_ODDS) != 0 || this.shale.size() >= SHALE_AT_ONCE)
        {
            return;
        }
        int lumps = this.random.nextInt(SHALE_MOST + 1);
        for (int lump = 0; lump < lumps && this.shale.size() < SHALE_AT_ONCE; lump++)
        {
            BlockPos at = blockPosition().offset(this.random.nextInt(SHALE_SPREAD * 2 + 1) - SHALE_SPREAD, 0, this.random.nextInt(SHALE_SPREAD * 2 + 1) - SHALE_SPREAD);
            if (!this.shale.containsKey(at) && standsOn(at))
            {
                level().setBlockAndUpdate(at, ModBlocks.SHALE_OUTCROP.get().defaultBlockState().setValue(OutcropBlock.WATERLOGGED, level().getFluidState(at).isSource()));
                this.shale.put(at, SHALE_STANDS);
            }
        }
    }

    /** How many lumps of its own are standing. */
    public int shaleStanding()
    {
        return this.shale.size();
    }

    /** Whether a lump can come up here: something it can replace, over ground that will hold it. */
    private boolean standsOn(BlockPos at)
    {
        return level().getBlockState(at).canBeReplaced() && level().getBlockState(at.below()).isFaceSturdy(level(), at.below(), Direction.UP);
    }

    /**
     * Takes back the lumps whose time is up.
     *
     * <p>
     * Only the ones that are still its own shale: a diver who has mined one and built something
     * there keeps what they built, and a natural outcrop that happens to share the spot is never
     * in this list to begin with. What is left behind is the water that was there, not air.
     */
    private void sinkShale()
    {
        Iterator<Map.Entry<BlockPos, Integer>> lumps = this.shale.entrySet().iterator();
        while (lumps.hasNext())
        {
            Map.Entry<BlockPos, Integer> lump = lumps.next();
            int left = lump.getValue() - 1;
            if (left > 0)
            {
                lump.setValue(left);
                continue;
            }
            lumps.remove();
            BlockState standing = level().getBlockState(lump.getKey());
            if (standing.is(ModBlocks.SHALE_OUTCROP.get()))
            {
                level().setBlockAndUpdate(lump.getKey(), standing.getValue(OutcropBlock.WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        ListTag lumps = new ListTag();
        this.shale.forEach((at, left) ->
        {
            CompoundTag lump = new CompoundTag();
            lump.putLong("At", at.asLong());
            lump.putInt("Left", left);
            lumps.add(lump);
        });
        tag.put("Shale", lumps);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        this.shale.clear();
        for (Tag lump : tag.getList("Shale", Tag.TAG_COMPOUND))
        {
            CompoundTag one = (CompoundTag) lump;
            this.shale.put(BlockPos.of(one.getLong("At")), one.getInt("Left"));
        }
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return SeaTreaderLeviathanVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalSeaTreaderLeviathanModels(), this.random);
    }
}
