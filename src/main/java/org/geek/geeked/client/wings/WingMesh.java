package org.geek.geeked.client.wings;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.util.math.MatrixStack.Entry;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.MenuConfig;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class WingMesh {
   private static final int[] BASE=new int[256];
   private static int[] cachedRamp;
   private static int cachedRgb;
   private static final double[][] FEATHERS;
   /** Mesh density. Was 12 x 12 per feather (about 33k vertices per wing pair per frame); 8 x 8 looks the same at game distances. */
   private static final int RINGS = 8;
   private static final int SIDES = 8;
   private static final int COUNT;
   private static final float[] X;
   private static final float[] Y;
   private static final float[] Z;
   private static final float[] WEIGHT;
   private static final int[] TONE;
   private static final int[] QUADS;
   private static final ThreadLocal<float[]> BUFFER;

   private static int mix(int var0, int var1, float var2) {
      int var3 = 0;

      for (byte var4 = 0; var4 < 24; var4 = (byte)(var4 + 8)) {
         var3 |= Math.round((var0 >> var4 & 0xFF) * (1.0F - var2) + (var1 >> var4 & 0xFF) * var2) << var4;
      }

      return var3;
   }

   static int[] colours() {
      int rgb = MenuConfig.wingRgb;
      if(cachedRamp!=null && cachedRgb==rgb) return cachedRamp;
      int[] out = BASE.clone();

      for (int i = 0; i < out.length; i++) {
         int c = out[i];
         out[i] = c & 0xFF000000
            | (c >> 16 & 0xFF) * (rgb >> 16 & 0xFF) / 255 << 16
            | (c >> 8 & 0xFF) * (rgb >> 8 & 0xFF) / 255 << 8
            | (c & 0xFF) * (rgb & 0xFF) / 255;
      }

      cachedRgb=rgb;
      return cachedRamp=out;
   }

   private static double smooth(double var0) {
      var0 = Math.clamp(var0, 0.0, 1.0);
      return var0 * var0 * (3.0 - 2.0 * var0);
   }

   private static float sin(double var0) {
      return (float)Math.sin(var0);
   }

   static void draw(Entry var0, VertexConsumer var1, int var2, int var3, int[] var4, double var5, boolean var7, float var8, float var9, float var10) {
      float var11 = var7 ? 0.54F : 1.0F;
      float var12 = var11 * (1.0F - 0.84F * Math.abs(var8));
      float var13 = (1-GeekedConfig.wingSpread)*.96f + 0.14F + (0.22F + 0.226F * sin(var5)) * var11 + 0.18F * var9;
      float var14 = 0.018F + 0.104F * sin(var5 + 0.58) * var12 + 0.217F * var8;
      float var15 = (0.08F + 0.16F * sin(var5 - 0.98)) * var11 + 0.12F * var9;
      float var16 = 0.073F * sin(var5 - 0.53) * var12 + 0.064F * var8;
      Matrix4f var17 = new Matrix4f().rotateY(-var13).rotateZ(var14);
      Matrix4f var18 = new Matrix4f(var17).translate(10.0F, -6.0F, 0.0F).rotateY(-var15).rotateZ(var16).translate(-10.0F, 6.0F, 0.0F);
      Vector3f var19 = new Vector3f();
      Vector3f var20 = new Vector3f();
      float[] var21 = BUFFER.get();
      int var22 = LightmapTextureManager.getSkyLightCoordinates(var2);
      var2 = LightmapTextureManager.applyEmission(var2, var22 * 11 / 15);

      for (int var27 = 0; var27 < COUNT; var27++) {
         var17.transformPosition(X[var27], Y[var27], Z[var27], var19);
         if (WEIGHT[var27] > 0.0F) {
            var18.transformPosition(X[var27], Y[var27], Z[var27], var20);
            var19.lerp(var20, WEIGHT[var27]);
         }

         float var23 = 1.48F + var10 * var19.x;
         float var24 = var10 * var19.y;
         float var25 = var10 * var19.z;
         if (var23 < 1.35F) {
            var23 = 0.25F + 1.1F / (1.0F + (1.35F - var23) / 1.1F);
         }

         int var26 = var27 * 6;
         var0.getPositionMatrix().transformPosition(var23, var24, var25, var19);
         var21[var26] = var19.x;
         var21[var26 + 1] = var19.y;
         var21[var26 + 2] = var19.z;
         var0.getPositionMatrix().transformPosition(-var23, var24, var25, var19);
         var21[var26 + 3] = var19.x;
         var21[var26 + 4] = var19.y;
         var21[var26 + 5] = var19.z;
      }

      var0.transformNormal(0.0F, -1.0F, 0.0F, var20);

      for (int var28 = 0; var28 <= 1; var28++) {
         int var29 = var28 * 3;

         for (int var30 = 0; var30 < QUADS.length; var30++) {
            int var31 = QUADS[var30 ^ var29];
            int var32 = var31 * 6 + var29;
            var1.vertex(var21[var32], var21[var32 + 1], var21[var32 + 2], var4[TONE[var31]], 0.5F, 0.5F, var3, var2, var20.x, var20.y, var20.z);
         }
      }
   }

   static {
      for(int i=0;i<256;i++) BASE[i]=0xff000000|mix(5662869,16776953,Math.clamp((i-19)/219f,0f,1f));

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
      COUNT = FEATHERS.length * (RINGS + 1) * SIDES;
      X = new float[COUNT];
      Y = new float[COUNT];
      Z = new float[COUNT];
      WEIGHT = new float[COUNT];
      TONE = new int[COUNT];
      QUADS = new int[FEATHERS.length * RINGS * SIDES * 4];
      BUFFER = ThreadLocal.withInitial(() -> new float[COUNT * 6]);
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
   }
}
