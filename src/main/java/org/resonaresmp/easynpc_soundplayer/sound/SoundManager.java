package org.resonaresmp.easynpc_soundplayer.sound;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.resonaresmp.easynpc_soundplayer.persistence.SoundSavedData;

import java.util.*;

/**
 * Central server-side state: which sounds are bound to which NPCs. The config screen edits these
 * through the network; bindings are persisted with the world. Distance triggers are watched here on
 * the level tick; everything else is played from {@code SoundEventHandlers} as the game fires it.
 */
public final class SoundManager {

    private static final SoundManager INSTANCE = new SoundManager();

    private final Map<UUID, List<SoundBinding>> bindings = new HashMap<>();   // NPC -> its sound rules
    // Players currently within a distance band, per NPC+trigger, so each entry fires once on entry.
    private final Map<UUID, Map<SoundTrigger, Set<UUID>>> inside = new HashMap<>();
    private SoundSavedData saved;

    private SoundManager() {
    }

    public static SoundManager get() {
        return INSTANCE;
    }

    public void bindSaved(SoundSavedData saved) {
        this.saved = saved;
    }

    private void markDirty() {
        if (saved != null) {
            saved.setDirty();
        }
    }

    // ---- bindings ----

    public void addBinding(UUID npcUuid, SoundBinding binding) {
        bindings.computeIfAbsent(npcUuid, k -> new ArrayList<>()).add(binding);
        markDirty();
    }

    public List<SoundBinding> bindingsFor(UUID npcUuid) {
        return bindings.getOrDefault(npcUuid, List.of());
    }

    /** Removes the binding at {@code index} (0-based). Returns false if the index is out of range. */
    public boolean removeBinding(UUID npcUuid, int index) {
        List<SoundBinding> list = bindings.get(npcUuid);
        if (list == null || index < 0 || index >= list.size()) {
            return false;
        }
        list.remove(index);
        if (list.isEmpty()) {
            bindings.remove(npcUuid);
            inside.remove(npcUuid);
        }
        markDirty();
        return true;
    }

    /** Drops every binding on the NPC. Returns how many were removed. */
    public int clear(UUID npcUuid) {
        List<SoundBinding> list = bindings.remove(npcUuid);
        inside.remove(npcUuid);
        markDirty();
        return list == null ? 0 : list.size();
    }

    // ---- playback entry points (called by the event glue) ----

    /** Plays every dialog binding on the NPC whose dialog id matches the one just shown. */
    public void onDialogShown(ServerLevel level, Entity npc, UUID npcUuid, UUID dialogId) {
        for (SoundBinding b : bindingsFor(npcUuid)) {
            if (b.kind == SoundBinding.Kind.DIALOG && b.dialogId.equals(dialogId)) {
                SoundPlayback.play(level, npc, b);
            }
        }
    }

    /** Plays every trigger binding on the NPC that matches the fired trigger. */
    public void onTrigger(ServerLevel level, Entity npc, UUID npcUuid, SoundTrigger trigger) {
        for (SoundBinding b : bindingsFor(npcUuid)) {
            if (b.kind == SoundBinding.Kind.TRIGGER && b.trigger == trigger) {
                SoundPlayback.play(level, npc, b);
            }
        }
    }

    // ---- distance triggers ----

    public void tick(ServerLevel level) {
        if (bindings.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, List<SoundBinding>> entry : bindings.entrySet()) {
            if (!hasDistanceRule(entry.getValue())) {
                continue;
            }
            Entity npc = level.getEntity(entry.getKey());
            if (npc == null || !npc.isAlive()) {
                continue; // NPC not in this level (ticked elsewhere) or gone
            }
            tickDistance(level, npc, entry.getKey(), entry.getValue());
        }
    }

    private static boolean hasDistanceRule(List<SoundBinding> list) {
        for (SoundBinding b : list) {
            if (b.kind == SoundBinding.Kind.TRIGGER && b.trigger.isDistance()) {
                return true;
            }
        }
        return false;
    }

    private void tickDistance(ServerLevel level, Entity npc, UUID npcUuid, List<SoundBinding> list) {
        // Group the distance bindings by band so each player is checked once per band.
        Map<SoundTrigger, List<SoundBinding>> byBand = new EnumMap<>(SoundTrigger.class);
        for (SoundBinding b : list) {
            if (b.kind == SoundBinding.Kind.TRIGGER && b.trigger.isDistance()) {
                byBand.computeIfAbsent(b.trigger, k -> new ArrayList<>()).add(b);
            }
        }
        Map<SoundTrigger, Set<UUID>> state = inside.computeIfAbsent(npcUuid, k -> new HashMap<>());
        for (Map.Entry<SoundTrigger, List<SoundBinding>> band : byBand.entrySet()) {
            SoundTrigger trigger = band.getKey();
            Set<UUID> was = state.computeIfAbsent(trigger, k -> new HashSet<>());
            Set<UUID> now = new HashSet<>();
            double rangeSqr = trigger.distance * trigger.distance;
            for (Player player : level.players()) {
                if (player.distanceToSqr(npc) <= rangeSqr) {
                    now.add(player.getUUID());
                    if (!was.contains(player.getUUID())) {
                        for (SoundBinding b : band.getValue()) {
                            SoundPlayback.play(level, npc, b); // fires once, on entry
                        }
                    }
                }
            }
            state.put(trigger, now);
        }
    }

    // ---- persistence ----

    public CompoundTag write(CompoundTag tag) {
        ListTag npcs = new ListTag();
        for (Map.Entry<UUID, List<SoundBinding>> e : bindings.entrySet()) {
            if (e.getValue().isEmpty()) {
                continue;
            }
            CompoundTag npc = new CompoundTag();
            npc.putUUID("npc", e.getKey());
            ListTag list = new ListTag();
            for (SoundBinding b : e.getValue()) {
                list.add(b.save());
            }
            npc.put("bindings", list);
            npcs.add(npc);
        }
        tag.put("npcs", npcs);
        return tag;
    }

    public void read(CompoundTag tag) {
        bindings.clear();
        ListTag npcs = tag.getList("npcs", Tag.TAG_COMPOUND);
        for (int i = 0; i < npcs.size(); i++) {
            CompoundTag npc = npcs.getCompound(i);
            ListTag list = npc.getList("bindings", Tag.TAG_COMPOUND);
            List<SoundBinding> parsed = new ArrayList<>();
            for (int j = 0; j < list.size(); j++) {
                SoundBinding b = SoundBinding.load(list.getCompound(j));
                // Skip anything that no longer parses (bad sound id or a trigger that was removed).
                if (b.sound != null && (b.kind != SoundBinding.Kind.TRIGGER || b.trigger != null)) {
                    parsed.add(b);
                }
            }
            if (!parsed.isEmpty()) {
                bindings.put(npc.getUUID("npc"), parsed);
            }
        }
    }

    public void clearRuntime() {
        bindings.clear();
        inside.clear();
        saved = null;
    }
}
