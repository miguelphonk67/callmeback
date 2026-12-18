package com.meliutils;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MeliUtils.MODID);

    /** Cabina de votacion: se puede invocar con /summon meliutils:votacion o con /meli vote booth place. */
    public static final RegistryObject<EntityType<BoothEntity>> BOOTH = ENTITIES.register("votacion",
            () -> EntityType.Builder.<BoothEntity>of(BoothEntity::new, MobCategory.MISC)
                    .sized(1.3f, 1.8f)
                    .clientTrackingRange(10)
                    .updateInterval(Integer.MAX_VALUE)
                    .fireImmune()
                    .build(MeliUtils.MODID + ":votacion"));
}
