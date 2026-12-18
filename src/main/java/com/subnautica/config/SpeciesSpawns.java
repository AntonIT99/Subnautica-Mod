package com.subnautica.config;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The invitations: which species a server allows to spawn in which dimension, read out of the
 * {@code spawns} list.
 *
 * <p>
 * An entry is written {@code "<dimension id>/<species>"}, the same grammar {@code disabled_features}
 * uses for a dimension and a feature. A dimension id may hold a slash of its own, since a path like
 * {@code someone:deep/dark} is legal, and that costs nothing here because nothing ever splits an
 * entry to look one up: {@link #has} puts the two halves back together and compares whole strings,
 * and {@link #in} strips a prefix it was given. Only {@link #isEntry} splits, to see that both
 * halves are there, and either slash would do for that.
 *
 * <p>
 * This is a class of its own rather than two methods on the config because it is the only part of
 * the arrangement with a decision in it, and a config cannot be loaded in a unit test. It is given
 * the entries rather than reading them, the same way the survival rules are handed their numbers.
 */
public final class SpeciesSpawns
{
    /** What is in force before any config is loaded, and after one is unloaded: no invitations. */
    public static final SpeciesSpawns NONE = new SpeciesSpawns(Set.of());

    private final Set<String> entries;

    private SpeciesSpawns(Set<String> entries)
    {
        this.entries = entries;
    }

    public static SpeciesSpawns of(Collection<? extends String> entries)
    {
        return entries.isEmpty() ? NONE : new SpeciesSpawns(Set.copyOf(entries));
    }

    /**
     * Whether a line is shaped like an invitation. The species is not checked against the entity
     * registry and the dimension not against the world's: neither exists when the config spec is
     * built, and a line naming something that has not arrived yet is accepted on purpose, as a
     * disabled entry for a dimension still to come already is.
     */
    public static boolean isEntry(Object value)
    {
        if (!(value instanceof String entry))
        {
            return false;
        }
        int separator = entry.lastIndexOf('/');
        return separator > 0 && separator < entry.length() - 1 && ResourceLocation.tryParse(entry.substring(0, separator)) != null && ResourceLocation.isValidPath(entry.substring(separator + 1));
    }

    /** Whether this species was invited into this dimension by name. */
    public boolean has(ResourceLocation dimension, String species)
    {
        return entries.contains(dimension + "/" + species);
    }

    /**
     * Every species invited into one dimension, for a spawner that has to propose them. The slash
     * belongs in the prefix: without it {@code minecraft:overworld} would also collect the
     * invitations written for {@code minecraft:overworld_deep}.
     */
    public Set<String> in(ResourceLocation dimension)
    {
        String prefix = dimension + "/";
        return entries.stream().filter(entry -> entry.startsWith(prefix)).map(entry -> entry.substring(prefix.length())).collect(Collectors.toUnmodifiableSet());
    }

    /** Whether anything at all was invited anywhere, which is false in an unmodified setup. */
    public boolean isEmpty()
    {
        return entries.isEmpty();
    }
}
