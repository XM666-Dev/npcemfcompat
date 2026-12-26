package com.xm666.npcemfcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.xm666.npcemfcompat.state.NpcCombatState;
import net.minecraft.world.entity.LivingEntity;
import noppes.npcs.entity.EntityCustomNpc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EntityCustomNpc.class, remap = false)
abstract class EntityCustomNpcMixin {
    // CNPC queries the display entity here only on the client, including when it is cleared.
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnoppes/npcs/ModelData;getEntity(Lnoppes/npcs/entity/EntityNPCInterface;)Lnet/minecraft/world/entity/LivingEntity;"))
    private LivingEntity npcemfcompat$trackCombat(LivingEntity proxy) {
        NpcCombatState.update((EntityCustomNpc) (Object) this, proxy);
        return proxy;
    }
}
