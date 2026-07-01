package org.resonaresmp.easynpc_soundplayer;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.resonaresmp.easynpc_soundplayer.event.SoundEventHandlers;
import org.resonaresmp.easynpc_soundplayer.net.SoundNetwork;
import org.slf4j.Logger;

// EasyNPC SoundPlayer — an EasyNPC add-on that plays a sound when an NPC shows a specific dialog
// line, or when one of its action triggers fires (interaction, hurt, death, dialog open/close, or a
// player entering a distance band). Everything is configured from the "Sounds" button added to
// EasyNPC's config screen; bindings are saved with the world. Mod entry point: network + event glue.
@Mod(EasyNpcSoundPlayer.MODID)
public class EasyNpcSoundPlayer {

    public static final String MODID = "easynpc_soundplayer";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EasyNpcSoundPlayer() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(new SoundEventHandlers());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        SoundNetwork.register();
    }
}
