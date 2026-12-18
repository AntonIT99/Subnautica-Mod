package com.subnautica.entity;

import com.subnautica.Subnautica;
import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModBlocks;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The predator of the lava zone, which wears the lava it swims through.
 *
 * <p>
 * The game gives it a shell of hardened lava on its back, built by swimming through lava, which
 * acts as armour and can be broken with a knife; and it says the same lava is what lets it spit
 * molten rock. So the crust is one thing here and both follow from it. With its crust it carries
 * {@code subnautica_flow}'s five armour and spits a cooled chunk of lava at a diver five to sixteen
 * blocks off - {@code mcnautica}'s range and cadence - before closing to bite. A blow struck by
 * hand breaks the crust; until it touches lava, magma or a vent's molten rock again it has neither
 * armour nor spit, and only its bite.
 *
 * <p>
 * Each attack is the game's thirty of a diver's hundred, six of Minecraft's twenty. The game gives
 * it two hundred health, two thirds of the stalker's, and thirty-five keeps it under this mod's
 * stalker of fifty, which {@code subnautica_flow}'s fifty would not. Heat does not hurt it, as the
 * game has it immune to the thermoblade.
 */
public class LavaLizard extends Fauna
{
    private static final String CRUST_TAG = "Crust";
    private static final AttributeModifier CRUST_ARMOUR = new AttributeModifier(Subnautica.id("lava_crust"), 5.0D, AttributeModifier.Operation.ADD_VALUE);
    private static final float BITE = 6.0F;
    private static final float SPIT = 6.0F;
    private static final double SIGHT = 18.0D;
    private static final double SPIT_NEAREST = 5.0D;
    private static final double SPIT_FURTHEST = 16.0D;
    private static final int SPIT_COOLDOWN = 70;
    private static final int SPIT_COOLDOWN_SPREAD = 40;
    /** How often it checks for lava to rebuild a broken crust against, in ticks. */
    private static final int CRUST_CHECK = 20;

    private boolean crust = true;
    private int spitCooldown = SPIT_COOLDOWN;

    public LavaLizard(EntityType<? extends LavaLizard> type, Level level)
    {
        super(type, level);
        // Every lava lizard starts in its crust, however it came to be: it lives in lava.
        setCrust(true);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 35.0D).add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.ATTACK_DAMAGE, BITE).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 40));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, target -> distanceTo(target) <= SIGHT));
    }

    /** Whether it wears its shell of hardened lava, and so has armour and a spit. */
    public boolean hasCrust()
    {
        return this.crust;
    }

    /** Puts the crust on or takes it off, with the armour that comes with it. */
    public final void setCrust(boolean crust)
    {
        this.crust = crust;
        AttributeInstance armour = getAttribute(Attributes.ARMOR);
        if (armour == null)
        {
            return;
        }
        armour.removeModifier(CRUST_ARMOUR.id());
        if (crust)
        {
            armour.addTransientModifier(CRUST_ARMOUR);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(CRUST_TAG, this.crust);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setCrust(!tag.contains(CRUST_TAG) || tag.getBoolean(CRUST_TAG));
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!(level() instanceof ServerLevel server))
        {
            return;
        }
        if (!this.crust && this.tickCount % CRUST_CHECK == 0 && touchesLava())
        {
            setCrust(true);
            playSound(SoundEvents.LAVA_EXTINGUISH, 0.8F, 0.8F);
        }
        if (this.spitCooldown > 0)
        {
            this.spitCooldown--;
            return;
        }
        LivingEntity target = getTarget();
        if (this.crust && target != null && target.isAlive())
        {
            double distance = distanceTo(target);
            if (distance > SPIT_NEAREST && distance < SPIT_FURTHEST && getSensing().hasLineOfSight(target))
            {
                spit(server, target);
                this.spitCooldown = SPIT_COOLDOWN + this.random.nextInt(SPIT_COOLDOWN_SPREAD);
            }
        }
    }

    private void spit(ServerLevel server, LivingEntity target)
    {
        Vec3 from = getEyePosition().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(getBbWidth() * 0.6D));
        Vec3 direction = target.getEyePosition().subtract(from).normalize();
        LavaSpit spit = new LavaSpit(server, this, direction, SPIT);
        spit.setPos(from.x, from.y, from.z);
        server.addFreshEntity(spit);
        CreatureVoices.callOut(this, ModSounds.LAVA_LIZARD_FIRE);
    }

    /** Lava, magma or a vent's molten rock against or under it: what it rebuilds its crust from. */
    private boolean touchesLava()
    {
        if (isInLava())
        {
            return true;
        }
        AABB around = getBoundingBox().inflate(1.0D);
        for (BlockPos at : BlockPos.betweenClosed(BlockPos.containing(around.minX, around.minY, around.minZ), BlockPos.containing(around.maxX, around.maxY, around.maxZ)))
        {
            BlockState state = level().getBlockState(at);
            if (state.is(Blocks.MAGMA_BLOCK) || state.is(ModBlocks.MOLTEN_ROCK.get()) || state.getFluidState().is(FluidTags.LAVA))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * A blow struck by something's own hand breaks the crust, as the game's knife does; a shot or a
     * blast does not. The blow lands on the armour all the same - the crust is what takes it.
     */
    @Override
    public boolean hurt(DamageSource source, float amount)
    {
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.crust && source.getDirectEntity() instanceof LivingEntity && source.getDirectEntity() == source.getEntity())
        {
            setCrust(false);
            if (level() instanceof ServerLevel server)
            {
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.BASALT_BREAK, SoundSource.HOSTILE, 1.2F, 0.7F);
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MAGMA_BLOCK.defaultBlockState()), getX(), getY() + getBbHeight(), getZ(), 24, getBbWidth() / 4.0D, 0.2D,
                    getBbWidth() / 4.0D, 0.1D);
            }
        }
        return hurt;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return LavaLizardVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalLavaLizardModels(), this.random);
    }
}
