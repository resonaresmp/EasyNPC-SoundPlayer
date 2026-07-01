package org.resonaresmp.easynpc_soundplayer.event;

import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import de.markusbordihn.easynpc.menu.dialog.DialogMenu;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.resonaresmp.easynpc_soundplayer.persistence.SoundSavedData;
import org.resonaresmp.easynpc_soundplayer.sound.SoundManager;
import org.resonaresmp.easynpc_soundplayer.sound.SoundTrigger;

import java.util.UUID;

// Server-side glue: watches the game for the moments a bound sound should play — a dialog line
// shown, an NPC interacted with / hurt / killed, a dialog opened or closed, or a player entering a
// distance band — and asks the SoundManager to play whatever the NPC has bound to that moment.
public class SoundEventHandlers {

    // How often (in ticks) the distance bands are scanned. 4/s is responsive enough and cheap.
    private static final int DISTANCE_SCAN_INTERVAL = 5;

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level
                && level.getGameTime() % DISTANCE_SCAN_INTERVAL == 0) {
            SoundManager.get().tick(level);
        }
    }

    @SubscribeEvent
    public void onDialogOpen(PlayerContainerEvent.Open event) {
        if (!(event.getContainer() instanceof DialogMenu menu)
                || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        UUID npcUuid = menu.getNpcUUID();
        Entity npc = resolveNpc(level, menu, npcUuid);
        if (npc == null) {
            return;
        }
        SoundManager.get().onTrigger(level, npc, npcUuid, SoundTrigger.ON_OPEN_DIALOG);
        UUID dialogId = menu.getScreenData() == null ? null : menu.getScreenData().dialogId();
        if (dialogId != null) {
            SoundManager.get().onDialogShown(level, npc, npcUuid, dialogId);
        }
    }

    @SubscribeEvent
    public void onDialogClose(PlayerContainerEvent.Close event) {
        if (!(event.getContainer() instanceof DialogMenu menu)
                || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        Entity npc = resolveNpc(level, menu, menu.getNpcUUID());
        if (npc != null) {
            SoundManager.get().onTrigger(level, npc, menu.getNpcUUID(), SoundTrigger.ON_CLOSE_DIALOG);
        }
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent.EntityInteract event) {
        // Fires per hand; only react to the main hand so a single right-click plays the sound once.
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (event.getTarget() instanceof EasyNPC<?> && event.getLevel() instanceof ServerLevel level) {
            SoundManager.get().onTrigger(level, event.getTarget(), event.getTarget().getUUID(),
                    SoundTrigger.ON_INTERACTION);
        }
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent event) {
        fireForEasyNpc(event.getEntity(), SoundTrigger.ON_HURT);
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        fireForEasyNpc(event.getEntity(), SoundTrigger.ON_DEATH);
    }

    private static void fireForEasyNpc(LivingEntity entity, SoundTrigger trigger) {
        if (entity instanceof EasyNPC<?> && entity.level() instanceof ServerLevel level) {
            SoundManager.get().onTrigger(level, entity, entity.getUUID(), trigger);
        }
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        SoundSavedData.getOrCreate(event.getServer().overworld());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        SoundManager.get().clearRuntime();
    }

    // The menu carries the NPC directly on the server; fall back to a level lookup by id just in case.
    private static Entity resolveNpc(ServerLevel level, DialogMenu menu, UUID npcUuid) {
        EasyNPC<?> easyNpc = menu.getEasyNPC();
        if (easyNpc != null && easyNpc.getEntity() != null) {
            return easyNpc.getEntity();
        }
        return npcUuid == null ? null : level.getEntity(npcUuid);
    }
}
