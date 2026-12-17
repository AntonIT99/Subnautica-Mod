package com.subnautica.entity;

import net.neoforged.neoforge.entity.PartEntity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;

/**
 * One stretch of a leviathan's body: something to hit and to be seen through the crosshair, that
 * has no life of its own.
 *
 * <p>
 * The same thing the Ender Dragon's parts are. It is never saved and never sent: both sides build
 * the parts with the animal and move them every tick, and what happens to one happens to the
 * leviathan.
 */
public class LeviathanPart extends PartEntity<Leviathan>
{
    public LeviathanPart(Leviathan parent)
    {
        super(parent);
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        // Nothing of its own: it is wherever its leviathan puts it.
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag)
    {
        // Never saved.
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag)
    {
        // Never saved.
    }

    @Override
    public boolean isPickable()
    {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        return !isInvulnerableTo(source) && getParent().hurt(source, amount);
    }

    @Override
    public boolean is(Entity entity)
    {
        return this == entity || getParent() == entity;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose)
    {
        return EntityDimensions.scalable(getParent().getBbWidth(), getParent().getBbHeight());
    }

    @Override
    public boolean shouldBeSaved()
    {
        return false;
    }

    @Override
    public ItemStack getPickResult()
    {
        return getParent().getPickResult();
    }
}
