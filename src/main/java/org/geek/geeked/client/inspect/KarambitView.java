package org.geek.geeked.client.inspect;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPart.Cuboid;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Direction;
import org.geek.geeked.client.GeekedConfig;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class KarambitView {
   private static final float RAD = (float) (Math.PI / 180.0);
   static final Keyframes INSPECT = new Keyframes(
      new float[][]{
         {0.0F, 399.0F, 250.0F, 262.0F, -82.0F, 1.0F, 180.0F, 39.0F, 13.0F, 1.0F},
         {3.0F, 393.0F, 249.0F, 269.0F, -79.0F, 6.0F, 177.0F, 42.0F, 17.0F, 1.0F},
         {5.0F, 391.0F, 245.0F, 289.0F, -56.0F, 30.0F, 142.0F, 45.0F, 28.0F, 0.82F},
         {6.0F, 392.0F, 238.0F, 301.0F, -25.0F, 38.0F, 124.0F, 45.0F, 36.0F, 0.52F},
         {7.0F, 396.0F, 229.0F, 310.0F, 7.0F, 43.0F, 105.0F, 41.0F, 38.0F, 0.24F},
         {8.0F, 397.0F, 215.0F, 318.0F, 30.0F, 46.0F, 87.0F, 36.0F, 34.0F, 0.08F},
         {9.0F, 398.0F, 207.0F, 321.0F, 49.0F, 49.0F, 59.0F, 31.0F, 25.0F, 0.0F},
         {10.0F, 403.0F, 189.0F, 315.0F, 93.0F, 63.0F, 48.0F, 26.0F, 13.0F, 0.0F},
         {11.0F, 406.0F, 180.0F, 309.0F, 154.0F, 48.0F, 40.0F, 23.0F, 3.0F, 0.0F},
         {12.0F, 412.0F, 177.0F, 298.0F, 187.0F, 29.0F, 21.0F, 21.0F, -6.0F, 0.0F},
         {13.0F, 418.0F, 172.0F, 295.0F, 202.0F, 15.0F, 8.0F, 24.0F, -11.0F, 0.0F},
         {14.0F, 421.0F, 173.0F, 300.0F, 214.0F, 11.0F, -4.0F, 28.0F, -8.0F, 0.0F},
         {15.0F, 417.0F, 179.0F, 310.0F, 240.0F, 14.0F, -10.0F, 34.0F, 2.0F, 0.0F},
         {16.0F, 405.0F, 188.0F, 327.0F, 298.0F, 32.0F, -12.0F, 38.0F, 13.0F, 0.0F},
         {17.0F, 390.0F, 196.0F, 340.0F, 354.0F, 45.0F, -17.0F, 39.0F, 23.0F, 0.0F},
         {18.0F, 379.0F, 203.0F, 339.0F, 382.0F, 49.0F, -21.0F, 35.0F, 29.0F, 0.0F},
         {19.0F, 377.0F, 205.0F, 331.0F, 419.0F, 52.0F, -23.0F, 31.0F, 31.0F, 0.0F},
         {20.0F, 384.0F, 199.0F, 324.0F, 488.0F, 59.0F, -16.0F, 29.0F, 24.0F, 0.0F},
         {21.0F, 396.0F, 184.0F, 317.0F, 537.0F, 44.0F, -8.0F, 26.0F, 15.0F, 0.0F},
         {22.0F, 407.0F, 162.0F, 309.0F, 553.0F, 32.0F, 6.0F, 24.0F, 1.0F, 0.0F},
         {23.0F, 417.0F, 155.0F, 292.0F, 566.0F, 16.0F, 17.0F, 22.0F, -12.0F, 0.0F},
         {24.0F, 426.0F, 158.0F, 285.0F, 585.0F, 12.0F, 16.0F, 20.0F, -18.0F, 0.0F},
         {25.0F, 434.0F, 164.0F, 307.0F, 645.0F, 16.0F, 15.0F, 23.0F, -12.0F, 0.0F},
         {26.0F, 437.0F, 173.0F, 321.0F, 694.0F, 27.0F, 10.0F, 26.0F, 3.0F, 0.0F},
         {27.0F, 433.0F, 188.0F, 329.0F, 729.0F, 33.0F, 1.0F, 29.0F, 18.0F, 0.0F},
         {28.0F, 427.0F, 202.0F, 320.0F, 758.0F, 33.0F, -11.0F, 33.0F, 24.0F, 0.0F},
         {29.0F, 419.0F, 213.0F, 324.0F, 783.0F, 33.0F, -22.0F, 36.0F, 29.0F, 0.0F},
         {30.0F, 409.0F, 219.0F, 326.0F, 816.0F, 37.0F, -38.0F, 34.0F, 25.0F, 0.0F},
         {31.0F, 403.0F, 207.0F, 312.0F, 857.0F, 43.0F, -31.0F, 31.0F, 17.0F, 0.0F},
         {32.0F, 404.0F, 190.0F, 314.0F, 892.0F, 36.0F, -20.0F, 26.0F, 4.0F, 0.0F},
         {33.0F, 410.0F, 172.0F, 292.0F, 913.0F, 21.0F, -8.0F, 21.0F, -7.0F, 0.0F},
         {34.0F, 417.0F, 151.0F, 275.0F, 934.0F, 12.0F, 4.0F, 17.0F, -17.0F, 0.0F},
         {35.0F, 421.0F, 137.0F, 264.0F, 954.0F, 8.0F, 7.0F, 15.0F, -21.0F, 0.0F},
         {36.0F, 424.0F, 127.0F, 263.0F, 975.0F, 6.0F, 6.0F, 14.0F, -19.0F, 0.0F},
         {37.0F, 426.0F, 122.0F, 265.0F, 997.0F, 7.0F, 6.0F, 13.0F, -11.0F, 0.0F},
         {38.0F, 428.0F, 121.0F, 268.0F, 1024.0F, 8.0F, 8.0F, 14.0F, -5.0F, 0.0F},
         {39.0F, 429.0F, 123.0F, 271.0F, 1052.0F, 10.0F, 9.0F, 15.0F, 2.0F, 0.0F},
         {40.0F, 429.0F, 128.0F, 272.0F, 1076.0F, 13.0F, 8.0F, 16.0F, 7.0F, 0.0F},
         {41.0F, 428.0F, 134.0F, 269.0F, 1093.0F, 14.0F, 7.0F, 18.0F, 12.0F, 0.0F},
         {42.0F, 425.0F, 141.0F, 265.0F, 1104.0F, 13.0F, 5.0F, 20.0F, 15.0F, 0.0F},
         {44.0F, 420.0F, 152.0F, 259.0F, 1111.0F, 10.0F, 3.0F, 22.0F, 18.0F, 0.0F},
         {48.0F, 423.0F, 142.0F, 252.0F, 1105.0F, 7.0F, 9.0F, 24.0F, 16.0F, 0.0F},
         {55.0F, 426.0F, 122.0F, 246.0F, 1101.0F, 5.0F, 14.0F, 26.0F, 11.0F, 0.0F},
         {64.0F, 426.0F, 115.0F, 242.0F, 1099.0F, 4.0F, 8.0F, 25.0F, 7.0F, 0.0F},
         {80.0F, 423.0F, 112.0F, 239.0F, 1102.0F, 3.0F, -4.0F, 24.0F, -4.0F, 0.0F},
         {96.0F, 420.0F, 115.0F, 238.0F, 1105.0F, 2.0F, -11.0F, 23.0F, -8.0F, 0.0F},
         {109.0F, 422.0F, 117.0F, 242.0F, 1102.0F, 3.0F, -6.0F, 24.0F, -3.0F, 0.0F},
         {114.0F, 429.0F, 125.0F, 250.0F, 1102.0F, 7.0F, 6.0F, 26.0F, 10.0F, 0.0F},
         {117.0F, 441.0F, 149.0F, 270.0F, 1099.0F, 10.0F, 26.0F, 29.0F, 25.0F, 0.0F},
         {120.0F, 456.0F, 177.0F, 291.0F, 1083.0F, 21.0F, 56.0F, 33.0F, 38.0F, 0.0F},
         {122.0F, 464.0F, 183.0F, 314.0F, 1058.0F, 38.0F, 78.0F, 35.0F, 44.0F, 0.0F},
         {124.0F, 459.0F, 169.0F, 334.0F, 1010.0F, 54.0F, 91.0F, 37.0F, 42.0F, 0.0F},
         {126.0F, 442.0F, 144.0F, 343.0F, 955.0F, 41.0F, 110.0F, 39.0F, 33.0F, 0.0F},
         {127.0F, 433.0F, 139.0F, 337.0F, 917.0F, 31.0F, 130.0F, 40.0F, 26.0F, 0.0F},
         {128.0F, 425.0F, 139.0F, 329.0F, 885.0F, 22.0F, 151.0F, 41.0F, 18.0F, 0.0F},
         {129.0F, 420.0F, 132.0F, 321.0F, 859.0F, 15.0F, 164.0F, 43.0F, 9.0F, 0.0F},
         {130.0F, 416.0F, 132.0F, 326.0F, 829.0F, 12.0F, 177.0F, 46.0F, -2.0F, 0.0F},
         {131.0F, 413.0F, 136.0F, 329.0F, 781.0F, 17.0F, 188.0F, 48.0F, -12.0F, 0.0F},
         {132.0F, 412.0F, 144.0F, 322.0F, 739.0F, 25.0F, 197.0F, 50.0F, -17.0F, 0.08F},
         {133.0F, 412.0F, 158.0F, 318.0F, 707.0F, 26.0F, 201.0F, 49.0F, -14.0F, 0.2F},
         {135.0F, 412.0F, 194.0F, 305.0F, 660.0F, 26.0F, 197.0F, 46.0F, -4.0F, 0.57F},
         {138.0F, 410.0F, 230.0F, 282.0F, 633.0F, 14.0F, 186.0F, 43.0F, 11.0F, 0.9F},
         {141.0F, 399.0F, 255.0F, 262.0F, 636.0F, -2.0F, 179.0F, 38.0F, 15.0F, 1.0F},
         {144.0F, 399.0F, 250.0F, 262.0F, 638.0F, 1.0F, 180.0F, 39.0F, 13.0F, 1.0F}
      }
   );
   private static final Keyframes CUT = new Keyframes(
      new float[][]{
         {0.0F, 399.0F, 250.0F, 262.0F, -82.0F, 1.0F, 180.0F, 39.0F, 13.0F, 1.0F},
         {11.0F, 398.0F, 253.0F, 280.0F, -70.0F, 15.0F, 174.0F, 42.0F, 19.0F, 1.0F},
         {24.0F, 417.0F, 216.0F, 318.0F, -19.0F, 35.0F, 149.0F, 48.0F, 30.0F, 1.0F},
         {37.0F, 440.0F, 172.0F, 346.0F, 38.0F, 32.0F, 89.0F, 47.0F, 38.0F, 1.0F},
         {51.0F, 464.0F, 96.0F, 334.0F, 55.0F, 19.0F, 30.0F, 38.0F, 26.0F, 1.0F},
         {62.0F, 466.0F, 91.0F, 326.0F, 48.0F, 14.0F, 24.0F, 36.0F, 21.0F, 1.0F},
         {77.0F, 447.0F, 165.0F, 310.0F, 13.0F, 22.0F, 73.0F, 43.0F, 13.0F, 1.0F},
         {90.0F, 412.0F, 225.0F, 272.0F, -56.0F, 12.0F, 164.0F, 42.0F, 8.0F, 1.0F},
         {100.0F, 399.0F, 250.0F, 262.0F, -82.0F, 1.0F, 180.0F, 39.0F, 13.0F, 1.0F}
      }
   );
   private static final KarambitView.Pose[] READY = new KarambitView.Pose[]{
      new KarambitView.Pose(INSPECT.keys()[0]),
      new KarambitView.Pose(479.0F, 314.0F, 280.0F, -173.0F, 3.0F, 3.0F, 54.0F, 10.0F, 1.0F),
      new KarambitView.Pose(437.0F, 139.0F, 249.0F, 30.0F, 1.0F, -8.0F, 19.0F, -5.0F, 0.15F)
   };
   private static final ModelPart[] LIMBS = new ModelPart[8];

   private KarambitView() {
   }

   static void render(
      ClientPlayerEntity player,
      MatrixStack matrices,
      OrderedRenderCommandQueue queue,
      int light,
      ItemStack stack,
      float age,
      float frame,
      float swing,
      float equip
   ) {
      boolean inspecting = Float.isFinite(frame);
      Keyframes track = inspecting ? INSPECT : CUT;
      float t = inspecting ? Math.clamp(frame, 0.0F, track.duration()) : Math.clamp(swing, 0.0F, 1.0F) * track.duration();
      int i = track.segment(t);
      float x = track.sample(i, t, 1);
      float y = track.sample(i, t, 2);
      float z = track.sample(i, t, 3);
      float spin = track.sample(i, t, 4);
      float pitch = track.sample(i, t, 5);
      float bank = track.sample(i, t, 6);
      float slope = track.sample(i, t, 7);
      float twist = track.sample(i, t, 8);
      float grip = track.sample(i, t, 9);
      KarambitView.Pose pose = READY[GeekedConfig.karambitPose];
      float rest = inspecting ? track.rest(t, 10.0F, 12.0F) : track.rest(t, 30.0F, 29.0F);
      float[] base = track.keys()[0];
      x += rest * (pose.x - base[1]);
      y += rest * (pose.y - base[2]);
      z += rest * (pose.z - base[3]);
      pitch += rest * (pose.pitch - base[5]);
      if (inspecting && GeekedConfig.karambitPose == 2) {
         float face = 1.0F - Keyframes.ease((t - 5.0F) / 5.0F) * Keyframes.ease((135.0F - t) / 7.0F);
         spin += face * (pose.spin + (t > 128.0F ? 720 : 0) - spin);
         bank += face * (pose.bank - bank);
      } else {
         spin += rest * (pose.spin - base[4]);
         bank += rest * (pose.bank - base[6]);
      }

      slope += rest * (pose.slope - base[7]);
      twist += rest * (pose.twist - base[8]);
      grip += rest * (pose.grip - grip);
      float breath = (float)Math.sin(age * 0.092F) * rest;
      y += 2.3F * breath;
      spin += 1.15F * breath;
      bank += 2.5F * (float)Math.sin(age * 0.067F) * rest;
      if (!inspecting) {
         y += 32.0F * equip;
      }

      int side = player.getMainArm() == Arm.RIGHT ? 1 : -1;
      BladeView.place(matrices, side, x, y, z);
      Quaternionf blade = new Quaternionf()
         .rotateZ(spin * (float) (Math.PI / 180.0))
         .rotateX(pitch * (float) (Math.PI / 180.0))
         .rotateY(bank * (float) (Math.PI / 180.0));
      Vector3f anchor = new Vector3f(4.0F, 49.0F, 0.0F).rotate(blade);
      anchor.sub(29.0F * (float)Math.sin(slope * (float) (Math.PI / 180.0)), 29.0F * (float)Math.cos(slope * (float) (Math.PI / 180.0)), -9.0F);
      anchor.lerp(new Vector3f(23.0F, -13.0F, 44.0F), 1.0F - grip);
      if (!player.isInvisible()) {
         matrices.push();
         matrices.translate(side * anchor.x, anchor.y, anchor.z);
         arm(player, matrices, queue, light, side, side * slope, twist);
         matrices.pop();
      }

      if (side < 0) {
         matrices.scale(-1.0F, 1.0F, 1.0F);
      }

      matrices.multiply(blade);
      BladeModels.KARAMBIT
         .submit(matrices, queue, BladeFinish.of(stack), spin * (float) (Math.PI / 180.0), bank * (float) (Math.PI / 180.0), age, stack.hasGlint());
      matrices.pop();
   }

   static void arm(ClientPlayerEntity player, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int side, float slope, float twist) {
      SkinTextures skin = player.getSkin();
      boolean slim = skin.model() == PlayerSkinType.SLIM;
      boolean right = side > 0;
      boolean sleeve = player.isModelPartVisible(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
      int index = (right ? 4 : 0) | (slim ? 2 : 0) | (sleeve ? 1 : 0);
      if (LIMBS[index] == null) {
         int w = slim ? 3 : 4;
         Cuboid bare = part(right ? 40 : 32, right ? 16 : 48, w, 0.0F);
         Cuboid cloth = part(right ? 40 : 48, right ? 32 : 48, w, 0.25F);
         Cuboid upper = extension(right ? 40 : 32, right ? 16 : 48, w, 0.0F);
         Cuboid upperCloth = extension(right ? 40 : 48, right ? 32 : 48, w, 0.25F);
         LIMBS[index] = new ModelPart(sleeve ? List.of(bare, upper, cloth, upperCloth) : List.of(bare, upper), Map.of());
      }

      matrices.multiply(
         new Quaternionf()
            .rotateZ(-slope * (float) (Math.PI / 180.0))
            .rotateX(-0.15F)
            .rotateY(side * twist * (float) (Math.PI / 180.0))
            .rotateX((float) Math.PI)
      );
      matrices.scale(290.0F, 330.0F, 290.0F);
      queue.submitModelPart(LIMBS[index], matrices, RenderLayers.entityCutout(skin.body().texturePath()), light, OverlayTexture.DEFAULT_UV, null);
   }

   private static Cuboid extension(int u, int v, int width, float dilation) {
      return new Cuboid(
         u,
         v,
         -0.5F * width,
         -17.5F,
         -2.0F,
         width,
         1.0F,
         4.0F,
         dilation,
         4.5F - dilation,
         dilation,
         false,
         64.0F,
         64.0F,
         EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
      );
   }

   private static Cuboid part(int u, int v, int width, float dilation) {
      return new Cuboid(
         u, v, -0.5F * width, -12.0F, -2.0F, width, 12.0F, 4.0F, dilation, dilation, dilation, false, 64.0F, 64.0F, EnumSet.allOf(Direction.class)
      );
   }

   private record Pose(float x, float y, float z, float spin, float pitch, float bank, float slope, float twist, float grip) {
      Pose(float[] key) {
         this(key[1], key[2], key[3], key[4], key[5], key[6], key[7], key[8], key[9]);
      }
   }
}
