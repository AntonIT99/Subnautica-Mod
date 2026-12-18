package com.subnautica.entity;

import com.subnautica.config.SubnauticaConfig;
import com.subnautica.registry.ModSounds;

import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The amphibious carrion-eater of the islands, the Aurora and the caves beneath them.
 *
 * <p>
 * The game says it lunges at a diver who comes close, that the lunge does not lead its target so
 * a diver who keeps moving is rarely hit, and that a bite throws hard on dry land. So it leaps,
 * {@code mcnautica}'s way, at where its target is rather than where it is going, and its bite
 * carries {@code mcnautica}'s knockback of one and a half. It notices a diver at twelve blocks,
 * {@code mcnautica}'s figure again, since the game gives none. Fire does not hurt it, as the game
 * has it, which is why it can live among the Aurora's.
 *
 * <p>
 * The game gives it fifty health and a bite of five, the same as the blood crawler. The health is
 * {@code subnautica_flow}'s twenty-five instead: at fifty it would take as long to kill as this
 * mod's stalker, which the game makes six times as hard. The bite is the game's five of a diver's
 * hundred, which is one of Minecraft's twenty.
 */
public class CaveCrawler extends Crawler
{
    public CaveCrawler(EntityType<? extends CaveCrawler> type, Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes()
    {
        return crawlerAttributes(25.0D, 0.25D, 1.0D, 1.5D);
    }

    @Override
    protected double sightRange()
    {
        return 12.0D;
    }

    @Override
    protected Holder<SoundEvent> stepSound()
    {
        return ModSounds.CAVE_CRAWLER_STEP;
    }

    @Override
    protected boolean leaps()
    {
        return true;
    }

    @Override
    protected FaunaVariant[] variants()
    {
        return CaveCrawlerVariant.values();
    }

    @Override
    protected FaunaVariant naturalVariant()
    {
        return Util.getRandom(SubnauticaConfig.naturalCaveCrawlerModels(), this.random);
    }
}
