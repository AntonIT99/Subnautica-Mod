package com.subnautica.pda;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KnowledgeTest
{
    private static final ResourceLocation ENTRY = ResourceLocation.fromNamespaceAndPath("subnautica", "fabricator");
    private static final ResourceLocation BLUEPRINT = ResourceLocation.fromNamespaceAndPath("subnautica", "power_cell");

    private static ScanEntry entry(int scans, boolean unlocks)
    {
        return new ScanEntry(ScanEntry.TargetKind.BLOCK, ResourceLocation.fromNamespaceAndPath("subnautica", "fabricator"), scans, unlocks ? Optional.of(BLUEPRINT) : Optional.empty(), "technology");
    }

    @Test
    @DisplayName("one scan finishes a single-scan entry and grants its blueprint")
    void oneScanCompletesAndUnlocks()
    {
        Knowledge.Transition transition = Knowledge.apply(ScanProgress.EMPTY, ENTRY, entry(1, true));

        assertEquals(Knowledge.Result.COMPLETED, transition.outcome().result());
        assertEquals(Optional.of(BLUEPRINT), transition.outcome().unlocked());
        assertTrue(transition.progress().hasBlueprint(BLUEPRINT));
    }

    @Test
    @DisplayName("a fragment entry keeps partial progress and only finishes on the last scan")
    void fragmentsProgress()
    {
        ScanEntry fabricator = entry(3, true);

        Knowledge.Transition first = Knowledge.apply(ScanProgress.EMPTY, ENTRY, fabricator);
        assertEquals(Knowledge.Result.PROGRESSED, first.outcome().result());
        assertEquals(1, first.outcome().scans());
        assertEquals(3, first.outcome().required());
        assertFalse(first.progress().hasBlueprint(BLUEPRINT), "a blueprint was granted before the entry was complete");

        Knowledge.Transition second = Knowledge.apply(first.progress(), ENTRY, fabricator);
        assertEquals(Knowledge.Result.PROGRESSED, second.outcome().result());
        assertEquals(2, second.progress().scansOf(ENTRY));

        Knowledge.Transition third = Knowledge.apply(second.progress(), ENTRY, fabricator);
        assertEquals(Knowledge.Result.COMPLETED, third.outcome().result());
        assertTrue(third.progress().hasBlueprint(BLUEPRINT));
    }

    @Test
    @DisplayName("scanning something already known changes nothing")
    void alreadyKnownIsNotProgress()
    {
        ScanProgress known = Knowledge.apply(ScanProgress.EMPTY, ENTRY, entry(1, true)).progress();

        Knowledge.Transition again = Knowledge.apply(known, ENTRY, entry(1, true));

        assertEquals(Knowledge.Result.ALREADY_KNOWN, again.outcome().result());
        assertEquals(Optional.empty(), again.outcome().unlocked());
        assertEquals(known, again.progress());
    }

    @Test
    @DisplayName("an entry with nothing to unlock still completes")
    void entriesNeedNotUnlockAnything()
    {
        Knowledge.Transition transition = Knowledge.apply(ScanProgress.EMPTY, ENTRY, entry(1, false));

        assertEquals(Knowledge.Result.COMPLETED, transition.outcome().result());
        assertEquals(Optional.empty(), transition.outcome().unlocked());
        assertTrue(transition.progress().blueprints().isEmpty());
    }

    @Test
    @DisplayName("a datapack raising the fragment count does not wipe earlier progress")
    void raisingTheCountKeepsProgress()
    {
        ScanProgress twoOfTwo = Knowledge.apply(Knowledge.apply(ScanProgress.EMPTY, ENTRY, entry(2, true)).progress(), ENTRY, entry(2, true)).progress();

        // The same entry, now asking for three. The two scans already done still count, and the
        // blueprint already granted is not taken away.
        Knowledge.Transition after = Knowledge.apply(twoOfTwo, ENTRY, entry(3, true));

        assertEquals(3, after.outcome().scans());
        assertEquals(Knowledge.Result.COMPLETED, after.outcome().result());
        assertTrue(after.progress().hasBlueprint(BLUEPRINT));
    }
}
