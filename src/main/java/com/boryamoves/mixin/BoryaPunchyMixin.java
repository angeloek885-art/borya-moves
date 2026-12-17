package com.boryamoves.mixin;

import com.boryamoves.BoryaMoves;
import com.mojang.authlib.GameProfile;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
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

        PlayerModel<?> model = (PlayerModel<?>) (Object) this;

        if (BoryaMoves.danceTicks > 0) {
            BoryaMoves.danceTicks--;
            boryamoves$applyTieGuyDance(model, ageInTicks);
            return;
        }

        // Сохраняем родной поворот головы Бори, который уже рассчитал сам мод mcfriend!
        float originalHeadXRot = model.head.xRot;
        float originalHeadYRot = model.head.yRot;
        float originalHeadZRot = model.head.zRot;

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

        dummy.setYRot(entity.getYRot());
        dummy.yRotO = entity.yRotO;
        dummy.setXRot(entity.getXRot());
        dummy.xRotO = entity.xRotO;
        dummy.yBodyRot = entity.yBodyRot;
        dummy.yBodyRotO = entity.yBodyRotO;
        dummy.yHeadRot = entity.yHeadRot;
        dummy.yHeadRotO = entity.yHeadRotO;

        // Синхронизируем состояние посадки в лодку/транспорт
        float effectiveLimbSwing = limbSwing;
        float effectiveLimbSwingAmount = limbSwingAmount;

        if (entity.isPassenger() && entity.getVehicle() != null) {
            if (dummy.getVehicle() != entity.getVehicle()) {
                dummy.startRiding(entity.getVehicle(), true);
            }
            model.riding = true;
            dummy.setSprinting(false);
            dummy.setDeltaMovement(0.0, 0.0, 0.0);
            effectiveLimbSwing = 0.0F;
            effectiveLimbSwingAmount = 0.0F;
        } else {
            if (dummy.isPassenger()) {
                dummy.stopRiding();
            }
            model.riding = false;
            dummy.setSprinting(entity.isSprinting());
            dummy.setDeltaMovement(entity.getDeltaMovement());
        }

        dummy.setOnGround(entity.onGround());
        dummy.setShiftKeyDown(entity.isCrouching());
        dummy.swinging = entity.swinging;
        dummy.swingTime = entity.swingTime;
        dummy.attackAnim = entity.attackAnim;
        dummy.oAttackAnim = entity.oAttackAnim;

        dummy.setItemInHand(InteractionHand.MAIN_HAND, entity.getMainHandItem());
        dummy.setItemInHand(InteractionHand.OFF_HAND, entity.getOffhandItem());
        dummy.tickCount = entity.tickCount;

        PlayerAnimationEngine.apply(
                dummy,
                model,
                effectiveLimbSwing,
                effectiveLimbSwingAmount,
                ageInTicks
        );

        // Возвращаем родной поворот головы Бори, чтобы Punchy! Moves не фиксировал её в пол
        model.head.xRot = originalHeadXRot;
        model.head.yRot = originalHeadYRot;
        model.head.zRot = originalHeadZRot;
        model.hat.copyFrom(model.head);

        // Двойное поглаживание игрока правой рукой по просьбе
        if (BoryaMoves.patArmAnimTicks > 0 || BoryaMoves.remainingPats > 0) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                float partialTick = Minecraft.getInstance().getFrameTime();
                float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
                double dx = player.getX() - entity.getX();
                double dz = player.getZ() - entity.getZ();
                float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                float lookYaw = Mth.clamp(Mth.wrapDegrees(targetYaw - bodyYaw), -75.0F, 75.0F);
                model.head.yRot = lookYaw * Mth.DEG_TO_RAD;
                model.hat.copyFrom(model.head);
            }

            if (BoryaMoves.patArmAnimTicks > 0) {
                float progress = 1.0F - (BoryaMoves.patArmAnimTicks / 8.0F);
                float patWave = Mth.sin(progress * Mth.PI);
                model.rightArm.xRot = -1.35F + patWave * 0.45F;
                model.rightArm.yRot = -0.15F;
                model.rightArm.zRot = 0.08F;
                model.rightSleeve.copyFrom(model.rightArm);
            }
        }
    }

    @Unique
    private static void boryamoves$applyTieGuyDance(PlayerModel<?> model, float ageInTicks) {
        float beat = ageInTicks * 0.48F;
        float halfBeat = beat * 0.5F;
        float bounce = Math.abs(Mth.sin(beat)) * 1.4F;
        float sway = Mth.sin(halfBeat);

        model.head.setPos(0.0F, 0.0F, 0.0F);
        model.body.setPos(0.0F, 0.0F, 0.0F);
        model.rightArm.setPos(-5.0F, 2.0F, 0.0F);
        model.leftArm.setPos(5.0F, 2.0F, 0.0F);
        model.rightLeg.setPos(-1.9F, 12.0F, 0.0F);
        model.leftLeg.setPos(1.9F, 12.0F, 0.0F);

        model.body.y = bounce;
        model.body.zRot = -0.14F + sway * 0.09F;
        model.body.yRot = 0.22F + sway * 0.12F;
        model.body.xRot = 0.08F;

        model.head.y = bounce;
        model.head.x = -sway * 0.35F;
        model.head.zRot = 0.18F - sway * 0.12F;
        model.head.yRot = -0.18F - sway * 0.10F;
        model.head.xRot = 0.08F + Math.abs(Mth.sin(beat)) * 0.16F;

        model.rightArm.y = 2.0F + bounce;
        model.rightArm.xRot = -1.75F + Mth.sin(beat) * 0.14F;
        model.rightArm.yRot = -0.52F + sway * 0.08F;
        model.rightArm.zRot = -0.25F;

        model.leftArm.y = 2.0F + bounce;
        model.leftArm.xRot = 0.28F;
        model.leftArm.yRot = 0.35F;
        model.leftArm.zRot = -0.55F - sway * 0.08F;

        float stepR = Math.max(0.0F, Mth.sin(halfBeat));
        float stepL = Math.max(0.0F, -Mth.sin(halfBeat));

        model.rightLeg.y = 12.0F - stepR * 0.9F;
        model.rightLeg.xRot = -0.18F - stepR * 0.28F;
        model.rightLeg.zRot = 0.12F;

        model.leftLeg.y = 12.0F - stepL * 0.9F;
        model.leftLeg.xRot = 0.14F - stepL * 0.28F;
        model.leftLeg.zRot = -0.14F;

        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }
}
