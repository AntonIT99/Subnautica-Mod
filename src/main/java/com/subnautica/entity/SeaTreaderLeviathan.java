package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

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
 * turns up shale outcrops with its steps and harms a diver it treads on; neither is built. Its
 * steps are heard, though, and from much further off than a crawler's: the pack recorded a near
 * and a far take for them, which is the only footstep here that has one.
 */
public class SeaTreaderLeviathan extends Leviathan
{
    private static final double METRES = 20.0D;
    /** How far from home it strolls, in blocks. */
    private static final int RANGE = 48;
    /** How much of its weight it sinks with, as {@link Crawler} does and for the same reason. */
    private static final double SINK = 0.5D;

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
