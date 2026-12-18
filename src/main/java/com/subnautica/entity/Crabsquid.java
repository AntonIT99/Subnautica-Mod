package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.item.FlashlightItem;
import com.subnautica.item.PoweredItem;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The deep grand reef's ten-limbed predator, which answers light with an electromagnetic pulse.
 *
 * <p>
 * The game has it attack whatever comes close, follow light sources, and, when light is shone at
 * it, release a ring of electricity that drops every battery nearby to nothing and gives the charge
 * back a short while later. So it goes for a diver within ten blocks, and from twenty-four for one
 * carrying a lit flashlight; and when something within sixteen blocks holds a lit flashlight on it,
 * it pulses. Everything powered within twelve blocks - every battery, flashlight, scanner and
 * seaglide a diver carries, and whatever another creature holds - loses its charge for ten seconds
 * and gets all of it back, through {@link PoweredItem#disrupt}. A flashlight goes dark with it, and
 * stays dark until it is switched on again: the pulse knocked it out, it did not pause it. The
 * vehicles and seabases the pulse also shuts down in the game wait for those.
 *
 * <p>
 * The pulse's range and cadence are {@code mcnautica}'s. Its slash is the game's forty of a diver's
 * hundred, eight of Minecraft's twenty; its five hundred health, five thirds of the stalker's, is
 * eighty against this mod's stalker of fifty, near {@code subnautica_flow}'s seventy.
 */
public class Crabsquid extends Fauna
{
    private static final float SLASH = 8.0F;
    private static final double SIGHT = 10.0D;
    private static final double LIGHT_SIGHT = 24.0D;
    private static final double PREY_SIGHT = 12.0D;
    private static final double PULSE_TRIGGER = 16.0D;
    private static final double PULSE_RADIUS = 12.0D;

    /**
     * How far the pulse is heard, which is four times how far it reaches.
     *
     * <p>
     * The two vanilla sounds this replaced carried about that far between them, and the distance
     * is worth keeping: an EMP a diver cannot hear coming is a dead Seamoth with no warning.
     */
    private static final double EMP_RANGE = 48.0D;
    /** How long a pulse holds the charge it took, in ticks. */
    public static final int PULSE_HOLD = 200;
    private static final int PULSE_COOLDOWN = 240;
    private static final int PULSE_COOLDOWN_SPREAD = 120;
    /** How squarely a light has to be on it to count as shone at it: within about twenty-five degrees. */
    private static final double SHINE_COSINE = 0.9D;

    private int pulseCooldown = PULSE_COOLDOWN / 4;

    public Crabsquid(EntityType<? extends Crabsquid> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80.0D).add(Attributes.MOVEMENT_SPEED, 0.9D).add(Attributes.ATTACK_DAMAGE, SLASH).add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1D, true));
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 40));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, target -> distanceTo(target) <= sightOf(target)));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, PreyFish.class, 60, true, false, target -> distanceTo(target) <= PREY_SIGHT));
    }

    /** How far off it notices something: further when that something is carrying a light. */
    private static double sightOf(LivingEntity target)
    {
        return FlashlightItem.inHandOf(target) ? LIGHT_SIGHT : SIGHT;
    }

    /**
     * Whether {@code holder} has a lit flashlight in hand and pointed at {@code point}, which is
     * what makes a crabsquid pulse.
     */
    public static boolean shinesAt(LivingEntity holder, Vec3 point)
    {
        if (!FlashlightItem.inHandOf(holder))
        {
            return false;
        }
        Vec3 towards = point.subtract(holder.getEyePosition());
        return towards.lengthSqr() > 1.0E-4D && holder.getViewVector(1.0F).dot(towards.normalize()) >= SHINE_COSINE;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!(level() instanceof ServerLevel server))
        {
            return;
        }
        if (this.pulseCooldown > 0)
        {
            this.pulseCooldown--;
            return;
        }
        Vec3 middle = getBoundingBox().getCenter();
        boolean lit = !server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PULSE_TRIGGER), holder -> holder != this && shinesAt(holder, middle) && holder.hasLineOfSight(this))
            .isEmpty();
        if (lit)
        {
            pulse(server);
            this.pulseCooldown = PULSE_COOLDOWN + this.random.nextInt(PULSE_COOLDOWN_SPREAD);
        }
    }

    /** The ring of electricity: everything powered within reach loses its charge for a while. */
    private void pulse(ServerLevel server)
    {
        long until = server.getGameTime() + PULSE_HOLD;
        for (LivingEntity near : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PULSE_RADIUS), near -> near != this))
        {
            disruptAll(near, until);
        }
        CreatureVoices.oneOff(this, ModSounds.CRABSQUID_EMP, EMP_RANGE);
        double y = getY() + getBbHeight() * 0.6D;
        for (int i = 0; i < 32; i++)
        {
            double angle = i * Math.PI * 2.0D / 32.0D;
            for (double radius = 2.0D; radius <= PULSE_RADIUS; radius += 5.0D)
            {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX() + Math.cos(angle) * radius, y, getZ() + Math.sin(angle) * radius, 1, 0.0D, 0.3D, 0.0D, 0.0D);
            }
        }
        server.sendParticles(ParticleTypes.END_ROD, getX(), y, getZ(), 40, 0.6D, 0.6D, 0.6D, 0.25D);
    }

    /** Every powered thing a creature carries: a player's whole inventory, anything else's hands and armour. */
    private static void disruptAll(LivingEntity carrier, long until)
    {
        if (carrier instanceof Player player)
        {
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++)
            {
                PoweredItem.disrupt(inventory.getItem(slot), until);
            }
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.values())
        {
            PoweredItem.disrupt(carrier.getItemBySlot(slot), until);
        }
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return CrabsquidVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalCrabsquidModels(), this.random);
    }
}
