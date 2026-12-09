package com.gnomemod.gnomes.client;

import com.gnomemod.gnomes.Gnomes;
import com.gnomemod.gnomes.registry.ModEntities;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Loaded only on the client. */
@Mod(value = Gnomes.MODID, dist = Dist.CLIENT)
public class GnomesClient {
    public GnomesClient(IEventBus modBus) {
        modBus.addListener(GnomesClient::registerLayers);
        modBus.addListener(GnomesClient::registerRenderers);
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GnomeModel.LAYER_LOCATION, GnomeModel::createBodyLayer);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GNOME.get(), GnomeRenderer::new);
    }
}
