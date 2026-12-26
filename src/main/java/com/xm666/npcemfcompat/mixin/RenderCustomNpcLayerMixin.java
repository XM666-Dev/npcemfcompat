package com.xm666.npcemfcompat.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Vindicator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_model_features.models.IEMFModel;

@Mixin(targets = "noppes.npcs.client.renderer.RenderCustomNpc$1", remap = false)
abstract class RenderCustomNpcLayerMixin {
    @WrapWithCondition(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Entity;FFFFFF)V")
    )
    private boolean npcemfcompat$showVindicatorHeldItems(RenderLayer<?, ?> layer, PoseStack poseStack,
                                                         MultiBufferSource buffers, int light, Entity entity,
                                                         float limbSwing, float limbSwingAmount, float partialTick,
                                                         float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(entity instanceof Vindicator) || !(layer instanceof ItemInHandLayer<?, ?>)
                || !(layer.getParentModel() instanceof IEMFModel model) || !model.emf$isEMFModel()) {
            return true;
        }

        // EMF can fold the arms after vanilla has chosen an aggressive pose.
        var parts = model.emf$getEMFRootModel().getAllVanillaPartsByNameEMF();
        var crossedArms = parts.get("arms");
        var leftArm = parts.get("left_arm");
        var rightArm = parts.get("right_arm");
        return crossedArms == null || !crossedArms.visible
                || leftArm == null || leftArm.visible
                || rightArm == null || rightArm.visible;
    }
}
