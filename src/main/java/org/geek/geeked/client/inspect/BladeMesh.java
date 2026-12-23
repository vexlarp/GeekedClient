package org.geek.geeked.client.inspect;

import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Immutable after construction. Shared two-sided geometry and material pass for first-person and GUI drawing. */
abstract class BladeMesh {
   static final RenderLayer METAL = RenderLayer.of("geeked_karambit",
      RenderSetup.builder(RenderPipelines.register(RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/karambit")).withDepthWrite(true)
         .withCull(false).withoutBlend().build())).build());
   private final List<Face> faces = new ArrayList<>();
   private static final float TAU = (float)(Math.PI * 2);

   record Point(float x, float y, float z) {
      void emit(MatrixStack.Entry entry, VertexConsumer out, int color) {
         out.vertex(entry, x, y, z).color(color);
      }
   }
   // Negative values select a material band. The charcoal grip uses fixed RGB values.
   static final int EDGE = -1, BEVEL = -2, FACE = -3, RECESS = -4, SPINE = -5, RIM = -6;
   private record Face(Point a, Point b, Point c, Point d, int color, float shine, float cos, float sin, float band) {}

   float bandAt(float y) { return y * .0064F; }

   final void quad(Point a, Point b, Point c, Point d, int color, float shine, float direction) {
      faces.add(new Face(a, b, c, d, color, shine, (float)Math.cos(direction), (float)Math.sin(direction),
         bandAt((a.y + b.y + c.y + d.y) * .25F)));
   }

   final void submit(MatrixStack matrices, OrderedRenderCommandQueue queue, BladeFinish finish,
                      float spin, float bank, float age, boolean enchanted) {
      queue.submitCustom(matrices,METAL,(entry,out)->draw(entry,out,finish,spin,bank,age,enchanted));
   }

   final void draw(MatrixStack.Entry entry,VertexConsumer out,BladeFinish finish,float spin,float bank,float age,boolean enchanted) {
      float reflect = spin - bank * 1.8F;
      float c = (float)Math.cos(reflect), s = (float)Math.sin(reflect);
      float streak = (age % 42) / 42 * 1.6F - .25F;
      for (Face face : faces) {
         int base = switch (face.color) {
            case EDGE -> finish.edge();
            case BEVEL -> finish.bevel();
            case FACE -> finish.face();
            case RECESS -> finish.recess();
            case SPINE -> finish.spine();
            case RIM -> finish.rim();
            default -> face.color;
         };
         float spec = face.cos*c - face.sin*s;
         spec *= spec;
         spec *= spec;
         float strength = face.shine * (.055F + .76F * spec*spec*spec);
         int color = brighten(base, strength);
         if (enchanted) {
            float sweep = Math.max(0, 1 - Math.abs(face.band - streak)*5.5F);
            color = 0xff000000 | BladeFinish.mix(color, 0xbe82ff, .07F + .56F*sweep*sweep);
         }
         face.a.emit(entry, out, color);
         face.b.emit(entry, out, color);
         face.c.emit(entry, out, color);
         face.d.emit(entry, out, color);
      }
   }

   private static int brighten(int rgb, float amount) {
      int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
      return 0xff000000 | (int)(r+(255-r)*amount)<<16 | (int)(g+(255-g)*amount)<<8 | (int)(b+(255-b)*amount);
   }

   // Bevelled annuli also form the grip fasteners.
   final void band(float x, float y, float r0, float z0, float r1, float z1, int color, float shine, int count) {
      for (int n=0; n<count; n++) {
         float a = TAU*n/count, b = TAU*(n+1)/count;
         float ca = (float)Math.cos(a), sa = (float)Math.sin(a);
         float cb = (float)Math.cos(b), sb = (float)Math.sin(b);
         quad(new Point(x+r0*ca,y+r0*sa,z0), new Point(x+r0*cb,y+r0*sb,z0),
            new Point(x+r1*cb,y+r1*sb,z1), new Point(x+r1*ca,y+r1*sa,z1), color, shine, a+.78F);
      }
   }

}
