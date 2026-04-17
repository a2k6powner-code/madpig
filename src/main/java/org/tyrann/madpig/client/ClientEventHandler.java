package org.tyrann.madpig.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.tyrann.madpig.Madpig;
import org.tyrann.madpig.client.renderer.MadPigRenderer;
import org.tyrann.madpig.init.ModEntities;

@Mod.EventBusSubscriber(modid = Madpig.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEventHandler {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.MAD_PIG.get(), MadPigRenderer::new);
    }
}
