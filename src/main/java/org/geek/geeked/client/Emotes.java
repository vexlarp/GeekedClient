package org.geek.geeked.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.util.Identifier;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.option.KeyBinding.Category;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.client.util.math.MatrixStack.Entry;
import org.geek.geeked.client.gui.EmoteSlider;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Emotes implements ClientModInitializer {
   public static final String[] NAMES = new String[]{"Wave", "Cartwheel", "Take the L", "Griddy", "Spin", "Jump dance", "Laugh It Up", "6 7"};
   private static final int[] TICKS = new int[]{48, 38, 603, Griddy.TICKS, 52, 80, 603, 60};
   public static KeyBinding key;
   public static int selected;
   private static int current = -1;
   private static int start;
   private static ClientPlayerEntity owner;
   private static Perspective restore;
   private static boolean preview;
   private static PositionedSoundInstance track;
   private static final int[] SIDES = new int[]{0, 2, 3, 1, 4, 5, 7, 6, 0, 1, 5, 4, 2, 6, 7, 3, 0, 4, 6, 2, 1, 3, 7, 5};
   private static final float[][] LAUGH = new float[][]{
      {0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F},
      {0.22F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F},
      {0.5F, -0.38F, 0.04F, 0.1F, 0.2F, 0.0F, 0.0F, -0.56F},
      {0.81F, -0.43F, 0.01F, 0.95F, 1.0F, 0.0F, 0.0F, -0.55F},
      {1.23F, -0.38F, -0.05F, 1.0F, 1.0F, 0.0F, 0.0F, -0.5F},
      {1.51F, -0.14F, -0.05F, 1.0F, 1.0F, 0.0F, 0.0F, -0.23F},
      {1.8F, 0.85F, -0.12F, 1.0F, 1.0F, 0.0F, 0.0F, 0.35F},
      {2.02F, 1.04F, -0.14F, 1.0F, 1.0F, 0.0F, 0.0F, 0.41F},
      {2.23F, 0.85F, -0.12F, 1.0F, 1.0F, 0.0F, 0.0F, 0.29F},
      {2.56F, 1.09F, -0.14F, 1.0F, 1.0F, 0.0F, 0.0F, 0.36F},
      {2.82F, 0.79F, -0.11F, 1.0F, 1.0F, 0.0F, 0.0F, 0.26F},
      {3.06F, 0.08F, 0.12F, 1.0F, 1.0F, 0.0F, 0.0F, 0.1F},
      {3.34F, -0.32F, 0.16F, 1.0F, 1.0F, 0.0F, 0.0F, -0.46F},
      {3.58F, -0.18F, 0.08F, 0.92F, 1.0F, 0.0F, 0.0F, -0.19F},
      {3.76F, 0.1F, -0.06F, 0.0F, 1.0F, 0.0F, 0.6F, 0.0F},
      {3.98F, 0.8F, -0.33F, 0.0F, 1.0F, 1.0F, 0.0F, 0.12F},
      {4.28F, 1.02F, -0.29F, 0.0F, 1.0F, 1.0F, 0.0F, 0.24F},
      {4.62F, 0.61F, -0.27F, 0.0F, 1.0F, 0.93F, 0.0F, 0.11F},
      {4.88F, 0.04F, -0.27F, 0.0F, 1.0F, 0.0F, 0.74F, -0.21F},
      {5.12F, -0.08F, -0.28F, 0.0F, 1.0F, 0.0F, 1.0F, -0.22F},
      {5.36F, 0.74F, -0.27F, 0.0F, 1.0F, 0.95F, 0.0F, 0.13F},
      {5.64F, 1.1F, -0.3F, 0.0F, 1.0F, 1.0F, 0.0F, 0.27F},
      {6.08F, 1.12F, -0.27F, 0.0F, 1.0F, 1.0F, 0.0F, 0.21F},
      {6.48F, 0.78F, -0.24F, 0.0F, 0.92F, 1.0F, 0.0F, 0.02F},
      {6.8F, 0.03F, -0.12F, 0.0F, 0.2F, 0.32F, 0.0F, -0.14F},
      {7.13F, -0.27F, 0.11F, 0.17F, 0.1F, 0.0F, 0.27F, -0.44F},
      {7.39F, -0.38F, 0.19F, 0.8F, 0.45F, 0.0F, 0.0F, -0.47F},
      {7.71F, -0.1F, 0.13F, 1.0F, 0.03F, 0.0F, 0.0F, -0.15F},
      {8.03F, 0.71F, -0.11F, 1.0F, 0.0F, 0.0F, 0.0F, 0.28F},
      {8.32F, 0.79F, -0.17F, 1.0F, 0.04F, 0.0F, 0.0F, 0.25F},
      {8.6F, 0.1F, -0.03F, 1.0F, 0.65F, 0.0F, 0.0F, -0.16F},
      {8.71F, -0.15F, -0.02F, 1.0F, 0.94F, 0.0F, 0.0F, -0.34F},
      {8.98F, -0.14F, -0.05F, 1.0F, 1.0F, 0.0F, 0.0F, -0.23F}
   };

   private static void silence(MinecraftClient var0) {
      if (track != null) {
         var0.getSoundManager().stop(track);
         track = null;
      }
   }

   public void onInitializeClient() {
      key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.geeked.emotes", Type.KEYSYM, 66, GeekedClient.CATEGORY));
      ClientTickEvents.END_CLIENT_TICK.register(Emotes::tick);
   }

   private static boolean ready(ClientPlayerEntity var0) {
      return var0 != null
         && var0.isAlive()
         && !var0.isSpectator()
         && !var0.isSleeping()
         && !var0.hasVehicle()
         && !var0.isGliding()
         && !var0.isSwimming()
         && !var0.isUsingItem()
         && !var0.isInSneakingPose()
         && var0.isOnGround()
         && var0.getVelocity().horizontalLength() < 0.08;
   }

   public static boolean play(MinecraftClient var0, boolean var1) {
      if (!ready(var0.player)) {
         return false;
      } else {
         if (current < 0 && var0.options.getPerspective() != Perspective.THIRD_PERSON_FRONT) {
            restore = var0.options.getPerspective();
            var0.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
         }

         silence(var0);
         String song = switch (selected) {
            case 2 -> "emote.take_the_l";
            case 3 -> "emote.griddy";
            case 6 -> "emote.laugh_it_up";
            default -> null;
         };
         if (song != null && !var1 && GeekedConfig.sounds) {
            Identifier var2 = Identifier.of("geeked", song);
            track = PositionedSoundInstance.ui(SoundEvent.of(var2), 1.0F, 0.86F);
            var0.getSoundManager().play(track);
         }

         current = selected;
         owner = var0.player;
         start = owner.age;
         preview = var1;
         return true;
      }
   }

   public static void stop(MinecraftClient var0) {
      silence(var0);
      if (restore != null && var0.options.getPerspective() == Perspective.THIRD_PERSON_FRONT) {
         var0.options.setPerspective(restore);
      }

      restore = null;
      owner = null;
      current = -1;
      preview = false;
   }

   public static boolean active() {
      return current >= 0;
   }

   private static void tick(MinecraftClient var0) {
      while (key.wasPressed()) {
         if (var0.currentScreen == null && var0.player != null) {
            if (active()) {
               stop(var0);
            } else {
               var0.setScreen(new EmoteSlider(null));
            }
         }
      }

      if (current >= 0) {
         if (owner == var0.player
            && ready(owner)
            && !var0.options.attackKey.isPressed()
            && (preview ? var0.currentScreen instanceof EmoteSlider : var0.currentScreen == null)) {
            if (owner.age - start >= TICKS[current]) {
               if (preview) {
                  start = owner.age;
               } else {
                  stop(var0);
               }
            }
         } else {
            stop(var0);
         }
      }
   }

   private static float time(PlayerEntityRenderState var0) {
      return owner != null && var0.id == owner.getId() && !var0.invisible && !var0.spectator
         ? Math.clamp(var0.age - start, 0.0F, (float)TICKS[current])
         : -1.0F;
   }

   private static float ease(float var0) {
      var0 = Math.clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static float sin(double var0) {
      return (float)Math.sin(var0);
   }

   private static float weight(float var0) {
      return ease(var0 / 5.0F) * ease((TICKS[current] - var0) / 5.0F);
   }

   private static float beat(float var0) {
      return sin((var0 - 0.35) * Math.PI / 8.0);
   }

   private static float kick(float var0) {
      return ease((Math.abs(beat(var0)) - 0.26F) / 0.71F);
   }

   private static void limb(ModelPart var0, float var1, float var2, float var3) {
      var0.pitch = var0.pitch + (var1 - var0.pitch) * var3;
      var0.roll = var0.roll + (var2 - var0.roll) * var3;
      var0.yaw *= 1.0F - var3;
   }

   public static void pose(BipedEntityModel<?> var0, PlayerEntityRenderState var1) {
      float var2 = time(var1);
      if (!(var2 < 0.0F)) {
         float var3 = weight(var2);
         float var4 = 0.0F;
         float var5 = 0.12F;
         float var6 = 0.0F;
         float var7 = -0.12F;
         float var8 = 0.0F;
         float var9 = 0.0F;
         float var10 = 0.0F;
         float var11 = 0.0F;
         float var12 = 0.0F;
         if (current == 3) {
            Griddy.pose(var0, var2, var3);
         } else if (current == 6) {
            laugh(var0, var2, var3);
         } else {
            switch (current) {
               case 0:
                  var5 = 2.55F + 0.42F * sin(0.64 * var2);
                  var4 = -0.19F;
                  var12 = -0.22F;
                  var11 = 0.07F * sin(0.32 * var2);
                  break;
               case 1:
                  float var20 = sin(Math.PI * ease((var2 - 5.0F) / 28.0F));
                  var5 = 2.67F + 0.21F * var20;
                  var7 = -var5;
                  var0.rightArm.yScale = var0.leftArm.yScale = 1.0F + 0.15F * var20;
                  var0.rightArm.originX -= 0.45F * var20;
                  var0.leftArm.originX += 0.45F * var20;
                  var10 = 0.13F + 1.0F * var20;
                  var11 = 0.08F * var20;
                  break;
               case 2:
                  float var19 = beat(var2);
                  float var14 = kick(var2);
                  float var15 = 1.0F - Math.abs(var19);
                  var4 = -0.54F;
                  var5 = -2.66F + 0.036F * var19;
                  var0.rightArm.yScale = 1.0F + 0.146F * var3;
                  var0.rightArm.originY -= 0.35F * var3;
                  var6 = -0.53F;
                  var7 = 0.52F;
                  var0.rightArm.originZ -= 1.25F * var3;
                  var0.leftArm.yScale = 1.0F - 0.14F * var3;
                  var11 = 0.06F + 0.11F * var15;
                  var12 = -0.14F * var19;
                  var8 = -0.32F * var15 - (var19 < 0.0F ? 0.2F * var14 : 0.0F);
                  var9 = -0.32F * var15 - (var19 > 0.0F ? 0.2F * var14 : 0.0F);
                  break;
               case 4:
                  var5 = 1.51F;
                  var7 = -var5;
                  var9 = 0.75F;
                  var10 = 0.08F;
                  var12 = 0.36F;
                  break;
               case 5:
                  float var13 = Math.abs(sin(var2 * Math.PI / 16.0));
                  var5 = 0.27F + 2.34F * var13;
                  var7 = -var5;
                  var10 = 0.65F * var13;
                  var11 = -0.2F * var13;
                  var8 = 0.19F * var13;
                  var9 = var8;
               case 6:
               default:
                  break;
               case 7:
                  float seven = sin(var2 * Math.PI / 4.0);
                  var4 = -1.15F + 0.42F * seven;
                  var6 = -1.15F - 0.42F * seven;
                  var5 = 0.24F;
                  var7 = -0.24F;
                  var10 = 0.09F;
                  var11 = 0.05F;
                  var12 = 0.1F * seven;
            }

            limb(var0.rightArm, var4, var5, var3);
            limb(var0.leftArm, var6, var7, var3);
            limb(var0.rightLeg, var8, var10, var3);
            limb(var0.leftLeg, var9, -var10, var3);
            if (current == 2) {
               float var21 = beat(var2);
               float var22 = kick(var2);
               float var23 = 1.0F - Math.abs(var21);
               float var16 = 0.3F + 1.28F * var22;
               float var17 = 0.3F - 0.55F * Math.abs(var21);
               var0.rightLeg.roll += var3 * (var21 < 0.0F ? var16 : var17);
               var0.leftLeg.roll -= var3 * (var21 > 0.0F ? var16 : var17);
               var0.rightLeg.yScale = 1.0F - var3 * (0.13F * var23 + (var21 < 0.0F ? 0.12F * (1.0F - var22) : 0.0F));
               var0.leftLeg.yScale = 1.0F - var3 * (0.13F * var23 + (var21 > 0.0F ? 0.12F * (1.0F - var22) : 0.0F));
            }

            var0.head.pitch = var0.head.pitch + (var11 - var0.head.pitch) * var3;
            var0.head.yaw = var0.head.yaw + (var12 - var0.head.yaw) * var3;
         }
      }
   }

   public static float fold(PlayerEntityRenderState var0) {
      float var1 = time(var0);
      return current == 1 && var1 >= 0.0F ? 1.0F - 0.55F * sin(Math.PI * ease((var1 - 5.0F) / 28.0F)) : 1.0F;
   }

   public static void rotate(MatrixStack var0, PlayerEntityRenderState var1) {
      float var2 = time(var1);
      if (!(var2 < 0.0F)) {
         float var3 = weight(var2);
         float var4 = 0.0F;
         float var5 = 0.0F;
         float var6 = 0.0F;
         float var7 = 0.0F;
         switch (current) {
            case 0:
               var6 = 0.045F;
               break;
            case 1:
               float var10 = ease((var2 - 5.0F) / 28.0F);
               var6 = (float) (Math.PI * 2) * var10;
               var4 = -0.55F * sin((Math.PI * 2) * var10);
               float var9 = sin(Math.PI * var10);
               var5 = 0.52F * var9 * var9 + 0.08F * Math.abs(sin((Math.PI * 2) * var10));
               break;
            case 2:
               float var8 = beat(var2);
               var4 = 0.14F * var8;
               var6 = 0.085F * var8;
               var7 = 0.17F * var8;
               var5 = 0.193F * (1.0F - var8 * var8) - 0.018F;
               break;
            case 3:
               Griddy.move(var0, var2, var3);
               return;
            case 4:
               var7 = 12.56637F * ease((var2 - 5.0F) / 42.0F);
               var5 = 0.12F * Math.abs(sin(0.31416 * var2));
               break;
            case 5:
               var5 = 0.46F * Math.abs(sin(Math.PI * var2 / 16.0));
               var7 = 0.2F * sin(Math.PI * var2 / 16.0);
            case 6:
            default:
               break;
            case 7:
               float tilt = sin(var2 * Math.PI / 4.0);
               var6 = 0.05F * tilt;
               var5 = 0.03F * Math.abs(tilt);
         }

         var0.translate(var3 * var4, 0.75F + var3 * var5, 0.0F);
         var0.multiply(new Quaternionf().rotateY(var7 * var3).rotateZ(var6 * var3));
         var0.translate(0.0F, -0.75F, 0.0F);
      }
   }

   public static void gesture(PlayerEntityRenderState var0, PlayerEntityModel model, MatrixStack var2, OrderedRenderCommandQueue var3, int var4) {
      if (current == 3) {
         float ticks = time(var0);
         if (ticks >= 0) Griddy.hands(ticks, var0, model, var2, var3, var4);
         return;
      }

      ModelPart var1 = model.rightArm;
      if (current == 7) {
         numbers(var0, var2, var3);
      }

      if (current == 2) {
         float var5 = time(var0);
         if (!(var5 < 0.0F)) {
            float var6 = ease((weight(var5) - 0.6F) / 0.4F);
            if (!(var6 <= 0.0F)) {
               Vector3f var7 = new Vector3f(-0.75F, 9.1F * var1.yScale, 0.0F).rotateX(var1.pitch).rotateY(var1.yaw).rotateZ(var1.roll);
               var2.push();

               try {
                  var2.translate((var1.originX + var7.x) / 16.0F, (var1.originY + var7.y) / 16.0F, (var1.originZ + var7.z) / 16.0F);
                  var2.scale(var6 / 16.0F, var6 / 16.0F, var6 / 16.0F);
                  int var8 = LivingEntityRenderer.getOverlay(var0, 0.0F);
                  var3.submitCustom(var2, RenderLayers.entitySolid(var0.skinTextures.body().texturePath()), (var2x, var3x) -> {
                     digit(var2x, var3x, var4, var8, -1.18F, -4.78F, -0.88F, 0.06F, 0.2F, 0.42F);
                     digit(var2x, var3x, var4, var8, -0.06F, -0.68F, -1.12F, 3.32F, 0.48F, 0.24F);
                  });
               } finally {
                  var2.pop();
               }
            }
         }
      }
   }

   private static void numbers(PlayerEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
      float t = time(state);
      if (!(t < 0.0F)) {
         float size = weight(t);
         float bob = 1.2F * sin(t * Math.PI / 4.0);
         int overlay = LivingEntityRenderer.getOverlay(state, 0.0F);

         for (int n = 0; n < 2; n++) {
            boolean six = n == 0;
            matrices.push();

            try {
               matrices.translate((six ? -7.0F : 7.0F) / 16.0F, (-14.0F + (six ? bob : -bob)) / 16.0F, -0.125F);
               matrices.multiply(new Quaternionf().rotateZ(six ? -0.18F : 0.18F));
               matrices.scale(size / 16.0F, size / 16.0F, size / 16.0F);
               queue.submitCustom(
                  matrices,
                  RenderLayers.entitySolid(Identifier.of("geeked", "textures/entity/wing.png")),
                  (entry, buffer) -> {
                     float[][] strokes = six
                        ? new float[][]{
                           {-2.5F, -4.0F, 2.5F, -2.5F},
                           {-2.5F, -2.5F, -1.0F, 2.5F},
                           {-1.0F, -0.75F, 2.5F, 0.75F},
                           {1.0F, 0.75F, 2.5F, 2.5F},
                           {-2.5F, 2.5F, 2.5F, 4.0F}
                        }
                        : new float[][]{{-2.5F, -4.0F, 2.5F, -2.5F}, {0.9F, -2.5F, 2.5F, -0.5F}, {0.0F, -0.5F, 1.6F, 1.8F}, {-0.9F, 1.8F, 0.7F, 4.0F}};

                     for (float[] r : strokes) {
                        box(entry, buffer, overlay, -2087825, r[0] - 0.55F, r[1] - 0.55F, 0.0F, r[2] + 0.55F, r[3] + 0.55F, 0.6F);
                        box(entry, buffer, overlay, r[1] < -1.0F ? -6866 : -18401, r[0], r[1], -0.8F, r[2], r[3], 0.0F);
                     }
                  }
               );
            } finally {
               matrices.pop();
            }
         }
      }
   }

   private static void box(Entry entry, VertexConsumer buffer, int overlay, int color, float x0, float y0, float z0, float x1, float y1, float z1) {
      for (int i = 0; i < SIDES.length; i++) {
         int corner = SIDES[i];
         buffer.vertex(entry, (corner & 1) == 0 ? x0 : x1, (corner & 2) == 0 ? y0 : y1, (corner & 4) == 0 ? z0 : z1)
            .color(color)
            .texture(0.5F, 0.5F)
            .overlay(overlay)
            .light(15728880)
            .normal(entry, 0.0F, -1.0F, 0.0F);
      }
   }

   private static void digit(Entry var0, VertexConsumer var1, int var2, int var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      for (int var10 = 0; var10 < SIDES.length; var10++) {
         int var11 = SIDES[var10];
         int var12 = var10 / 4;

         int var13 = switch (var12) {
            case 0, 2 -> -1;
            case 1, 3 -> -5197648;
            default -> -2236963;
         };
         var1.vertex(var0, (var11 & 1) == 0 ? var4 : var7, (var11 & 2) == 0 ? var5 : var8, (var11 & 4) == 0 ? var6 : var9)
            .color(var13)
            .texture(0.7109375F, 0.4921875F)
            .overlay(var3)
            .light(var2)
            .normal(var0, 0.0F, -1.0F, 0.0F);
      }
   }

   private static void upper(ModelPart var0, Quaternionf var1, float var2, float var3, float var4, float var5) {
      Vector3f var6 = new Vector3f(var0.originX, var0.originY - 12.0F, var0.originZ).rotate(var1);
      var0.originX = var6.x;
      var0.originY = 12.0F + var6.y + var2;
      var0.originZ = var6.z;
      Vector3f var7 = new Quaternionf(var1)
         .rotateZYX(var0.roll * (1.0F - var5) + var4 * var5, var0.yaw * (1.0F - var5), var0.pitch * (1.0F - var5) + var3 * var5)
         .getEulerAnglesZYX(new Vector3f());
      var0.pitch = var7.x;
      var0.yaw = var7.y;
      var0.roll = var7.z;
   }

   private static void laugh(BipedEntityModel<?> var0, float var1, float var2) {
      float var3 = var1 / 20.0F;
      if (var3 >= 1.51F) {
         var3 = 1.51F + (var3 - 1.51F) % 7.47F;
      }

      int var4 = 1;

      while (var4 < LAUGH.length - 1 && var3 > LAUGH[var4][0]) {
         var4++;
      }

      float[] var5 = LAUGH[var4 - 1];
      float[] var6 = LAUGH[var4];
      float var7 = ease((var3 - var5[0]) / (var6[0] - var5[0]));
      float var8 = var5[1] + var7 * (var6[1] - var5[1]);
      float var9 = var5[2] + var7 * (var6[2] - var5[2]);
      float var10 = var5[3] + var7 * (var6[3] - var5[3]);
      float var11 = var5[4] + var7 * (var6[4] - var5[4]);
      float var12 = var5[5] + var7 * (var6[5] - var5[5]);
      float var13 = var5[6] + var7 * (var6[6] - var5[6]);
      float var14 = var5[7] + var7 * (var6[7] - var5[7]);
      float var15 = sin(1.41 * var1) * (0.35F + 0.65F * Math.abs(var8));
      float var16 = var2 * (0.58F + 0.63F * Math.max(0.0F, var8) + 0.19F * var15);
      Quaternionf var17 = new Quaternionf().rotateZYX(var9 * var2, (-0.15F * var12 + 0.045F * sin(0.27 * var1)) * var2, (var8 + 0.051F * var15) * var2);
      upper(var0.body, var17, var16, 0.0F, 0.0F, var2);
      upper(var0.head, var17, var16, var14 + 0.095F * var15, var9 * 0.38F, var2);
      upper(
         var0.rightArm,
         var17,
         var16,
         -0.1F - 0.71F * var10 - (var8 + 0.13F) * var12 - 0.85F * var13,
         0.17F - 1.24F * var10 + 0.03F * var12 + 1.92F * var13,
         var2
      );
      upper(var0.leftArm, var17, var16, -0.1F - 0.52F * var11, -0.21F + 0.98F * var11, var2);
      var0.rightArm.originZ -= 1.05F * var10 * var2;
      var0.leftArm.originZ -= 0.89F * var11 * var2;
      var0.rightArm.yScale = 1.0F - 0.22F * var10 * var2;
      var0.leftArm.yScale = 1.0F - 0.15F * var11 * var2;
      limb(var0.rightLeg, -0.22F - 0.18F * var12, 0.24F, var2);
      limb(var0.leftLeg, 0.055F, -0.2F, var2);
      var0.rightLeg.originY += var16;
      var0.leftLeg.originY += var16;
      var0.rightLeg.yScale = (12.0F - var16) / (12.0F * (float)Math.cos(var0.rightLeg.pitch) * (float)Math.cos(var0.rightLeg.roll));
      var0.leftLeg.yScale = (12.0F - var16) / (12.0F * (float)Math.cos(var0.leftLeg.pitch) * (float)Math.cos(var0.leftLeg.roll));
   }
}
