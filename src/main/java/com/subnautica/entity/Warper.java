package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * The Precursors' enforcer, and the first creature here that does not have to swim to reach a
 * diver, or to be rid of one.
 *
 * <p>
 * A warper opens a gate. In the game it steps through to arrive, and it uses the same gate on
 * anything its own size or smaller - which is how it pulls a diver out of a vehicle. Both halves
 * are here, and they are the whole creature: its claws do little by this mod's standards, and a
 * warper that could only claw would be a slow stalker with a strange shape.
 *
 * <p>
 * Arriving is the one a diver sees first. Past {@link #BLINK_NEAR} blocks it stops swimming and
 * simply appears within a few blocks of what it is hunting, on a {@link #BLINK_COOLDOWN} count, so
 * distance is no defence - the mod's other hunters can all be outswum, and this one cannot.
 * Leaving is the one a diver remembers: a claw that lands sends the diver somewhere else, between
 * {@link #BANISH_NEAR} and {@link #BANISH_FAR} blocks off. It is not damage, and against a diver
 * with air it is barely even a setback; what it does is take the fight away from whatever the
 * diver was doing, which is what the game's warper is for.
 *
 * <p>
 * Every gate here has to open into water that the traveller fits in, which is the only fiddly part:
 * a warp that drops a diver inside the rock of the Lost River would be a drowning, not a warp. Both
 * searches try {@link #TRIES} spots and give up quietly if none of them is clear, so the worst a
 * crowded cave does is nothing at all.
 *
 * <p>
 * The game turns a warper's hostility on a diver's infection: passive at stage one and at stage
 * five, aggressive between. There is no infection here until P12, so it is simply aggressive, and
 * the stage gate is one of the things that phase will have to come back for.
 */
public class Warper extends Fauna
{
    /** A stage-two claw is 23 of a diver's 100, which is between four and five of twenty. */
    private static final float CLAW = 5.0F;

    private static final double SIGHT = 32.0D;

    /** Nearer than this it swims like anything else; further, it arrives instead. */
    private static final double BLINK_NEAR = 6.0D;

    /** How close to its target a gate puts it, and how long between gates. */
    private static final double BLINK_REACH = 3.0D;
    private static final int BLINK_COOLDOWN = 120;

    /** How far a clawed diver is sent, and how long before it can send another. */
    private static final double BANISH_NEAR = 10.0D;
    private static final double BANISH_FAR = 16.0D;
    private static final int BANISH_COOLDOWN = 200;

    /** How many spots either search tries before giving up. */
    private static final int TRIES = 24;

    private int blinkCooldown = BLINK_COOLDOWN / 2;
    private int banishCooldown;

    public Warper(EntityType<? extends Warper> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 18.0D).add(Attributes.ATTACK_DAMAGE, CLAW).add(Attributes.MOVEMENT_SPEED, 0.8D).add(Attributes.FOLLOW_RANGE, SIGHT);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1D, true));
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 60));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, null));
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!(level() instanceof ServerLevel server))
        {
            return;
        }
        if (this.blinkCooldown > 0)
        {
            this.blinkCooldown--;
        }
        if (this.banishCooldown > 0)
        {
            this.banishCooldown--;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || this.blinkCooldown > 0 || distanceTo(target) <= BLINK_NEAR)
        {
            return;
        }
        blinkTo(server, target);
    }

    /** A claw that lands opens the other gate, the one the diver goes through. */
    @Override
    public boolean doHurtTarget(Entity target)
    {
        boolean hit = super.doHurtTarget(target);
        if (hit && this.banishCooldown <= 0 && level() instanceof ServerLevel server && target instanceof LivingEntity living)
        {
            banish(server, living);
        }
        return hit;
    }

    /** Steps through a gate to within a few blocks of what it is hunting. */
    private void blinkTo(ServerLevel server, LivingEntity target)
    {
        for (int attempt = 0; attempt < TRIES; attempt++)
        {
            Vec3 spot = target.position().add(offset(BLINK_REACH, BLINK_REACH));
            if (!fits(this, spot))
            {
                continue;
            }
            gate(server, position());
            moveTo(spot.x, spot.y, spot.z, getYRot(), getXRot());
            gate(server, spot);
            this.blinkCooldown = BLINK_COOLDOWN;
            getLookControl().setLookAt(target);
            return;
        }
    }

    /** Sends something its own size or smaller away, as the game's warper does out of a vehicle. */
    private void banish(ServerLevel server, LivingEntity travelled)
    {
        // Its own size or smaller. Box height cannot answer this: a leviathan's box is capped at
        // four blocks exactly as the warper's own is, and the body is a row of parts hung off it, so
        // measuring would have sent a fifty-five metre reaper through a gate. Ask what it is instead.
        if (travelled instanceof Leviathan || travelled.getBbHeight() > getBbHeight() * 2.0F)
        {
            return;
        }
        for (int attempt = 0; attempt < TRIES; attempt++)
        {
            double reach = BANISH_NEAR + this.random.nextDouble() * (BANISH_FAR - BANISH_NEAR);
            Vec3 spot = travelled.position().add(offset(reach, BANISH_NEAR / 2.0D));
            if (!fits(travelled, spot))
            {
                continue;
            }
            gate(server, travelled.position());
            // The long form, with the level and an empty set of relative movements, because the
            // short one moves a player on the server and nothing tells their client: it keeps its
            // own position and the diver snaps straight back. Measured in a client - the diver took
            // two claws and stayed where it was - and a game test could not have caught it, since
            // the only traveller a test can offer is a mob, for which the short form works.
            travelled.teleportTo(server, spot.x, spot.y, spot.z, Set.of(), travelled.getYRot(), travelled.getXRot());
            gate(server, spot);
            this.banishCooldown = BANISH_COOLDOWN;
            return;
        }
    }

    /**
     * A spot to try: exactly {@code reach} blocks out across the floor, in any direction, and up to
     * {@code rise} either way.
     *
     * <p>
     * Exactly, because this once scaled the reach again by a half to one and so could place a
     * banishment at five blocks when the nearest allowed is ten. Measured in a client, which read
     * 6.2 blocks and was right. A caller that wants a range randomises the reach itself.
     */
    private Vec3 offset(double reach, double rise)
    {
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        return new Vec3(Math.cos(angle) * reach, (this.random.nextDouble() - 0.5D) * 2.0D * rise, Math.sin(angle) * reach);
    }

    /**
     * Whether a gate could put this traveller here: its box clear of the world, and water around
     * it rather than air or rock.
     */
    private boolean fits(Entity traveller, Vec3 spot)
    {
        AABB box = traveller.getBoundingBox().move(spot.subtract(traveller.position()));
        if (!level().noCollision(traveller, box))
        {
            return false;
        }
        BlockPos at = BlockPos.containing(spot.x, spot.y + traveller.getBbHeight() / 2.0D, spot.z);
        return level().getFluidState(at).isSource() && level().getFluidState(at.above()).isSource();
    }

    /** What a gate looks and sounds like, at both ends of it. */
    private void gate(ServerLevel server, Vec3 where)
    {
        server.sendParticles(ParticleTypes.PORTAL, where.x, where.y + getBbHeight() / 2.0D, where.z, 24, 0.4D, 0.6D, 0.4D, 0.4D);
        server.playSound(null, where.x, where.y, where.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.7F);
    }

    /** Whether it is holding a gate open just now, which the renderer has no use for yet. */
    public boolean canBlink()
    {
        return this.blinkCooldown <= 0;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return WarperVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalWarperModels(), this.random);
    }
}
