package com.gnomemod.gnomes;

import com.gnomemod.gnomes.entity.GnomeEntity;
import com.gnomemod.gnomes.registry.ModEntities;
import com.gnomemod.gnomes.registry.ModItems;
import com.gnomemod.gnomes.registry.ModStructures;
import com.gnomemod.gnomes.world.PollenData;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@Mod(Gnomes.MODID)
public class Gnomes {
    public static final String MODID = "gnomes";

    public Gnomes(IEventBus modBus) {
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModStructures.STRUCTURE_TYPES.register(modBus);
        ModStructures.PIECE_TYPES.register(modBus);

        modBus.addListener(this::onAttributes);
        modBus.addListener(this::onCreativeTabs);
        NeoForge.EVENT_BUS.addListener(this::onLevelTick);
    }

    private void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.GNOME.get(), GnomeEntity.createAttributes().build());
    }

    private void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.GNOME_SPAWN_EGG.get());
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.STONE_SPEAR.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.MAGIC_POLLEN.get());
        }
    }

    private void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PollenData.get(level).tick(level);
        }
    }
}
