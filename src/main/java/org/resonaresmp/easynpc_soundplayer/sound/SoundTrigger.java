package org.resonaresmp.easynpc_soundplayer.sound;

// The NPC events a sound can be attached to. The names mirror EasyNPC's own ActionEventType so they
// read the same in-game; the distance ones carry the radius EasyNPC uses for that band.
public enum SoundTrigger {

    ON_INTERACTION(0),
    ON_HURT(0),
    ON_DEATH(0),
    ON_OPEN_DIALOG(0),
    ON_CLOSE_DIALOG(0),
    ON_DISTANCE_NEAR(16.0),
    ON_DISTANCE_CLOSE(8.0),
    ON_DISTANCE_VERY_CLOSE(4.0),
    ON_DISTANCE_TOUCH(1.25);

    // Radius (blocks) for distance triggers; 0 for the event-driven ones.
    public final double distance;

    SoundTrigger(double distance) {
        this.distance = distance;
    }

    public boolean isDistance() {
        return distance > 0;
    }

    public static SoundTrigger byName(String name) {
        for (SoundTrigger trigger : values()) {
            if (trigger.name().equalsIgnoreCase(name)) {
                return trigger;
            }
        }
        return null;
    }
}
