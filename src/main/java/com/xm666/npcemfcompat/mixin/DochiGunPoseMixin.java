package com.xm666.npcemfcompat.mixin;

import com.xm666.npcemfcompat.state.NpcGunPose;
import net.dochi.tacznpcfire.client.TaczNpcClientAnimation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = TaczNpcClientAnimation.class, remap = false)
abstract class DochiGunPoseMixin {
    @Shadow
    private static boolean poseIntegrationFailed;

    @Shadow
    private static boolean isCustomNpc(LivingEntity entity) {
        throw new AssertionError();
    }

    @Shadow
    public static boolean isManaged(LivingEntity entity) {
        throw new AssertionError();
    }

    @Shadow
    public static ItemStack visualMainHandStack(LivingEntity entity, ItemStack fallback) {
        throw new AssertionError();
    }

    @Inject(method = "applyNpcGunPose", at = @At("RETURN"))
    private static void npcemfcompat$capture(LivingEntity entity, ModelPart head, ModelPart body,
                                             ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg,
                                             ModelPart leftLeg, float age, float swing, CallbackInfo ci) {
        if (entity == null || !NpcGunPose.enabled()) return;
        if (poseIntegrationFailed || !isCustomNpc(entity) || !isManaged(entity) || entity.isDeadOrDying()) {
            NpcGunPose.clear(entity);
            return;
        }
        ItemStack weapon = visualMainHandStack(entity, entity.getMainHandItem());
        NpcGunPose.capture(entity, weapon, head, body, leftArm, rightArm);
    }

    @Inject(method = "setManaged(Lnet/minecraft/world/entity/LivingEntity;ZF)V", at = @At("RETURN"))
    private static void npcemfcompat$release(LivingEntity entity, boolean managed, float speed, CallbackInfo ci) {
        if (entity != null && !managed) NpcGunPose.clear(entity);
    }
}
