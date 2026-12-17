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
 * and thrown, and one between sixteen and fifty-six blocks off in plain sight has a rock spat at
 * them every eight seconds. The rock is the lava lizard's, which is already a cooled lump that
 * lights nothing; the game's does 12 to 72, and eight of twenty sits in the middle of that.
 *
 * <p>
 * Fire does nothing to it, which is set on its type. The barrage of small fireballs is not built.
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

    private int swatPause;
    private int rockPause = ROCK_PAUSE / 2;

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
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive())
        {
            return;
        }
        if (this.swatPause == 0 && isBesideBody(target))
        {
            swat(target);
        }
        double distance = distanceTo(target);
        if (this.rockPause == 0 && distance >= ROCK_NEAREST && distance <= ROCK_FURTHEST && getSensing().hasLineOfSight(target))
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
