package org.resonaresmp.easynpc_soundplayer.client;

import de.markusbordihn.easynpc.configui.client.screen.configuration.main.MainConfigurationScreen;
import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.UUID;

// Client-only, registered only when EasyNPC Config UI is installed. Adds a "Sounds" button to the
// EasyNPC main configuration screen; clicking it opens our SoundConfigScreen for that NPC. The
// dialog list is fetched from the server (dialog data isn't present on the client entity).
public class ConfigUiIntegration {

    @SubscribeEvent
    public void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof MainConfigurationScreen<?> screen)) {
            return;
        }
        // The EasyNPC main config panel is 328x243, centered. Its category buttons form a 2-column
        // grid at (leftPos+122, topPos+75) with rows every 20px; five rows end at ~topPos+175, and
        // the panel's own action buttons render below the panel, so we drop our button into that gap
        // spanning the width of the category block — visually grouped with the other buttons.
        int leftPos = (screen.width - 328) / 2;
        int topPos = (screen.height - 243) / 2;
        event.addListener(Button.builder(Component.translatable("easynpc_soundplayer.gui.button"),
                        b -> openFor(screen))
                .bounds(leftPos + 122, topPos + 182, 199, 20)
                .build());
    }

    private static void openFor(MainConfigurationScreen<?> screen) {
        UUID npc = screen.getEasyNPCUUID();
        if (npc == null) {
            return;
        }
        EasyNPC<?> easyNpc = screen.getEasyNPC();
        Component name = easyNpc != null && easyNpc.getEntity() != null
                ? easyNpc.getEntity().getName()
                : Component.literal("NPC");
        SoundConfigScreen.open(screen, npc, name);
    }
}
