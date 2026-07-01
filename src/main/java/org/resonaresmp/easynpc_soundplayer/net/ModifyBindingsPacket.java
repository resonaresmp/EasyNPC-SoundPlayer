package org.resonaresmp.easynpc_soundplayer.net;

import de.markusbordihn.easynpc.data.dialog.DialogDataEntry;
import de.markusbordihn.easynpc.entity.easynpc.data.DialogDataCapable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import org.resonaresmp.easynpc_soundplayer.sound.SoundBinding;
import org.resonaresmp.easynpc_soundplayer.sound.SoundManager;
import org.resonaresmp.easynpc_soundplayer.sound.SoundPlayback;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

// Client -> server: an edit made in the sound config screen. The server applies it and always
// answers with a fresh SyncBindingsPacket so the open screen shows the authoritative list.
public class ModifyBindingsPacket {

    public enum Action {REQUEST, ADD, REMOVE, CLEAR, TEST}

    public final UUID npc;
    public final Action action;
    public final CompoundTag binding; // ADD/TEST: the binding as NBT; otherwise null
    public final int index;           // REMOVE: 0-based index; otherwise unused

    public ModifyBindingsPacket(UUID npc, Action action, CompoundTag binding, int index) {
        this.npc = npc;
        this.action = action;
        this.binding = binding;
        this.index = index;
    }

    public static ModifyBindingsPacket request(UUID npc) {
        return new ModifyBindingsPacket(npc, Action.REQUEST, null, 0);
    }

    public static ModifyBindingsPacket add(UUID npc, SoundBinding binding) {
        return new ModifyBindingsPacket(npc, Action.ADD, binding.save(), 0);
    }

    public static ModifyBindingsPacket test(UUID npc, SoundBinding binding) {
        return new ModifyBindingsPacket(npc, Action.TEST, binding.save(), 0);
    }

    public static ModifyBindingsPacket remove(UUID npc, int index) {
        return new ModifyBindingsPacket(npc, Action.REMOVE, null, index);
    }

    public static ModifyBindingsPacket clear(UUID npc) {
        return new ModifyBindingsPacket(npc, Action.CLEAR, null, 0);
    }

    public static void encode(ModifyBindingsPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.npc);
        buf.writeEnum(packet.action);
        buf.writeVarInt(packet.index);
        buf.writeBoolean(packet.binding != null);
        if (packet.binding != null) {
            buf.writeNbt(packet.binding);
        }
    }

    public static ModifyBindingsPacket decode(FriendlyByteBuf buf) {
        UUID npc = buf.readUUID();
        Action action = buf.readEnum(Action.class);
        int index = buf.readVarInt();
        CompoundTag binding = buf.readBoolean() ? buf.readNbt() : null;
        return new ModifyBindingsPacket(npc, action, binding, index);
    }

    public static void handle(ModifyBindingsPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return;
            }
            SoundManager manager = SoundManager.get();
            switch (packet.action) {
                case REQUEST -> {
                    // read-only: no permission gate
                }
                case ADD -> {
                    if (player.hasPermissions(2) && packet.binding != null) {
                        SoundBinding binding = SoundBinding.load(packet.binding);
                        if (binding.sound != null) {
                            manager.addBinding(packet.npc, binding);
                        }
                    }
                }
                case REMOVE -> {
                    if (player.hasPermissions(2)) {
                        manager.removeBinding(packet.npc, packet.index);
                    }
                }
                case CLEAR -> {
                    if (player.hasPermissions(2)) {
                        manager.clear(packet.npc);
                    }
                }
                case TEST -> {
                    if (player.hasPermissions(2) && packet.binding != null) {
                        Entity npc = findNpc(player.getServer(), packet.npc);
                        if (npc != null) {
                            SoundPlayback.play(npc.level(), npc, SoundBinding.load(packet.binding));
                        }
                    }
                }
            }
            // Answer with the current bindings + the NPC's dialog lines (read server-side, since
            // dialog data isn't synced to the client entity). Also serves the REQUEST action.
            Entity npc = findNpc(player.getServer(), packet.npc);
            SoundNetwork.sendTo(player, new SyncBindingsPacket(
                    packet.npc, manager.bindingsFor(packet.npc), collectDialogs(npc)));
        });
        ctx.get().setPacketHandled(true);
    }

    private static LinkedHashMap<String, UUID> collectDialogs(Entity npc) {
        LinkedHashMap<String, UUID> dialogs = new LinkedHashMap<>();
        if (npc instanceof DialogDataCapable<?> dialogNpc && dialogNpc.getDialogDataSet() != null) {
            for (Map.Entry<String, DialogDataEntry> entry
                    : dialogNpc.getDialogDataSet().getDialogByLabelMap().entrySet()) {
                dialogs.put(entry.getKey(), entry.getValue().getId());
            }
        }
        return dialogs;
    }

    private static Entity findNpc(MinecraftServer server, UUID npc) {
        if (server == null) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(npc);
            if (entity != null) {
                return entity;
            }
        }
        return null;
    }
}
