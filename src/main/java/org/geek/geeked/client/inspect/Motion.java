package org.geek.geeked.client.inspect;

import java.util.function.BiFunction;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import org.joml.Vector3f;

/**
 * What a weapon is doing: resting, being inspected, or cutting. Whatever interrupts it starts from wherever the blade
 * is at that moment, so quick clicks flow into each other and nothing jumps.
 */
abstract class Motion<P> {
   private static final float TRAIL_TICKS = 1.7F;
   private static final int TRAIL = 24;
   private static final float MEETS = 2.3F, DRAG = 1.3F;
   private static float struck = -1;

   final Keyframes inspect;
   final Keyframes[] cuts;
   private ClientPlayerEntity owner;
   private boolean offHand, inspecting, bitten;
   private int cut = -1, slot;
   private float start, last;
   private P from;

   Motion(Keyframes inspect, Keyframes... cuts) {
      this.inspect = inspect;
      this.cuts = cuts;
   }

   /** A cut is quick, but still runs on past its end. */
   static Keyframes cut(float[][] keys) {
      return new Keyframes(keys).weighted(6, 20, 9, .6F);
   }

   static void struck(float age) {
      struck = age;
   }

   /** A blade that meets something drags for a moment before it comes free. */
   private float bite(float since) {
      if (!bitten || !(since > MEETS)) return since;
      return since < MEETS + DRAG ? MEETS + .25F * (since - MEETS) : since - .75F * DRAG;
   }

   /** The pose at a moment of a track. {@code rest} is 1 where it meets the resting pose. */
   abstract P pose(Keyframes track, float t, float rest);

   abstract P blend(P from, P to, float amount);

   void reset() {
      owner = null;
   }

   /** Ticks since the last swing or interruption, for the hand it happened in. */
   float since(ClientPlayerEntity player, float age, boolean offHand) {
      return player == owner && this.offHand == offHand ? age - start : Float.NaN;
   }

   private boolean cutting(float since) {
      return from != null && cut >= 0 && bite(since) < cuts[cut].duration();
   }

   void tick(ClientPlayerEntity player) {
      if (player != owner) {
         owner = player;
         from = null;
         offHand = inspecting = false;
      }
      if (player == null) return;
      float frame = InspectAnimations.frame(player, 0), since = player.age - start;
      boolean stopped = inspecting && !Float.isFinite(frame);
      int held = player.getInventory().getSelectedSlot();
      if (player.handSwinging && player.handSwingTicks == 0) {
         // A swing starts the next cut.
         boolean off = player.preferredHand == Hand.OFF_HAND, same = from != null && off == offHand;
         if (BladeModels.replaces(player.getStackInHand(player.preferredHand))) {
            P now = at(off ? Float.NaN : stopped ? last + 1.5F : frame, same ? since : Float.NaN);
            cut = same && cut >= 0 && since < 22 ? (cut + 1) % cuts.length : 0;
            offHand = off;
            begin(now, player.age);
            bitten = Math.abs(player.age - struck) <= 1;
         } else if (same) {
            from = null;
         }
         inspecting = false;
      } else if (stopped && last < inspect.duration() - 2) {
         settle(at(last + 1.5F, Float.NaN), player.age);
      } else {
         if (cutting(since) && !offHand && held != slot) settle(at(Float.NaN, since), player.age);
         inspecting = Float.isFinite(frame);
         if (inspecting) last = frame;
      }
      slot = held;
   }

   /** Something cut the motion short: ease back to rest instead of jumping there. */
   private void settle(P now, float age) {
      cut = -1;
      offHand = inspecting = false;
      begin(now, age);
   }

   private void begin(P now, float age) {
      from = now;
      start = age;
      bitten = false;
   }


   P at(float frame, float since) {
      if (Float.isFinite(frame)) {
         float t = Math.clamp(frame, 0, inspect.duration());
         return pose(inspect, t, inspect.rest(t, 12, 16));
      }
      P still = pose(inspect, 0, 1);
      if (from == null || !Float.isFinite(since)) return still;
      if (cut < 0) return blend(from, still, Keyframes.ease(since / 7));
      Keyframes track = cuts[cut];
      float t = Math.max(0, bite(since));
      if (t >= track.duration()) return still;
      return blend(from, pose(track, t, track.rest(t, 1.5F, 4)), Keyframes.ease(t / 1.3F));
   }

   /** A faint arc of light behind the edge while it is moving fast. {@code edge} gives three points, the last one the tip. */
   void trail(MatrixStack matrices, OrderedRenderCommandQueue queue, float since, int colour, float size, BiFunction<P, Integer, Vector3f> edge) {
      if (!cutting(since)) return;
      float[] glow = {0, .4F, 1};
      Vector3f[][] points = new Vector3f[TRAIL + 1][glow.length];
      float[] alpha = new float[TRAIL + 1];
      float step = TRAIL_TICKS / TRAIL, first = cuts[cut].first();
      boolean seen = false;
      for (int n = 0; n <= TRAIL; n++) {
         P then = at(Float.NaN, Math.max(first, since - n * step));
         for (int k = 0; k < glow.length; k++) points[n][k] = edge.apply(then, k);
         if (n == 0) continue;
         float speed = points[n][2].distance(points[n - 1][2]) / step / size;
         alpha[n] = Math.clamp((speed - 90) / 260, 0, 1) * (1 - (float) n / TRAIL);
         seen |= alpha[n] > .01F;
      }
      alpha[0] = alpha[1];
      if (!seen) return;
      queue.getBatchingQueue(1).submitCustom(matrices, RenderLayers.lightning(), (entry, out) -> {
         for (int n = 0; n < TRAIL; n++) {
            for (int k = 0; k + 1 < glow.length; k++) {
               // Both ways round, so that it shows whichever way the cut goes.
               for (int c : new int[]{0, 1, 3, 2, 2, 3, 1, 0}) {
                  int row = n + (c >> 1), column = k + (c & 1);
                  Vector3f at = points[row][column];
                  int opacity = Math.round(alpha[row] * glow[column] * .5F * 255);
                  out.vertex(entry, at.x, at.y, at.z).color(opacity << 24 | colour);
               }
            }
         }
      });
   }
}
