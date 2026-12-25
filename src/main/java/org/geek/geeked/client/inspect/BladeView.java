package org.geek.geeked.client.inspect;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.geek.geeked.client.GeekedConfig;
import org.joml.Vector3f;

public final class BladeView {
   static final float RAD = (float) (Math.PI / 180.0);
   private static final float FOCAL = 180.0F / (float)Math.tan(0.61086524F);
   private static int weapon = -1;

   private static Motion<?> motion(int weapon) {
      return switch (weapon) {
         case 1 -> KatanaView.MOTION;
         case 2 -> KnifeView.BUTTERFLY;
         default -> KnifeView.KARAMBIT;
      };
   }

   static float duration(int weapon) {
      return motion(weapon).inspect.duration();
   }

   private BladeView() {
   }

   static void tick(ClientPlayerEntity player) {
      Motion<?> motion = motion(GeekedConfig.inspectWeapon);
      if (weapon != GeekedConfig.inspectWeapon) {
         weapon = GeekedConfig.inspectWeapon;
         motion.reset();
      }
      if (player != null && GeekedConfig.inspectAnimations) {
         // Read the hotbar's swords early, one slot a tick, so that none is missing when it is drawn.
         BladeModels.model().prepare(player.getInventory().getStack(player.age % 9));
      }
      SculptedModel.tick();
      motion.tick(player);
   }

   /** A point on a 640 by 360 screen, at the given depth, as the right hand sees it. */
   static Vector3f point(float x, float y, float z) {
      Window window = MinecraftClient.getInstance().getWindow();
      float aspect = (float)window.getFramebufferWidth() / Math.max(1, window.getFramebufferHeight());
      float inset = Math.min(1.0F, aspect / 1.74F);
      float depth = z / Math.max(0.7F, inset);
      return new Vector3f((x - 320.0F) * inset * depth / FOCAL, (y - 180.0F) * depth / FOCAL, depth);
   }

   static Vector3f place(MatrixStack matrices, int side, float x, float y, float z) {
      Vector3f at = point(x, y, z);
      matrices.push();
      matrices.scale(0.003125F, -0.003125F, -0.003125F);
      matrices.translate(side * at.x, at.y, at.z);
      return at;
   }

   public static void render(ClientPlayerEntity player, MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                             ItemStack stack, float age, float frame, float equip, boolean offHand) {
      InspectAnimations.playSounds(frame);
      Sway.advance(player, age);
      switch (GeekedConfig.inspectWeapon) {
         case 1 -> KatanaView.render(player, matrices, queue, light, stack, age, frame, equip, offHand);
         case 2 -> KnifeView.BUTTERFLY.render(player, matrices, queue, light, stack, age, frame, equip, offHand);
         default -> KnifeView.KARAMBIT.render(player, matrices, queue, light, stack, age, frame, equip, offHand);
      }
   }
}
