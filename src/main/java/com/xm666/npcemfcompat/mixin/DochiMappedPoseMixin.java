package com.xm666.npcemfcompat.mixin;

import com.xm666.npcemfcompat.state.NpcGunPose;
import net.dochi.tacznpcfire.client.MappedCustomNpcPlayerModelPose;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = MappedCustomNpcPlayerModelPose.class, remap = false)
abstract class DochiMappedPoseMixin {
    @Inject(method = "apply", at = @At("RETURN"))
    private static void npcemfcompat$mapPose(Entity sourceEntity, Entity renderedEntity, Model actualModel,
                                             float limbSwingAmount, float ageInTicks, CallbackInfo ci) {
        if (sourceEntity != null && renderedEntity != null) NpcGunPose.map(sourceEntity, renderedEntity);
    }
}
