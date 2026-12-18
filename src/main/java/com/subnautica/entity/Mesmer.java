package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModEffects;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A fish that does not chase you. It makes you come to it.
 *
 * <p>
 * Everything on this rung so far closes the distance itself, or reaches across it. The mesmer
 * does neither: it holds a diver's gaze and pulls, gently and continuously, until they are close
 * enough to bite. There is no outrunning it, because nothing is chasing.
 *
 * <p>
 * <b>Looking away breaks it.</b> That rule is {@code mcnautica}'s and it is the best idea in any
 * of the donors: the counter to being hypnotised is to stop looking, which is exactly what the
 * fiction says and exactly what a player will try. Fifteen ticks of facing elsewhere and the
 * mesmer loses its hold and will not try again for a quarter of a minute.
 *
 * <p>
 * The numbers are {@code se}'s - sixty health, four damage - rather than {@code mcnautica}'s
 * hundred and seven. A mesmer's threat is the pull, not the fight; a diver who has broken free
 * should be able to leave, not be committed to killing it.
 *
 * <p>
 * It only works on a diver who is actually in the water and able to swim away. Someone in a
 * boat, in creative, or watching as a spectator is left alone, which keeps the pull from
 * fighting a player who cannot answer it.
 */
public class Mesmer extends Fauna
{
    /** How far it can catch an eye. {@code mcnautica}'s figure. */
    private static final double LURE_RANGE = 16.0D;

    /** Beyond this the hold breaks on its own, so a lure cannot follow you across a biome. */
    private static final double LURE_LIMIT = 20.0D;

    /** Looking for someone is not something it needs to do every tick. */
    private static final int LOOK_INTERVAL = 10;

    /** How hard the pull is, per tick. Small enough to swim against, steady enough to notice. */
    private static final double PULL = 0.05D;

    /** Facing further from the mesmer than this counts as looking away. */
    private static final double FACING = 0.3D;

    /** Consecutive ticks of looking away that break the hold. */
    private static final int BREAK_TICKS = 15;

    /**
     * How long the hypnosis effect is renewed for, each tick it holds.
     *
     * <p>
     * Short, because it is a heartbeat rather than a duration: it lapses on its own a moment
     * after the hold ends, whether the hold ended by looking away, by being bitten, or because
     * the mesmer was killed outright and is in no position to tidy up after itself.
     */
    private static final int HOLD_MARK = 15;

    /** Close enough to bite. */
    private static final double BITE_RANGE = 2.2D;

    /** Pauses after a hold ends: shaken off, bitten home, or lost for another reason. */
    private static final int PAUSE_SHAKEN = 300;
    private static final int PAUSE_FED = 600;
    private static final int PAUSE_LOST = 200;

    @Nullable
    private Player victim;
    private int lookedAway;
    private int pause;

    public Mesmer(EntityType<? extends Mesmer> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0D).add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.ATTACK_DAMAGE, 4.0D).add(Attributes.FOLLOW_RANGE, 26.0D);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return MesmerVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalMesmerModels(), this.random);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // No target goal: the lure is how it hunts, and a chase on top of it would undo the
        // whole point. Being hurt still makes it fight back.
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 40));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            return;
        }
        if (this.pause > 0)
        {
            this.pause--;
        }
        if (this.victim == null)
        {
            if (this.pause == 0 && this.tickCount % LOOK_INTERVAL == 0)
            {
                catchAnEye();
            }
            return;
        }
        hold(this.victim);
    }

    /** Takes the nearest diver who can be reached and can swim away again. */
    private void catchAnEye()
    {
        Player nearby = level().getNearestPlayer(this, LURE_RANGE);
        if (nearby == null || !canBeLured(nearby) || !getSensing().hasLineOfSight(nearby))
        {
            return;
        }
        this.victim = nearby;
        this.lookedAway = 0;
        nearby.displayClientMessage(Component.translatable("message.subnautica.mesmer"), true);
        CreatureVoices.callOut(this, ModSounds.MESMER_ATTACK);
    }

    private boolean canBeLured(Player player)
    {
        return player.isAlive() && !player.isRemoved() && player.isInWater() && !player.isPassenger() && !player.isCreative() && !player.isSpectator();
    }

    private void hold(Player player)
    {
        if (!canBeLured(player) || player.distanceTo(this) > LURE_LIMIT)
        {
            release(PAUSE_LOST);
            return;
        }

        // It stops swimming while it holds someone: the diver does the travelling.
        getNavigation().stop();
        getLookControl().setLookAt(player);

        Vec3 towards = position().add(0.0D, getBbHeight() / 2.0D, 0.0D).subtract(player.getEyePosition()).normalize();
        this.lookedAway = isFacing(player.getViewVector(1.0F), towards) ? 0 : this.lookedAway + 1;
        if (this.lookedAway >= BREAK_TICKS)
        {
            release(PAUSE_SHAKEN);
            return;
        }

        player.push(towards.x * PULL, towards.y * PULL, towards.z * PULL);
        player.hurtMarked = true;
        // Nausea does the disorientation; our own effect carries the icon and tells the
        // client to draw the hypnosis. Nausea's own icon and particles are off so one thing
        // shows as one thing.
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false, false), this);
        player.addEffect(new MobEffectInstance(ModEffects.HYPNOSIS, HOLD_MARK, 0, false, false, true), this);
        if (this.tickCount % 30 == 0)
        {
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.6F);
        }

        if (player.distanceTo(this) < BITE_RANGE)
        {
            doHurtTarget(player);
            release(PAUSE_FED);
        }
    }

    /**
     * Whether a diver looking along {@code view} is facing a mesmer that lies along {@code towards}.
     *
     * <p>
     * Pulled out of {@link #hold} so it can be tested: the lure itself needs a real player in the
     * water, which a game test cannot make - {@code makeMockPlayer} never joins the level, so it
     * is neither in the player list nor ever wet - and this is the rule that matters in it.
     */
    public static boolean isFacing(Vec3 view, Vec3 towards)
    {
        return view.dot(towards) >= FACING;
    }

    private void release(int pause)
    {
        this.victim = null;
        this.lookedAway = 0;
        this.pause = pause;
    }

    /** Whether this mesmer currently has hold of someone, so a test can ask. */
    public boolean isHolding()
    {
        return this.victim != null;
    }
}
