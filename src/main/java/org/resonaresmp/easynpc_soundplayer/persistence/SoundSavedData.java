package org.resonaresmp.easynpc_soundplayer.persistence;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.resonaresmp.easynpc_soundplayer.sound.SoundManager;

// Saves the NPC sound bindings with the world. Lives on the overworld and reads/writes through
// SoundManager, which holds the live data.
public class SoundSavedData extends SavedData {

    public static final String NAME = "easynpc_soundplayer_sounds";

    public static SoundSavedData load(CompoundTag tag) {
        SoundManager.get().read(tag);
        return new SoundSavedData();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        return SoundManager.get().write(tag);
    }

    // Loads or creates the store and hands it to the manager so it can mark it dirty on changes.
    public static SoundSavedData getOrCreate(ServerLevel overworld) {
        SoundSavedData data = overworld.getDataStorage()
                .computeIfAbsent(SoundSavedData::load, SoundSavedData::new, NAME);
        SoundManager.get().bindSaved(data);
        return data;
    }
}
