package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Lost River's eel, and the one hunter here that does not let go.
 *
 * <p>
 * The game's river prowler and the game's boneshark are close kin - the species was called the
 * Lost River Bone Shark while it was being made, then the Spine Eel, and it shipped running the
 * boneshark's AI and playing its sounds - so the interesting question was what makes it a second
 * species rather than a second skin. Its data bank entry answers it twice. "It will aggressively
 * keep its jaws facing its opponent": where this mod's boneshark is lost by a diver who circles
 * out of its sight, the prowler keeps its target whether or not it can see it, and turns its head
 * to it every tick, so it never shows a flank. And "its eel-like torso is highly vulnerable,
 * consisting predominantly of spinal column and cartilage": the boneshark's bony plates are worth
 * six armour here and the prowler has none at all, which is the whole of the trade. It is harder
 * to shake and easier to kill.
 *
 * <p>
 * The numbers are the game's, on this mod's scale: two hundred health becomes thirty-five, as the
 * boneshark's did, and a thirty-point bite of a diver's hundred becomes six of Minecraft's twenty.
 * It is quicker than the boneshark, which is the rest of what the entry says about it - "a fast,
 * agile predator discovered at great depths".
 *
 * <p>
 * The entry's last clause, that "smaller, faster lifeforms may have the advantage", is not built.
 * It would want a bite that can miss a diver who keeps moving, and nothing else here has one.
 */
public class RiverProwler extends Fauna
{
    /** Thirty of a diver's hundred, which is six of Minecraft's twenty. */
    private static final float BITE = 6.0F;

    /** How far off it notices something, and how far it will follow once it has. */
    private static final double SIGHT = 32.0D;

    public RiverProwler(EntityType<? extends RiverProwler> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 35.0D).add(Attributes.ATTACK_DAMAGE, BITE).add(Attributes.MOVEMENT_SPEED, 1.25D).add(Attributes.FOLLOW_RANGE, SIGHT);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 40));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // The false at the end is the point of this creature: the target does not have to stay in
        // sight. A diver who swims behind a pillar has not lost it, only stopped watching it.
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, null));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, PreyFish.class, 40, true, false, null));
    }

    /** Its jaws stay on whatever it is hunting, which is the one thing the data bank insists on. */
    @Override
    public void tick()
    {
        super.tick();
        LivingEntity target = getTarget();
        if (target != null && target.isAlive())
        {
            getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return RiverProwlerVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalRiverProwlerModels(), this.random);
    }
}
