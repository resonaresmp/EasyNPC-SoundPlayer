package org.resonaresmp.easynpc_soundplayer.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.resonaresmp.easynpc_soundplayer.sound.SoundBinding;

import java.util.*;
import java.util.function.Supplier;

// Server -> client: an NPC's current sound bindings plus its dialog lines (label -> id). The dialog
// list is read server-side because dialog data is server-only and isn't on the client entity.
public class SyncBindingsPacket {

    public final UUID npc;
    public final List<SoundBinding> bindings;
    public final LinkedHashMap<String, UUID> dialogs;

    public SyncBindingsPacket(UUID npc, List<SoundBinding> bindings, LinkedHashMap<String, UUID> dialogs) {
        this.npc = npc;
        this.bindings = bindings;
        this.dialogs = dialogs;
    }

    public static void encode(SyncBindingsPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.npc);
        buf.writeVarInt(packet.bindings.size());
        for (SoundBinding binding : packet.bindings) {
            buf.writeNbt(binding.save());
        }
        buf.writeVarInt(packet.dialogs.size());
        for (Map.Entry<String, UUID> dialog : packet.dialogs.entrySet()) {
            buf.writeUtf(dialog.getKey());
            buf.writeUUID(dialog.getValue());
        }
    }

    public static SyncBindingsPacket decode(FriendlyByteBuf buf) {
        UUID npc = buf.readUUID();
        int bindingCount = buf.readVarInt();
        List<SoundBinding> bindings = new ArrayList<>(bindingCount);
        for (int i = 0; i < bindingCount; i++) {
            CompoundTag tag = buf.readNbt();
            if (tag != null) {
                bindings.add(SoundBinding.load(tag));
            }
        }
        int dialogCount = buf.readVarInt();
        LinkedHashMap<String, UUID> dialogs = new LinkedHashMap<>();
        for (int i = 0; i < dialogCount; i++) {
            dialogs.put(buf.readUtf(), buf.readUUID());
        }
        return new SyncBindingsPacket(npc, bindings, dialogs);
    }

    public static void handle(SyncBindingsPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> org.resonaresmp.easynpc_soundplayer.client.SoundConfigScreen.applySync(
                        packet.npc, packet.bindings, packet.dialogs)));
        ctx.get().setPacketHandled(true);
    }
}
