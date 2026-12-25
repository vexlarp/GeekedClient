package org.geek.geeked.client.inspect;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.geek.geeked.client.GeekedConfig;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The karambit and the butterfly knife in first person. The key poses place the point the knife turns about: the
 * karambit's ring, or the hand on the butterfly knife's safe handle. The arm is worked out from that.
 */
final class KnifeView extends Motion<KnifeView.Pose> {
   private static final float ARM = .78F, REACH = 31;
   private static final int YAW = 4, PITCH = 5, SPIN = 6, BANK = 7, LOOSE = 8, BLADE = 9, FREE = 10;
   private static final float GRAVITY = 9810;
   // When each knife leaves the hand and when it is caught, in frames.
   private static final float[] KARAMBIT_FLIGHT = {141, 151}, BUTTERFLY_FLIGHT = {133, 142};
   // Frames, 30 a second: time, x, y, depth, yaw, pitch, spin, bank, open hand, blade, other handle. The cuts are in ticks.
   static final KnifeView KARAMBIT = new KnifeView(false, new float[][]{
      // A dip to gather it, then lift it and open the hand.
      {0, 500, 236, 300, 30, -6, 52, 0, 0},
      {5, 504, 244, 298, 34, -9, 42, 0, 0},
      {11, 463, 224, 318, 2, 8, 72, 0, .45F},
      // Two turns about the hand, each one falling fast and climbing slowly.
      {15, 446, 214, 330, -16, 17, 160, 0, 1},
      {20, 441, 217, 334, -22, 18, 330, 0, 1},
      {25, 440, 219, 334, -22, 18, 506, 0, 1},
      {30, 443, 217, 331, -20, 17, 664, 0, 1},
      {34, 450, 212, 320, -12, 11, 752, 0, .75F},
      {38, 454, 208, 312, -5, 5, 786, 0, .1F},
      {42, 454, 202, 306, -2, 2, 788, 0, 0},
      // Hold it up and let the light run along the bevel.
      {50, 452, 186, 284, 0, 0, 778, -8, 0},
      {62, 456, 175, 260, 4, -4, 790, -18, 0},
      {78, 451, 171, 251, 10, -8, 800, 26, 0},
      // Roll it over to show the other side.
      {90, 445, 198, 255, 3, -4, 832, 150, 0},
      {98, 443, 206, 254, -3, 0, 838, 186, 0},
      {112, 441, 202, 249, -9, 4, 844, 202, 0},
      // Open the hand again, swing it back and throw it.
      {121, 452, 226, 282, -4, 4, 816, 292, .1F},
      {127, 449, 234, 316, -12, 12, 790, 352, .85F},
      {131, 443, 229, 332, -20, 18, 700, 360, 1},
      {135, 441, 229, 336, -22, 18, 575, 360, 1},
      {138, 441, 236, 337, -22, 18, 474, 360, 1},
      {141, 441, 214, 338, -22, 18, 372, 360, 1},
      // The hand drops away, and comes back for the ring.
      {146, 442, 236, 338, -22, 18, 202, 360, 1},
      {151, 443, 222, 336, -21, 17, 32, 360, 1},
      {155, 447, 236, 329, -16, 14, -100, 360, 1},
      {159, 454, 232, 318, -9, 9, -214, 360, .85F},
      {163, 463, 226, 307, -2, 5, -286, 360, .35F},
      {168, 482, 234, 301, 14, -1, -313, 360, 0},
      {176, 499, 239, 300, 28, -6, -309, 360, 0},
      {184, 500, 236, 300, 30, -6, -308, 360, 0}
   }, new float[][]{
      {0, 500, 236, 300, 30, -6, 52, 0},
      {1.2F, 556, 206, 300, 10, -10, 20, 20},
      {2, 500, 200, 300, 6, 6, 66, 10},
      {2.8F, 400, 214, 306, -6, 14, 112, 0},
      {3.6F, 310, 236, 312, -20, 18, 150, -14},
      {4.8F, 286, 244, 314, -24, 18, 160, -18},
      {8, 400, 250, 306, 6, 4, 104, -6},
      {11, 500, 236, 300, 30, -6, 52, 0}
   }, new float[][]{
      {0, 500, 236, 300, 30, -6, 52, 0},
      {1.2F, 330, 236, 312, -10, 10, 140, 0},
      {2, 386, 216, 306, 2, 2, 112, 8},
      {2.8F, 462, 206, 300, 18, -8, 82, 18},
      {3.6F, 526, 206, 296, 32, -14, 58, 26},
      {4.8F, 540, 210, 296, 36, -15, 52, 28},
      {8, 520, 226, 298, 34, -10, 50, 12},
      {11, 500, 236, 300, 30, -6, 52, 0}
   }, new float[][]{
      {0, 500, 236, 300, 30, -6, 52, 0},
      {1.4F, 462, 140, 300, 8, 16, 118, 10},
      {2.2F, 446, 156, 304, 4, 4, 92, 20},
      {3, 424, 198, 308, 0, -12, 66, 26},
      {3.8F, 410, 222, 310, -4, -20, 48, 24},
      {5.2F, 406, 228, 310, -4, -20, 46, 20},
      {8.5F, 452, 234, 305, 14, -14, 50, 8},
      {11.5F, 500, 236, 300, 30, -6, 52, 0}
   });
   static final KnifeView BUTTERFLY = new KnifeView(true, new float[][]{
      // A dip to gather it, then flick it shut.
      {0, 500, 282, 300, 16, -8, -24, 0, 0, 0, 0},
      {5, 506, 291, 298, 19, -11, -36, 0, .1F, 0, 0},
      {10, 470, 254, 316, 3, -2, -4, 0, .7F, 4, 40},
      {14, 446, 238, 321, -2, 2, -40, 0, 1, 34, 130},
      {18, 436, 230, 320, -4, 4, -56, 0, 1, 104, 196},
      {22, 434, 227, 317, -3, 3, -40, 0, 1, 200, 182},
      {25, 437, 231, 314, -2, 2, -24, 0, 1, 180, 180},
      // Roll it once around the hand, and throw it open.
      {30, 436, 226, 312, 0, 4, 24, 0, 1, 180, 180},
      {36, 431, 215, 312, 0, 6, 196, 0, 1, 180, 180},
      {41, 432, 214, 314, 0, 4, 322, 0, 1, 158, 178},
      {45, 436, 219, 316, 0, 2, 372, 0, 1, 70, 166},
      {49, 440, 228, 314, 2, 0, 364, 0, .8F, -18, 92},
      {53, 444, 234, 308, 4, -2, 344, 0, .3F, -2, -20},
      {56, 446, 236, 304, 4, -4, 338, 0, 0, 0, 0},
      // Hold it up and let the light run along the bevel.
      {69, 446, 236, 268, 6, -6, 322, -18, 0, 0, 0},
      {85, 442, 232, 257, 12, -8, 318, 26, 0, 0, 0},
      // Roll it over to show the other side.
      {97, 414, 236, 262, 4, -4, 334, 160, 0, 0, 0},
      {104, 411, 235, 259, -2, -1, 338, 192, 0, 0, 0},
      {115, 412, 232, 256, -8, 2, 340, 202, 0, 0, 0},
      // Throw it, let it turn in the air, and catch it.
      {124, 440, 258, 300, 0, 0, 344, 330, .4F, 0, 0},
      {128, 444, 280, 324, 0, 4, 350, 360, 1, 0, 0},
      {131, 443, 272, 328, 0, 4, 376, 360, 1, 0, 0},
      {133, 442, 258, 330, 0, 4, 430, 360, 1, 0, 0},
      {137, 441, 274, 330, 0, 4, 562, 360, 1, 0, 0},
      {142, 441, 262, 328, 0, 4, 726, 360, 1, 0, 0},
      // Shut and open again in one swing.
      {147, 442, 258, 316, 0, 2, 726, 360, 1, 2, 30},
      {151, 440, 244, 318, -1, 2, 694, 360, 1, 26, 118},
      {155, 437, 232, 318, -2, 2, 668, 360, 1, 112, 194},
      {158, 436, 228, 316, -2, 2, 672, 360, 1, 196, 184},
      {161, 440, 230, 314, 0, 0, 700, 360, 1, 130, 178},
      {165, 448, 238, 312, 4, -2, 726, 360, .9F, 18, 140},
      {169, 462, 252, 308, 8, -4, 718, 360, .6F, -18, 40},
      {173, 477, 267, 304, 10, -6, 704, 360, .2F, 0, -20},
      {181, 497, 285, 300, 15, -8, 693, 360, 0, 0, 0},
      {188, 500, 282, 300, 16, -8, 696, 360, 0, 0, 0}
   }, new float[][]{
      {0, 500, 282, 300, 16, -8, -24, 0},
      {1.2F, 560, 214, 296, 10, -6, 40, 10},
      {2, 500, 214, 300, 4, -26, 0, 6},
      {2.8F, 408, 228, 306, -4, -30, -56, 0},
      {3.6F, 322, 240, 312, -10, -20, -94, -12},
      {4.8F, 304, 246, 314, -12, -14, -102, -18},
      {8, 404, 274, 306, 4, -14, -70, -4},
      {11, 500, 282, 300, 16, -8, -24, 0}
   }, new float[][]{
      {0, 500, 282, 300, 16, -8, -24, 0},
      {1.2F, 316, 258, 310, -8, -8, -100, 160},
      {2, 384, 240, 304, 0, -26, -66, 172},
      {2.8F, 462, 224, 300, 6, -30, -20, 180},
      {3.6F, 520, 222, 298, 14, -20, 14, 176},
      {4.8F, 532, 228, 298, 18, -16, 22, 170},
      {8, 524, 260, 299, 18, -14, -2, 90},
      {11, 500, 282, 300, 16, -8, -24, 0}
   }, new float[][]{
      {0, 500, 282, 300, 16, -8, -24, 0},
      {1.4F, 520, 300, 250, 20, -30, -20, 40},
      {2.2F, 470, 270, 320, 8, -56, -18, 60},
      {3, 420, 240, 420, 0, -66, -14, 70},
      {3.8F, 410, 236, 440, 0, -66, -14, 70},
      {5.2F, 416, 240, 420, 2, -60, -14, 64},
      {8.5F, 470, 270, 330, 12, -26, -20, 24},
      {11, 500, 282, 300, 16, -8, -24, 0}
   });

   /** What each resting position adds to the first one: x, y, depth, yaw, pitch, spin, bank. */
   private static final float[][] KARAMBIT_REST = {{}, {-26, 18, 0, -16, 10, 52, 0}, {-58, -44, -50, -14, 0, 14, 0}};
   private static final float[][] BUTTERFLY_REST = {{}, {-42, 0, 0, -6, -3, 24, 0}, {-55, -36, -48, -8, 4, -20, 0}};
   // The fist closes here; the edge that leaves a trail runs through these points.
   private static final Vector3f KARAMBIT_HOLD = new Vector3f(3, 54, 0), BUTTERFLY_HOLD = new Vector3f(6, 64, 0);
   private static final Vector3f[] KARAMBIT_EDGE = {new Vector3f(-22, 106, 0), new Vector3f(-46, 154, 0), new Vector3f(-93, 169, 0)};
   private static final Vector3f[] BUTTERFLY_EDGE = {new Vector3f(-17, -22, 0), new Vector3f(-22, -66, 0), new Vector3f(-6, -108, 0)};

   // The middle of the weight, seen from the point the knife turns about in the hand.
   private static final Vector3f KARAMBIT_WEIGHT = new Vector3f(-10, 78, 0), BUTTERFLY_WEIGHT = new Vector3f(-14, -39, 0);

   private final boolean butterfly;
   private final float size;

   private KnifeView(boolean butterfly, float[][] inspect, float[][]... cuts) {
      super(inspect(butterfly, inspect), java.util.Arrays.stream(cuts).map(Motion::cut).toArray(Keyframes[]::new));
      this.butterfly = butterfly;
      size = butterfly ? 1.24F : 1.22F;
   }

   /** Gives the inspect its weight. The arm gives when a throw leaves it and drops when the knife lands in it. */
   static Keyframes inspect(boolean butterfly, float[][] keys) {
      float[] flight = butterfly ? BUTTERFLY_FLIGHT : KARAMBIT_FLIGHT;
      Keyframes track = new Keyframes(keys).weighted(BANK, 30, 5.2F, .62F, new float[]{flight[0], 2, 120}, new float[]{flight[1], 2, 520},
         new float[]{flight[1], PITCH, -90});
      if (butterfly) hinges(track);
      else pendulum(track, flight);
      return track;
   }

   /** The karambit hangs from its ring: while the hand is open it speeds up on the way down and slows on the way up. */
   private static void pendulum(Keyframes track, float[] flight) {
      float dt = Keyframes.step() / 30, pull = GRAVITY / 80, swing = 0, speed = 0, end = track.sample(track.duration(), SPIN);
      for (float[] row : track.table) {
         boolean flying = row[0] >= flight[0] && row[0] < flight[1];
         if (!flying) {
            float grip = 1 + 8 * (1 - row[LOOSE]);
            speed += dt * (-pull * row[LOOSE] * (float) Math.sin(row[SPIN] * BladeView.RAD + swing) - 520 * grip * swing - 26 * grip * speed);
         }
         // In the air nothing turns it, so it keeps its speed.
         swing += dt * speed;
         row[SPIN] += swing / BladeView.RAD;
      }
      track.settle(SPIN, end);
   }

   /**
    * The blade and the other handle swing on their pins. The hand throws them, their own weight carries them, and they
    * bounce when they reach a stop, which jolts the hand.
    */
   private static void hinges(Keyframes track) {
      float dt = Keyframes.step() / 30, jolt = 0, joltSpeed = 0;
      float[] angle = new float[2], speed = new float[2], since = {1, 1};
      float[][] table = track.table;
      for (int n = 1; n < table.length; n++) {
         float[] row = table[n], next = table[Math.min(n + 1, table.length - 1)], before = table[n - 1];
         float loose = row[LOOSE], hold = 1 + 5 * (1 - loose);
         float wrist = (next[SPIN] - 2 * row[SPIN] + before[SPIN]) / (dt * dt), carried = row[SPIN];
         for (int j = 0; j < 2; j++) {
            // Just after a strike the hand gives, so that it can rebound.
            float give = Math.min(1, .12F + 7 * since[j]);
            float target = give < 1 ? Math.clamp(row[BLADE + j], 0, 180) : row[BLADE + j], pace = (next[BLADE + j] - before[BLADE + j]) / (2 * dt);
            carried += angle[j];
            float weight = GRAVITY / 60 * (float) Math.sin(carried * BladeView.RAD) * (j == 0 ? 1 : -.6F) / BladeView.RAD;
            speed[j] += dt * (give * (1700 * hold * (target - angle[j]) + 34 * hold * (.9F * pace - speed[j]))
               + loose * (weight - Math.clamp(.35F * wrist, -9000, 9000)));
            angle[j] += dt * speed[j];
            since[j] += dt;
            float stop = Math.clamp(angle[j], 0, 180);
            if (stop != angle[j]) {
               joltSpeed += .07F * speed[j];
               if (Math.abs(speed[j]) > 150) since[j] = 0;
               speed[j] *= -.42F;
               angle[j] = stop;
            }
         }
         joltSpeed += dt * (-3600 * jolt - 34 * joltSpeed);
         jolt += dt * joltSpeed;
         row[BLADE] = angle[0];
         row[FREE] = angle[1];
         before[SPIN] += n > 1 ? jolt : 0;
      }
      track.settle(BLADE, 0);
      track.settle(FREE, 0);
   }

   /** {@code axis} points straight through the plane the knife spins in, away from the hand; {@code away} is how far it is from the hand. */
   record Pose(Vector3f at, Quaternionf turn, Vector3f axis, float loose, Vector3f away, float blade, float free, float rest) {}

   @Override
   Pose pose(Keyframes track, float t, float rest) {
      float[] v = new float[11];
      for (int k = 1; k < track.columns(); k++) v[k] = track.sample(t, k);
      float[] more = (butterfly ? BUTTERFLY_REST : KARAMBIT_REST)[Math.clamp(GeekedConfig.karambitPose, 0, 2)];
      for (int k = 0; k < more.length; k++) v[k + 1] += more[k] * rest;
      Vector3f away = new Vector3f();
      if (v[LOOSE] > 0) {
         // The hand circles ahead of the spin to keep it going.
         float pace = (track.sample(t + .5F, SPIN) - track.sample(t - .5F, SPIN)) / 36, drive = 4.5F * v[LOOSE] * Math.clamp(pace, -1, 1);
         float ahead = (v[SPIN] + (butterfly ? 180 : 0)) * BladeView.RAD;
         v[1] -= drive * (float) Math.cos(ahead);
         v[2] -= drive * (float) Math.sin(ahead);
      }
      Quaternionf plane = plane(v[YAW], v[PITCH]), turn = turned(v[YAW], v[PITCH], v[SPIN], v[BANK]);
      Vector3f at = new Vector3f(v[1], v[2], v[3]), weight = butterfly ? BUTTERFLY_WEIGHT : KARAMBIT_WEIGHT;
      float[] flight = butterfly ? BUTTERFLY_FLIGHT : KARAMBIT_FLIGHT;
      if (track == inspect && t > flight[0] && t < flight[1]) {
         // In the air the knife turns about its own weight, which follows a true arc from hand to hand.
         float along = (t - flight[0]) / (flight[1] - flight[0]), seconds = (flight[1] - flight[0]) / 30;
         float height = .5F * GRAVITY * size * seconds * seconds * along * (1 - along);
         away = weight(track, flight[0], weight).lerp(weight(track, flight[1], weight), along).sub(0, height, 0)
            .sub(new Vector3f(weight).mul(size).rotate(turn)).sub(BladeView.point(at.x, at.y, at.z));
      } else if (!butterfly && v[LOOSE] > 0) {
         // The ring is wider than what it hangs on, and is thrown outwards.
         away = new Vector3f(weight).rotate(turn).normalize(4 * v[LOOSE]);
      }
      return new Pose(at, turn, new Vector3f(0, 0, 1).rotate(plane), v[LOOSE], away, v[BLADE] * BladeView.RAD, v[FREE] * BladeView.RAD, rest);
   }

   private static Quaternionf plane(float yaw, float pitch) {
      return new Quaternionf().rotateY(yaw * BladeView.RAD).rotateX(pitch * BladeView.RAD);
   }

   private static Quaternionf turned(float yaw, float pitch, float spin, float bank) {
      return plane(yaw, pitch).rotateZ(spin * BladeView.RAD).rotateY(bank * BladeView.RAD);
   }

   /** Where the middle of the knife's weight is while the hand still has it. */
   private Vector3f weight(Keyframes track, float t, Vector3f weight) {
      return new Vector3f(weight).mul(size).rotate(turned(track.sample(t, YAW), track.sample(t, PITCH), track.sample(t, SPIN), track.sample(t, BANK)))
         .add(BladeView.point(track.sample(t, 1), track.sample(t, 2), track.sample(t, 3)));
   }

   @Override
   Pose blend(Pose a, Pose b, float amount) {
      return new Pose(new Vector3f(a.at).lerp(b.at, amount), new Quaternionf(a.turn).slerp(b.turn, amount),
         new Vector3f(a.axis).lerp(b.axis, amount).normalize(), mix(a.loose, b.loose, amount), new Vector3f(a.away).lerp(b.away, amount),
         mix(a.blade, b.blade, amount), mix(a.free, b.free, amount), mix(a.rest, b.rest, amount));
   }

   private static float mix(float a, float b, float amount) {
      return a + (b - a) * amount;
   }

   void render(ClientPlayerEntity player, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, ItemStack stack,
               float age, float frame, float equip, boolean offHand) {
      float since = since(player, age, offHand);
      Pose pose = at(frame, since);
      // At rest the knife breathes with the player.
      int side = player.getMainArm() == Arm.RIGHT != offHand ? 1 : -1;
      float rest = pose.rest, breath = (float) Math.sin(age * .092F) * rest;
      Quaternionf turn = new Quaternionf().rotateZ((1.15F * breath + side * Sway.roll()) * BladeView.RAD).mul(pose.turn)
         .rotateY(2.5F * (float) Math.sin(age * .067F) * rest * BladeView.RAD);
      float y = pose.at.y + 2.3F * breath + Sway.y();
      if (!Float.isFinite(frame)) y += 32 * equip * rest;

      Vector3f origin = BladeView.place(matrices, side, pose.at.x + side * Sway.x(), y, pose.at.z);
      if (!player.isInvisible()) arm(player, matrices, queue, light, side, origin, pose, turn);
      if (side < 0) matrices.scale(-1, 1, 1);
      if (!Float.isFinite(frame)) {
         Vector3f[] edge = butterfly ? BUTTERFLY_EDGE : KARAMBIT_EDGE;
         trail(matrices, queue, since, SculptedModel.shine(stack), .62F, (then, k) -> new Vector3f(edge[k]).sub(pivot()).mul(size)
            .rotate(then.turn).add(BladeView.point(then.at.x, then.at.y, then.at.z)).sub(origin));
      }
      matrices.translate(pose.away.x, pose.away.y, pose.away.z);
      matrices.multiply(turn);
      matrices.scale(size, size, size);
      matrices.translate(-pivot().x, -pivot().y, 0);
      BladeModels.submit(matrices, queue, stack, light, 0, pose.blade, pose.free, age, true);
      matrices.pop();
   }

   private Vector3f pivot() {
      return butterfly ? BUTTERFLY_HOLD : new Vector3f();
   }

   private void arm(ClientPlayerEntity player, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int side,
                    Vector3f origin, Pose pose, Quaternionf turn) {
      Vector3f up = new Vector3f(0, -1, 0).rotate(turn), open = new Vector3f(-.3F, -.8F, .5F);
      Vector3f hand, back, front = new Vector3f(up).lerp(open, pose.loose);
      if (butterfly) {
         // While the handles fly, the held one lies across the front of the open hand.
         hand = new Vector3f(9, 7, 25).mul(pose.loose);
         back = Arms.back(new Vector3f(origin).add(hand), up, pose.loose);
      } else {
         // Closed around the grip, or with the ring hooked over the front corner of the hand.
         back = Arms.back(new Vector3f(origin).add(new Vector3f(KARAMBIT_HOLD).mul(size).rotate(turn)), up, pose.loose)
            .lerp(new Vector3f(pose.axis).negate(), .6F * pose.loose).normalize();
         Vector3f corner = new Vector3f(open).sub(new Vector3f(back).mul(open.dot(back))).normalize(1.7F * 290 / 16 * ARM);
         hand = new Vector3f(KARAMBIT_HOLD).mul(size).rotate(turn).lerp(new Vector3f(back).mul(REACH - 3).sub(corner), pose.loose);
      }
      Arms.draw(player, matrices, queue, light, side, side, hand, back, front, ARM, REACH);
   }
}
