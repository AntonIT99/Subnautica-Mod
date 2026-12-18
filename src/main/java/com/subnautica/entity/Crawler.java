package com.subnautica.entity;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * A creature that walks the seabed rather than swimming above it: the cave crawler and the blood
 * crawler.
 *
 * <p>
 * The game says the cave crawler cannot swim and walks and jumps around underwater instead, that
 * both climb cave walls and ceilings, and that both live on land as readily as in the sea. So this
 * undoes what {@link Fauna} sets up for a fish: it walks with a ground navigator that can path up a
 * wall, it never drowns in air, and its own weight keeps it on the floor. A fish's controls are
 * swapped for the ordinary walking ones.
 *
 * <p>
 * Walking underwater at walking pace is vanilla's own {@code WATER_MOVEMENT_EFFICIENCY} attribute,
 * the one depth strider raises: at its full value a mob on the floor moves through water as it
 * would on land. Off the floor it still moves at half that, so a leap carries but does not fly.
 * Climbing is vanilla's too - {@code LivingEntity.travel} lifts anything that is against a wall
 * and {@link #onClimbable() on something climbable}, in water as on land - and {@code mcnautica}'s
 * floor crawler, which this follows in outline, climbs the same way.
 *
 * <p>
 * Both crawlers move in groups, as the game has them, and that is left to how they spawn: the game
 * describes packs that gather on carrion and defend it, not packs that hunt as one, so nothing is
 * shared between them as a biter pack shares its quarry.
 */
public abstract class Crawler extends Fauna
{
    /** How quickly a walk or a rest blends in, in ticks: longer than a fish's, since a crawler stops. */
    private static final int BLEND_TICKS = 8;
    private static final double ATTACK_SPEED = 1.2D;
    private static final double STROLL_SPEED = 0.8D;
    private static final float LOOK_RANGE = 8.0F;
    private static final int TARGET_INTERVAL = 10;
    /** {@code mcnautica}'s leap, which lands a crawler on a diver two to four blocks off. */
    private static final float LEAP_HEIGHT = 0.4F;
    /**
     * How much of its weight it sinks with in water. Vanilla lets a mob drift down at a sixteenth
     * of it, which suits a drowned zombie and leaves a crawler that leapt hanging in the water for
     * seconds; at half it is back on the floor within a second of a leap, as an animal that cannot
     * swim should be.
     */
    private static final double SINK = 0.5D;

    protected Crawler(EntityType<? extends WaterAnimal> type, Level level)
    {
        super(type, level);
        this.moveControl = new MoveControl(this);
        this.lookControl = new LookControl(this);
        // Underwater every block it walks through is water; at the default cost it would rather
        // stand still than path across its own home.
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    /**
     * The attributes every crawler has, with what tells one species from the other.
     *
     * @param knockback
     *            how hard a bite throws what it hits, which the game makes severe for the cave
     *            crawler
     */
    protected static AttributeSupplier.Builder crawlerAttributes(double health, double speed, double damage, double knockback)
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.ATTACK_KNOCKBACK, knockback)
            .add(Attributes.FOLLOW_RANGE, 24.0D).add(Attributes.STEP_HEIGHT, 1.0D).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0D);
    }

    /**
     * Where a crawler may appear: in water, standing on something. A crawler that spawned in open
     * water would sink to the floor in its own time, but it would spend that time as a creature
     * falling through the sea, which is not what the game shows of it.
     */
    @SuppressWarnings("java:S1172") // type and random are unused; the shape is NeoForge's SpawnPredicate.
    public static boolean canSpawnOnFloor(EntityType<? extends Crawler> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random)
    {
        if (reason == MobSpawnType.NATURAL && !FeatureSettings.isEnabled(Feature.NATURAL_SPAWNS, level.getLevel()))
        {
            return false;
        }
        BlockPos below = pos.below();
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** {@link #canSpawnOnFloor} with {@link Fauna#spawnRule}'s crowd limit. */
    public static <T extends Crawler> SpawnPlacements.SpawnPredicate<T> floorRule(int crowd)
    {
        return (type, level, reason, pos, random) -> canSpawnOnFloor(type, level, reason, pos, random) && !crowded(type, level, reason, pos, crowd);
    }

    /** How far away it notices a diver, in blocks. */
    protected abstract double sightRange();

    /**
     * Whether it leaps at what it attacks.
     *
     * <p>
     * Asked while the constructor runs {@code registerGoals}, before a subclass's fields exist, so
     * an implementation returns a constant.
     */
    protected abstract boolean leaps();

    /**
     * The scuttle this one makes on the floor.
     *
     * <p>
     * Both crawlers use the same four takes, so this exists to name the event rather than to let
     * them differ: a species has its own event so that every event in {@code sounds.json} is
     * named after a creature that exists, which is what the names test checks.
     */
    protected abstract Holder<SoundEvent> stepSound();

    /**
     * Its own step rather than the floor's.
     *
     * <p>
     * At vanilla's step volume, which reaches about two blocks - these are quiet, and a reef with
     * ten crawlers on it would be unbearable otherwise.
     */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state)
    {
        playSound(stepSound().value(), 0.15F, 1.0F);
    }

    @Override
    protected void registerGoals()
    {
        if (leaps())
        {
            this.goalSelector.addGoal(1, new LeapAtTargetGoal(this, LEAP_HEIGHT));
        }
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, ATTACK_SPEED, true));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, STROLL_SPEED));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, LOOK_RANGE));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, TARGET_INTERVAL, true, false, this::inSight));
    }

    private boolean inSight(LivingEntity target)
    {
        return distanceTo(target) <= sightRange();
    }

    @Override
    protected PathNavigation createNavigation(Level level)
    {
        return new WallClimberNavigation(this, level);
    }

    /**
     * Against a wall, it climbs it. A spider syncs this so the client agrees; a crawler's movement
     * is only ever worked out on the server, which is the side that asks.
     */
    @Override
    public boolean onClimbable()
    {
        return this.horizontalCollision;
    }

    @Override
    public Vec3 getFluidFallingAdjustedMovement(double gravity, boolean falling, Vec3 movement)
    {
        if (gravity == 0.0D)
        {
            return movement;
        }
        return new Vec3(movement.x, movement.y - gravity * SINK, movement.z);
    }

    /** It breathes air and water alike, so neither runs its air down. */
    @Override
    protected void handleAirSupply(int airSupply)
    {
        setAirSupply(getMaxAirSupply());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new AnimationController<>(this, "walk", BLEND_TICKS, state ->
        {
            if (state.isMoving())
            {
                return state.setAndContinue(swimAnimation());
            }
            RawAnimation idle = variant() instanceof Walking walking ? walking.idle() : null;
            return idle != null ? state.setAndContinue(idle) : PlayState.STOP;
        }));
    }
}
