package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.entity.Ampeel;
import com.subnautica.entity.Biter;
import com.subnautica.entity.Bladderfish;
import com.subnautica.entity.Bleeder;
import com.subnautica.entity.Blighter;
import com.subnautica.entity.BloodCrawler;
import com.subnautica.entity.Boneshark;
import com.subnautica.entity.Boomerang;
import com.subnautica.entity.CaveCrawler;
import com.subnautica.entity.Crabsnake;
import com.subnautica.entity.Crabsquid;
import com.subnautica.entity.Crashfish;
import com.subnautica.entity.Crawler;
import com.subnautica.entity.Cuddlefish;
import com.subnautica.entity.Eyeye;
import com.subnautica.entity.Fauna;
import com.subnautica.entity.Holefish;
import com.subnautica.entity.Hoverfish;
import com.subnautica.entity.LavaLarva;
import com.subnautica.entity.LavaLizard;
import com.subnautica.entity.Mesmer;
import com.subnautica.entity.Peeper;
import com.subnautica.entity.Reginald;
import com.subnautica.entity.Rockgrub;
import com.subnautica.entity.Sandshark;
import com.subnautica.entity.Stalker;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.function.Supplier;

/** This mod's creatures. Where each one lives is data; this is the type and the rules to spawn it. */
public final class ModEntities
{
    public static final DeferredRegister<EntityType<?>> REGISTER = DeferredRegister.create(Registries.ENTITY_TYPE, Subnautica.MOD_ID);

    public static final Supplier<EntityType<Peeper>> PEEPER = REGISTER.register("peeper",
        () -> EntityType.Builder.of(Peeper::new, MobCategory.WATER_AMBIENT).sized(0.5F, 0.51F).clientTrackingRange(4).build("peeper"));

    /**
     * A monster rather than water ambience, because the category decides the spawn cap a
     * creature answers to and a hunter has to be rarer than its prey. Light is not part of it:
     * {@link Fauna#canSpawn} replaces the vanilla rule outright, so bleeders come in the deep
     * rather than only in the dark.
     */
    public static final Supplier<EntityType<Bleeder>> BLEEDER = REGISTER.register("bleeder",
        () -> EntityType.Builder.of(Bleeder::new, MobCategory.MONSTER).sized(0.25F, 0.11F).clientTrackingRange(8).build("bleeder"));

    /**
     * A monster for the same reason the bleeder is one, and tracked further out than either:
     * a creature that detonates has to be drawn before it is on top of the diver.
     */
    public static final Supplier<EntityType<Crashfish>> CRASHFISH = REGISTER.register("crashfish",
        () -> EntityType.Builder.of(Crashfish::new, MobCategory.MONSTER).sized(0.7F, 0.54F).clientTrackingRange(10).build("crashfish"));

    /**
     * Sized as its donors size it, 1.5 by 1.2, and tracked furthest of the three hunters: a
     * creature this fast has to be drawn well before it arrives.
     */
    public static final Supplier<EntityType<Stalker>> STALKER = REGISTER.register("stalker",
        () -> EntityType.Builder.of(Stalker::new, MobCategory.MONSTER).sized(4.0F, 1.88F).clientTrackingRange(12).build("stalker"));

    /** A long eel, and tracked furthest of all: its reach is six blocks beyond its body. */
    public static final Supplier<EntityType<Ampeel>> AMPEEL = REGISTER.register("ampeel",
        () -> EntityType.Builder.of(Ampeel::new, MobCategory.MONSTER).sized(4.0F, 3.85F).clientTrackingRange(14).build("ampeel"));

    /** A flat disc of a fish. Tracked far, because it starts working at sixteen blocks. */
    public static final Supplier<EntityType<Mesmer>> MESMER = REGISTER.register("mesmer",
        () -> EntityType.Builder.of(Mesmer::new, MobCategory.MONSTER).sized(1.5F, 0.81F).clientTrackingRange(16).build("mesmer"));

    /**
     * Long, armoured and rooted to its den.
     *
     * <p>
     * Twenty-five metres of animal and a box four blocks across, which is as much as a box can
     * usefully be: past that it stops describing a creature and starts covering open water. The
     * head and the first few segments are inside it and the rest of the tail is not. {@code se}'s
     * answer was to split the creature into a head entity and a tail entity, which is a larger
     * change than this is worth.
     */
    public static final Supplier<EntityType<Crabsnake>> CRABSNAKE = REGISTER.register("crabsnake",
        () -> EntityType.Builder.of(Crabsnake::new, MobCategory.MONSTER).sized(4.0F, 2.17F).clientTrackingRange(12).build("crabsnake"));

    /** Half a metre and round; the box is {@code se}'s, the roundest of the four donors. */
    public static final Supplier<EntityType<Bladderfish>> BLADDERFISH = REGISTER.register("bladderfish",
        () -> EntityType.Builder.of(Bladderfish::new, MobCategory.WATER_AMBIENT).sized(0.5F, 0.4F).clientTrackingRange(4).build("bladderfish"));

    /** Flat enough that its box is the floor the size rule puts under a flat animal. */
    public static final Supplier<EntityType<Hoverfish>> HOVERFISH = REGISTER.register("hoverfish",
        () -> EntityType.Builder.of(Hoverfish::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.2F).clientTrackingRange(4).build("hoverfish"));

    /** The smallest box in the mod, and the floor under it at both ends. */
    public static final Supplier<EntityType<Rockgrub>> ROCKGRUB = REGISTER.register("rockgrub",
        () -> EntityType.Builder.of(Rockgrub::new, MobCategory.WATER_AMBIENT).sized(0.2F, 0.2F).clientTrackingRange(4).build("rockgrub"));

    /** Taller than it is wide, because it is drawn hanging rather than swimming. */
    public static final Supplier<EntityType<Cuddlefish>> CUDDLEFISH = REGISTER.register("cuddlefish",
        () -> EntityType.Builder.of(Cuddlefish::new, MobCategory.WATER_AMBIENT).sized(0.47F, 0.8F).clientTrackingRange(4).build("cuddlefish"));

    /** Taller than it is long: the body is a crescent stood on end. */
    public static final Supplier<EntityType<Boomerang>> BOOMERANG = REGISTER.register("boomerang",
        () -> EntityType.Builder.of(Boomerang::new, MobCategory.WATER_AMBIENT).sized(0.5F, 0.69F).clientTrackingRange(4).build("boomerang"));

    /** The largest of the small fish, and the longest box among them. */
    public static final Supplier<EntityType<Holefish>> HOLEFISH = REGISTER.register("holefish",
        () -> EntityType.Builder.of(Holefish::new, MobCategory.WATER_AMBIENT).sized(0.8F, 0.49F).clientTrackingRange(4).build("holefish"));

    public static final Supplier<EntityType<Reginald>> REGINALD = REGISTER.register("reginald",
        () -> EntityType.Builder.of(Reginald::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.48F).clientTrackingRange(4).build("reginald"));

    /** Ember draws it with fins that stand higher than the eye is long. */
    public static final Supplier<EntityType<Eyeye>> EYEYE = REGISTER.register("eyeye",
        () -> EntityType.Builder.of(Eyeye::new, MobCategory.WATER_AMBIENT).sized(0.4F, 0.51F).clientTrackingRange(4).build("eyeye"));

    /**
     * The sand shark, four and a half metres and flat: a wide-finned body that lies in the seabed.
     *
     * <p>
     * Its box is the default variant's, {@code se}'s, whose pectoral fins spread nearly as wide as
     * the animal is long - so the square footprint a Minecraft hitbox gives it is, for once, close
     * to the truth rather than a compromise.
     */
    public static final Supplier<EntityType<Sandshark>> SANDSHARK = REGISTER.register("sandshark",
        () -> EntityType.Builder.of(Sandshark::new, MobCategory.MONSTER).sized(4.0F, 1.48F).clientTrackingRange(12).build("sandshark"));

    /**
     * A hunter, so a monster for the cap it answers to, and tracked as far as the stalker: a pack
     * notices a diver from twenty blocks and has to be drawn before it arrives. The box is Ember's
     * fish at a metre and a half, its footprint as wide as the animal is long, as the size rule has it.
     */
    public static final Supplier<EntityType<Biter>> BITER = REGISTER.register("biter",
        () -> EntityType.Builder.of(Biter::new, MobCategory.MONSTER).sized(1.5F, 0.69F).clientTrackingRange(12).build("biter"));

    /** The biter's body in another skin, alone, and tracked less far: it sees eight blocks, not twenty. */
    public static final Supplier<EntityType<Blighter>> BLIGHTER = REGISTER.register("blighter",
        () -> EntityType.Builder.of(Blighter::new, MobCategory.MONSTER).sized(1.5F, 0.69F).clientTrackingRange(8).build("blighter"));

    /**
     * A walker, which nothing before it was, and a monster for the cap it answers to. Fire-immune,
     * as the game has it. The box is Ember's crawler at a metre across.
     */
    public static final Supplier<EntityType<CaveCrawler>> CAVE_CRAWLER = REGISTER.register("cave_crawler",
        () -> EntityType.Builder.of(CaveCrawler::new, MobCategory.MONSTER).sized(1.0F, 0.49F).fireImmune().clientTrackingRange(10).build("cave_crawler"));

    /** Two metres across its legs and taller than a diver, as Ember draws it; it sees sixteen blocks. */
    public static final Supplier<EntityType<BloodCrawler>> BLOOD_CRAWLER = REGISTER.register("blood_crawler",
        () -> EntityType.Builder.of(BloodCrawler::new, MobCategory.MONSTER).sized(2.0F, 2.47F).clientTrackingRange(10).build("blood_crawler"));

    /** A creature rather than a monster: it attacks nothing. Heat does not hurt it. */
    public static final Supplier<EntityType<LavaLarva>> LAVA_LARVA = REGISTER.register("lava_larva",
        () -> EntityType.Builder.of(LavaLarva::new, MobCategory.WATER_CREATURE).sized(1.0F, 0.35F).fireImmune().clientTrackingRange(6).build("lava_larva"));

    /** Five metres, so at the four-block cap across, as Ember draws it; it lives in lava, so fire is nothing to it. */
    public static final Supplier<EntityType<LavaLizard>> LAVA_LIZARD = REGISTER.register("lava_lizard",
        () -> EntityType.Builder.of(LavaLizard::new, MobCategory.MONSTER).sized(4.0F, 1.61F).fireImmune().clientTrackingRange(10).build("lava_lizard"));

    /** Seven metres, so at the four-block cap across and as tall as Ember draws it. */
    public static final Supplier<EntityType<Boneshark>> BONESHARK = REGISTER.register("boneshark",
        () -> EntityType.Builder.of(Boneshark::new, MobCategory.MONSTER).sized(4.0F, 4.0F).clientTrackingRange(10).build("boneshark"));

    /** Fifteen metres, so at the four-block cap both ways; seen from further off than most, at that size. */
    public static final Supplier<EntityType<Crabsquid>> CRABSQUID = REGISTER.register("crabsquid",
        () -> EntityType.Builder.of(Crabsquid::new, MobCategory.MONSTER).sized(4.0F, 4.0F).clientTrackingRange(12).build("crabsquid"));

    private ModEntities()
    {}

    public static void registerAttributes(EntityAttributeCreationEvent event)
    {
        event.put(PEEPER.get(), Peeper.attributes().build());
        event.put(BLEEDER.get(), Bleeder.attributes().build());
        event.put(CRASHFISH.get(), Crashfish.attributes().build());
        event.put(STALKER.get(), Stalker.attributes().build());
        event.put(AMPEEL.get(), Ampeel.attributes().build());
        event.put(MESMER.get(), Mesmer.attributes().build());
        event.put(CRABSNAKE.get(), Crabsnake.attributes().build());
        event.put(SANDSHARK.get(), Sandshark.attributes().build());
        event.put(BLADDERFISH.get(), Bladderfish.attributes().build());
        event.put(HOVERFISH.get(), Hoverfish.attributes().build());
        event.put(ROCKGRUB.get(), Rockgrub.attributes().build());
        event.put(CUDDLEFISH.get(), Cuddlefish.attributes().build());
        event.put(BOOMERANG.get(), Boomerang.attributes().build());
        event.put(HOLEFISH.get(), Holefish.attributes().build());
        event.put(REGINALD.get(), Reginald.attributes().build());
        event.put(EYEYE.get(), Eyeye.attributes().build());
        event.put(BITER.get(), Biter.attributes().build());
        event.put(BLIGHTER.get(), Blighter.attributes().build());
        event.put(CAVE_CRAWLER.get(), CaveCrawler.attributes().build());
        event.put(BLOOD_CRAWLER.get(), BloodCrawler.attributes().build());
        event.put(LAVA_LARVA.get(), LavaLarva.attributes().build());
        event.put(LAVA_LIZARD.get(), LavaLizard.attributes().build());
        event.put(BONESHARK.get(), Boneshark.attributes().build());
        event.put(CRABSQUID.get(), Crabsquid.attributes().build());
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event)
    {
        // REPLACE rather than AND: Fauna#canSpawn is the whole rule, feature switch included, and
        // a second opinion from a vanilla default would quietly reintroduce spawning we gated.
        event.register(PEEPER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BLEEDER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CRASHFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(STALKER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(AMPEEL.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(MESMER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CRABSNAKE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(SANDSHARK.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BLADDERFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(HOVERFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ROCKGRUB.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CUDDLEFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BOOMERANG.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(HOLEFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(REGINALD.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(EYEYE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BITER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BLIGHTER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        // The floor rather than the surface: a walker generated with a chunk is put on the seabed,
        // and one spawned later is only allowed where it already stands on something.
        event.register(CAVE_CRAWLER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, Crawler::canSpawnOnFloor, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BLOOD_CRAWLER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, Crawler::canSpawnOnFloor, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(LAVA_LARVA.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(LAVA_LIZARD.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BONESHARK.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(CRABSQUID.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Fauna::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
