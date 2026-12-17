package com.subnautica.sound;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That a species named as having a voice is a species that exists, spelled the way the game
 * spells it.
 *
 * <p>
 * This reads the repository rather than the registries, which no other test here does, and the
 * reason is the bug it was written for. {@code Fauna#playAmbientSound} looks a species up by its
 * entity id, and four of the twelve carry an underscore there - {@code cave_crawler},
 * {@code blood_crawler}, {@code lava_larva}, {@code lava_lizard} - while the list in
 * {@code ModSounds} had them without one. The lookup missed, the fall-through was vanilla's
 * silence, and a third of the voices shipped mute. Nothing failed: not the build, not the four
 * unit tests on the rule, not a client check that happened to use the biter.
 *
 * <p>
 * A registry lookup cannot catch that without a running game, and a game test cannot either,
 * because it would have to be told which species to expect and would be written from the same
 * wrong list. Three files have to agree and none of them can confirm the others at runtime, so
 * the test compares the files.
 */
class VoiceNamesTest
{
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final Path ENTITIES = ROOT.resolve("src/main/java/com/subnautica/registry/ModEntities.java");
    private static final Path SOUNDS_SOURCE = ROOT.resolve("src/main/java/com/subnautica/registry/ModSounds.java");
    private static final Path SOUNDS_JSON = ROOT.resolve("src/main/resources/assets/subnautica/sounds.json");
    private static final Path LANG = ROOT.resolve("src/main/resources/assets/subnautica/lang/en_us.json");

    private static final Pattern REGISTERED = Pattern.compile("REGISTER\\.register\\(\"([a-z_0-9]+)\"");
    private static final Pattern VOICED = Pattern.compile("SPECIES_WITH_A_VOICE = List\\.of\\((.*?)\\);", Pattern.DOTALL);
    private static final Pattern QUOTED = Pattern.compile("\"([a-z_0-9]+)\"");

    private static String read(Path path) throws IOException
    {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static Set<String> entityIds() throws IOException
    {
        Set<String> ids = new LinkedHashSet<>();
        Matcher found = REGISTERED.matcher(read(ENTITIES));
        while (found.find())
        {
            ids.add(found.group(1));
        }
        assertTrue(ids.size() > 20, "the entity registrations should have been found; ModEntities must have changed shape");
        return ids;
    }

    private static List<String> voicedSpecies() throws IOException
    {
        Matcher list = VOICED.matcher(read(SOUNDS_SOURCE));
        assertTrue(list.find(), "SPECIES_WITH_A_VOICE should be a List.of of string literals");
        List<String> species = new ArrayList<>();
        Matcher name = QUOTED.matcher(list.group(1));
        while (name.find())
        {
            species.add(name.group(1));
        }
        assertTrue(!species.isEmpty(), "some species should have a voice");
        return species;
    }

    @Test
    void everySpeciesWithAVoiceIsAnEntityThatExists() throws IOException
    {
        Set<String> ids = entityIds();
        List<String> strangers = voicedSpecies().stream().filter(species -> !ids.contains(species)).toList();
        assertEquals(List.of(), strangers, "these are not entity ids, so Fauna would look them up by id, miss, and the creature would be silent");
    }

    @Test
    void everyVoiceHasBothItsEventsAndBothSubtitles() throws IOException
    {
        JsonObject events = JsonParser.parseString(read(SOUNDS_JSON)).getAsJsonObject();
        JsonObject lang = JsonParser.parseString(read(LANG)).getAsJsonObject();
        List<String> wrong = new ArrayList<>();
        for (String species : voicedSpecies())
        {
            for (String carry : List.of("near", "distant"))
            {
                String event = "creature." + species + "." + carry;
                if (!events.has(event))
                {
                    wrong.add("no event " + event);
                    continue;
                }
                String subtitle = events.getAsJsonObject(event).get("subtitle").getAsString();
                if (!lang.has(subtitle))
                {
                    wrong.add("no translation for " + subtitle);
                }
            }
        }
        assertEquals(List.of(), wrong, "a voice is three files agreeing, and these do not");
    }

    @Test
    void everyTakeAnEventNamesIsAFileThatIsThere() throws IOException
    {
        JsonObject events = JsonParser.parseString(read(SOUNDS_JSON)).getAsJsonObject();
        Path sounds = ROOT.resolve("src/main/resources/assets/subnautica/sounds");
        List<String> gone = new ArrayList<>();
        for (String event : events.keySet())
        {
            events.getAsJsonObject(event).getAsJsonArray("sounds").forEach(take ->
            {
                String path = take.isJsonObject() ? take.getAsJsonObject().get("name").getAsString() : take.getAsString();
                String tail = path.contains(":") ? path.substring(path.indexOf(':') + 1) : path;
                if (!Files.exists(sounds.resolve(tail + ".ogg")))
                {
                    gone.add(event + " wants " + tail + ".ogg");
                }
            });
        }
        assertEquals(List.of(), gone, "an event whose file is missing plays nothing and says nothing");
    }
}
