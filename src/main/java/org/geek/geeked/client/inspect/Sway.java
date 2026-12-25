package org.geek.geeked.client.inspect;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/** The weight of a held weapon: it trails behind a turning view, floats in a fall and drops on landing. */
final class Sway {
   private static final float STIFF = (float) Math.pow(2 * Math.PI * 3.1, 2), DRAG = (float) (2 * .5 * 2 * Math.PI * 3.1);
   private static final int X = 0, Y = 1, ROLL = 2;
   private static final float[] value = new float[3], speed = new float[3];
   private static ClientPlayerEntity owner;
   private static float last, yaw, pitch;
   private static double falling;

   private Sway() {
   }

   static float x() { return value[X]; }
   static float y() { return value[Y]; }
   /** Degrees, clockwise. */
   static float roll() { return value[ROLL]; }

   static void advance(ClientPlayerEntity player, float age) {
      float delta = age - (float) Math.floor(age), seconds = (age - last) / 20;
      float yawNow = player.getYaw(delta), pitchNow = player.getPitch(delta);
      if (player != owner || seconds > .25F || seconds < 0) {
         owner = player;
         java.util.Arrays.fill(value, 0);
         java.util.Arrays.fill(speed, 0);
      } else if (seconds > 0) {
         float across = MathHelper.wrapDegrees(yawNow - yaw) / seconds, down = (pitchNow - pitch) / seconds;
         double fall = player.isOnGround() ? 0 : player.getVelocity().y;
         if (falling < -.3 && fall == 0) speed[Y] += 210 * (float) Math.min(1.2, -falling);
         falling = fall;
         float[] target = {
            Math.clamp(-.038F * across, -17, 17),
            Math.clamp(-.034F * down, -12, 12) + Math.clamp((float) fall * 20, -14, 9),
            Math.clamp(-.017F * across, -7, 7)
         };
         int steps = 1 + (int) (seconds / .004F);
         float dt = seconds / steps;
         for (int k = 0; k < steps; k++) {
            for (int i = 0; i < value.length; i++) {
               speed[i] += dt * (STIFF * (target[i] - value[i]) - DRAG * speed[i]);
               value[i] += dt * speed[i];
            }
         }
      }
      last = age;
      yaw = yawNow;
      pitch = pitchNow;
   }
}
