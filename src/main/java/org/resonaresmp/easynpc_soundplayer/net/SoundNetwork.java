package org.resonaresmp.easynpc_soundplayer.net;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.resonaresmp.easynpc_soundplayer.EasyNpcSoundPlayer;

/** Network channel between the sound config screen and the server-side SoundManager. */
public final class SoundNetwork {

    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EasyNpcSoundPlayer.MODID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private static int nextId = 0;

    private SoundNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(nextId++, ModifyBindingsPacket.class,
                ModifyBindingsPacket::encode, ModifyBindingsPacket::decode, ModifyBindingsPacket::handle);
        CHANNEL.registerMessage(nextId++, SyncBindingsPacket.class,
                SyncBindingsPacket::encode, SyncBindingsPacket::decode, SyncBindingsPacket::handle);
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendTo(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
