package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Reaper Leviathan: fifty-five metres of the thing a diver hears before seeing.
 *
 * <p>
 * The game has it circle what it hunts "for some time before attacking", strike "often from
 * behind", and roar across great distances; it swims "deeper down but not quite at the seafloor",
 * so that a diver at the surface goes unnoticed. All of that is here: it takes no notice of
 * anyone within a few blocks of the surface, circles for eight seconds at twenty-six blocks, roars
 * and charges. A bite is the game's eighty of a diver's hundred, sixteen of Minecraft's twenty. It
 * roars again when it is hurt, as the game's does.
 *
 * <p>
 * Its 5 000 health is 833 at the sixth this mod keeps the stalker's 300 at. The grab, which the
 * game uses in place of a bite that would kill, is not built. The roar is a vanilla sound standing
 * in: the donor pack has the Reaper's own at three distances, and {@code CreatureVoices} carries two.
 */
public class ReaperLeviathan extends Leviathan
{
    private static final double METRES = 55.0D;
    private static final float BITE = 16.0F;
    private static final double SIGHT = 64.0D;
    /** How far under the surface a diver has to be before it notices one. */
    private static final double UNSEEN_DEPTH = 4.0D;
    private static final int CIRCLE_TICKS = 160;
    private static final double CIRCLE_RADIUS = 26.0D;
    private static final int WITHDRAW_TICKS = 100;
    private static final int ROAR_PAUSE = 60;

    private int roarPause;

    public ReaperLeviathan(EntityType<? extends ReaperLeviathan> type, Level level)
    {
        super(type, level, METRES);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 833.0D).add(Attributes.MOVEMENT_SPEED, 1.3D).add(Attributes.ATTACK_DAMAGE, BITE).add(Attributes.FOLLOW_RANGE, 80.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new LeviathanHuntGoal(this, CIRCLE_TICKS, CIRCLE_RADIUS, 1.6D, WITHDRAW_TICKS));
        this.goalSelector.addGoal(3, new LeviathanPatrolGoal(this, 70.0D, 25.0D, 0.7D));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 20, false, false, this::notices));
    }

    /** Whether a diver is close enough and deep enough to be noticed. */
    public boolean notices(LivingEntity target)
    {
        return distanceTo(target) <= SIGHT && level().getSeaLevel() - target.getY() > UNSEEN_DEPTH;
    }

    @Override
    protected float biteDamage(LivingEntity target)
    {
        return BITE;
    }

    @Override
    protected void onCharge(LivingEntity target)
    {
        roar();
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        boolean hurt = super.hurt(source, amount);
        if (hurt)
        {
            roar();
        }
        return hurt;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (this.roarPause > 0)
        {
            this.roarPause--;
        }
    }

    private void roar()
    {
        if (this.roarPause == 0 && !level().isClientSide())
        {
            this.roarPause = ROAR_PAUSE;
            showRoar();
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 6.0F, 0.5F);
        }
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return ReaperLeviathanVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalReaperLeviathanModels(), this.random);
    }
}
