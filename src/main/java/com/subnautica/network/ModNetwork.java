package com.subnautica.network;

import com.subnautica.Subnautica;
import com.subnautica.equipment.DiveGearContainer;
import com.subnautica.menu.DiveGearMenu;
import io.netty.buffer.ByteBuf;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

/**
 * The mod's packets. One so far, and it carries nothing.
 *
 * <p>
 * Opening a menu is the server's to do - it owns the container and hands the client a synced copy
 * - but the key that asks for it is pressed on the client. That is the whole of this packet: a
 * request with no payload. The gear it opens onto is never sent from the client, so a modified
 * client can ask to see its own gear screen and nothing else.
 */
public final class ModNetwork
{
    /** Bumped when a payload's shape changes, which is what tells an old client to stay out. */
    private static final String VERSION = "1";

    private ModNetwork()
    {}

    public static void register(final RegisterPayloadHandlersEvent event)
    {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(OpenDiveGear.PAYLOAD_TYPE, OpenDiveGear.STREAM_CODEC, ModNetwork::onOpenDiveGear);
    }

    private static void onOpenDiveGear(final OpenDiveGear payload, final IPayloadContext context)
    {
        if (!(context.player() instanceof ServerPlayer player))
        {
            return;
        }
        player.openMenu(new SimpleMenuProvider((containerId, inventory, owner) -> new DiveGearMenu(containerId, inventory, new DiveGearContainer(owner)),
            Component.translatable("container.subnautica.dive_gear")));
    }

    /** "Show me my gear." The server decides whose gear that is. */
    public record OpenDiveGear() implements CustomPacketPayload
    {
        /** Named around the {@code type()} accessor below rather than against it: a constant called TYPE beside a method called type is a pair somebody will eventually read wrong. */
        public static final CustomPacketPayload.Type<OpenDiveGear> PAYLOAD_TYPE = new CustomPacketPayload.Type<>(Subnautica.id("open_dive_gear"));

        public static final StreamCodec<ByteBuf, OpenDiveGear> STREAM_CODEC = StreamCodec.unit(new OpenDiveGear());

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
        {
            return PAYLOAD_TYPE;
        }
    }
}
