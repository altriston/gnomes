package com.gnomemod.gnomes.registry;

import com.gnomemod.gnomes.Gnomes;
import com.gnomemod.gnomes.item.MagicPollenItem;
import com.gnomemod.gnomes.item.StoneSpearItem;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Gnomes.MODID);

    public static final DeferredItem<StoneSpearItem> STONE_SPEAR =
            ITEMS.register("stone_spear", () -> new StoneSpearItem());

    public static final DeferredItem<MagicPollenItem> MAGIC_POLLEN =
            ITEMS.register("magic_pollen", () -> new MagicPollenItem());

    public static final DeferredItem<DeferredSpawnEggItem> GNOME_SPAWN_EGG =
            ITEMS.register("gnome_spawn_egg",
                    () -> new DeferredSpawnEggItem(ModEntities.GNOME, 0xB5342B, 0xE8DCC0, new Item.Properties()));
}
