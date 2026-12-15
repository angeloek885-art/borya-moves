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

    // Таймер танца в тиках (20 тиков = 1 секунда)
    @Unique
    public static int boryaDanceTicks = 0;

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

        // Если запущен танец по просьбе из чата — проигрываем хореографию
        if (boryaDanceTicks > 0) {
            boryaDanceTicks--;
            boryamoves$applyHamburgerDance((PlayerModel<?>) (Object) this, ageInTicks);
            return;
        }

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

        float partialTick = Minecraft.getInstance().getFrameTime();
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float realNetYaw = Mth.clamp(Mth.wrapDegrees(headYaw - bodyYaw), -85.0F, 85.0F);
        float realPitch = Mth.clamp(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), -80.0F, 80.0F);

        float finalYaw = (Math.abs(realNetYaw) > 0.01F) ? realNetYaw : netHeadYaw;
        float finalPitch = (Math.abs(realPitch) > 0.01F) ? realPitch : headPitch;

        model.head.yRot += finalYaw * Mth.DEG_TO_RAD;
        model.head.xRot += finalPitch * Mth.DEG_TO_RAD;
        model.hat.copyFrom(model.head);
    }

    @Unique
    private static void boryamoves$applyHamburgerDance(PlayerModel<?> model, float ageInTicks) {
        // Темп ~125 BPM (под бит мема California Gurls / I want a hamburger)
        float beat = ageInTicks * 0.42F;
        float halfBeat = beat * 0.5F;

        // Сброс базовых позиций и углов
        model.head.setPos(0.0F, 0.0F, 0.0F);
        model.body.setPos(0.0F, 0.0F, 0.0F);
        model.rightArm.setPos(-5.0F, 2.0F, 0.0F);
        model.leftArm.setPos(5.0F, 2.0F, 0.0F);
        model.rightLeg.setPos(-1.9F, 12.0F, 0.0F);
        model.leftLeg.setPos(1.9F, 12.0F, 0.0F);

        // Пружинящий присед корпуса и головы в такт биту
        float bounce = Math.abs(Mth.sin(beat)) * 2.2F;
        float sway = Mth.sin(halfBeat);

        model.body.y = bounce;
        model.head.y = bounce;
        model.rightArm.y = 2.0F + bounce;
        model.leftArm.y = 2.0F + bounce;

        // Покачивание корпуса и наклоны головы
        model.body.zRot = sway * 0.16F;
        model.body.yRot = Mth.cos(halfBeat) * 0.25F;
        model.head.zRot = -sway * 0.22F;
        model.head.yRot = Mth.sin(halfBeat) * 0.35F;
        model.head.xRot = Mth.sin(beat) * 0.14F;

        // Фирменные взмахи руками поочерёдно вверх и в стороны
        float armWaveR = Mth.sin(beat);
        float armWaveL = Mth.sin(beat + Mth.PI);

        model.rightArm.zRot = 0.85F + armWaveR * 0.65F;
        model.rightArm.xRot = -0.6F + Mth.cos(halfBeat) * 0.5F;
        model.rightArm.yRot = sway * 0.3F;

        model.leftArm.zRot = -0.85F - armWaveL * 0.65F;
        model.leftArm.xRot = -0.6F - Mth.cos(halfBeat) * 0.5F;
        model.leftArm.yRot = sway * 0.3F;

        // Поочерёдный шаг-перетоптывание ногами на месте
        float stepR = Math.max(0.0F, Mth.sin(halfBeat));
        float stepL = Math.max(0.0F, -Mth.sin(halfBeat));

        model.rightLeg.y = 12.0F - stepR * 1.8F;
        model.rightLeg.xRot = -stepR * 0.55F;
        model.rightLeg.zRot = 0.08F + sway * 0.08F;

        model.leftLeg.y = 12.0F - stepL * 1.8F;
        model.leftLeg.xRot = -stepL * 0.55F;
        model.leftLeg.zRot = -0.08F + sway * 0.08F;

        // Синхронизируем второй слой скина (шапка, куртка, рукава, штаны)
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }
}

