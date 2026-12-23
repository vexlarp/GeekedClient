package org.geek.geeked.client.halo;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack.Entry;
import org.geek.geeked.client.GeekedGfx;

final class JumpCircleRenderer {
   private static final double TAU = Math.PI * 2;
   private static final List<JumpCircleRenderer.Quad> SOLID = new ArrayList<>();
   private static final List<JumpCircleRenderer.Quad> GLOW = new ArrayList<>();
   private static final List<JumpCircleRenderer.Quad> POOL = new ArrayList<>();
   private static int used;
   private static int SEG = 48;

   private static JumpCircleRenderer.Quad quad(List<JumpCircleRenderer.Quad> into) {
      if (used == POOL.size()) {
         POOL.add(new JumpCircleRenderer.Quad());
      }

      JumpCircleRenderer.Quad q = POOL.get(used++);
      into.add(q);
      return q;
   }

   private static void put(JumpCircleRenderer.Quad q, int k, double x, double y, double z, int argb) {
      q.xyz[k * 3] = (float)x;
      q.xyz[k * 3 + 1] = (float)y;
      q.xyz[k * 3 + 2] = (float)z;
      q.argb[k] = argb;
   }

   // Separate pooled vertex data for deferred GUI draws. Reuse starts only after the
   // render queue consumes that pass, so a world draw can never overwrite the preview.
   private static final class Pass {
      final ArrayList<Quad> data=new ArrayList<>();
      boolean busy;

      void enqueue(List<Quad> source,MatrixStack matrices,OrderedRenderCommandQueue queue,boolean glow) {
         int count=source.size();
         if(count==0)return;
         if(busy){new Pass().enqueue(source,matrices,queue,glow);return;}
         while(data.size()<count)data.add(new Quad());
         for(int i=0;i<count;i++){
            Quad from=source.get(i),to=data.get(i);
            System.arraycopy(from.xyz,0,to.xyz,0,12);
            System.arraycopy(from.argb,0,to.argb,0,4);
         }
         busy=true;
         queue.submitCustom(matrices,glow?RenderLayers.lightning():RenderLayers.debugQuads(),(entry,out)->{
            try{for(int i=0;i<count;i++)emit(out,entry,data.get(i),glow);}
            finally{busy=false;}
         });
      }
   }
   private static final Pass PREVIEW_SOLID=new Pass(),PREVIEW_GLOW=new Pass();

   static void render(WorldRenderContext context) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (HaloConfig.circles && !JumpCircles.ACTIVE.isEmpty() && client.world != null && client.player != null && context.consumers() != null) {
         Vec3d camera = context.worldState().cameraRenderState.pos;
         double time = System.nanoTime() / 1000000L % 3600000L / 1000.0;
         SOLID.clear();
         GLOW.clear();
         used = 0;
         long now = System.currentTimeMillis();

         for (JumpCircles.Circle c : JumpCircles.ACTIVE) {
            float t = (float)(now - c.born()) / (HaloConfig.duration * 1000.0F);
            if (t >= 0.0F && t < 1.0F) {
               double cx = c.x() - camera.x;
               double cz = c.z() - camera.z;
               if (cx * cx + cz * cz < 6400.0) {
                  SEG = org.geek.geeked.client.GeekedConfig.streamMode ? 24 : cx * cx + cz * cz < 576.0 ? 48 : 28;
                  circle(cx, c.y() - camera.y + 0.03, cz, t, c.strength(), time);
               }
            }
         }

         Entry entry = context.matrices().peek();
         if (!SOLID.isEmpty()) {
            VertexConsumer out = context.consumers().getBuffer(RenderLayers.debugQuads());

            for (JumpCircleRenderer.Quad q : SOLID) {
               emit(out, entry, q, false);
            }
         }

         if (!GLOW.isEmpty()) {
            VertexConsumer out = context.consumers().getBuffer(RenderLayers.lightning());

            for (JumpCircleRenderer.Quad q : GLOW) {
               emit(out, entry, q, true);
            }
         }
      }
   }

   static void preview(MatrixStack matrices, OrderedRenderCommandQueue queue, double ground, float ringAge) {
      double time = System.nanoTime() / 1000000L % 3600000L / 1000.0;
      SOLID.clear();
      GLOW.clear();
      used = 0;
      SEG = 48;
      if (ringAge >= 0.0F && ringAge < 1.0F) {
         circle(0.0, ground + 0.03, 0.0, ringAge, 1.0F, time);
      }

      PREVIEW_SOLID.enqueue(SOLID,matrices,queue,false);
      PREVIEW_GLOW.enqueue(GLOW,matrices,queue,true);
   }

   private static void emit(VertexConsumer out, Entry entry, JumpCircleRenderer.Quad q, boolean bothSides) {
      for (int i = 0; i < 4; i++) {
         vertex(out, entry, q, i);
      }

      if (bothSides) {
         for (int i = 3; i >= 0; i--) {
            vertex(out, entry, q, i);
         }
      }
   }

   private static void vertex(VertexConsumer out, Entry entry, JumpCircleRenderer.Quad q, int i) {
      out.vertex(entry, q.xyz[i * 3], q.xyz[i * 3 + 1], q.xyz[i * 3 + 2]).color(q.argb[i]);
   }

   private static int color(int choice, double around, double time, float alpha) {
      int rgb = choice < 0 ? Color.HSBtoRGB((float)(around - time * 0.15), 0.65F, 1.0F) : choice;
      if (choice >= 0) {
         double shine = Math.pow(Math.max(0.0, Math.cos((around + time * 0.35) * (Math.PI * 2))), 6.0) * 0.6;
         rgb = GeekedGfx.blend(0xFF000000 | rgb, -1, (float)shine);
      }

      return Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24 | rgb & 16777215;
   }

   private static void band(
      List<JumpCircleRenderer.Quad> into,
      double x,
      double y,
      double z,
      double inner,
      double outer,
      float innerAlpha,
      float outerAlpha,
      int choice,
      double turn,
      double time
   ) {
      int seg = SEG;
      int c0i = color(choice, 0.0, time, innerAlpha);
      int c0o = color(choice, 0.0, time, outerAlpha);
      double cosStep=Math.cos(TAU/seg),sinStep=Math.sin(TAU/seg);
      int outerA=Math.round(Math.clamp(outerAlpha,0,1)*255)<<24;
      double a0 = turn;
      double cos0 = Math.cos(a0);
      double sin0 = Math.sin(a0);

      for (int i = 0; i < seg; i++) {
         double u1 = (i + 1.0) / seg;
         double cos1=cos0*cosStep-sin0*sinStep;
         double sin1=sin0*cosStep+cos0*sinStep;
         int c1i=color(choice,u1,time,innerAlpha);
         int c1o=outerA|(c1i&0xffffff);
         JumpCircleRenderer.Quad q = quad(into);
         put(q, 0, x + cos0 * inner, y, z + sin0 * inner, c0i);
         put(q, 1, x + cos0 * outer, y, z + sin0 * outer, c0o);
         put(q, 2, x + cos1 * outer, y, z + sin1 * outer, c1o);
         put(q, 3, x + cos1 * inner, y, z + sin1 * inner, c1i);
         cos0 = cos1;
         sin0 = sin1;
         c0i = c1i;
         c0o = c1o;
      }
   }

   private static float easeOutExpo(float t) {
      return t >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -9.0F * t);
   }

   private static void ripple(double x, double y, double z, float t, double max, double time) {
      if (!(t <= 0.0F)) {
         double r = max * easeOutExpo(t);
         float fade = (1.0F - t) * (1.0F - t * t * 0.3F);
         double width = 0.09 * (1.0F - t) + 0.02;
         band(SOLID, x, y, z, Math.max(0.0, r - width), r, fade * 0.9F, fade * 0.9F, HaloConfig.circleColor, 0.0, time);
         if (HaloConfig.glow) {
            band(GLOW, x, y + 0.004, z, r * 0.45, r, 0.0F, fade * 0.45F, HaloConfig.circleColor, 0.0, time);
            band(GLOW, x, y + 0.004, z, r, r + 0.18, fade * 0.45F, 0.0F, HaloConfig.circleColor, 0.0, time);
         }
      }
   }

   private static void circle(double x, double y, double z, float t, float strength, double time) {
      double max = HaloConfig.radius * strength;
      ripple(x, y, z, t, max, time);
      if (HaloConfig.circleStyle == 1) {
         ripple(x, y + 0.008, z, (t - 0.18F) / 0.82F, max * 0.65, time);
      } else if (HaloConfig.circleStyle == 2) {
         double r = max * easeOutExpo(t) * 0.86;
         float alpha = (1.0F - t) * 0.9F;
         double turn = t * 2.4;

         for (int tri = 0; tri < 2; tri++) {
            for (int i = 0; i < 3; i++) {
               double a0 = turn + tri * Math.PI / 3.0 + i * (Math.PI * 2) / 3.0;
               double a1 = a0 + (Math.PI * 2.0 / 3.0);
               line(x, y + 0.006, z, a0, a1, r, 0.022, color(HaloConfig.circleColor, i / 3.0, time, alpha));
            }
         }

         band(SOLID, x, y + 0.002, z, r * 0.48, r * 0.48 + 0.025, alpha, alpha, HaloConfig.circleColor, 0.0, time);
      }
   }

   private static void line(double x, double y, double z, double a0, double a1, double r, double width, int argb) {
      double x0 = x + Math.cos(a0) * r;
      double z0 = z + Math.sin(a0) * r;
      double x1 = x + Math.cos(a1) * r;
      double z1 = z + Math.sin(a1) * r;
      double len = Math.hypot(x1 - x0, z1 - z0);
      if (!(len < 1.0E-4)) {
         double nx = -(z1 - z0) / len * width / 2.0;
         double nz = (x1 - x0) / len * width / 2.0;
         JumpCircleRenderer.Quad q = quad(SOLID);
         put(q, 0, x0 + nx, y, z0 + nz, argb);
         put(q, 1, x0 - nx, y, z0 - nz, argb);
         put(q, 2, x1 - nx, y, z1 - nz, argb);
         put(q, 3, x1 + nx, y, z1 + nz, argb);
      }
   }

   private static final class Quad {
      final float[] xyz = new float[12];
      final int[] argb = new int[4];
   }
}
