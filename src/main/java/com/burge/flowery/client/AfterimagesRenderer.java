package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Draws Flowery's afterimages the way Pizza Tower does: complete, fully solid copies of the player
 * left standing where they were, never see-through.
 */
@EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public final class AfterimagesRenderer {
    /** Plain white, so a copy comes out as one solid colour whatever skin the player wears. */
    private static final ResourceLocation WHITE =
            ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "textures/entity/afterimage.png");
    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;
    private static final int BLUE = 0xFF2F6BFF;

    private AfterimagesRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        if (FloweryEffects.ghosts().isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        PoseStack pose = event.getPoseStack();
        if (level == null || pose == null) {
            return;
        }

        Vec3 camera = event.getCamera().getPosition();
        boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        RenderType type = RenderType.entityCutoutNoCull(WHITE);
        VertexConsumer buffer = buffers.getBuffer(type);

        for (FloweryEffects.Ghost ghost : FloweryEffects.ghosts()) {
            if (firstPerson && minecraft.player != null && minecraft.player.getId() == ghost.entityId) {
                continue;
            }
            if (!(level.getEntity(ghost.entityId) instanceof AbstractClientPlayer player)) {
                continue;
            }
            if (!(minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
                continue;
            }

            int colour = ghost.blue ? BLUE : rainbow(ghost.hue);
            pose.pushPose();
            pose.translate(ghost.x - camera.x, ghost.y - camera.y, ghost.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - ghost.bodyRot));
            pose.scale(-1.0F, -1.0F, 1.0F);
            pose.translate(0.0F, -1.501F, 0.0F);
            body(pose, buffer, renderer.getModel(), colour, colour, colour, colour, colour, colour);
            pose.popPose();
        }

        buffers.endBatch(type);
    }

    /** Draws the six solid body parts, each in its own colour. */
    private static void body(PoseStack pose, VertexConsumer buffer, PlayerModel<?> model,
                             int head, int torso, int rightArm, int leftArm, int rightLeg, int leftLeg) {
        model.head.render(pose, buffer, LIGHT, OVERLAY, head);
        model.body.render(pose, buffer, LIGHT, OVERLAY, torso);
        model.rightArm.render(pose, buffer, LIGHT, OVERLAY, rightArm);
        model.leftArm.render(pose, buffer, LIGHT, OVERLAY, leftArm);
        model.rightLeg.render(pose, buffer, LIGHT, OVERLAY, rightLeg);
        model.leftLeg.render(pose, buffer, LIGHT, OVERLAY, leftLeg);
    }

    private static int rainbow(float hue) {
        float wrapped = ((hue % 1.0F) + 1.0F) % 1.0F;
        return 0xFF000000 | Mth.hsvToRgb(wrapped, 1.0F, 1.0F);
    }
}
