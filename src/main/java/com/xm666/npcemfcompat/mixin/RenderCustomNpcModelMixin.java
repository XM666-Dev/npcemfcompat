package com.xm666.npcemfcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.util.FastColor;
import noppes.npcs.client.renderer.RenderCustomNpc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_model_features.models.IEMFModel;

@Mixin(targets = "noppes.npcs.client.renderer.RenderCustomNpc$2", remap = false)
public class RenderCustomNpcModelMixin {
    @Shadow
    @Final
    RenderCustomNpc<?, ?> this$0;

    @ModifyExpressionValue(
            method = "renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At(value = "INVOKE", target = "Lnoppes/npcs/entity/data/DataDisplay;getTint()I")
    )
    private int npcemfcompat$swapTintRedBlue(int tint) {
        // CNPC packs the RGB tint as ABGR before forwarding it to otherModel.
        if (tint < 0xFFFFFF && this$0.otherModel instanceof IEMFModel model && model.emf$isEMFModel()) {
            return FastColor.ABGR32.fromArgb32(tint);
        }
        return tint;
    }
}
