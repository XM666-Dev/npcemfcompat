package com.xm666.npcemfcompat.state;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Vindicator;
import noppes.npcs.entity.EntityCustomNpc;
import traben.entity_model_features.models.animation.state.EMFState;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

public final class NpcCombatState {
    // EMF can evaluate expressions against either the NPC or its display entity.
    private static final WeakHashMap<LivingEntity, NpcCombatState> STATES = new WeakHashMap<>();
    private final WeakReference<EntityCustomNpc> owner;
    private final WeakReference<LivingEntity> displayEntity;
    private float lastHealth;
    private int hurtTicks;
    private int previousSwing = -1;
    private int golemAttackTicks;

    private NpcCombatState(EntityCustomNpc npc, LivingEntity proxy) {
        displayEntity = new WeakReference<>(proxy);
        owner = new WeakReference<>(npc);
        lastHealth = npc.getHealth();
    }

    public static void update(EntityCustomNpc npc, LivingEntity proxy) {
        NpcCombatState state = STATES.get(npc);
        if (state != null && (proxy == null || state.displayEntity.get() != proxy)) {
            STATES.remove(state.displayEntity.get(), state);
            STATES.remove(npc);
            state = null;
        }
        if (proxy == null) {
            return;
        }
        if (state == null) {
            state = new NpcCombatState(npc, proxy);
            STATES.put(npc, state);
            STATES.put(proxy, state);
        }
        if (proxy instanceof IronGolem) {
            // A restarted swing can wrap to zero without an intervening idle tick.
            if (npc.swinging && (state.previousSwing < 0 || npc.swingTime < state.previousSwing)) {
                state.golemAttackTicks = 10;
            } else if (state.golemAttackTicks > 0) {
                state.golemAttackTicks--;
            }
            state.previousSwing = npc.swinging ? npc.swingTime : -1;
        }
        if (proxy instanceof Wolf wolf) {
            syncWolfAnger(npc, wolf);
        }
        float health = npc.getHealth();
        if (npc.hurtTime > 0) {
            state.hurtTicks = npc.hurtTime;
        } else if (health < state.lastHealth) {
            // A health sync can arrive without a damage animation packet.
            state.hurtTicks = 10;
        } else if (state.hurtTicks > 0) {
            state.hurtTicks--;
        }
        state.lastHealth = health;
    }

    public static void syncWolfAnger(EntityCustomNpc npc, Wolf wolf) {
        boolean angry = npc.isAttacking();
        wolf.setAggressive(angry);
        // CNPC supplies a flag, so keep the timer positive until the target is lost.
        if (angry && !wolf.isAngry()) {
            wolf.startPersistentAngerTimer();
        } else if (!angry && wolf.isAngry()) {
            wolf.setRemainingPersistentAngerTime(0);
        }
    }

    public static boolean isAngryDisplayWolf(Wolf wolf) {
        NpcCombatState state = STATES.get(wolf);
        return state != null && state.displayEntity.get() == wolf && wolf.isAngry();
    }

    public float angerTime(float original) {
        if (displayEntity.get() instanceof Wolf wolf) {
            return wolf.getRemainingPersistentAngerTime();
        }
        return original;
    }

    public static int attackTicks(IronGolem golem) {
        NpcCombatState state = STATES.get(golem);
        return state == null ? 0 : state.golemAttackTicks;
    }

    public static boolean isAttackingOrSwinging(EntityCustomNpc npc) {
        return npc.isAttacking() || npc.swinging;
    }

    public boolean displaysVindicator() {
        return displayEntity.get() instanceof Vindicator;
    }

    public boolean aggressive() {
        EntityCustomNpc npc = npc();
        if (npc == null) {
            return false;
        }
        if (displayEntity.get() instanceof Wolf) {
            return npc.isAttacking();
        }
        if (displaysVindicator()) {
            return isAttackingOrSwinging(npc);
        }
        return isAttackingOrSwinging(npc) || golemAttackTicks > 0 || npc.isAggressive();
    }

    public static NpcCombatState current() {
        var state = EMFState.state();
        return state != null && state.emfEntity() instanceof LivingEntity entity ? STATES.get(entity) : null;
    }

    public EntityCustomNpc npc() {
        return owner.get();
    }

    public int hurtTicks() {
        EntityCustomNpc npc = npc();
        return npc == null ? 0 : Math.max(npc.hurtTime, hurtTicks);
    }
}
