package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * The Reefback Leviathan, which harms nothing and is the size of a small island.
 *
 * <p>
 * The game has it drift "slowly and gently around the open waters", keeping its depth, in pods,
 * with young a quarter of an adult's size beside it; hurt, it moves "slightly faster for a brief
 * period". So it patrols its home at the depth it was put at, slowly, and a blow hurries it for
 * five seconds. It bites nothing. Its 10 000 health is far past what Minecraft lets a creature
 * have, so it has the most there is.
 *
 * <p>
 * Seventy metres is an estimate: the wiki's page gives the Reefback no length. The flora the game
 * grows on its back is not built.
 */
public class ReefbackLeviathan extends Leviathan
{
    private static final double METRES = 70.0D;
    private static final float YOUNG_SIZE = 0.25F;
    private static final int HURRY_TICKS = 100;
    private static final String YOUNG_TAG = "Young";

    private boolean young;

    public ReefbackLeviathan(EntityType<? extends ReefbackLeviathan> type, Level level)
    {
        super(type, level, METRES);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1024.0D).add(Attributes.MOVEMENT_SPEED, 0.35D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(3, new LeviathanPatrolGoal(this, 60.0D, 0.0D, 0.6D));
    }

    public boolean isYoung()
    {
        return this.young;
    }

    /** Makes this one a young Reefback, a quarter of an adult's size. */
    public void setYoung()
    {
        this.young = true;
        setSize(YOUNG_SIZE);
    }

    @Override
    protected float biteDamage(LivingEntity target)
    {
        return 0.0F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        boolean hurt = super.hurt(source, amount);
        if (hurt)
        {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, HURRY_TICKS, 1, false, false));
        }
        return hurt;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(YOUNG_TAG, this.young);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        this.young = tag.getBoolean(YOUNG_TAG);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return ReefbackLeviathanVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalReefbackLeviathanModels(), this.random);
    }
}
