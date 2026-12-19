package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Sea Dragon Leviathan of the lava zones, the largest thing in the Crater that hunts.
 *
 * <p>
 * The game gives it three attacks, and they are told apart by where the diver is. In its mouth, a
 * diver is swallowed, "killing them instantly"; beside its body, swatted by an arm for forty of a
 * hundred; further off, it "will open its mouth wide and fire a molten rock". So the bite here
 * kills outright, a diver within reach of its flank who is not at its mouth is swatted for eight
 * and thrown, and one between sixteen and fifty-six blocks of its mouth in plain sight has a rock
 * spat at them every eight seconds. Both throws are measured from the mouth they come out of and
 * not from the middle of the body, which on an animal this long is fifty-four blocks behind it. The rock is the lava lizard's, which is already a cooled lump that
 * lights nothing; the game's does 12 to 72, and eight of twenty sits in the middle of that.
 *
 * <p>
 * The fourth is the Fire Breath, which the game describes as "a barrage of small fireballs
 * covering a wide area" and "a sustained barrage" that "can deal lots of damage in a short time",
 * after which "it will often swat the vehicle soon after". So it is the close answer where the
 * rock is the far one: inside twenty-four blocks of its mouth and not already at it, it breathes for
 * three seconds, a fireball every fifth tick, each thrown wide of the last. Any one of them is
 * two of twenty and most of them miss; standing in all of it is what hurts. It ends with its arm
 * free to swing, because the game's follows the breath with a swat.
 *
 * <p>
 * Fire does nothing to it, which is set on its type.
 */
public class SeaDragonLeviathan extends Leviathan
{
    private static final double METRES = 112.0D;
    private static final float BITE = 1000.0F;
    private static final float SWAT = 8.0F;
    private static final float ROCK = 8.0F;
    private static final double SIGHT = 72.0D;
    private static final double SWAT_REACH = 12.0D;
    private static final int SWAT_PAUSE = 40;
    private static final double ROCK_NEAREST = 16.0D;
    private static final double ROCK_FURTHEST = 56.0D;
    private static final int ROCK_PAUSE = 160;
    /** One fireball of the breath, against the single rock's eight. */
    private static final float FIREBALL = 2.0F;
    /** Named for fire, not for air: BREATH_TICKS elsewhere is how long a diver can hold theirs. */
    private static final double FIRE_REACH = 24.0D;
    private static final int FIRE_TICKS = 60;
    private static final int FIRE_EVERY = 5;
    /** How wide of the aim a fireball may go, as a share of its speed. */
    private static final double FIRE_SPREAD = 0.22D;
    private static final int FIRE_PAUSE = 400;

    private int swatPause;
    private int rockPause = ROCK_PAUSE / 2;
    private int breathPause = FIRE_PAUSE / 2;
    private int breathing;

    public SeaDragonLeviathan(EntityType<? extends SeaDragonLeviathan> type, Level level)
    {
        super(type, level, METRES);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 833.0D).add(Attributes.MOVEMENT_SPEED, 1.2D).add(Attributes.ATTACK_DAMAGE, SWAT).add(Attributes.FOLLOW_RANGE, 90.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new LeviathanHuntGoal(this, 120, 34.0D, 1.5D, 80));
        this.goalSelector.addGoal(3, new LeviathanPatrolGoal(this, 60.0D, 20.0D, 0.6D));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 20, false, false, target -> distanceTo(target) <= SIGHT));
    }

    @Override
    protected float biteDamage(LivingEntity target)
    {
        return BITE;
    }

    /** Whether something is against its flank: within an arm's reach of its body, and not at its mouth. */
    public boolean isBesideBody(LivingEntity target)
    {
        return !reaches(target) && distanceTo(target) <= SWAT_REACH;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            return;
        }
        if (this.swatPause > 0)
        {
            this.swatPause--;
        }
        if (this.rockPause > 0)
        {
            this.rockPause--;
        }
        if (this.breathPause > 0)
        {
            this.breathPause--;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive())
        {
            // A breath with nothing to breathe at stops, rather than waiting frozen for the next
            // diver and finishing into them.
            this.breathing = 0;
            return;
        }
        if (this.breathing > 0)
        {
            breathe(target);
            return;
        }
        if (this.swatPause == 0 && isBesideBody(target))
        {
            swat(target);
        }
        double fromMouth = fromMouth(target);
        if (this.breathPause == 0 && fromMouth <= FIRE_REACH && !reaches(target) && getSensing().hasLineOfSight(target))
        {
            openWide();
            return;
        }
        // The two throws overlap between sixteen and twenty-four blocks, deliberately: the breath
        // is checked first and wins while it is off its pause, and the rock is what the dragon has
        // the rest of the time. A dragon that could do nothing at all between breaths would be a
        // strange thing to swim past.
        if (this.rockPause == 0 && fromMouth >= ROCK_NEAREST && fromMouth <= ROCK_FURTHEST && getSensing().hasLineOfSight(target))
        {
            spit(target);
        }
    }

    /** Hits something beside it with an arm, and throws it clear. */
    public void swat(LivingEntity target)
    {
        this.swatPause = SWAT_PAUSE;
        if (target.hurt(damageSources().mobAttack(this), SWAT))
        {
            Vec3 away = target.position().subtract(position()).normalize();
            target.push(away.x * 1.5D, 0.4D, away.z * 1.5D);
        }
    }

    private void spit(LivingEntity target)
    {
        this.rockPause = ROCK_PAUSE;
        Vec3 mouth = head();
        Vec3 direction = target.getEyePosition().subtract(mouth).normalize();
        LavaSpit rock = new LavaSpit(level(), this, direction, ROCK);
        rock.setPos(mouth.x, mouth.y, mouth.z);
        level().addFreshEntity(rock);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 4.0F, 0.5F);
    }

    /**
     * Opens its mouth wide and starts the breath.
     *
     * <p>
     * Public for the same reason {@link #swat} and {@code strike} are: an attack is the thing a
     * test wants to call, and the deciding in {@code tick} needs a world that a game test does
     * not have. In particular a mob with its AI off never has line of sight to anything, because
     * {@code Sensing} is refreshed from the AI step the test skips.
     */
    public void openWide()
    {
        this.breathPause = FIRE_PAUSE;
        this.breathing = FIRE_TICKS;
        showRoar();
        callOut();
    }

    /**
     * One tick of the Fire Breath.
     *
     * <p>
     * A fireball every fifth tick rather than every tick: eleven of them over three seconds is a
     * barrage, and sixty would be a wall nobody could stand beside and a hundred entities in the
     * water. Each is thrown wide of the aim by up to a fifth of its speed in each direction,
     * which is the "wide area" the game describes - at eight blocks most of them pass a diver who
     * keeps moving, and none of them does if they stand still.
     */
    private void breathe(LivingEntity target)
    {
        this.breathing--;
        if (this.breathing <= 0)
        {
            // The game's dragon "will often swat the vehicle soon after", so the arm comes free
            // the moment the mouth closes rather than on its own timer.
            this.swatPause = 0;
            return;
        }
        if (this.breathing % FIRE_EVERY != 0)
        {
            return;
        }
        Vec3 mouth = head();
        Vec3 aim = target.getEyePosition().subtract(mouth).normalize();
        Vec3 wide = aim.add((this.random.nextDouble() - 0.5D) * FIRE_SPREAD, (this.random.nextDouble() - 0.5D) * FIRE_SPREAD, (this.random.nextDouble() - 0.5D) * FIRE_SPREAD);
        LavaSpit fireball = new LavaSpit(level(), this, wide, FIREBALL);
        fireball.setPos(mouth.x, mouth.y, mouth.z);
        level().addFreshEntity(fireball);
        level().playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.5F, 0.8F + this.random.nextFloat() * 0.2F);
    }

    /** Whether it is breathing fire just now. */
    public boolean isBreathing()
    {
        return this.breathing > 0;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return SeaDragonLeviathanVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalSeaDragonLeviathanModels(), this.random);
    }
}
