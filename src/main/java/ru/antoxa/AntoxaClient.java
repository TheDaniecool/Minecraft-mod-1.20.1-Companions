package ru.antoxa;

import net.minecraft.client.gui.screens.MenuScreens;

import net.minecraftforge.api.distmarker.Dist;

import net.minecraftforge.eventbus.api.SubscribeEvent;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(
    modid = AntoxaMod.ID,
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT
)
public final class AntoxaClient {

    @SubscribeEvent
    public static void setup(
        FMLClientSetupEvent event
    ) {
        event.enqueueWork(() -> {

            MenuScreens.register(
                AntoxaMenus.COMMANDS.get(),
                AntoxaCommandScreen::new
            );

            MenuScreens.register(
                AntoxaMenus.POCKETS.get(),
                AntoxaPocketScreen::new
            );
        });
    }

    private AntoxaClient() {
    }
}
