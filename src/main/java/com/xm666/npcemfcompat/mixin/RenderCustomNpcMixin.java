package com.xm666.npcemfcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.xm666.npcemfcompat.state.NpcCombatState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Vindicator;
import noppes.npcs.client.renderer.RenderCustomNpc;
import noppes.npcs.entity.EntityCustomNpc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_model_features.models.IEMFModel;

@Mixin(value = RenderCustomNpc.class, remap = false)
abstract class RenderCustomNpcMixin {
    @Shadow
    private LivingEntity entity;

    // Delegated rendering normally uses CNPC's cached skin even when the wolf is angry.
    @ModifyExpressionValue(
            method = "getRenderType(Lnoppes/npcs/entity/EntityCustomNpc;ZZZ)Lnet/minecraft/client/renderer/RenderType;",
            at = @At(value = "INVOKE", target = "Lnoppes/npcs/client/renderer/RenderCustomNpc;getTextureLocation(Lnoppes/npcs/entity/EntityNPCInterface;)Lnet/minecraft/resources/ResourceLocation;")
    )
    private ResourceLocation npcemfcompat$wolfTexture(ResourceLocation skin) {
        if (entity instanceof Wolf wolf && wolf.isAngry()) {
            return wolf.getVariant().value().angryTexture();
        }
        return skin;
    }

    // Both the simple and delegated render paths select the display renderer here.
    @ModifyExpressionValue(
            method = "render(Lnoppes/npcs/entity/EntityCustomNpc;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;")
    )
    private EntityRenderer<?> npcemfcompat$prepareDisplayEntity(EntityRenderer<?> renderer,
                                                                @Local(argsOnly = true) EntityCustomNpc npc) {
        if (entity instanceof Wolf wolf) {
            // Also cover the first render before the display entity's first tick.
            NpcCombatState.syncWolfAnger(npc, wolf);
            return renderer;
        }
        if (!(renderer instanceof LivingEntityRenderer<?, ?> living)
                || !(living.getModel() instanceof IEMFModel model) || !model.emf$isEMFModel()) {
            return renderer;
        }
        if (entity instanceof IronGolem golem) {
            ((IronGolemAccessor) golem).npcemfcompat$setAttackAnimationTick(NpcCombatState.attackTicks(golem));
        } else if (entity instanceof Vindicator vindicator) {
            // The vanilla held-item layer and uncrossed arm pose share this flag.
            boolean equipped = !vindicator.getMainHandItem().isEmpty() || !vindicator.getOffhandItem().isEmpty();
            vindicator.setAggressive(npc.isAttacking() || npc.swinging || equipped);
        }
        return renderer;
    }
}
