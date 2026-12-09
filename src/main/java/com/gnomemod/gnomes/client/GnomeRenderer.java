package com.gnomemod.gnomes.client;

import com.gnomemod.gnomes.Gnomes;
import com.gnomemod.gnomes.entity.GnomeEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public class GnomeRenderer extends MobRenderer<GnomeEntity, GnomeModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Gnomes.MODID, "textures/entity/gnome.png");

    public GnomeRenderer(EntityRendererProvider.Context context) {
        super(context, new GnomeModel(context.bakeLayer(GnomeModel.LAYER_LOCATION)), 0.25F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    protected void scale(GnomeEntity gnome, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.45F, 0.45F, 0.45F); // little gnome
    }

    @Override
    public ResourceLocation getTextureLocation(GnomeEntity entity) {
        return TEXTURE;
    }
}
