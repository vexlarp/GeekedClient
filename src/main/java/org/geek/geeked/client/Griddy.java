package org.geek.geeked.client;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Map;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.math.Direction;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class Griddy {
   static final int TICKS = 609;
   // Eight pairs of steps per phrase. The audio repeats after four 6.10 s phrases.
   private static final float STRIDE = 15.25F;
   private static final float DEG = (float)(Math.PI / 180);
   private static final float TAU = (float)(2 * Math.PI);

   // Sixteen evenly spaced poses per stride, in degrees. The left foot lifts first.
   // The elbows trail the shoulders on the backswing, then scoop in towards the belt.
   private static final float[] THIGH = {-19,-29,-52,-68,-72,-61,-39,-24,-23,-20,-14,-9,-5,-7,-13,-18};
   private static final float[] KNEE  = { 32, 44, 64, 77, 78, 64, 40, 31, 33, 34, 31,25,18,18, 26, 33};
   private static final float[] SWING = {-23,-17, -8,  8, 24, 37, 46, 51, 53, 47, 35,23, 8,-9,-21,-25};
   private static final float[] OPEN  = { -9, -5,  4, 12, 21, 33, 44, 49, 47, 36, 24,14, 6,-2, -8,-11};
   private static final float[] ELBOW = {-41,-36,-28,-18,-12,-10, -9, -8, -9,-11,-13,-16,-21,-30,-38,-43};

   private Griddy() {}

   // Cyclic Catmull-Rom interpolation keeps velocity continuous through the loop.
   private static float curve(float[] keys, float phase) {
      float f = phase * 16;
      int i = (int)Math.floor(f);
      float u = f - i;
      float a = keys[(i - 1) & 15], b = keys[i & 15], c = keys[(i + 1) & 15], d = keys[(i + 2) & 15];
      return DEG * (b + .5F * u * (c - a + u * (2*a - 5*b + 4*c - d + u * (3*(b-c) + d-a))));
   }

   private static float smooth(float x) {
      x = Math.clamp(x, 0, 1);
      return x * x * (3 - 2*x);
   }

   private static float window(float t, float in, float up, float down, float out) {
      return smooth((t-in)/(up-in)) * smooth((out-t)/(out-down));
   }

   private static float sin(float x) { return (float)Math.sin(x); }
   private static float cos(float x) { return (float)Math.cos(x); }

   // Find the lowest boot corner after the knee bend so the weight-bearing foot lands on the ground.
   private static float reach(float phase, float weight) {
      float thigh = curve(THIGH, phase) * weight;
      float shin = thigh + curve(KNEE, phase) * weight;
      return 6 * (cos(thigh) + cos(shin)) + 2 * Math.abs(sin(shin));
   }

   static void move(MatrixStack matrices, float ticks, float weight) {
      float phase = ticks / STRIDE;
      float step = phase * TAU;
      float reach = Math.max(reach(phase, weight), reach(phase + .5F, weight));
      float jump = Math.max(0, sin(2 * step - 1.26F));
      float sway = .094F * sin(step - .38F) + .032F * sin(step / 2);
      float turn = .19F + .15F * sin(step - .65F) + .14F * cos(step / 4);
      float rise = reach - 12 + 1.42F * jump * jump * weight;
      matrices.translate(sway * weight, rise * .9375F / 16, -.044F * cos(step) * weight);
      matrices.multiply(new Quaternionf().rotationY(-turn * weight));
   }

   static void pose(BipedEntityModel<?> model, float ticks, float weight) {
      float phase = ticks / STRIDE;
      float step = phase * TAU;
      float t = (ticks % (8 * STRIDE)) / 20;
      float glasses = goggles(ticks);
      float shrug = window(t, 2.44F, 2.68F, 2.82F, 3.07F);
      float dip = .5F + .5F * sin(step * .5F - .25F);
      float lean = (.045F + .20F * dip - .08F * cos(step) + .15F * shrug) * (1 - glasses);
      float twist = .18F * sin(step + .85F) + .12F * sin(step / 2);
      float roll = -.097F * sin(step - .23F) + .043F * cos(step / 2);
      Quaternionf torso = new Quaternionf().rotateZYX(roll * weight, twist * weight, lean * weight);
      upper(model.body, torso, 0, 0, 0, weight);
      upper(model.head, torso, .12F * sin(step / 2 + .75F) - .07F * cos(2 * step) - .055F * glasses,
         (-.55F * twist - .21F * sin(step / 4)) * (1 - .9F * glasses), -.35F * roll, weight);
      arm(model, torso, phase, -1, glasses, shrug, weight);
      arm(model, torso, phase, 1, glasses, shrug, weight);
      leg(model, phase, 1, weight);
      leg(model, phase + .5F, -1, weight);
   }

   private static void upper(ModelPart part, Quaternionf torso, float pitch, float yaw, float roll, float w) {
      Vector3f p = new Vector3f(part.originX, part.originY - 12, part.originZ).rotate(torso);
      part.setOrigin(p.x, 12 + p.y, p.z);
      new Quaternionf(torso).rotateZYX(mix(part.roll, roll, w), mix(part.yaw, yaw, w), mix(part.pitch, pitch, w))
         .getEulerAnglesZYX(p);
      part.setAngles(p.x, p.y, p.z);
   }

   private static float mix(float from, float to, float w) { return from + (to - from) * w; }

   private static void arm(BipedEntityModel<?> model, Quaternionf torso, float phase, int side,
                           float glasses, float shrug, float w) {
      boolean left = side > 0;
      ModelPart arm = left ? model.leftArm : model.rightArm;
      float offset = phase + side * .028F;
      float swing = curve(SWING, offset) * .79F;
      float spread = curve(OPEN, offset) * 1.18F;
      float bend = curve(ELBOW, offset);
      float inward = .29F * smooth((.32F - spread) / .45F);
      float variation = .12F * sin(TAU * phase / 4) * side;
      float pitch = mix(mix(swing + variation, .31F, shrug), -1.12F, glasses);
      float roll = mix(mix(-spread, -1.06F, shrug), -.38F, glasses);
      float yaw = mix(mix(inward, -.36F, shrug), .12F, glasses);
      float curl = mix(mix(bend, -1.02F, shrug), -1.55F, glasses);
      upper(arm, torso, pitch, side * yaw, side * roll, w);
      LimbBend elbow = new LimbBend(4, curl * w);
      elbow.attach(arm);
      if (model instanceof PlayerEntityModel skin) elbow.attach(left ? skin.leftSleeve : skin.rightSleeve);
   }

   private static float goggles(float ticks) {
      return window((ticks % (8 * STRIDE)) / 20, 3.00F, 3.32F, 3.74F, 4.00F);
   }

   // Pixel fingers curl round each eye. Sample the palm of the current skin, one texel per face.
   private static final ModelPart RIGHT = fingers(-1);
   private static final ModelPart LEFT = fingers(1);

   private static ModelPart fingers(int side) {
      var pieces = new ArrayList<ModelPart.Cuboid>();
      int u = side > 0 ? 36 : 44;
      int v = side > 0 ? 60 : 28;
      float[][] boxes = {
         // Centre relative to the wrist, width, height, depth.
         {-1.65F, -.40F, 3.92F, 1.04F, 1.22F},
         {-3.20F,-2.16F,  .82F, 2.48F, 1.08F},
         {-1.65F,-3.82F, 3.92F,  .85F, 1.16F},
         {  .00F,-2.92F,  .97F, 4.88F, 1.22F},
         { 1.05F,-2.15F,  .90F, 5.84F, 1.16F},
         { 2.03F,-1.47F,  .78F, 4.53F, 1.06F},
         { 1.08F, -.06F, 2.64F, 1.30F, 1.02F}
      };
      for (float[] b : boxes) {
         pieces.add(new ModelPart.Cuboid(u, v, side * b[0] - .5F, b[1] - .5F, -1.0F, 1, 1, 1,
            (b[2] - 1) / 2, (b[3] - 1) / 2, (b[4] - 1) / 2, false, 64, 64, EnumSet.allOf(Direction.class)));
      }
      return new ModelPart(pieces, Map.of());
   }

   static void hands(float ticks, PlayerEntityRenderState state, PlayerEntityModel model,
                     MatrixStack matrices, OrderedRenderCommandQueue queue, int light) {
      float size = smooth((goggles(ticks) - .55F) / .45F);
      if (size <= 0) return;
      var layer = RenderLayers.entitySolid(state.skinTextures.body().texturePath());
      int overlay = LivingEntityRenderer.getOverlay(state, 0);
      for (int side = -1; side <= 1; side += 2) {
         ModelPart arm = side > 0 ? model.leftArm : model.rightArm;
         LimbBend elbow = ((LimbBend.Joint)(Object)arm).geeked$joint();
         if (elbow == null) continue;
         Vector3f wrist = new Vector3f(side, 10 - elbow.pivot(), 0).rotateX(elbow.radians());
         wrist.y += elbow.pivot();
         wrist.rotateX(arm.pitch).rotateY(arm.yaw).rotateZ(arm.roll);
         matrices.push();
         matrices.translate((arm.originX + wrist.x) / 16, (arm.originY + wrist.y) / 16, (arm.originZ + wrist.z) / 16);
         matrices.multiply(new Quaternionf().rotateZYX(model.body.roll, model.body.yaw, model.body.pitch));
         matrices.scale(size, size, size);
         queue.submitModelPart(side > 0 ? LEFT : RIGHT, matrices, layer, light, overlay, null);
         matrices.pop();
      }
   }

   private static void leg(BipedEntityModel<?> model, float phase, int side, float w) {
      ModelPart leg = side > 0 ? model.leftLeg : model.rightLeg;
      float lift = Math.max(0, sin(phase * TAU));
      leg.pitch = mix(leg.pitch, curve(THIGH, phase), w);
      leg.yaw = mix(leg.yaw, -side * (.075F + .22F * lift), w);
      leg.roll = mix(leg.roll, -side * (.044F - .088F * lift), w);
      LimbBend knee = new LimbBend(6, curve(KNEE, phase) * w);
      knee.attach(leg);
      if (model instanceof PlayerEntityModel skin) knee.attach(side > 0 ? skin.leftPants : skin.rightPants);
   }
}
