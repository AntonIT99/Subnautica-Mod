package com.subnautica.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The cooled chunk of lava a lava lizard spits.
 *
 * <p>
 * Vanilla's small fireball in all but what it does on arrival, which is why it is one and travels
 * as one: the client draws it as a fireball and needs no renderer of ours. What differs is the hit.
 * It does the lizard's spit damage rather than a fireball's five, and it lights nothing - the game's
 * spit is rock that has already cooled, and a fireball's fire on the floor of the sea would be both
 * wrong and, everywhere but underwater, a forest fire.
 *
 * <p>
 * Saved, it comes back as a plain fireball, since it shares vanilla's type. A spit in flight when
 * the world closes is not worth a type of its own.
 */
public class LavaSpit extends SmallFireball
{
    private final float damage;

    public LavaSpit(Level level, LivingEntity owner, Vec3 direction, float damage)
    {
        super(level, owner, direction);
        this.damage = damage;
    }

    @Override
    protected void onHitEntity(EntityHitResult result)
    {
        if (!level().isClientSide())
        {
            result.getEntity().hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null), this.damage);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result)
    {
        // Deliberately not the fireball's: the spit has cooled, so it sets nothing alight.
    }

    /** Never alight, however long it flies: the fireball sets itself burning every tick. */
    @Override
    protected boolean shouldBurn()
    {
        return false;
    }
}
