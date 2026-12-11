package com.subnautica.pda;

import com.subnautica.config.Feature;
import com.subnautica.config.FeatureSettings;
import com.subnautica.registry.ModAttachments;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

/**
 * What a player knows, and the gate other phases hang their content on.
 *
 * <p>
 * This is the hand-off P6 owes P9 and P11: they ask {@link #isBlueprintLocked} instead of
 * inventing their own progression check, so there is one answer to "may this player build this"
 * and one switch that turns it off.
 */
public final class Knowledge
{
    /** How far from a fabricator a diver counts as standing at it. */
    private static final double REACH = 8.0;

    private Knowledge()
    {}

    public static ScanProgress of(Player player)
    {
        return player.getData(ModAttachments.SCAN_PROGRESS.get());
    }

    /** Whether this entry is complete, which for a fragment means every piece has been scanned. */
    public static boolean knows(Player player, Holder<ScanEntry> entry)
    {
        return entry.unwrapKey().map(key -> of(player).scansOf(key.location()) >= entry.value().scans()).orElse(false);
    }

    /**
     * Records one scan and unlocks a blueprint if that completed the entry.
     *
     * <p>
     * Setting the attachment is what syncs it, so this writes once per scan and not per tick. A
     * scan of something already known is not an error and not progress: the PDA simply says so.
     */
    public static Outcome scan(ServerPlayer player, Holder.Reference<ScanEntry> entry)
    {
        Transition transition = apply(of(player), entry.key().location(), entry.value());
        if (transition.outcome().result() != Result.ALREADY_KNOWN)
        {
            player.setData(ModAttachments.SCAN_PROGRESS.get(), transition.progress());
        }
        return transition.outcome();
    }

    /**
     * One scan, as arithmetic on a progress record.
     *
     * <p>
     * Pulled out of {@link #scan} so it can be tested without a player, which a game test cannot
     * create without joining one. Everything that decides what a scan means lives here; the method
     * above only stores the result, and storing it is what syncs it to the client.
     */
    public static Transition apply(ScanProgress progress, ResourceLocation id, ScanEntry entry)
    {
        if (progress.scansOf(id) >= entry.scans())
        {
            return new Transition(progress, new Outcome(Result.ALREADY_KNOWN, entry.scans(), entry.scans(), Optional.empty()));
        }

        ScanProgress updated = progress.withScan(id);
        int scans = updated.scansOf(id);
        boolean completed = scans >= entry.scans();
        Optional<ResourceLocation> unlocked = Optional.empty();
        if (completed && entry.unlocks().isPresent() && !updated.hasBlueprint(entry.unlocks().get()))
        {
            unlocked = entry.unlocks();
            updated = updated.withBlueprint(unlocked.get());
        }
        return new Transition(updated, new Outcome(completed ? Result.COMPLETED : Result.PROGRESSED, scans, entry.scans(), unlocked));
    }

    /**
     * Whether a recipe is still behind a blueprint for this player.
     *
     * <p>
     * A recipe no entry claims is never locked, so gating is opt-in per recipe from the data side:
     * an entry says what it unlocks, and that is the only thing that makes a recipe gated at all.
     * With the progression switch off nothing is locked, which is the setting a player who wants
     * the sandbox rather than the campaign reaches for.
     */
    public static boolean isBlueprintLocked(Player player, ResourceLocation recipe)
    {
        return isBlueprintLocked(of(player), player.level(), recipe);
    }

    /** The same question asked of a progress record, so the gate can be tested without a player. */
    public static boolean isBlueprintLocked(ScanProgress progress, Level level, ResourceLocation recipe)
    {
        if (!FeatureSettings.isEnabled(Feature.PROGRESSION_GATES, level))
        {
            return false;
        }
        boolean gated = ScanEntries.entries(level).stream().anyMatch(entry -> entry.unlocks().filter(recipe::equals).isPresent());
        return gated && !progress.hasBlueprint(recipe);
    }

    /**
     * Whether a machine at {@code pos} should refuse this recipe.
     *
     * <p>
     * A fabricator is a thing a diver stands at, not an automation block, so the blueprint it
     * honours is the one held by somebody standing there. The alternative — remembering whoever
     * last touched it — ties a machine's behaviour to a player who may have left the world, and
     * saves a UUID to do it.
     */
    public static boolean isBlueprintLockedAt(Level level, BlockPos pos, ResourceLocation recipe)
    {
        if (!FeatureSettings.isEnabled(Feature.PROGRESSION_GATES, level))
        {
            return false;
        }
        if (ScanEntries.entries(level).stream().noneMatch(entry -> entry.unlocks().filter(recipe::equals).isPresent()))
        {
            return false;
        }
        return level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(REACH)).stream().noneMatch(player -> of(player).hasBlueprint(recipe));
    }

    /** A progress record and what changed about it. */
    public record Transition(ScanProgress progress, Outcome outcome)
    {}

    public enum Result
    {
        /** A piece of a fragment entry, with more to find. */
        PROGRESSED,
        /** The entry is now complete, and any blueprint on it has been granted. */
        COMPLETED,
        /** Nothing left to learn here. */
        ALREADY_KNOWN
    }

    /**
     * @param scans
     *            scans recorded after this one
     * @param required
     *            scans the entry needs in total
     * @param unlocked
     *            the blueprint this scan granted, if it granted one
     */
    public record Outcome(Result result, int scans, int required, Optional<ResourceLocation> unlocked)
    {}
}
