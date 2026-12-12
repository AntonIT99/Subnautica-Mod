package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;

import net.minecraft.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * The only creature in the mod that comes to you and means nothing by it.
 *
 * <p>
 * Everything else here either flees or attacks. The cuddlefish does neither: it notices a diver
 * from twelve blocks, swims over, and keeps a couple of blocks' company until they leave. After
 * eight species of fish that run and predators that do not, a creature whose whole behaviour is
 * curiosity is worth more than another set of flee numbers - it is the first time the water does
 * something friendly.
 *
 * <p>
 * It is not tameable and does not hatch from an egg here. Both are real Subnautica mechanics and
 * both need items and a container to live in, which is P10's work; what is built is the part that
 * needs nothing but the creature.
 */
public class Cuddlefish extends Fauna
{
    /** How far off it notices a diver, and how close it then keeps, in blocks. */
    private static final double NOTICE = 12.0D;
    private static final double COMPANY = 2.5D;

    /** Beyond this it gives up and goes back to wandering. */
    private static final double GIVE_UP = 20.0D;

    public Cuddlefish(EntityType<? extends Cuddlefish> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0D).add(Attributes.MOVEMENT_SPEED, 0.9D);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        this.goalSelector.addGoal(2, new CuriousGoal());
        this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0D, 40));
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return CuddlefishVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalCuddlefishModels(), this.random);
    }

    /** Whether it is currently keeping someone company, which is what a test can see. */
    @Nullable
    public Player companion()
    {
        return level().getNearestPlayer(this, NOTICE);
    }

    /**
     * Swims over to the nearest diver and stays near them.
     *
     * <p>
     * Paths through the navigation rather than steering the move control, which the crabsnake
     * established moves a {@code Fauna} almost not at all in water.
     */
    private final class CuriousGoal extends Goal
    {
        private static final int REPATH = 20;

        @Nullable
        private Player friend;
        private int sinceRepath;

        private CuriousGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            this.friend = level().getNearestPlayer(Cuddlefish.this, NOTICE);
            return this.friend != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return this.friend != null && this.friend.isAlive() && distanceToSqr(this.friend) <= GIVE_UP * GIVE_UP;
        }

        @Override
        public void start()
        {
            this.sinceRepath = 0;
        }

        @Override
        public void stop()
        {
            this.friend = null;
            getNavigation().stop();
        }

        @Override
        public void tick()
        {
            if (this.friend == null)
            {
                return;
            }
            getLookControl().setLookAt(this.friend, 30.0F, 30.0F);
            if (distanceToSqr(this.friend) <= COMPANY * COMPANY)
            {
                // Close enough. Hanging there is the whole point; swimming circles is not.
                getNavigation().stop();
                return;
            }
            if (this.sinceRepath-- <= 0)
            {
                this.sinceRepath = REPATH;
                getNavigation().moveTo(this.friend, 1.0D);
            }
        }
    }
}
