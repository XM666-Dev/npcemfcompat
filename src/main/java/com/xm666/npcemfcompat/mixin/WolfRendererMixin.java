package com.xm666.npcemfcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.xm666.npcemfcompat.state.NpcCombatState;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WolfRenderer.class)
abstract class WolfRendererMixin {
    // Simple rendering uses Wolf.getTexture(), which prioritizes the tame skin over anger.
    @ModifyReturnValue(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/Wolf;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("RETURN"))
    private ResourceLocation npcemfcompat$angryTameWolf(ResourceLocation skin, Wolf wolf) {
        if (wolf.isTame() && NpcCombatState.isAngryDisplayWolf(wolf)) {
            return wolf.getVariant().value().angryTexture();
        }
        return skin;
    }
}
