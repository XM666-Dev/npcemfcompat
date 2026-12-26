package com.xm666.npcemfcompat.state;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.xm666.npcemfcompat.NPCEMFCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Vector3f;
import traben.entity_model_features.EMFAnimationApi;
import traben.entity_model_features.models.animation.state.EMFBipedPose;
import traben.entity_model_features.models.animation.state.EMFEntityRenderState;
import traben.entity_model_features.models.animation.state.EMFState;

import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;

@EventBusSubscriber(modid = NPCEMFCompat.MODID, value = Dist.CLIENT)
public final class NpcGunPose {
    // Entity-owned UUIDs allow unloaded NPCs and render proxies to be collected.
    private static final WeakHashMap<UUID, NpcGunPose> POSES = new WeakHashMap<>();
    private static boolean enabled;

    private final Vector3f headRotation;
    private final Vector3f torso;
    private final Arm left;
    private final Arm right;
    private final float aim;
    private final long capturedAt = System.nanoTime();

    private NpcGunPose(ModelPart head, ModelPart body, ModelPart leftArm, ModelPart rightArm, float aim) {
        headRotation = new Vector3f(head.xRot, head.yRot, head.zRot);
        torso = new Vector3f(body.x, body.y, body.z);
        left = new Arm(leftArm);
        right = new Arm(rightArm);
        this.aim = aim;
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        ModList mods = ModList.get();
        if (!mods.isLoaded("dochi_warfare") || !mods.isLoaded("tacz")) return;
        event.enqueueWork(() -> {
            try {
                enabled = EMFAnimationApi.registerAnimationHook(new RestoreHook());
                if (enabled && !mods.isLoaded("emf_compat_core")) {
                    EMFAnimationApi.registerSingletonAnimationVariable(NPCEMFCompat.MODID, "emfc_holding_gun",
                            "NPC holding a TACZ gun", (Supplier<Float>) () -> current() == null ? 0f : 1f);
                    EMFAnimationApi.registerSingletonAnimationVariable(NPCEMFCompat.MODID, "emfc_aiming",
                            "NPC aiming progress", (Supplier<Float>) () -> {
                                NpcGunPose pose = current();
                                return pose == null ? 0f : pose.aim;
                            });
                }
            } catch (Exception e) {
                NPCEMFCompat.LOGGER.warn("Could not register NPC gun compatibility with EMF", e);
            }
        });
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void clear(Entity entity) {
        POSES.remove(entity.getUUID());
    }

    public static void map(Entity source, Entity mapped) {
        NpcGunPose pose = POSES.get(source.getUUID());
        if (pose == null) clear(mapped);
        else POSES.put(mapped.getUUID(), pose);
    }

    public static void capture(LivingEntity entity, ItemStack weapon, ModelPart head, ModelPart body,
                               ModelPart left, ModelPart right) {
        if (Minecraft.getInstance().isPaused() || entity.getPose() == Pose.SLEEPING
                || entity.onClimbable() || entity.isSwimming() || entity.getPose() == Pose.FALL_FLYING
                || IGun.getIGunOrNull(weapon) == null || TimelessAPI.getGunDisplay(weapon).isEmpty()) {
            clear(entity);
            return;
        }
        float aim = 0f;
        if (entity instanceof IGunOperator operator) aim = operator.getSynAimingProgress();
        POSES.put(entity.getUUID(), new NpcGunPose(head, body, left, right, aim));
    }

    private static NpcGunPose current() {
        EMFEntityRenderState state = EMFState.state();
        if (state == null || state.isFirstPersonHand()) return null;
        NpcGunPose pose = POSES.get(state.uuid());
        // A proxy can outlive the last call to the mapped model adapter.
        if (pose != null && System.nanoTime() - pose.capturedAt > 500_000_000L) {
            POSES.remove(state.uuid());
            return null;
        }
        return pose;
    }

    private void restore(ModelPart head, ModelPart body, ModelPart leftArm, ModelPart rightArm) {
        if (head != null) {
            head.xRot = headRotation.x;
            head.yRot = headRotation.y;
            head.zRot = headRotation.z;
        }
        left.restore(leftArm, body, torso);
        right.restore(rightArm, body, torso);
    }

    private record Arm(Vector3f rotation, Vector3f pivot, Vector3f scale, boolean visible) {
        Arm(ModelPart part) {
            this(new Vector3f(part.xRot, part.yRot, part.zRot), new Vector3f(part.x, part.y, part.z),
                    new Vector3f(part.xScale, part.yScale, part.zScale), part.visible);
        }

        void restore(ModelPart part, ModelPart body, Vector3f origin) {
            if (part == null) return;
            part.xRot = rotation.x;
            part.yRot = rotation.y;
            part.zRot = rotation.z;
            if (body == null) return;
            part.x = pivot.x + body.x - origin.x;
            part.y = pivot.y + body.y - origin.y;
            part.z = pivot.z + body.z - origin.z;
            part.xScale = scale.x;
            part.yScale = scale.y;
            part.zScale = scale.z;
            part.visible = visible;
        }
    }

    private static final class RestoreHook extends EMFAnimationApi.EMFAnimationHook {
        @Override
        public void onAnimationEnd(AnimationContext context, boolean cancelled) {
            NpcGunPose pose = current();
            if (pose == null) return;
            var parts = context.animatingModelRoot().getAllVanillaPartsByNameEMF();
            ModelPart head = parts.get("head");
            ModelPart left = parts.get("left_arm");
            ModelPart right = parts.get("right_arm");
            pose.restore(head, parts.get("body"), left, right);
            copyLayer(head, parts.get("headwear"), "headwear");
            copyLayer(head, parts.get("hat"), "hat");
            copyLayer(left, parts.get("left_sleeve"), "left_sleeve");
            copyLayer(right, parts.get("right_sleeve"), "right_sleeve");
        }

        private static void copyLayer(ModelPart part, ModelPart layer, String name) {
            if (part == null || layer == null || part.hasChild(name)) return;
            layer.copyFrom(part);
            layer.visible = part.visible;
            layer.skipDraw = part.skipDraw;
        }

        @Override
        public void onBipedPoseCopyEnd(EMFBipedPose biped, HumanoidModel<?> model, boolean cancelled) {
            NpcGunPose pose = current();
            if (pose != null) pose.restore(model.head, model.body, model.leftArm, model.rightArm);
        }
    }
}
