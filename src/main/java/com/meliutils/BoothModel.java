package com.meliutils;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BoothModel extends GeoModel<BoothEntity> {
    @Override
    public ResourceLocation getModelResource(BoothEntity entity) {
        return new ResourceLocation(MeliUtils.MODID, "geo/votacion.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BoothEntity entity) {
        return new ResourceLocation(MeliUtils.MODID, "textures/entity/votacion.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BoothEntity entity) {
        return new ResourceLocation(MeliUtils.MODID, "animations/votacion.animation.json");
    }
}
