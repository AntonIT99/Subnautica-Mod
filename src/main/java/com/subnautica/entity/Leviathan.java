package com.subnautica.entity;

import com.subnautica.Subnautica;
import net.neoforged.neoforge.entity.PartEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * What the leviathans share: a body tens of metres long, a place they belong to, and no coming back.
 *
 * <p>
 * <b>The body.</b> A Minecraft box is square and a box past four blocks covers open water, so the
 * animal's own box stays at the cap and sits amidships, and the rest of its length is a row of
 * {@link LeviathanPart}s laid out ahead and astern along its heading, as the Ender Dragon is built.
 * A knife lands wherever it touches the animal, and a diver is bitten by the head rather than by
 * the middle: {@link #head()} is where the mouth is, and a strike reaches from there.
 *
 * <p>
 * <b>The place.</b> The game puts each leviathan down by hand and it keeps to its ground: the Dunes
 * have eight Reapers because eight were placed there. So each has a home, set by
 * {@code LeviathanSpawner} from the game's own positions, and its goals keep it within reach of
 * it. One summoned by an egg takes where it appeared as home.
 *
 * <p>
 * <b>No coming back.</b> The game does not replace a leviathan that is killed. Neither does this:
 * one is never removed for being far away, and the spawner puts each down once.
 */
public abstract class Leviathan extends Fauna
{
    /** How far apart the stretches of the body are, in blocks, at the animal's ordinary size. */
    private static final double PART_SPACING = 9.0D;
    private static final int FEWEST_PARTS = 2;
    private static final int MOST_PARTS = 12;
    /** How long the strike animation is given, in ticks: the donors' attacks run half a second to one and a half. */
    private static final int STRIKE_TICKS = 16;
    private static final String HOME_TAG = "Home";

    private static final EntityDataAccessor<Integer> STRIKING = SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.INT);

    private final double metres;
    private final LeviathanPart[] parts;
    private BlockPos home;

    /**
     * @param metres
     *            how long the species is, from the wiki, at an individual's ordinary size
     */
    protected Leviathan(EntityType<? extends WaterAnimal> type, Level level, double metres)
    {
        super(type, level);
        this.metres = metres;
        this.parts = new LeviathanPart[(int) Math.clamp(Math.round(metres / PART_SPACING), FEWEST_PARTS, MOST_PARTS)];
        for (int index = 0; index < this.parts.length; index++)
        {
            this.parts[index] = new LeviathanPart(this);
        }
        // The parts take the ids after its own, so both sides can find one from the other.
        setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        this.noCulling = true;
    }

    /**
     * Whether a variant's model is in the mod at all.
     *
     * <p>
     * A variant is declared in code and its files are brought in by
     * {@code scripts/import-donor-model.py}, and the two can be out of step: a variant whose row
     * has not been imported has nothing to be drawn with. Asked of the mod's own files, so the
     * server can answer it as well as the client.
     */
    public static boolean isImported(FaunaVariant variant)
    {
        if (variant == null)
        {
            return false;
        }
        String assets = "/assets/" + Subnautica.MOD_ID + "/";
        Trail trail = variant instanceof Segmented segmented ? segmented.trail() : null;
        // A head without its segments is not the animal, so a trailed variant needs both.
        boolean trailed = trail == null || Subnautica.class.getResource(assets + "geo/entity/" + trail.model() + ".geo.json") != null;
        return trailed
            && (Subnautica.class.getResource(assets + "geo/entity/" + variant.model() + ".geo.json") != null || Subnautica.class.getResource(assets + "dress/" + variant.model() + ".json") != null);
    }

    /** How long this individual is, nose to tail, in blocks. */
    public double length()
    {
        return this.metres * size();
    }

    /** Where it belongs, or where it is if nobody has said. */
    public BlockPos home()
    {
        return this.home != null ? this.home : blockPosition();
    }

    public void setHome(BlockPos home)
    {
        this.home = home;
    }

    /** The way it is heading, level: its body lies along this. */
    public Vec3 heading()
    {
        return Vec3.directionFromRotation(0.0F, getYRot());
    }

    /** Where its mouth is: the forward end of its body, at the height of its middle. */
    public Vec3 head()
    {
        return position().add(0.0D, getBbHeight() / 2.0D, 0.0D).add(heading().scale(length() / 2.0D - getBbWidth() / 2.0D));
    }

    /** How far from its mouth a bite lands, in blocks: more for a bigger mouth. */
    public double reach()
    {
        return 4.0D + length() * 0.04D;
    }

    /** Whether its mouth is on something. */
    public boolean reaches(LivingEntity target)
    {
        Vec3 middle = target.position().add(0.0D, target.getBbHeight() / 2.0D, 0.0D);
        return head().distanceToSqr(middle) <= reach() * reach();
    }

    /** What a bite does to this target, in half hearts. */
    protected abstract float biteDamage(LivingEntity target);

    /** Bites, and shows it. Returns whether the bite landed. */
    public boolean strike(LivingEntity target)
    {
        this.entityData.set(STRIKING, STRIKE_TICKS);
        return target.hurt(damageSources().mobAttack(this), biteDamage(target));
    }

    /** Called as a hunt turns from circling to the charge: the moment to be heard. */
    protected void onCharge(LivingEntity target)
    {
        // A species that roars says so.
    }

    /** Called when it has drawn off after a strike. */
    protected void onWithdrawn()
    {
        // A species that loses interest says so.
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STRIKING, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (this.home != null)
        {
            tag.put(HOME_TAG, NbtUtils.writeBlockPos(this.home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, HOME_TAG).ifPresent(this::setHome);
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!level().isClientSide() && this.entityData.get(STRIKING) > 0)
        {
            this.entityData.set(STRIKING, this.entityData.get(STRIKING) - 1);
        }
        layOutBody();
    }

    /** Puts the parts along the body: evenly from tail to nose, on the heading. */
    private void layOutBody()
    {
        Vec3 heading = heading();
        for (int index = 0; index < this.parts.length; index++)
        {
            double along = ((index + 0.5D) / this.parts.length - 0.5D) * length();
            LeviathanPart part = this.parts[index];
            Vec3 before = part.position();
            part.setPos(getX() + heading.x * along, getY(), getZ() + heading.z * along);
            part.xo = before.x;
            part.yo = before.y;
            part.zo = before.z;
            part.xOld = before.x;
            part.yOld = before.y;
            part.zOld = before.z;
        }
    }

    @Override
    public void setId(int id)
    {
        super.setId(id);
        // Null while Entity's own constructor runs, before this class has built them.
        if (this.parts != null)
        {
            for (int index = 0; index < this.parts.length; index++)
            {
                this.parts[index].setId(id + index + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity()
    {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts()
    {
        return this.parts;
    }

    /** The whole animal, not its middle: or it vanishes when its box leaves the screen and its tail is still on it. */
    @Override
    public AABB getBoundingBoxForCulling()
    {
        return getBoundingBox().inflate(length() / 2.0D);
    }

    @Override
    public boolean removeWhenFarAway(double distance)
    {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence()
    {
        return true;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    /** Whether a point is open water, which is the only place a leviathan is sent. */
    protected boolean isOpenWater(Vec3 point)
    {
        return level().getFluidState(BlockPos.containing(point)).is(FluidTags.WATER);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers)
    {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "strike", 2, state ->
        {
            RawAnimation strike = this.entityData.get(STRIKING) > 0 && variant() instanceof Striking striking ? striking.strike() : null;
            return strike != null ? state.setAndContinue(strike) : PlayState.STOP;
        }));
    }
}
