package org.tyrann.madpig;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.tyrann.madpig.entity.MadPigEntity;
import org.tyrann.madpig.init.ModEntities;

@Mod(Madpig.MOD_ID)
public class Madpig {
    public static final String MOD_ID = "madpig";

    public Madpig(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        
        ModEntities.register(modEventBus);
        
        modEventBus.addListener(this::registerAttributes);
        
        MinecraftForge.EVENT_BUS.register(new org.tyrann.madpig.event.ModEventBusEvents());
        MinecraftForge.EVENT_BUS.addListener(org.tyrann.madpig.event.ModEventBusEvents::onEntityJoinWorld);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.MAD_PIG.get(), MadPigEntity.createAttributes().build());
    }
}
