package com.subnautica.registry;

import com.mojang.serialization.Codec;
import com.subnautica.Subnautica;
import com.subnautica.pda.ScanProgress;
import com.subnautica.survival.OxygenState;
import com.subnautica.world.Depths;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import net.minecraft.network.codec.ByteBufCodecs;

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

    /**
     * The dimension's sea level, so a client can work out how deep it is.
     *
     * <p>
     * It has to be synced because only the server can know it: the chunk generator holds the
     * value and {@code Level#getSeaLevel()} answers with the vanilla Overworld number in every
     * dimension. Without this, fog and light at Y 300 in an ocean whose surface is at Y 1024 would
     * be computed as if the camera were far above the water.
     *
     * <p>
     * Not serialized: it is read from the generator every time a level loads, so saving it would
     * only create a second version of the truth. The default is vanilla's value, which is what a
     * client sees for the moment between joining and the sync arriving.
     */
    public static final Supplier<AttachmentType<Integer>> SEA_LEVEL = REGISTER.register("sea_level", () -> AttachmentType.builder(() -> Depths.VANILLA_SEA_LEVEL).sync(ByteBufCodecs.VAR_INT).build());

    /**
     * Whether this player has ever stood in the ocean.
     *
     * <p>
     * It survives death on purpose: the first descent is a thing that happened to the player, not
     * to the body, and P12's story will hang its opening on it. Nothing reads it yet beyond the
     * trigger itself, which is why it is a plain flag rather than a record.
     */
    public static final Supplier<AttachmentType<Boolean>> VISITED_OCEAN = REGISTER.register("visited_ocean",
        () -> AttachmentType.builder(() -> Boolean.FALSE).serialize(Codec.BOOL).copyOnDeath().build());

    /**
     * What the player has scanned and unlocked.
     *
     * <p>
     * Serialized, synced to its owner, and kept across death: knowledge is the one thing a diver
     * should never have to earn twice, and a respawn that forgot the databank would be a reason
     * not to explore.
     */
    public static final Supplier<AttachmentType<ScanProgress>> SCAN_PROGRESS = REGISTER.register("scan_progress",
        () -> AttachmentType.builder(() -> ScanProgress.EMPTY).serialize(ScanProgress.CODEC).sync((holder, to) -> holder == to, ScanProgress.STREAM_CODEC).copyOnDeath().build());

    private ModAttachments()
    {}
}
