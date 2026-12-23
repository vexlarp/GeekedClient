package org.geek.geeked.client;

import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.SkinTextures;
import org.joml.Matrix3x2f;

public final class GeekedCharacter {
   private static final float[] LIGHT = normalize(-0.35F, -0.65F, 0.68F);
   private static Supplier<SkinTextures> supplier;
   private static SkinTextures lastTextures;
   private static Identifier texture;
   private static boolean slim;

   private GeekedCharacter() {
   }

   private static void refresh() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (supplier == null) {
         supplier = client.getSkinProvider().supplySkinTextures(client.getGameProfile(), false);
      }

      SkinTextures current = supplier.get();
      if (current != lastTextures) {
         lastTextures = current;
         texture = findTexture(current);
         slim = findSlim(current);
      }
   }

   private static Identifier findTexture(SkinTextures textures) {
      try {
         RecordComponent[] components = SkinTextures.class.getRecordComponents();
         Method accessor = components[0].getAccessor();
         accessor.setAccessible(true);
         Object body = accessor.invoke(textures);
         if (body instanceof Identifier id) {
            return id;
         }

         for (Method method : body.getClass().getMethods()) {
            if (method.getParameterCount() == 0 && method.getReturnType() == Identifier.class) {
               method.setAccessible(true);
               Identifier id = (Identifier)method.invoke(body);
               if (id != null && id.getPath().endsWith(".png")) {
                  return id;
               }
            }
         }
      } catch (Exception var9) {
      }

      return null;
   }

   private static boolean findSlim(SkinTextures textures) {
      try {
         for (RecordComponent component : SkinTextures.class.getRecordComponents()) {
            if (component.getType().isEnum()) {
               Method accessor = component.getAccessor();
               accessor.setAccessible(true);
               return String.valueOf(accessor.invoke(textures)).equalsIgnoreCase("slim");
            }
         }
      } catch (Exception var6) {
      }

      return false;
   }

   public static boolean available() {
      refresh();
      return texture != null;
   }

   private static float[] normalize(float x, float y, float z) {
      float l = (float)Math.sqrt(x * x + y * y + z * z);
      return new float[]{x / l, y / l, z / l};
   }

   private static float[] rotX(float a) {
      float c = (float)Math.cos(a);
      float s = (float)Math.sin(a);
      return new float[]{1.0F, 0.0F, 0.0F, 0.0F, c, -s, 0.0F, s, c};
   }

   private static float[] rotY(float a) {
      float c = (float)Math.cos(a);
      float s = (float)Math.sin(a);
      return new float[]{c, 0.0F, s, 0.0F, 1.0F, 0.0F, -s, 0.0F, c};
   }

   private static float[] mul(float[] a, float[] b) {
      float[] r = new float[9];

      for (int i = 0; i < 3; i++) {
         for (int j = 0; j < 3; j++) {
            r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
         }
      }

      return r;
   }

   private static float[] apply(float[] m, float x, float y, float z) {
      return new float[]{m[0] * x + m[1] * y + m[2] * z, m[3] * x + m[4] * y + m[5] * z, m[6] * x + m[7] * y + m[8] * z};
   }

   private static GeekedCharacter.Part box(
      int group, int u, int v, int w, int h, int d, float x, float y, float z, float inflate, float px, float py, boolean overlay
   ) {
      return new GeekedCharacter.Part(
         group, u, v, w, h, d, x - inflate, y - inflate, z - inflate, w + inflate * 2.0F, h + inflate * 2.0F, d + inflate * 2.0F, px, py, overlay
      );
   }

   private static List<GeekedCharacter.Part> parts(boolean slimArms) {
      int aw = slimArms ? 3 : 4;
      float rightPivot = -4.0F - aw / 2.0F;
      float leftPivot = 4.0F + aw / 2.0F;
      List<GeekedCharacter.Part> list = new ArrayList<>();
      list.add(box(0, 0, 0, 8, 8, 8, -4.0F, -8.0F, -4.0F, 0.0F, 0.0F, 0.0F, false));
      list.add(box(1, 16, 16, 8, 12, 4, -4.0F, 0.0F, -2.0F, 0.0F, 0.0F, 0.0F, false));
      list.add(box(2, 40, 16, aw, 12, 4, -4 - aw, 0.0F, -2.0F, 0.0F, rightPivot, 2.0F, false));
      list.add(box(3, 32, 48, aw, 12, 4, 4.0F, 0.0F, -2.0F, 0.0F, leftPivot, 2.0F, false));
      list.add(box(4, 0, 16, 4, 12, 4, -4.0F, 12.0F, -2.0F, 0.0F, -2.0F, 12.0F, false));
      list.add(box(5, 16, 48, 4, 12, 4, 0.0F, 12.0F, -2.0F, 0.0F, 2.0F, 12.0F, false));
      list.add(box(0, 32, 0, 8, 8, 8, -4.0F, -8.0F, -4.0F, 0.5F, 0.0F, 0.0F, true));
      list.add(box(1, 16, 32, 8, 12, 4, -4.0F, 0.0F, -2.0F, 0.25F, 0.0F, 0.0F, true));
      list.add(box(2, 40, 32, aw, 12, 4, -4 - aw, 0.0F, -2.0F, 0.25F, rightPivot, 2.0F, true));
      list.add(box(3, 48, 48, aw, 12, 4, 4.0F, 0.0F, -2.0F, 0.25F, leftPivot, 2.0F, true));
      list.add(box(4, 0, 32, 4, 12, 4, -4.0F, 12.0F, -2.0F, 0.25F, -2.0F, 12.0F, true));
      list.add(box(5, 0, 48, 4, 12, 4, 0.0F, 12.0F, -2.0F, 0.25F, 2.0F, 12.0F, true));
      return list;
   }

   public static void draw(
      DrawContext context,
      float anchorX,
      float anchorY,
      float unit,
      float yaw,
      float lean,
      float phase,
      float swingAmount,
      float headYaw,
      float headPitch,
      float alpha
   ) {
      if (available()) {
         float[] global = mul(rotX(-0.2F), mul(rotY(yaw), rotX(lean)));
         float swing = (float)Math.sin(phase) * swingAmount;
         float[] feet = new float[]{0.0F, 24.0F, 0.0F};
         int alphaBits = Math.max(0, Math.min(255, Math.round(alpha * 255.0F))) << 24;
         List<GeekedCharacter.Face> faces = new ArrayList<>();

         for (GeekedCharacter.Part part : parts(slim)) {
            float[] local = switch (part.group()) {
               case 0 -> mul(rotY(headYaw), rotX(headPitch));
               default -> rotX(0.0F);
               case 2 -> rotX(-swing * 0.9F);
               case 3 -> rotX(swing * 0.9F);
               case 4 -> rotX(swing);
               case 5 -> rotX(-swing);
            };
            float[] m = mul(global, local);
            float[] off = apply(global, part.px() - feet[0], part.py() - feet[1], -feet[2]);
            float bias = part.overlay() ? 0.02F : 0.0F;
            float bx = part.bx();
            float by = part.by();
            float bz = part.bz();
            float sx = part.sx();
            float sy = part.sy();
            float sz = part.sz();
            int u0 = part.u();
            int v0 = part.v();
            int w = part.w();
            int h = part.h();
            int d = part.d();
            addFace(
               faces,
               m,
               off,
               part,
               bias,
               alphaBits,
               unit,
               anchorX,
               anchorY,
               bx,
               by,
               bz + sz,
               1.0F,
               0.0F,
               0.0F,
               sx,
               0.0F,
               1.0F,
               0.0F,
               sy,
               0.0F,
               0.0F,
               1.0F,
               u0 + d,
               v0 + d,
               w,
               h
            );
            addFace(
               faces,
               m,
               off,
               part,
               bias,
               alphaBits,
               unit,
               anchorX,
               anchorY,
               bx + sx,
               by,
               bz,
               -1.0F,
               0.0F,
               0.0F,
               sx,
               0.0F,
               1.0F,
               0.0F,
               sy,
               0.0F,
               0.0F,
               -1.0F,
               u0 + d + w + d,
               v0 + d,
               w,
               h
            );
            addFace(
               faces,
               m,
               off,
               part,
               bias,
               alphaBits,
               unit,
               anchorX,
               anchorY,
               bx + sx,
               by,
               bz + sz,
               0.0F,
               0.0F,
               -1.0F,
               sz,
               0.0F,
               1.0F,
               0.0F,
               sy,
               1.0F,
               0.0F,
               0.0F,
               u0 + d + w,
               v0 + d,
               d,
               h
            );
            addFace(
               faces,
               m,
               off,
               part,
               bias,
               alphaBits,
               unit,
               anchorX,
               anchorY,
               bx,
               by,
               bz,
               0.0F,
               0.0F,
               1.0F,
               sz,
               0.0F,
               1.0F,
               0.0F,
               sy,
               -1.0F,
               0.0F,
               0.0F,
               u0,
               v0 + d,
               d,
               h
            );
            addFace(
               faces,
               m,
               off,
               part,
               bias,
               alphaBits,
               unit,
               anchorX,
               anchorY,
               bx,
               by,
               bz,
               1.0F,
               0.0F,
               0.0F,
               sx,
               0.0F,
               0.0F,
               1.0F,
               sz,
               0.0F,
               -1.0F,
               0.0F,
               u0 + d,
               v0,
               w,
               d
            );
            addFace(
               faces,
               m,
               off,
               part,
               bias,
               alphaBits,
               unit,
               anchorX,
               anchorY,
               bx,
               by + sy,
               bz + sz,
               1.0F,
               0.0F,
               0.0F,
               sx,
               0.0F,
               0.0F,
               -1.0F,
               sz,
               0.0F,
               1.0F,
               0.0F,
               u0 + d + w,
               v0,
               w,
               d
            );
         }

         faces.sort(Comparator.comparingDouble(GeekedCharacter.Face::depth));

         for (GeekedCharacter.Face face : faces) {
            context.getMatrices().pushMatrix();
            context.getMatrices().mul(face.matrix());
            context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, 0, 0, face.u(), face.v(), face.w(), face.h(), face.w(), face.h(), 64, 64, face.tint());
            context.getMatrices().popMatrix();
         }
      }
   }

   private static void addFace(
      List<GeekedCharacter.Face> faces,
      float[] m,
      float[] off,
      GeekedCharacter.Part part,
      float bias,
      int alphaBits,
      float unit,
      float anchorX,
      float anchorY,
      float ox,
      float oy,
      float oz,
      float ax,
      float ay,
      float az,
      float extentA,
      float bx,
      float by,
      float bz,
      float extentB,
      float nx,
      float ny,
      float nz,
      int u,
      int v,
      int tw,
      int th
   ) {
      float[] normal = apply(m, nx, ny, nz);
      if (!(normal[2] <= 0.001F)) {
         float px = part.px();
         float py = part.py();
         float[] origin = apply(m, ox - px, oy - py, oz);
         float[] axisA = apply(m, ax, ay, az);
         float[] axisB = apply(m, bx, by, bz);
         float qx = origin[0] + off[0];
         float qy = origin[1] + off[1];
         float qz = origin[2] + off[2];
         float depth = qz + (axisA[2] * extentA + axisB[2] * extentB) * 0.5F + bias;
         float scaleA = extentA / tw * unit;
         float scaleB = extentB / th * unit;
         Matrix3x2f matrix = new Matrix3x2f(
            axisA[0] * scaleA, axisA[1] * scaleA, axisB[0] * scaleB, axisB[1] * scaleB, anchorX + qx * unit, anchorY + qy * unit
         );
         float lit = Math.max(0.0F, normal[0] * LIGHT[0] + normal[1] * LIGHT[1] + normal[2] * LIGHT[2]);
         int shade = Math.round(255.0F * (0.52F + 0.48F * lit));
         int tint = alphaBits | shade << 16 | shade << 8 | shade;
         faces.add(new GeekedCharacter.Face(depth, matrix, u, v, tw, th, tint));
      }
   }

   private record Face(float depth, Matrix3x2f matrix, int u, int v, int w, int h, int tint) {
   }

   private record Part(
      int group, int u, int v, int w, int h, int d, float bx, float by, float bz, float sx, float sy, float sz, float px, float py, boolean overlay
   ) {
   }
}
