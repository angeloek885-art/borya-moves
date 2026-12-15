package com.boryamoves.mixin;

import com.mojang.authlib.GameProfile;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punchymoves.client.PlayerAnimationEngine;

import java.util.Map;
import java.util.WeakHashMap;

@Mixin(targets = "net.donila.friend.client.BoryaModel", priority = 2000, remap = false)
public abstract class BoryaPunchyMixin {

    @Unique
    private static final Map<WalkerEntity, RemotePlayer> DUMMY_PLAYERS = new WeakHashMap<>();

    @Inject(method = "setupAnim", at = @At("TAIL"))
    private void boryamoves$applyPunchy(
            WalkerEntity entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        if (!(entity.level() instanceof ClientLevel clientLevel)) return;

        RemotePlayer dummy = DUMMY_PLAYERS.computeIfAbsent(entity, e ->
                new RemotePlayer(clientLevel, new GameProfile(e.getUUID(), "Borya"))
        );

        if (dummy.level() != clientLevel) {
            dummy = new RemotePlayer(clientLevel, new GameProfile(entity.getUUID(), "Borya"));
            DUMMY_PLAYERS.put(entity, dummy);
        }

        dummy.setPos(entity.getX(), entity.getY(), entity.getZ());
        dummy.xo = entity.xo;
        dummy.yo = entity.yo;
        dummy.zo = entity.zo;
        dummy.setDeltaMovement(entity.getDeltaMovement());

        dummy.setYRot(entity.getYRot());
        dummy.yRotO = entity.yRotO;
        dummy.setXRot(entity.getXRot());
        dummy.xRotO = entity.xRotO;
        dummy.yBodyRot = entity.yBodyRot;
        dummy.yBodyRotO = entity.yBodyRotO;
        dummy.yHeadRot = entity.yHeadRot;
        dummy.yHeadRotO = entity.yHeadRotO;

        dummy.setOnGround(entity.onGround());
        dummy.setSprinting(entity.isSprinting());
        dummy.setShiftKeyDown(entity.isCrouching());
        dummy.swinging = entity.swinging;
        dummy.swingTime = entity.swingTime;
        dummy.attackAnim = entity.attackAnim;
        dummy.oAttackAnim = entity.oAttackAnim;

        dummy.setItemInHand(InteractionHand.MAIN_HAND, entity.getMainHandItem());
        dummy.setItemInHand(InteractionHand.OFF_HAND, entity.getOffhandItem());
        dummy.tickCount = entity.tickCount;

        PlayerModel<?> model = (PlayerModel<?>) (Object) this;

        // Сбрасываем углы головы перед расчётом Punchy! Moves
        model.head.xRot = 0.0F;
        model.head.yRot = 0.0F;
        model.head.zRot = 0.0F;

        PlayerAnimationEngine.apply(
                dummy,
                model,
                limbSwing,
                limbSwingAmount,
                ageInTicks
        );

        // Берём реальный угол взгляда Бори напрямую из сущности с плавной интерполяцией кадра
        float partialTick = Minecraft.getInstance().getFrameTime();
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float realNetYaw = Mth.clamp(Mth.wrapDegrees(headYaw - bodyYaw), -85.0F, 85.0F);
        float realPitch = Mth.clamp(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), -80.0F, 80.0F);

        // Применяем поворот головы (если netHeadYaw был ненулевым, приоритет у реального угла сущности)
        float finalYaw = (Math.abs(realNetYaw) > 0.01F) ? realNetYaw : netHeadYaw;
        float finalPitch = (Math.abs(realPitch) > 0.01F) ? realPitch : headPitch;

        model.head.yRot += finalYaw * Mth.DEG_TO_RAD;
        model.head.xRot += finalPitch * Mth.DEG_TO_RAD;
        model.hat.copyFrom(model.head);
    }
}
