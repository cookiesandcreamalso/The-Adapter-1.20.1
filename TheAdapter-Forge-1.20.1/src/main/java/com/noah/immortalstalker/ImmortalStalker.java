package com.noah.immortalstalker;

import com.noah.immortalstalker.registry.ModEntities;
import com.noah.immortalstalker.system.HuntManager;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.common.MinecraftForge;

@Mod(ImmortalStalker.MODID)
public class ImmortalStalker {
    public static final String MODID = "theadapter";

    public ImmortalStalker() {
        ModEntities.ENTITY_TYPES.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().register(this);
        MinecraftForge.EVENT_BUS.register(HuntManager.class);
    }

    @SubscribeEvent
    public void onAttributeCreate(EntityAttributeCreationEvent event) {
        event.put(ModEntities.STALKER.get(), com.noah.immortalstalker.entity.StalkerEntity.createAttributes().build());
    }
}
