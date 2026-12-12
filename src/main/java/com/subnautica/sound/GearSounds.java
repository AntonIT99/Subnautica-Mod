package com.subnautica.sound;

import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Plays a piece of gear's sound to the diver wearing it, and to nobody else.
 *
 * <p>
 * Not a stylistic choice. The donor recordings are mostly <strong>stereo</strong>, and Minecraft
 * only attenuates a mono sound with distance: a stereo file played into the level reaches every
 * player who receives the packet at full volume, however far away they are.
 * {@code scripts/import-donor-sounds.py} prints the channel count of each file for exactly this
 * reason.
 *
 * <p>
 * Sending it to one player sidesteps that, and it is also the better fiction. A tank running low,
 * a rebreather drawing breath and a torch being switched on are heard inside the helmet, not
 * across the reef. Anything that should carry — a seaglide passing someone else, a flare being
 * struck — needs a mono file first, and then it belongs in {@code level.playSound} instead.
 */
public final class GearSounds
{
    private GearSounds()
    {}

    public static void toDiver(ServerPlayer player, Holder<SoundEvent> sound, float volume, float pitch)
    {
        player.connection.send(new ClientboundSoundPacket(sound, SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), volume, pitch, player.level().getRandom().nextLong()));
    }

    public static void toDiver(ServerPlayer player, Holder<SoundEvent> sound)
    {
        toDiver(player, sound, 0.7F, 1.0F);
    }
}
