package org.tyrann.madpig.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.tyrann.madpig.Madpig;
import org.tyrann.madpig.entity.MadPigEntity;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = 
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Madpig.MOD_ID);

    public static final RegistryObject<EntityType<MadPigEntity>> MAD_PIG = 
        ENTITY_TYPES.register("mad_pig", () -> EntityType.Builder.of(MadPigEntity::new, MobCategory.CREATURE)
            .sized(0.9F, 0.9F)
            .clientTrackingRange(10)
            .build(ResourceLocation.fromNamespaceAndPath(Madpig.MOD_ID, "mad_pig").toString()));

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
