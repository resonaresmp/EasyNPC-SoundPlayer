package org.resonaresmp.easynpc_soundplayer.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.resonaresmp.easynpc_soundplayer.EasyNpcSoundPlayer;

// Client bootstrap: wire the Config UI "Sounds" button, but only when EasyNPC Config UI is actually
// installed. Guarding here keeps the config-ui classes off the classpath when the mod is absent.
@Mod.EventBusSubscriber(modid = EasyNpcSoundPlayer.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("easy_npc_config_ui")) {
            event.enqueueWork(() -> MinecraftForge.EVENT_BUS.register(new ConfigUiIntegration()));
        }
    }
}
