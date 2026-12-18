package com.meliutils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Cabina de votacion. Vista desde el lado del panel (el de los botones):
 * la mitad izquierda del modelo es la X y la derecha es el circulo.
 */
public class BoothEntity extends Entity implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_X = RawAnimation.begin().thenPlay("x");
    private static final RawAnimation ANIM_O = RawAnimation.begin().thenPlay("o");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BoothEntity(EntityType<? extends BoothEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(IDLE))
                .triggerableAnim("x", ANIM_X)
                .triggerableAnim("o", ANIM_O));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public InteractionResult interactAt(Player player, Vec3 hit, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide() && player instanceof ServerPlayer sp && CoreApi.ok()) {
            // hit = punto del clic relativo a la cabina (ejes del mundo).
            // El panel mira hacia (sin yaw, -cos yaw); el jugador que lo mira tiene su derecha en (-cos yaw, -sin yaw).
            double yaw = Math.toRadians(getYRot());
            double side = -hit.x * Math.cos(yaw) - hit.z * Math.sin(yaw); // > 0 = lado derecho
            boolean right = side > 0;
            if (MeliConfig.VOTE_BOOTH_SWAP.get()) right = !right;
            VoteManager.onBoothClick(sp, this, !right); // izquierda = X, derecha = circulo
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override public boolean isPickable() { return true; }
    @Override public boolean canBeCollidedWith() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }

    @Override protected void defineSynchedData() { }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
