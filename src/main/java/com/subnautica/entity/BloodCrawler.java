package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;
import com.subnautica.sound.CreatureVoices;

import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The cave crawler's deep-water relative, on legs that reach more than a metre from its body.
 *
 * <p>
 * What the game says sets it apart is speed: it patrols the seabed in groups and moves much faster
 * than its cousin, and it climbs anything, a seabase or a submarine as readily as a cave wall. It
 * does not lunge - the game describes the cave crawler's leap and not this one's - so it runs a
 * diver down instead. It notices one at sixteen blocks, {@code mcnautica}'s figure.
 *
 * <p>
 * Health and bite as for the {@link CaveCrawler}, since the game gives the two the same, but none
 * of the knockback: the severe throw is something the game says of the cave crawler alone.
 */
public class BloodCrawler extends Crawler
{
    public BloodCrawler(EntityType<? extends BloodCrawler> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return crawlerAttributes(25.0D, 0.35D, 1.0D, 0.0D);
    }

    @Override
    protected double sightRange()
    {
        return 16.0D;
    }

    @Override
    protected Holder<SoundEvent> stepSound()
    {
        return ModSounds.BLOOD_CRAWLER_STEP;
    }

    /** Its strike, which the pack recorded close and far; the cave crawler's was not recorded. */
    @Override
    public boolean doHurtTarget(Entity target)
    {
        boolean hit = super.doHurtTarget(target);
        if (hit)
        {
            CreatureVoices.callOut(this, ModSounds.BLOOD_CRAWLER_HIT);
        }
        return hit;
    }

    @Override
    protected boolean leaps()
    {
        return false;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return BloodCrawlerVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalBloodCrawlerModels(), this.random);
    }
}
