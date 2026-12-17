package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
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

/**
 * The Ghost Leviathan, grown at 107 metres and juvenile at 67.
 *
 * <p>
 * The game has it "spiral up and charge", screech as it comes, bite, and then "swim some distance
 * away, as if losing interest". So its circling is short, and after a bite it draws off and takes
 * no notice of anyone for half a minute. A grown one's bite is the game's 84 of a diver's hundred,
 * seventeen of Minecraft's twenty; a juvenile's 55 is eleven.
 *
 * <p>
 * A juvenile is the same animal smaller, as the donors draw it, and lives in the Lost River where
 * the game places three. Its 8 000 health would be 1 333 at this mod's sixth, which is past what
 * Minecraft lets a creature have, so it has the most there is. The screech is a vanilla sound
 * standing in.
 */
public class GhostLeviathan extends Leviathan
{
    private static final double METRES = 107.0D;
    private static final float JUVENILE_SIZE = 67.0F / 107.0F;
    private static final float BITE = 17.0F;
    private static final float JUVENILE_BITE = 11.0F;
    private static final double SIGHT = 64.0D;
    private static final int LOST_INTEREST = 600;
    private static final String JUVENILE_TAG = "Juvenile";

    private boolean juvenile;
    private int uninterested;

    public GhostLeviathan(EntityType<? extends GhostLeviathan> type, Level level)
    {
        super(type, level, METRES);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1024.0D).add(Attributes.MOVEMENT_SPEED, 1.2D).add(Attributes.ATTACK_DAMAGE, BITE).add(Attributes.FOLLOW_RANGE, 80.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new LeviathanHuntGoal(this, 60, 30.0D, 1.7D, 120));
        this.goalSelector.addGoal(3, new LeviathanPatrolGoal(this, 80.0D, 30.0D, 0.7D));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 20, false, false, target -> this.uninterested == 0 && distanceTo(target) <= SIGHT));
    }

    public boolean isJuvenile()
    {
        return this.juvenile;
    }

    /** Makes this one a juvenile, at the size the game gives one. */
    public void setJuvenile()
    {
        this.juvenile = true;
        setSize(size() * JUVENILE_SIZE);
    }

    /** Whether it has bitten lately and is taking no notice of anyone. */
    public boolean hasLostInterest()
    {
        return this.uninterested > 0;
    }

    @Override
    protected float biteDamage(LivingEntity target)
    {
        return this.juvenile ? JUVENILE_BITE : BITE;
    }

    @Override
    protected void onCharge(LivingEntity target)
    {
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 6.0F, 0.5F);
    }

    @Override
    protected void onWithdrawn()
    {
        this.uninterested = LOST_INTEREST;
        setTarget(null);
    }

    @Override
    public void tick()
    {
        super.tick();
        if (this.uninterested > 0)
        {
            this.uninterested--;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(JUVENILE_TAG, this.juvenile);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        this.juvenile = tag.getBoolean(JUVENILE_TAG);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return GhostLeviathanVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalGhostLeviathanModels(), this.random);
    }
}
