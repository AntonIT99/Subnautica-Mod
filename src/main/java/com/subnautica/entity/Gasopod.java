package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * The reef's herbivore, and the first thing in the water that is harmless until you crowd it.
 *
 * <p>
 * Everything else here is either prey or a hunter. The gasopod is neither: the game calls its
 * attitude defensive, it has no bite at all, and three hundred health - fifty on this mod's scale -
 * makes it the toughest thing a diver meets in the Safe Shallows. What it has instead is its tail.
 * Swim at its head and it sheds a few of the pods growing round its tail; they drift, and a few
 * seconds later each bursts into a cloud of acid that hurts whatever is standing in it, diver and
 * fish alike.
 *
 * <p>
 * Two details out of the game make it a creature rather than a damage radius. The first is that it
 * answers only to what comes at its <em>front</em>: the trigger is a cone of
 * {@link #FRONT_DEGREES} degrees about the way it is facing, not a circle, so a diver who keeps
 * behind it can swim with it all day. The second is that it sleeps. At night its reach drops from
 * {@link #DEFENCE_DAY} blocks to {@link #DEFENCE_NIGHT} and it slows to a drift, which is the
 * game's "most commonly stop in the water, giving the indication that they are sleeping". The
 * crater keeps a day, so both halves are reachable; a dimension with a fixed time would only ever
 * see one of them.
 *
 * <p>
 * The pods are {@link AreaEffectCloud}s with a fuse on them, which is what that entity's wait time
 * is for, rather than an entity of our own. A gas pod in the game is also an item a diver can grab
 * before it goes off, and that is P10's: these cannot be picked up, only swum away from.
 */
public class Gasopod extends Fauna
{
    /** How far it answers a threat by day, and by night, in blocks. */
    private static final double DEFENCE_DAY = 6.0D;
    private static final double DEFENCE_NIGHT = 2.0D;

    /** The cone in front of it that a threat has to be inside, in degrees either side. */
    private static final double FRONT_DEGREES = 90.0D;

    /** How many pods it sheds at once, how long before each bursts, and how often it will. */
    private static final int PODS = 3;
    private static final int FUSE = 60;
    private static final int RELEASE_COOLDOWN = 200;

    /** What a burst pod leaves behind: how wide, how long, and how hard it bites. */
    private static final float CLOUD_RADIUS = 3.0F;
    private static final int CLOUD_DURATION = 120;
    private static final int POISON_TICKS = 100;

    /** How much of its speed it keeps once it is asleep. */
    private static final double NIGHT_DRAG = 0.6D;

    private int releaseCooldown;

    public Gasopod(EntityType<? extends Gasopod> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        // Three hundred of the game's health, on the scale that made the boneshark's two hundred
        // thirty-five. No attack damage: it has no bite to give one to.
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 50.0D).add(Attributes.MOVEMENT_SPEED, 0.5D).add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // No attack goal and no target goal: it never goes after anything, which is the species.
        this.goalSelector.addGoal(2, new RandomSwimmingGoal(this, 1.0D, 80));
    }

    /**
     * How far a threat can be and still be crowding it, which shrinks once it is asleep.
     *
     * <p>
     * The rule is separate from the clock that reads it so that a test can have the rule without
     * moving the world's time, which in a game test is one world shared with every other test. The
     * clock half - that night is night - is seen in a client instead.
     */
    public static double defenceRange(boolean day)
    {
        return day ? DEFENCE_DAY : DEFENCE_NIGHT;
    }

    /** What it minds just now, by the level's own clock. */
    public double defenceRange()
    {
        return defenceRange(level().isDay());
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!(level() instanceof ServerLevel server))
        {
            return;
        }
        if (!level().isDay())
        {
            setDeltaMovement(getDeltaMovement().multiply(NIGHT_DRAG, 1.0D, NIGHT_DRAG));
        }
        if (this.releaseCooldown > 0)
        {
            this.releaseCooldown--;
            return;
        }
        if (crowdedInFront())
        {
            release(server);
        }
    }

    /** A hit from anywhere counts: a gasopod being bitten in the tail still sheds. */
    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        boolean hit = super.hurt(source, amount);
        if (hit && this.releaseCooldown <= 0 && level() instanceof ServerLevel server)
        {
            release(server);
        }
        return hit;
    }

    /** Whether something it minds is inside the cone in front of it. */
    private boolean crowdedInFront()
    {
        double reach = defenceRange();
        Vec3 facing = getLookAngle().normalize();
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(reach)))
        {
            if (player.isSpectator() || player.isCreative() || distanceTo(player) > reach)
            {
                continue;
            }
            Vec3 towards = player.position().subtract(position()).normalize();
            if (Math.toDegrees(Math.acos(Math.clamp(facing.dot(towards), -1.0D, 1.0D))) <= FRONT_DEGREES)
            {
                return true;
            }
        }
        return false;
    }

    /** Sheds a few pods from around its tail, each with a fuse on it. */
    private void release(ServerLevel server)
    {
        this.releaseCooldown = RELEASE_COOLDOWN;
        // A stand-in, as the boneshark's screech is a ravager's: `se` recorded a gasopod_fart and
        // the voice machinery here wants a far take to go with every near one, which that donor
        // never made. Until there is a path for a donor who recorded once, a pufferfish will do.
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.NEUTRAL, 1.2F, 0.6F);
        Vec3 behind = position().subtract(getLookAngle().normalize().scale(getBbWidth() / 2.0D));
        for (int pod = 0; pod < PODS; pod++)
        {
            double spread = getBbWidth() / 2.0D;
            AreaEffectCloud cloud = new AreaEffectCloud(server, behind.x + (this.random.nextDouble() - 0.5D) * spread, behind.y + this.random.nextDouble() * getBbHeight() / 2.0D,
                behind.z + (this.random.nextDouble() - 0.5D) * spread);
            cloud.setOwner(this);
            cloud.setRadius(CLOUD_RADIUS);
            cloud.setDuration(CLOUD_DURATION);
            // The wait is the pod itself: for these ticks it sits there and does nothing, which is
            // the few seconds the game gives a diver to get clear of it, or to grab it in P10.
            cloud.setWaitTime(FUSE);
            cloud.setPotionContents(new PotionContents(Optional.empty(), Optional.of(0xC8D82E), List.of(new MobEffectInstance(MobEffects.POISON, POISON_TICKS))));
            server.addFreshEntity(cloud);
        }
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return GasopodVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalGasopodModels(), this.random);
    }
}
