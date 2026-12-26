package com.xm666.npcemfcompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.xm666.npcemfcompat.state.NpcCombatState;
import noppes.npcs.entity.EntityCustomNpc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_model_features.models.animation.math.EMFMath;

@Mixin(value = EMFMath.class, remap = false)
abstract class EMFMathMixin {
    @ModifyReturnValue(method = "isAggressive", at = @At("RETURN"))
    private static boolean npcemfcompat$aggressive(boolean original) {
        NpcCombatState state = NpcCombatState.current();
        if (state == null) {
            return original;
        }
        if (state.displaysVindicator()) {
            // EMF can read the NPC's own mob flag instead of the display entity's flag.
            return state.aggressive();
        }
        return original || state.aggressive();
    }

    @ModifyReturnValue(method = {"getAngerTime", "getAngerTimeStart"}, at = @At("RETURN"))
    private static float npcemfcompat$wolfAnger(float original) {
        NpcCombatState state = NpcCombatState.current();
        return state == null ? original : state.angerTime(original);
    }

    @ModifyReturnValue(method = "getSwingProgress", at = @At("RETURN"))
    private static float npcemfcompat$swingProgress(float original) {
        NpcCombatState state = NpcCombatState.current();
        EntityCustomNpc npc = state == null ? null : state.npc();
        return npc == null ? original : npc.getAttackAnim(EMFMath.getTickDelta());
    }

    @ModifyReturnValue(method = "isHurt", at = @At("RETURN"))
    private static boolean npcemfcompat$isHurt(boolean original) {
        NpcCombatState state = NpcCombatState.current();
        return original || (state != null && state.hurtTicks() > 0);
    }

    @ModifyReturnValue(method = "getHurtTime", at = @At("RETURN"))
    private static float npcemfcompat$hurtTime(float original) {
        NpcCombatState state = NpcCombatState.current();
        return state == null ? original : Math.max(original, state.hurtTicks() - EMFMath.getTickDelta());
    }
}
