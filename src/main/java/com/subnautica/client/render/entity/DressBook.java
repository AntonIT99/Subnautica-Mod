package com.subnautica.client.render.entity;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.subnautica.Subnautica;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.HashMap;
import java.util.Map;

/**
 * The dresses in the resources, and the item models they name.
 *
 * <p>
 * The models are not items of ours, so nothing would load them: they are registered as standalone
 * models, found by listing the folder the importer writes them to rather than by reading the
 * dresses, because the models are gathered before the dresses are loaded.
 */
public final class DressBook extends SimpleJsonResourceReloadListener
{
    private static final DressBook INSTANCE = new DressBook();
    private static final String MODELS = "models/creature_4546b";

    private Map<ResourceLocation, Dress> dresses = Map.of();

    private DressBook()
    {
        super(new Gson(), "dress");
    }

    /** The dress for a variant's model, or nothing when GeckoLib draws it. */
    @Nullable
    static Dress forModel(String model)
    {
        return INSTANCE.dresses.get(Subnautica.id(model));
    }

    public static void registerReloadListener(RegisterClientReloadListenersEvent event)
    {
        event.registerReloadListener(INSTANCE);
    }

    public static void registerModels(ModelEvent.RegisterAdditional event)
    {
        for (ResourceLocation file : Minecraft.getInstance().getResourceManager().listResources(MODELS, path -> path.getPath().endsWith(".json")).keySet())
        {
            String path = file.getPath();
            String model = path.substring("models/".length(), path.length() - ".json".length());
            event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(file.getNamespace(), model)));
        }
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler)
    {
        Map<ResourceLocation, Dress> loaded = new HashMap<>();
        files.forEach((id, json) ->
        {
            try
            {
                loaded.put(id, Dress.parse(json));
            }
            catch (IllegalArgumentException | JsonParseException e)
            {
                // A broken dress costs that one creature its look, not the whole reload.
                Subnautica.LOGGER.error("Unreadable dress {}: {}", id, e.getMessage());
            }
        });
        this.dresses = Map.copyOf(loaded);
    }
}
