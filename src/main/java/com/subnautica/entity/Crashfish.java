package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Lurks, then charges and detonates.
 *
 * <p>
 * The donors agree on the shape of it and so does the game they are copying: three health, no
 * melee damage at all, and a blast when it reaches you. The explosion is the attack, which is why
 * {@code ATTACK_DAMAGE} is zero rather than absent - a melee goal needs the attribute to exist,
 * and keeping it at zero lets vanilla's goal do the chasing while the blast does the damage.
 *
 * <p>
 * <b>The blast leaves the seafloor alone.</b> Two donors pass {@code DESTROY} and one passes
 * {@code BREAK}, which carves a crater out of the terrain. That is wrong twice over: Subnautica's
 * crashfish hurts the diver without rearranging the reef, and this project does not let a
 * creature edit the world. It damages what is near it and nothing else.
 *
 * <p>
 * The ambush is in the numbers rather than in a hiding place. In Subnautica it waits inside a
 * coral tube and launches when a diver passes; there is no coral tube block here yet, so instead
 * it keeps to where it spawned and notices only what comes close. {@code subnautica_flow}'s model
 * brings an {@code animation.Crashfish.exp} that nothing plays yet - a wind-up before the blast
 * is worth having once there is a tube to burst out of.
 */
public class Crashfish extends Fauna
{
    /** Blast radius, from the two donors that agree; the third uses four and levels the reef. */
    private static final float BLAST = 2.0F;

    /** As far as a vanilla explosion is heard, since that is what it is. */
    private static final double BLAST_HEARD_FOR = 64.0D;

    /** How far it wanders from where it spawned, so an ambush stays where it was laid. */
    private static final int TERRITORY = 12;

    public Crashfish(EntityType<? extends Crashfish> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3.0D).add(Attributes.MOVEMENT_SPEED, 1.0D).add(Attributes.ATTACK_DAMAGE, 0.0D).add(Attributes.FOLLOW_RANGE, 10.0D);
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return CrashfishVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalCrashfishModels(), this.random);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.4D, true));
        this.goalSelector.addGoal(3, new RandomSwimmingGoal(this, 1.0D, 60));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, false));
    }

    /**
     * Goes off when a diver reaches it, and is gone.
     *
     * <p>
     * Hooked on the touch rather than on the melee swing because that is the moment the donors
     * all chose and the moment the game shows: it does not bite and then explode, it arrives and
     * explodes. A creative or spectating player is not worth dying for, which is the one case
     * every donor guards.
     */
    @Override
    public void playerTouch(Player player)
    {
        if (level().isClientSide() || !isAlive() || player.isCreative() || player.isSpectator())
        {
            return;
        }
        // NONE, not DESTROY: the blast hurts what is in it and leaves the seafloor as it was.
        CreatureVoices.oneOff(this, ModSounds.CRASHFISH_BOOM, BLAST_HEARD_FOR);
        level().explode(this, getX(), getY(), getZ(), BLAST, Level.ExplosionInteraction.NONE);
        discard();
    }

    /**
     * Keeps to where it was spawned, so it is waiting rather than roaming.
     *
     * <p>
     * Set here and not in {@code setPos}, which the entity constructor calls before the creature
     * has a position: doing it there tethered every crashfish to the world origin, and one
     * spawned beside a diver swam off to meet it instead of charging.
     */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group)
    {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, group);
        restrictTo(blockPosition(), TERRITORY);
        return data;
    }
}
