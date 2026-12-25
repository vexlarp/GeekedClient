package org.geek.geeked.client.wings;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.MenuConfig;
import org.geek.geeked.client.StaticMesh;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

final class WingMesh {
   private static final VertexFormat FORMAT = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION).add("Color", VertexFormatElement.COLOR).add("UV0", VertexFormatElement.UV0).build();
   private static final Identifier SHADER = Identifier.of("geeked", "core/wings");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(RenderPipelines.TRANSFORMS_PROJECTION_FOG_LIGHTING_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/wings")).withVertexShader(SHADER).withFragmentShader(SHADER)
         .withSampler("Sampler1").withSampler("Sampler2").withVertexFormat(FORMAT, VertexFormat.DrawMode.TRIANGLES).build());
   private static final RenderSetup LOOK = RenderSetup.builder(PIPELINE).useLightmap().useOverlay().expectedBufferSize(256).build();
   /** Only says when to draw: nothing is ever written to it. */
   static final RenderLayer LAYER = RenderLayer.of("geeked_wings", LOOK);
   private static final StaticMesh MESH;
   private static final double[][] FEATHERS;
   /** Mesh density per feather. */
   private static final int RINGS = 8;
   private static final int SIDES = 8;

   private static double smooth(double var0) {
      var0 = Math.clamp(var0, 0.0, 1.0);
      return var0 * var0 * (3.0 - 2.0 * var0);
   }

   private static float sin(double var0) {
      return (float)Math.sin(var0);
   }

   static void draw(Entry entry, int light, int overlay, double flap, boolean flat, float vertical, float speed, float size) {
      float calm = flat ? 0.54F : 1.0F;
      float steady = calm * (1.0F - 0.84F * Math.abs(vertical));
      float back = (1-GeekedConfig.wingSpread)*.96f + 0.14F + (0.22F + 0.226F * sin(flap)) * calm + 0.18F * speed;
      float lift = 0.018F + 0.104F * sin(flap + 0.58) * steady + 0.217F * vertical;
      float tipBack = (0.08F + 0.16F * sin(flap - 0.98)) * calm + 0.12F * speed;
      float tipLift = 0.073F * sin(flap - 0.53) * steady + 0.064F * vertical;
      light = LightmapTextureManager.applyEmission(light, LightmapTextureManager.getSkyLightCoordinates(light) * 11 / 15);
      int rgb = MenuConfig.wingRgb;
      // The shader reads the bend from the row that a position never uses.
      Matrix4f place = new Matrix4f(entry.getPositionMatrix()).m03(back).m13(lift).m23(tipBack).m33(tipLift);
      MESH.draw(PIPELINE, LOOK, new Vector4f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, size),
         new Vector3f(light & 0xffff, light >>> 16, (overlay & 15) + (overlay >>> 16 & 15) * 16), place);
   }

   static {
      FEATHERS = new double[][]{
         {7.0, -5.0, 17.0, -5.5, 23.0, -15.0, 1.85, 0.25, 0.35, 0.0},
         {7.0, -4.0, 19.0, -3.0, 25.0, -10.6, 1.94, 0.06, 0.36, 0.0},
         {6.0, -3.0, 19.0, -0.4, 25.2, -5.7, 2.05, -0.1, 0.35, 0.0},
         {6.0, -2.0, 17.0, 1.5, 24.0, -1.3, 2.04, -0.26, 0.32, 0.0},
         {5.0, -2.0, 15.0, 4.6, 22.0, 3.1, 2.12, -0.34, 0.36, 0.0},
         {4.0, -1.0, 11.0, 6.4, 19.1, 7.3, 2.15, -0.41, 0.42, 0.0},
         {3.0, 0.0, 8.4, 8.5, 15.8, 10.4, 2.1, -0.48, 0.58, 0.0},
         {3.0, 0.0, 5.5, 9.6, 12.1, 13.1, 2.0, -0.5, 0.71, 0.0},
         {2.0, 0.0, 3.0, 9.0, 8.3, 14.4, 1.8, -0.4, 0.72, 0.0},
         {1.0, 0.0, 1.0, 8.0, 4.6, 13.4, 1.55, -0.19, 0.67, 0.0},
         {3.0, -1.0, 7.4, -9.6, 17.0, -8.9, 2.07, 1.02, 0.8, 1.0},
         {4.0, -2.0, 9.0, -6.6, 18.1, -5.5, 1.82, 1.01, 0.76, 1.0},
         {4.0, -2.0, 10.0, -4.0, 18.6, -1.9, 1.78, 0.91, 0.69, 1.0},
         {3.0, -1.0, 10.0, -1.9, 17.4, 1.5, 1.76, 0.85, 0.62, 1.0},
         {2.0, 0.0, 9.0, 0.4, 15.5, 4.9, 1.72, 0.79, 0.53, 1.0},
         {2.0, 0.0, 7.0, 2.3, 13.0, 7.6, 1.72, 0.72, 0.46, 1.0},
         {1.0, 0.0, 5.0, 3.1, 9.8, 9.5, 1.57, 0.68, 0.41, 1.0},
         {1.0, 0.0, 3.0, 4.1, 6.6, 10.3, 1.52, 0.66, 0.42, 1.0},
         {0.0, 0.0, 1.5, 5.0, 3.9, 9.6, 1.29, 0.63, 0.42, 1.0},
         {-0.78, 1.9, 4.0, -7.4, 11.1, -7.2, 1.86, 1.86, 1.1, 2.0},
         {-0.55, 1.0, 5.0, -4.1, 11.7, -4.3, 1.61, 1.83, 0.94, 2.0},
         {-0.4, 1.0, 5.0, -2.5, 11.55, -1.35, 1.54, 1.77, 0.89, 2.0},
         {-0.3, 0.8, 5.0, -1.0, 11.0, 1.54, 1.5, 1.72, 0.82, 2.0},
         {-0.2, 1.0, 4.0, 0.9, 9.3, 4.2, 1.45, 1.66, 0.74, 2.0},
         {0.0, 0.4, 3.0, 2.0, 7.0, 6.25, 1.41, 1.61, 0.68, 2.0},
         {0.0, 0.2, 1.6, 3.0, 4.3, 7.0, 1.38, 1.58, 0.6, 2.0}
      };
      int count = FEATHERS.length * (RINGS + 1) * SIDES;
      float[] X = new float[count], Y = new float[count], Z = new float[count], WEIGHT = new float[count];
      int[] TONE = new int[count], QUADS = new int[FEATHERS.length * RINGS * SIDES * 4];
      int var45 = 0;
      int var48 = 0;

      for (double[] var5 : FEATHERS) {
         double var6 = var5[9] == 0.0 ? 0.38 : (var5[9] == 1.0 ? 0.48 : 0.56);

         for (int var8 = 0; var8 <= RINGS; var8++) {
            double var9 = 0.5 - 0.5 * Math.cos(var8 * Math.PI / RINGS);
            double var11 = 1.0 - var9;
            double var13 = Math.pow(Math.max(0.0, Math.sin(var9 * Math.PI)), var5[9] == 0.0 ? 0.61 : 0.455) * (1.07 - 0.16 * var9);
            double var15 = var11 * var11 * var5[0] + 2.0 * var11 * var9 * var5[2] + var9 * var9 * var5[4];
            double var17 = var11 * var11 * var5[1] + 2.0 * var11 * var9 * var5[3] + var9 * var9 * var5[5];
            double var19 = var5[7] + var5[8] * 4.0 * var9 * var11 + 0.45 * var9 * var9;
            double var21 = (var5[2] - var5[0]) * var11 + (var5[4] - var5[2]) * var9;
            double var23 = (var5[3] - var5[1]) * var11 + (var5[5] - var5[3]) * var9;
            double var25 = Math.hypot(var21, var23);

            for (int var27 = 0; var27 < SIDES; var45++) {
               double var28 = (Math.PI * 2) * var27 / SIDES;
               double var30 = Math.cos(var28);
               double var32 = Math.sin(var28);
               double var34 = var5[6] * var13 * var30;
               X[var45] = (float)(var15 - var23 * var34 / var25);
               Y[var45] = (float)(var17 + var21 * var34 / var25);
               Z[var45] = (float)(var19 + var6 * var13 * var32 - 0.18 * var34 - 0.11 * var30 * var30 * var13);
               WEIGHT[var45] = (float)smooth((X[var45] - 4.0F) / 11.0F);
               double var36 = 0.31 + 0.37 * Math.abs(var32) - 0.21 * var30 + 0.27 * var9 + 0.014 * var5[9];
               double var38 = var30 + 0.13 * (1.0 - var9);
               var36 += 0.1 * Math.exp(-var38 * var38 * 90.0) - 0.1 * Math.exp(-Math.pow((var38 - 0.18) * 8.0, 2.0));
               var36 += 0.027 * Math.cos(65.0 * var9 - Math.abs(var30) * 5.0) * smooth(var9 * 3.0);
               var36 -= 0.18 * Math.pow(Math.abs(var30), 5.0) + 0.21 * (1.0 - smooth(var9 * 2.35));
               if (var30 < -0.69) {
                  var36 += 0.2 * (1.0 - var36);
               }

               if (Math.abs(var30) < 0.15) {
                  var36 += 0.03;
               }

               TONE[var45] = (int)Math.round(255.0 * Math.clamp(var36, 0.0, 1.0));
               if (var8 > 0) {
                  int var40 = var27 == SIDES - 1 ? var45 + 1 - SIDES : var45 + 1;
                  QUADS[var48++] = var45 - SIDES;
                  QUADS[var48++] = var40 - SIDES;
                  QUADS[var48++] = var40;
                  QUADS[var48++] = var45;
               }

               var27++;
            }
         }
      }

      var points = MemoryUtil.memAlloc(count * 2 * FORMAT.getVertexSize());
      var corners = MemoryUtil.memAlloc(QUADS.length * 6);
      for (int side = 1; side >= -1; side -= 2) {
         for (int i = 0; i < count; i++) {
            points.putFloat(X[i]).putFloat(Y[i]).putFloat(Z[i]).putInt(0xff000000 | TONE[i]).putFloat(WEIGHT[i]).putFloat(side);
         }
         // The mirrored wing goes round the other way.
         for (int i = 0; i < QUADS.length; i += 4) {
            for (int k : side > 0 ? new int[]{0, 1, 2, 2, 3, 0} : new int[]{3, 2, 1, 1, 0, 3}) {
               corners.putShort((short) (QUADS[i + k] + (side > 0 ? 0 : count)));
            }
         }
      }
      MESH = new StaticMesh(points.flip(), corners.flip());
   }
}
