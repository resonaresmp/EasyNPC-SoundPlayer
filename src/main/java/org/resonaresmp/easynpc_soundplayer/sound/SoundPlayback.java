package org.resonaresmp.easynpc_soundplayer.sound;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

// Plays a binding's sound at the NPC's position for everyone nearby, the same way /playsound reaches
// clients: the sound id is sent as-is and each client resolves it from its own asset registry
// (any vanilla sound works; custom ids need a resource pack that defines them).
public final class SoundPlayback {

    private SoundPlayback() {
    }

    public static void play(Level level, Entity npc, SoundBinding binding) {
        if (binding.sound == null || level.isClientSide) {
            return;
        }
        SoundEvent sound = SoundEvent.createVariableRangeEvent(binding.sound);
        level.playSound(null, npc.getX(), npc.getY(), npc.getZ(), sound, SoundSource.NEUTRAL,
                binding.volume, binding.pitch);
    }
}
