package org.resonaresmp.easynpc_soundplayer.sound;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

// One "play this sound when X happens" rule on an NPC. X is either a dialog line the NPC shows
// (DIALOG, keyed by that dialog's id) or one of its action triggers (TRIGGER).
public class SoundBinding {

    public enum Kind {DIALOG, TRIGGER}

    public final Kind kind;
    public final SoundTrigger trigger;   // set when kind == TRIGGER
    public final UUID dialogId;          // set when kind == DIALOG
    public final String label;           // dialog label, kept for display only
    public final ResourceLocation sound;
    public final float volume;
    public final float pitch;

    private SoundBinding(Kind kind, SoundTrigger trigger, UUID dialogId, String label,
                         ResourceLocation sound, float volume, float pitch) {
        this.kind = kind;
        this.trigger = trigger;
        this.dialogId = dialogId;
        this.label = label;
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
    }

    public static SoundBinding forTrigger(SoundTrigger trigger, ResourceLocation sound, float volume, float pitch) {
        return new SoundBinding(Kind.TRIGGER, trigger, null, null, sound, volume, pitch);
    }

    public static SoundBinding forDialog(UUID dialogId, String label, ResourceLocation sound, float volume, float pitch) {
        return new SoundBinding(Kind.DIALOG, null, dialogId, label, sound, volume, pitch);
    }

    /** A one-line description of this binding for the config screen's list. */
    public String describe() {
        String on = kind == Kind.DIALOG ? "dialog \"" + label + "\"" : trigger.name();
        return on + " -> " + sound + " (vol " + volume + ", pitch " + pitch + ")";
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("kind", kind.name());
        tag.putString("sound", sound.toString());
        tag.putFloat("volume", volume);
        tag.putFloat("pitch", pitch);
        if (kind == Kind.TRIGGER) {
            tag.putString("trigger", trigger.name());
        } else {
            tag.putUUID("dialog", dialogId);
            tag.putString("label", label == null ? "" : label);
        }
        return tag;
    }

    public static SoundBinding load(CompoundTag tag) {
        Kind kind = Kind.valueOf(tag.getString("kind"));
        ResourceLocation sound = ResourceLocation.tryParse(tag.getString("sound"));
        float volume = tag.getFloat("volume");
        float pitch = tag.getFloat("pitch");
        if (kind == Kind.TRIGGER) {
            return forTrigger(SoundTrigger.byName(tag.getString("trigger")), sound, volume, pitch);
        }
        return forDialog(tag.getUUID("dialog"), tag.getString("label"), sound, volume, pitch);
    }
}
