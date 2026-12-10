package com.subnautica.registry;

import com.subnautica.Subnautica;
import com.subnautica.survival.OxygenState;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/** Data attachments. Server-authoritative player state that has to survive a save lives here. */
public final class ModAttachments
{
    public static final DeferredRegister<AttachmentType<?>> REGISTER = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Subnautica.MOD_ID);

    /**
     * Remaining personal breath. Serialized, so it survives a save, a reload and a dimension
     * change; not copied on death, which is how respawning restores a full lung.
     *
     * <p>
     * Synced to the owning player only. Nobody else can see another player's breath, and the
     * value changes every tick while diving, so sending it to everyone tracking the player would
     * be a packet per tracker per tick for a number they cannot use.
     */
    public static final Supplier<AttachmentType<OxygenState>> OXYGEN = REGISTER.register("oxygen",
        () -> AttachmentType.builder(() -> OxygenState.FULL).serialize(OxygenState.CODEC).sync((holder, to) -> holder == to, OxygenState.STREAM_CODEC).build());

    private ModAttachments()
    {}
}
