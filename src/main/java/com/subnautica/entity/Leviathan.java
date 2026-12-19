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

    /** How long a roar is shown for, in ticks: Ember's Reaper holds its for 85. */
    private static final int ROAR_TICKS = 85;

    private static final EntityDataAccessor<Integer> STRIKING = SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROARING = SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ROUSED = SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.BOOLEAN);

    private final double metres;
    private final LeviathanPart[] parts;
    private BlockPos home;
    private boolean laidOut;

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
        return fromMouth(target) <= reach();
    }

    /**
     * How far something is from its mouth, in blocks.
     *
     * <p>
     * Not {@code distanceTo}, which measures from the middle of the body. On an animal this long
     * the two are far apart: the Sea Dragon's mouth sits some fifty-four blocks ahead of its
     * position, so a diver "twenty blocks away" may be beside its ribs and well behind the teeth.
     * Anything thrown or bitten from the mouth should be measured from the mouth.
     */
    public double fromMouth(LivingEntity target)
    {
        return head().distanceTo(target.position().add(0.0D, target.getBbHeight() / 2.0D, 0.0D));
    }

    /** What a bite does to this target, in half hearts. */
    protected abstract float biteDamage(LivingEntity target);

    /** Bites, and shows it. Returns whether the bite landed. */
    public boolean strike(LivingEntity target)
    {
        this.entityData.set(STRIKING, STRIKE_TICKS);
        return target.hurt(damageSources().mobAttack(this), biteDamage(target));
    }

    private void countDown(EntityDataAccessor<Integer> ticks)
    {
        if (this.entityData.get(ticks) > 0)
        {
            this.entityData.set(ticks, this.entityData.get(ticks) - 1);
        }
    }

    /** Whether it has prey held in its jaws. Only a species that seizes ever does. */
    public boolean isHolding()
    {
        return false;
    }

    /** Whether it has something to hunt, which a variant may show in place of its swim. */
    public boolean isRoused()
    {
        return this.entityData.get(ROUSED);
    }

    /** Shows a roar, for a variant whose donor drew one. The sound is the species' own business. */
    public void showRoar()
    {
        this.entityData.set(ROARING, ROAR_TICKS);
    }

    /** Whether a roar is being shown. */
    public boolean isRoaring()
    {
        return this.entityData.get(ROARING) > 0;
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
        builder.define(ROARING, 0);
        builder.define(ROUSED, false);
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
        if (!level().isClientSide())
        {
            countDown(STRIKING);
            countDown(ROARING);
            // Roused for exactly as long as it has something to hunt, which is when Ember's Ghost is.
            boolean hunting = getTarget() != null && getTarget().isAlive();
            if (hunting != this.entityData.get(ROUSED))
            {
                this.entityData.set(ROUSED, hunting);
            }
        }
        layOutBody();
    }

    /**
     * Puts the parts along the body, nose first.
     *
     * <p>
     * A variant drawn as one model is rigid, so its parts lie in a straight line on its heading
     * and the boxes match the drawing. A variant drawn as a head with a {@link Trail} bends: the
     * foremost part is fixed to the head and each of the others keeps its distance from the one
     * ahead of it, moving straight towards it, so the body follows the path the head has swum
     * rather than swinging round behind it like a plank. Both sides do this every tick from the
     * same positions, so the boxes a diver hits and the segments a client draws stay together.
     *
     * <p>
     * It is laid out straight when it is first put down, and again if it moves further in a tick
     * than its own length, which is a teleport and not a swim.
     */
    private void layOutBody()
    {
        Vec3 heading = heading();
        double link = length() / this.parts.length;
        Vec3 front = position().add(heading.scale(length() / 2.0D - link / 2.0D));
        boolean straight = !isTrailed() || !this.laidOut || this.parts[0].position().distanceToSqr(front) > length() * length();
        this.laidOut = true;
        place(this.parts[0], front);
        for (int index = 1; index < this.parts.length; index++)
        {
            Vec3 ahead = this.parts[index - 1].position();
            Vec3 back = this.parts[index].position().subtract(ahead);
            // On top of the one ahead it has no direction to keep, and falls in behind on the heading.
            Vec3 direction = straight || back.lengthSqr() < 1.0E-6D ? heading.scale(-1.0D) : back.normalize();
            place(this.parts[index], ahead.add(direction.scale(link)));
        }
    }

    private static void place(LeviathanPart part, Vec3 to)
    {
        Vec3 before = part.position();
        part.setPos(to.x, to.y, to.z);
        part.xo = before.x;
        part.yo = before.y;
        part.zo = before.z;
        part.xOld = before.x;
        part.yOld = before.y;
        part.zOld = before.z;
    }

    /** Whether this individual's variant is drawn as a head with segments behind, and so bends. */
    public boolean isTrailed()
    {
        return variant() instanceof Segmented segmented && segmented.trail() != null;
    }

    /**
     * Where the body is at a distance behind its nose, measured along it, between ticks.
     *
     * <p>
     * The body is the line from the nose through each part to the tail, and past the tail it runs
     * on as the last stretch points. This is what a renderer needs to set a segment down on a body
     * that has bent.
     */
    public Vec3 bodyPoint(double behindNose, float partialTick)
    {
        return along(behindNose, partialTick, false);
    }

    /**
     * Which way the body points at a distance behind its nose, towards the nose: a direction in all
     * three dimensions, so a body that follows its head down a dive points down where it dives.
     */
    public Vec3 bodyDirection(double behindNose, float partialTick)
    {
        return along(behindNose, partialTick, true);
    }

    /** Which way the body points at a distance behind its nose, towards the nose, as a yaw in degrees. */
    public float bodyYaw(double behindNose, float partialTick)
    {
        Vec3 forward = along(behindNose, partialTick, true);
        return (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
    }

    private Vec3 along(double behindNose, float partialTick, boolean direction)
    {
        double link = length() / this.parts.length;
        Vec3 from = this.parts[0].getPosition(partialTick).add(Vec3.directionFromRotation(0.0F, getViewYRot(partialTick)).scale(link / 2.0D));
        double left = Math.max(0.0D, behindNose);
        Vec3 back = Vec3.directionFromRotation(0.0F, getViewYRot(partialTick)).scale(-1.0D);
        for (LeviathanPart part : this.parts)
        {
            Vec3 to = part.getPosition(partialTick);
            Vec3 stretch = to.subtract(from);
            double reach = stretch.length();
            if (reach > 1.0E-6D)
            {
                back = stretch.scale(1.0D / reach);
            }
            if (left <= reach)
            {
                return direction ? back.scale(-1.0D) : from.add(back.scale(left));
            }
            left -= reach;
            from = to;
        }
        return direction ? back.scale(-1.0D) : from.add(back.scale(left));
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
            if (!(variant() instanceof Striking striking))
            {
                return PlayState.STOP;
            }
            RawAnimation strike = this.entityData.get(STRIKING) > 0 ? striking.strike() : null;
            if (isHolding() && striking.hold() != null)
            {
                strike = striking.hold();
            }
            return strike != null ? state.setAndContinue(strike) : PlayState.STOP;
        }));
        controllers.add(new AnimationController<>(this, "roar", 4, state ->
        {
            RawAnimation roar = isRoaring() && variant() instanceof Striking striking ? striking.roar() : null;
            return roar != null ? state.setAndContinue(roar) : PlayState.STOP;
        }));
    }

    /** A variant with a loop for hunting plays it in place of its swim while it hunts. */
    @Override
    protected RawAnimation swimAnimation()
    {
        RawAnimation roused = isRoused() && variant() instanceof Striking striking ? striking.roused() : null;
        return roused != null ? roused : super.swimAnimation();
    }
}
