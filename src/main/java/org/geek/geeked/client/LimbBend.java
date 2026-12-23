package org.geek.geeked.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Vector3f;

/** A hinge in local model pixels, shared by a limb and its clothing. */
public record LimbBend(float pivot, float radians) {
   public interface Joint {
      void geeked$bend(LimbBend bend);
      LimbBend geeked$joint();
   }

   public void attach(ModelPart part) {
      ((Joint)(Object)part).geeked$bend(this);
   }

   // The top half is already transformed by ModelPart. Rotate attached items with the lower half.
   public void apply(MatrixStack matrices) {
      matrices.translate(0, pivot / 16, 0);
      matrices.multiply(new org.joml.Quaternionf().rotationX(radians));
      matrices.translate(0, -pivot / 16, 0);
   }

   public void draw(ModelPart.Cuboid cube, MatrixStack.Entry entry, VertexConsumer out, int light, int overlay, int color) {
      float c = (float)Math.cos(radians);
      float s = (float)Math.sin(radians);
      // Both halves share the same bevel. Limit its thickness at tight elbow angles.
      float half = (float)Math.cos(radians * 0.5);
      float radius = Math.min(1.34F, 1 / half);
      float seamY = -(float)Math.sin(radians * 0.5) * radius;
      float seamZ = half * radius;
      Vector3f normal = new Vector3f();
      for (ModelPart.Quad face : cube.sides) {
         ModelPart.Vertex[] corners = face.vertices();
         float lo = Math.min(corners[0].y(), corners[2].y());
         float hi = Math.max(corners[0].y(), corners[2].y());
         for (int section = 0; section < 2; section++) {
            boolean lower = section == 1;
            if (lower ? hi <= pivot : lo > pivot) continue;
            normal.set(face.direction());
            if (lower) normal.rotateX(radians);

            for (int i = 0; i < 4; i++) {
               ModelPart.Vertex v = corners[i];
               float y = v.y(), z = v.z(), u = v.u(), texV = v.v();
               if (lower != (y > pivot)) {
                  // Split each vertical edge at the same texel, including mirrored skins.
                  ModelPart.Vertex other = corners[(i + 1) & 3];
                  if (other.y() == y) other = corners[(i + 3) & 3];
                  float f = (pivot - y) / (other.y() - y);
                  u += f * (other.u() - u);
                  texV += f * (other.v() - texV);
                  y = pivot + seamY * z;
                  z *= seamZ;
               } else if (lower) {
                  float dy = y - pivot;
                  y = pivot + c * dy - s * z;
                  z = s * dy + c * z;
               }
               out.vertex(entry, v.worldX(), y / 16, z / 16)
                  .color(color).texture(u, texV).overlay(overlay).light(light)
                  .normal(entry, normal.x, normal.y, normal.z);
            }
         }
      }
   }
}
