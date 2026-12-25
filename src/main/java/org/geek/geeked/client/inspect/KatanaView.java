package org.geek.geeked.client.inspect;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.geek.geeked.client.GeekedConfig;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The katana in first person. The key poses place the grip; the arm is worked out from them, so the handle always runs
 * straight through the middle of the closed hand.
 */
final class KatanaView {
   // Slightly larger than life, and stouter, so that it holds its own beside a blocky arm.
   private static final float LENGTH = 1.2F, WIDTH = 1.45F, ARM = .84F;
   // Where the fist closes: along the handle, and back from the end of the hand.
   private static final float HOLD = -8, REACH = 33;
   private static final float[] EDGE = {-130, -270, -352};
   private static final Vector3f OTHER_SHOULDER = new Vector3f(-330, 400, 40);

   // Frames, 30 a second: time, x, y, depth, angle, pitch, bank, loose grip, other hand, other hand's place on the blade.
   private static final Keyframes INSPECT = new Keyframes(new float[][]{
      // Raise it to the salute.
      {0, 496, 294, 390, -26, -19, 20, 0, 0, -230},
      {8, 482, 302, 392, -18, -13, 14, 0, 0, -230},
      {18, 418, 314, 402, -2, -6, 2, 0, 0, -230},
      // Turn the blade slowly: flat, edge, then the far side.
      {25, 404, 317, 404, 4, -4, 0, 0, 0, -230},
      {40, 406, 314, 401, 2, -5, 66, 0, 0, -230},
      {48, 414, 306, 396, -6, -6, 108, 0, 0, -230},
      // Lay it across the view, edge up, on the other palm.
      {58, 464, 260, 366, -52, -2, 164, 0, 0, -215},
      {66, 497, 230, 342, -82, 2, 179, 0, .6F, -205},
      // Slide the palm out to the tip.
      {72, 502, 226, 336, -86, 3, 181, 0, 1, -205},
      {92, 498, 222, 322, -84, -3, 170, 0, 1, -290},
      {102, 496, 224, 324, -83, -4, 186, 0, 1, -300},
      {107, 494, 226, 330, -84, -4, 186, 0, 1, -300},
      // Let go and wheel it once around the hand.
      {112, 487, 236, 346, -96, -10, 250, .4F, .3F, -300},
      {117, 470, 250, 372, -138, -18, 336, .9F, 0, -300},
      {122, 454, 256, 390, -208, -22, 356, 1, 0, -300},
      {127, 456, 250, 396, -290, -20, 362, 1, 0, -300},
      {131, 480, 220, 380, -344, -10, 362, .5F, 0, -300},
      // Flick it clean, and hold.
      {135, 488, 218, 380, -366, -14, 360, 0, 0, -300},
      {138, 430, 262, 392, -418, -24, 350, 0, 0, -300},
      {141, 398, 280, 392, -461, -20, 338, 0, 0, -300},
      {144, 394, 283, 392, -466, -16, 334, 0, 0, -300},
      // Back to the hip.
      {151, 398, 283, 392, -463, -16, 336, 0, 0, -300},
      {160, 452, 291, 392, -424, -18, 356, 0, 0, -300},
      {169, 492, 295, 391, -391, -19, 376, 0, 0, -300},
      {174, 496, 294, 390, -386, -19, 380, 0, 0, -300}
   }).weighted(6, 30, 5.6F, .66F);
   // Ticks: time, x, y, depth, angle, pitch, bank. Down from the right, back up from the left, then overhead.
   private static final float[][][] CUTS = {
      new float[][]{
         {0, 496, 294, 390, -26, -19, 20},
         {1.2F, 522, 214, 330, 46, -8, 14},
         {2, 484, 208, 338, 4, -38, 8},
         {2.8F, 404, 242, 350, -66, -44, 4},
         {3.6F, 336, 278, 356, -122, -28, -14},
         {4.8F, 318, 286, 356, -136, -20, -20},
         {8, 394, 298, 376, -94, -24, -2},
         {10.5F, 474, 297, 388, -40, -21, 16},
         {12.5F, 496, 294, 390, -26, -19, 20}
      },
      new float[][]{
         {0, 496, 294, 390, -26, -19, 20},
         {1.2F, 324, 282, 344, -130, -12, 160},
         {2, 372, 260, 350, -88, -40, 176},
         {2.8F, 458, 228, 350, -14, -46, 182},
         {3.6F, 528, 218, 346, 48, -32, 180},
         {4.8F, 546, 224, 344, 62, -26, 176},
         {8, 532, 262, 368, 24, -28, 124},
         {10.5F, 504, 288, 387, -14, -22, 50},
         {12.5F, 496, 294, 390, -26, -19, 20}
      },
      new float[][]{
         {0, 496, 294, 390, -26, -19, 20},
         {1.4F, 436, 196, 330, 8, 34, 70},
         {2.2F, 416, 206, 352, 2, -6, 74},
         {3, 398, 262, 372, -8, -48, 70},
         {3.8F, 390, 306, 372, -14, -66, 64},
         {5.2F, 392, 312, 368, -15, -62, 62},
         {8.5F, 440, 305, 382, -18, -44, 46},
         {11, 484, 297, 389, -23, -24, 28},
         {13, 496, 294, 390, -26, -19, 20}
      }
   };

   private static final int X = 1, Y = 2, Z = 3, ANGLE = 4, PITCH = 5, BANK = 6, LOOSE = 7, SUPPORT = 8, SLIDE = 9;
   static final Motion<Pose> MOTION = new Motion<>(INSPECT, java.util.Arrays.stream(CUTS).map(Motion::cut).toArray(Keyframes[]::new)) {
      @Override Pose pose(Keyframes track, float t, float rest) { return Pose.of(track, t, rest); }
      @Override Pose blend(Pose from, Pose to, float amount) { return from.towards(to, amount); }
   };

   private KatanaView() {
   }

   /** Everything that has to move smoothly when one motion interrupts another. */
   record Pose(Vector3f at, Quaternionf turn, float loose, float support, Vector3f palm, float rest) {
      static Pose of(Keyframes track, float t, float rest) {
         boolean both = track == INSPECT;
         Vector3f at = new Vector3f(track.sample(t, X), track.sample(t, Y), track.sample(t, Z));
         float angle = track.sample(t, ANGLE), pitch = track.sample(t, PITCH);
         if (GeekedConfig.karambitPose == 1) {
            at.x -= 42 * rest;
            angle += 16 * rest;
            pitch -= 7 * rest;
         } else if (GeekedConfig.karambitPose == 2) {
            at.sub(55 * rest, 42 * rest, 64 * rest);
            angle -= 34 * rest;
            pitch += 8 * rest;
         }
         Quaternionf turn = rotation(angle, pitch, track.sample(t, BANK));
         float slide = both ? track.sample(t, SLIDE) : 0;
         return new Pose(at, turn, both ? track.sample(t, LOOSE) : 0, both ? track.sample(t, SUPPORT) : 0,
            new Vector3f(0, (slide - HOLD) * LENGTH, 0).rotate(turn).add(BladeView.point(at.x, at.y, at.z)), rest);
      }

      Pose towards(Pose other, float amount) {
         return new Pose(new Vector3f(at).lerp(other.at, amount), new Quaternionf(turn).slerp(other.turn, amount),
            // An interrupted hand lets go where it was, rather than being swept along by the blade.
            loose + (other.loose - loose) * amount, support + (other.support - support) * amount,
            support > other.support ? palm : other.palm, rest + (other.rest - rest) * amount);
      }
   }

   private static Quaternionf rotation(float angle, float pitch, float bank) {
      return new Quaternionf().rotateZ(angle * BladeView.RAD).rotateX(pitch * BladeView.RAD).rotateY(bank * BladeView.RAD);
   }

   static void render(ClientPlayerEntity player, MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                      ItemStack stack, float age, float frame, float equip, boolean offHand) {
      float since = MOTION.since(player, age, offHand);
      Pose pose = MOTION.at(frame, since);
      // Resting on the hip, the blade breathes with the player.
      int side = player.getMainArm() == Arm.RIGHT != offHand ? 1 : -1;
      float rest = pose.rest, breath = (float) Math.sin(age * .092F) * rest;
      Quaternionf turn = new Quaternionf().rotateZ((1.15F * breath + side * Sway.roll()) * BladeView.RAD).mul(pose.turn)
         .rotateY(2.5F * (float) Math.sin(age * .067F) * rest * BladeView.RAD);
      float y = pose.at.y + 2.3F * breath + Sway.y();
      if (!Float.isFinite(frame)) y += 32 * equip * rest;

      Vector3f grip = BladeView.place(matrices, side, pose.at.x + side * Sway.x(), y, pose.at.z);
      Vector3f tip = new Vector3f(0, -1, 0).rotate(turn);
      if (!player.isInvisible()) {
         Arms.draw(player, matrices, queue, light, side, side, new Vector3f(), Arms.back(grip, tip, pose.loose),
            new Vector3f(tip).lerp(new Vector3f(-.3F, -.8F, .5F), pose.loose), ARM, REACH);
         if (pose.support > .001F) {
            // The other hand comes up from below and carries the back of the blade on its palm.
            Vector3f palm = new Vector3f(pose.palm).sub(grip), other = new Vector3f(OTHER_SHOULDER).sub(pose.palm).normalize();
            Vector3f down = new Vector3f(other).cross(-1, 0, 0).normalize();
            if (down.y < 0) down.negate();
            float thick = player.getSkin().model() == PlayerSkinType.SLIM ? 1.5F : 2;
            palm.add(down.mul(thick * 290 / 16 * ARM + 9)).add(new Vector3f(other).mul(6 + 420 * (1 - pose.support)));
            Arms.draw(player, matrices, queue, light, -side, side, palm, other, new Vector3f(-1, 0, 0), ARM, REACH);
         }
      }
      if (side < 0) matrices.scale(-1, 1, 1);
      if (!Float.isFinite(frame)) {
         MOTION.trail(matrices, queue, since, SculptedModel.shine(stack), 1, (then, k) ->
            new Vector3f(-5 * WIDTH, (EDGE[k] - HOLD) * LENGTH, 0).rotate(then.turn).add(BladeView.point(then.at.x, then.at.y, then.at.z)).sub(grip));
      }
      matrices.multiply(turn);
      matrices.scale(WIDTH, LENGTH, WIDTH);
      matrices.translate(0, -HOLD, 0);
      BladeModels.submit(matrices, queue, stack, light, 0, 0, 0, age, true);
      matrices.pop();
   }
}
