package com.subnautica.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The invitation list: what counts as a line, and what a dimension gets out of it. */
class SpeciesSpawnsTest
{
    private static final ResourceLocation OVERWORLD = ResourceLocation.parse("minecraft:overworld");
    private static final ResourceLocation NETHER = ResourceLocation.parse("minecraft:the_nether");

    @Test
    @DisplayName("an invited species is invited, and only where it was invited")
    void anInvitationReachesOneDimensionOnly()
    {
        SpeciesSpawns spawns = SpeciesSpawns.of(List.of("minecraft:overworld/peeper"));

        assertTrue(spawns.has(OVERWORLD, "peeper"));
        assertFalse(spawns.has(NETHER, "peeper"), "an Overworld invitation reached the Nether");
        assertFalse(spawns.has(OVERWORLD, "stalker"), "inviting a peeper invited a stalker");
    }

    @Test
    @DisplayName("nothing is invited by default, which is what keeps a world unmodified")
    void nothingIsInvitedByDefault()
    {
        assertTrue(SpeciesSpawns.NONE.isEmpty());
        assertFalse(SpeciesSpawns.NONE.has(OVERWORLD, "peeper"));
        assertEquals(Set.of(), SpeciesSpawns.NONE.in(OVERWORLD));
        assertTrue(SpeciesSpawns.of(List.of()).isEmpty(), "an empty list should be the same as no list");
    }

    @Test
    @DisplayName("a dimension gets its own species and no others")
    void eachDimensionGetsItsOwn()
    {
        SpeciesSpawns spawns = SpeciesSpawns.of(List.of("minecraft:overworld/peeper", "minecraft:overworld/stalker", "minecraft:the_nether/lava_lizard"));

        assertEquals(Set.of("peeper", "stalker"), spawns.in(OVERWORLD));
        assertEquals(Set.of("lava_lizard"), spawns.in(NETHER));
    }

    /**
     * A dimension id may hold a slash in its path, and nothing here has to work out where it ends:
     * a lookup puts the halves back together rather than splitting the line, so both readings of
     * {@code deep:deep/ocean/peeper} answer correctly to whichever dimension is asked about.
     */
    @Test
    @DisplayName("a dimension whose own id holds a slash still works")
    void aSlashInTheDimensionIsNoTrouble()
    {
        SpeciesSpawns spawns = SpeciesSpawns.of(List.of("deep:deep/ocean/peeper"));

        assertTrue(SpeciesSpawns.isEntry("deep:deep/ocean/peeper"));
        assertTrue(spawns.has(ResourceLocation.parse("deep:deep/ocean"), "peeper"));
        assertEquals(Set.of("peeper"), spawns.in(ResourceLocation.parse("deep:deep/ocean")));
    }

    /**
     * The real trap, and the reason the prefix carries its slash: one dimension's id can be the
     * start of another's. Collecting by the bare id would hand the Overworld every invitation
     * written for an Overworld-shaped name, which is how a species would turn up in the wrong world.
     */
    @Test
    @DisplayName("a dimension does not collect the invitations of one whose id it starts")
    void aLongerNameIsADifferentDimension()
    {
        SpeciesSpawns spawns = SpeciesSpawns.of(List.of("minecraft:overworld_deep/boneshark"));

        assertEquals(Set.of(), spawns.in(OVERWORLD), "the Overworld collected another dimension's invitation");
        assertFalse(spawns.has(OVERWORLD, "boneshark"));
        assertEquals(Set.of("boneshark"), spawns.in(ResourceLocation.parse("minecraft:overworld_deep")));
    }

    @Test
    @DisplayName("a line has to name both halves")
    void bothHalvesAreRequired()
    {
        assertTrue(SpeciesSpawns.isEntry("minecraft:overworld/peeper"));
        assertTrue(SpeciesSpawns.isEntry("someone_elses:dimension/blood_crawler"), "another mod's dimension should be nameable");
        assertFalse(SpeciesSpawns.isEntry("peeper"), "a species with no dimension was accepted");
        assertFalse(SpeciesSpawns.isEntry("minecraft:overworld"), "a dimension with no species was accepted");
        assertFalse(SpeciesSpawns.isEntry("minecraft:overworld/"), "a trailing slash was accepted as a species");
        assertFalse(SpeciesSpawns.isEntry("/peeper"), "a missing dimension was accepted");
        assertFalse(SpeciesSpawns.isEntry("MINECRAFT:Overworld/peeper"), "an upper-case id was accepted");
        assertFalse(SpeciesSpawns.isEntry(42), "something that is not a string was accepted");
    }

    /**
     * A name that does not exist is kept rather than refused, so a config may be written before the
     * creature or the dimension arrives - the same promise the disabled lists already make.
     */
    @Test
    @DisplayName("a species or dimension that does not exist is kept and does nothing")
    void whatDoesNotExistIsStillAccepted()
    {
        SpeciesSpawns spawns = SpeciesSpawns.of(List.of("notamod:nowhere/seadragonling"));

        assertTrue(SpeciesSpawns.isEntry("notamod:nowhere/seadragonling"));
        assertTrue(spawns.has(ResourceLocation.parse("notamod:nowhere"), "seadragonling"));
        assertEquals(Set.of(), spawns.in(OVERWORLD), "an invitation elsewhere leaked into the Overworld");
    }
}
