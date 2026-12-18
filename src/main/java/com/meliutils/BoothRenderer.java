package com.meliutils;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BoothRenderer extends GeoEntityRenderer<BoothEntity> {
    public BoothRenderer(EntityRendererProvider.Context context) {
        super(context, new BoothModel());
    }

    /** GeckoLib ignora el giro de entidades que no son "vivas": aqui se aplica el de la cabina. */
    @Override
    protected void applyRotations(BoothEntity entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180f - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
    }
}
