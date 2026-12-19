package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;
import net.neoforged.neoforge.event.entity.EntityMountEvent;

import net.minecraft.Util;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
 * Its 5 000 health is 833 at the sixth this mod keeps the stalker's 300 at. It roars in its own
 * voice now, three takes near and three far out of the 4546B pack, and the grab has the
 * recording the pack made for it. Where a bite would
 * kill it seizes instead, as the game's does: see {@link #strike}. It seizes living things only;
 * the game's also takes a Seamoth and a Prawn Suit and shakes them, and there are none here yet.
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

    /** How long it holds what it has seized, roaring, before it pulls it in: the game's "pause for a second". */
    private static final int HOLD_TICKS = 20;
    /** How long the pull into the mouth takes. */
    private static final int PULL_TICKS = 20;
    /** How far ahead of the mouth the mandibles hold their prey, in blocks. */
    private static final double HOLD_OUT = 3.0D;

    private static final EntityDataAccessor<Boolean> HOLDING = SynchedEntityData.defineId(ReaperLeviathan.class, EntityDataSerializers.BOOLEAN);

    private int roarPause;
    /** How long the present hold has lasted. Each side counts its own, from the one synced flag. */
    private int held;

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
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(HOLDING, false);
    }

    /**
     * Bites, or seizes: "if the next attack were to kill the player, this will be performed
     * instead". What is seized rides at the mandibles, cannot get off, is held for a second while
     * the Reaper roars, is drawn into the mouth and dies there.
     */
    @Override
    public boolean strike(LivingEntity target)
    {
        if (wouldKill(target) && getPassengers().isEmpty() && target.startRiding(this, true))
        {
            this.entityData.set(HOLDING, true);
            this.held = 0;
            this.roarPause = 0;
            // Both, as the game does: the grab has a recording of its own and the animal roars
            // through it. The grab goes first, so a diver hears what has happened and then the
            // thing that did it.
            CreatureVoices.callOut(this, ModSounds.REAPER_GRAB);
            roar();
            return true;
        }
        return super.strike(target);
    }

    /** Whether a bite would be the end of something: what it has left is no more than a bite takes. */
    public boolean wouldKill(LivingEntity target)
    {
        return target.getHealth() + target.getAbsorptionAmount() <= BITE;
    }

    @Override
    public boolean isHolding()
    {
        return this.entityData.get(HOLDING);
    }

    private void holdPrey()
    {
        if (!isHolding())
        {
            // A hold does not outlast a saved world; whatever is still aboard is let go.
            if (!getPassengers().isEmpty())
            {
                ejectPassengers();
            }
            return;
        }
        if (!(getFirstPassenger() instanceof LivingEntity prey) || !prey.isAlive())
        {
            release();
        }
        else if (this.held >= HOLD_TICKS + PULL_TICKS)
        {
            prey.hurt(damageSources().mobAttack(this), Float.MAX_VALUE);
            release();
        }
    }

    private void release()
    {
        // The flag first: while it is set nothing gets off.
        this.entityData.set(HOLDING, false);
        ejectPassengers();
    }

    /** Held at the mandibles, ahead of the mouth, and drawn in to it over the last second. */
    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback)
    {
        double pulled = Mth.clamp((this.held - HOLD_TICKS) / (double) PULL_TICKS, 0.0D, 1.0D);
        Vec3 at = head().add(heading().scale(HOLD_OUT * (1.0D - pulled)));
        callback.accept(passenger, at.x, at.y - passenger.getBbHeight() / 2.0D, at.z);
    }

    /**
     * Nothing gets off a Reaper that is holding it: not by the dismount key, and not by anything
     * else that asks politely. It lets go itself, or dies, or is gone.
     */
    public static void holdFast(EntityMountEvent event)
    {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof ReaperLeviathan reaper && reaper.isHolding() && reaper.isAlive() && !reaper.isRemoved()
            && event.getEntityMounting().isAlive())
        {
            event.setCanceled(true);
        }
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
        this.held = isHolding() ? this.held + 1 : 0;
        if (!level().isClientSide())
        {
            holdPrey();
        }
    }

    private void roar()
    {
        if (this.roarPause == 0 && !level().isClientSide())
        {
            this.roarPause = ROAR_PAUSE;
            showRoar();
            callOut();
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
