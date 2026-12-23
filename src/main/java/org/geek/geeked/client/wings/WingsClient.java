package org.geek.geeked.client.wings;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRenderEvents.AllowCapeRender;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.entity.EntityType;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import org.geek.geeked.client.Emotes;
import org.geek.geeked.client.halo.PlayerPreview;
import org.geek.geeked.client.GeekedConfig;

public final class WingsClient implements ClientModInitializer {
   private static int lastId = Integer.MIN_VALUE;
   private static double lastY;
   private static float before;
   private static float vertical;
   private static float oldSpeed;
   private static float speed;

   private static void sample(MinecraftClient var0) {
      ClientPlayerEntity var1 = var0.player;
      if (var1 == null || !GeekedConfig.wings) {
         lastId = Integer.MIN_VALUE;
      } else if (!var0.isPaused()) {
         double var2 = var1.getY();
         if (lastId == var1.getId() && !(Math.abs(var2 - lastY) > 4.0)) {
            before = vertical;
            oldSpeed = speed;
            float var4 = (float)Math.tanh((var2 - lastY) * 4.4);
            vertical = vertical + (var4 - vertical) * (var4 == 0.0F ? 0.4F : 0.76F);
            speed = speed + ((float)Math.min(1.0, var1.getVelocity().horizontalLength() * 4.0) - speed) * 0.32F;
         } else {
            speed = 0.0F;
            oldSpeed = 0.0F;
            vertical = 0.0F;
            before = 0.0F;
            lastId = var1.getId();
         }

         lastY = var2;
      }
   }

   public void onInitializeClient() {
      ClientTickEvents.END_CLIENT_TICK.register(WingsClient::sample);
      LivingEntityFeatureRenderEvents.ALLOW_CAPE_RENDER.register((AllowCapeRender)var0 -> !visible(var0));
      LivingEntityFeatureRendererRegistrationCallback.EVENT.register((LivingEntityFeatureRendererRegistrationCallback)(var0, var1, var2, var3) -> {
         if (var0 == EntityType.PLAYER && var1 instanceof PlayerEntityRenderer var4) {
            var2.register(new WingsClient.WingLayer(var4));
         }
      });
   }

   public static boolean visible(PlayerEntityRenderState var0) {
      if (var0 instanceof PlayerPreview.Avatar preview) return preview.wings;
      if (GeekedConfig.wings && !var0.invisible && !var0.spectator && !var0.isInPose(EntityPose.SLEEPING)) {
         ClientPlayerEntity var1 = MinecraftClient.getInstance().player;
         return var1 != null && var0.id == var1.getId();
      } else {
         return false;
      }
   }

   private static final class WingLayer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
      private static final Identifier WHITE = Identifier.of("geeked", "textures/entity/wing.png");
      private float lastAge;
      private double phase;
      WingLayer(PlayerEntityRenderer<?> var1) {
         super(var1);
      }

      public void render(MatrixStack var1, OrderedRenderCommandQueue var2, int var3, PlayerEntityRenderState var4, float var5, float var6) {
         Emotes.gesture(var4, this.getContextModel(), var1, var2, var3);
         if (WingsClient.visible(var4)) {
            boolean preview=var4 instanceof PlayerPreview.Avatar;
            double var7;
            if (var4 instanceof PlayerPreview.Avatar model) var7=model.flap;
            else {
               phase += Math.clamp(var4.age-lastAge,0,4)*Math.PI/13*GeekedConfig.wingSpeed;
               lastAge=var4.age;
               var7=phase;
            }
            float var9 = preview ? 0 : Math.clamp(var4.age - MinecraftClient.getInstance().player.age,0,1);
            float var10 = preview ? 0 : before + (vertical-before)*var9;
            float var11 = preview ? 0 : oldSpeed + (speed-oldSpeed)*var9;
            float var12 = GeekedConfig.wingSize * (preview?1:Emotes.fold(var4));
            int[] var13 = WingMesh.colours();
            int var14 = LivingEntityRenderer.getOverlay(var4, 0.0F);
            boolean var15 = var4.isGliding || var4.isSwimming;
            var1.push();

            try {
               ((PlayerEntityModel)this.getContextModel()).body.applyTransform(var1);
               float var16 = var4.equippedChestStack.isEmpty() ? 2.65F : 3.5F;
               var1.translate(0.0F, 0.203125F + (1-GeekedConfig.wingHeight)*.50f, var16 / 16.0F);
               var1.scale(0.0625F, 0.0625F, 0.0625F);
               var2.submitCustom(
                  var1,
                  RenderLayers.entitySolid(WHITE),
                  (var9x, var10xx) -> WingMesh.draw(var9x, var10xx, var3, var14, var13, var7, var15, var10, var11, var12)
               );
            } finally {
               var1.pop();
            }
         }
      }
   }
}
