package com.gnomemod.gnomes.registry;

import com.gnomemod.gnomes.Gnomes;
import com.gnomemod.gnomes.entity.GnomeEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Gnomes.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<GnomeEntity>> GNOME =
            ENTITY_TYPES.register("gnome", () -> EntityType.Builder
                    .of(GnomeEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 1.0F)
                    .clientTrackingRange(10)
                    .build("gnome"));
}
