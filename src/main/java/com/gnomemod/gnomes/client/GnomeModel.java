package com.gnomemod.gnomes.client;

import com.gnomemod.gnomes.Gnomes;
import com.gnomemod.gnomes.entity.GnomeEntity;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/** Humanoid body with a pointy hat and a beard added to the head. */
public class GnomeModel extends HumanoidModel<GnomeEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Gnomes.MODID, "gnome"), "main");

    public GnomeModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");

        // hat: brim + two cone layers + tip
        head.addOrReplaceChild("hat_brim",
                CubeListBuilder.create().texOffs(0, 32).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 1.0F, 10.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("hat_cone",
                CubeListBuilder.create().texOffs(0, 44).addBox(-3.0F, -12.0F, -3.0F, 6.0F, 3.0F, 6.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("hat_tip",
                CubeListBuilder.create().texOffs(0, 54).addBox(-1.5F, -15.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.ZERO);
        // beard
        head.addOrReplaceChild("beard",
                CubeListBuilder.create().texOffs(24, 44).addBox(-3.0F, 0.0F, -4.5F, 6.0F, 4.0F, 1.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }
}
