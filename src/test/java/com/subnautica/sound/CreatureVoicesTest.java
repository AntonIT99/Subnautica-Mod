package com.subnautica.sound;

import com.subnautica.sound.CreatureVoices.Carry;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a diver hears at a distance, which is the whole of the near/distant rule.
 *
 * <p>
 * No Minecraft here: {@code carryAt} answers in distances and volumes rather than in sound events
 * exactly so this can be asked without the registries, in the same way the mesmer's lure is
 * tested as the rule it turns on rather than as a thing a mock player could stand in front of.
 */
class CreatureVoicesTest
{
    private static Optional<Carry> at(double distance)
    {
        return CreatureVoices.carryAt(distance * distance);
    }

    @Test
    void closeUpIsTheCloseRecording()
    {
        assertEquals(Optional.of(Carry.NEAR), at(0.0));
        assertEquals(Optional.of(Carry.NEAR), at(10.0));
        assertEquals(Optional.of(Carry.NEAR), at(CreatureVoices.NEAR_RANGE), "the near range should still be near");
    }

    @Test
    void pastTheNearRangeItIsTheFarRecording()
    {
        assertEquals(Optional.of(Carry.FAR), at(CreatureVoices.NEAR_RANGE + 0.5));
        assertEquals(Optional.of(Carry.FAR), at(60.0));
        assertEquals(Optional.of(Carry.FAR), at(CreatureVoices.FAR_RANGE), "the far range should still be heard");
    }

    @Test
    void pastTheFarRangeNothingIsSent()
    {
        assertTrue(at(CreatureVoices.FAR_RANGE + 0.5).isEmpty());
        assertTrue(at(500.0).isEmpty());
    }

    @Test
    void everyRecordingCarriesAsFarAsItIsChosenFor()
    {
        // The failure this guards is quiet and nasty: a volume that does not reach the distance
        // its recording is chosen for leaves a ring of divers who are sent a sound and hear
        // silence, which looks like the creature having stopped calling.
        assertEquals(CreatureVoices.NEAR_RANGE, Carry.NEAR.range(), 0.001);
        assertEquals(CreatureVoices.FAR_RANGE, Carry.FAR.range(), 0.001);
    }
}
