package org.geek.geeked.client.inspect;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import org.geek.geeked.client.GeekedConfig;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/** Local coordinates point along -Y toward the tip, or toward the ring of the karambit. The edge faces -X. */
public final class BladeModels {
   private static final BladeMesh KARAMBIT = new KarambitMesh(), KATANA = new Katana(), KNIFE = new Butterfly(), HANDLE = new Handle();
   private static final float PIN = 8;
   // Third person: tip forward, edge down, with the slight dip of a vanilla sword.
   private static final Quaternionf GRIP = new Quaternionf().setFromNormalized(new Matrix3f(
      0, .1736F, .9848F,  0, -.9848F, .1736F,  1, 0, 0));

   private BladeModels() {}

   /** One rigid piece: the sculpted part, and the simple shape that stands in if its files could not be read. */
   @FunctionalInterface
   private interface Piece {
      void draw(int part, BladeMesh simple, float rotation);
   }

   /** True when swords in the player's own hands should be drawn as the chosen weapon. */
   public static boolean replaces(ItemStack stack) {
      return GeekedConfig.inspectAnimations && stack.isIn(ItemTags.SWORDS);
   }

   static SculptedModel model() {
      return GeekedConfig.inspectWeapon == 1 ? SculptedModel.KATANA : SculptedModel.KNIVES;
   }

   /** The butterfly knife's origin is the pin of the handle being held; the blade turns about it, carrying the other handle. */
   private static void assemble(MatrixStack m, float blade, float free, Piece piece) {
      switch (GeekedConfig.inspectWeapon) {
         case 1 -> piece.draw(0, KATANA, 0);
         case 2 -> {
            m.push();
            piece.draw(SculptedModel.HANDLE, HANDLE, 0);
            m.multiply(new Quaternionf().rotateZ(blade));
            m.translate(-PIN, 0, 0);
            piece.draw(SculptedModel.BLADE, KNIFE, blade);
            m.translate(-PIN, 0, 0);
            m.multiply(new Quaternionf().rotateZ(free));
            piece.draw(SculptedModel.HANDLE, HANDLE, blade + free);
            piece.draw(SculptedModel.LATCH, null, blade + free);
            m.pop();
         }
         default -> piece.draw(SculptedModel.KARAMBIT, KARAMBIT, 0);
      }
   }

   static void submit(MatrixStack m, OrderedRenderCommandQueue queue, ItemStack stack, int light, int outline,
                      float blade, float free, float age, boolean firstPerson) {
      SculptedModel model = model();
      boolean simple = model.missing(stack);
      assemble(m, blade, free, (part, mesh, rotation) -> {
         if (!simple) model.submit(part, m, queue, stack, light, outline, firstPerson);
         else if (mesh != null) mesh.submit(m, queue, BladeFinish.of(stack), rotation, 0, age, stack.hasGlint());
      });
   }

   /** Third person: the matrices are at the front of the closed hand, with +Y forward and +Z up the arm. */
   public static void submitInHand(MatrixStack m, OrderedRenderCommandQueue queue, ItemStack stack, int light, int outline) {
      m.push();
      // The middle of the closed hand.
      m.translate(0, -.125F, .1F);
      m.multiply(GRIP);
      // Stouter than life, so that they hold their own beside a blocky arm.
      switch (GeekedConfig.inspectWeapon) {
         case 1 -> {
            m.scale(.0056F, .0036F, .0056F);
            m.translate(0, 8, 0);
         }
         case 2 -> {
            m.scale(.0044F, .0040F, .0052F);
            m.translate(2, -62, 0);
         }
         default -> {
            m.scale(.0046F, .0044F, .0054F);
            // The claw reaches forward and curls down.
            m.multiply(new Quaternionf().rotateX((float) Math.PI));
            m.translate(-8, -52, 0);
         }
      }
      submit(m, queue, stack, light, outline, 0, 0, 0, false);
      m.pop();
   }

   /** The menu preview shows diamond when no sword is held. */
   public static void preview(MatrixStack m, VertexConsumerProvider consumers, float angle, float bank) {
      var player = MinecraftClient.getInstance().player;
      var held = player == null ? ItemStack.EMPTY : player.getMainHandStack();
      var stack = held.isIn(ItemTags.SWORDS) ? held : ItemStack.EMPTY;
      m.push();
      m.multiply(new Quaternionf().rotateY(bank).rotateZ(angle));
      switch (GeekedConfig.inspectWeapon) {
         case 1 -> {
            m.scale(.53F, .53F, .53F);
            m.translate(-4, 145, 0);
         }
         case 2 -> {
            m.scale(.86F, .86F, .86F);
            m.translate(6, -14, 0);
         }
         default -> m.translate(26, -76, 0);
      }
      SculptedModel model = model();
      boolean simple = model.missing(stack);
      assemble(m, 0, 0, (part, mesh, rotation) -> {
         if (!simple) {
            model.draw(part, m, stack);
         } else if (mesh != null) {
            mesh.draw(m.peek(), consumers.getBuffer(BladeMesh.METAL), stack.isEmpty() ? BladeFinish.DIAMOND : BladeFinish.of(stack),
               angle + rotation, bank, 0, stack.hasGlint());
         }
      });
      m.pop();
   }

   private abstract static class Metal extends BladeMesh {
      static final int BLACK = 0x101523, DARK = 0x282e41, BRASS = 0xd79c43, GOLD = 0xffdf8f;

      // Stitched transverse profiles. The zero-thickness cutting edge meets its opposite side directly.
      final void grind(Point[][] profiles, int[] colors, float[] gloss) {
         int last = colors.length;
         for (int i = 1; i < profiles.length; i++) {
            Point[] a = profiles[i-1], b = profiles[i];
            float dir = 1.65F * i / (profiles.length - 1);
            for (int j = 0; j < last; j++) {
               quad(a[j], a[j+1], b[j+1], b[j], colors[j], gloss[j], dir + j*.39F);
               quad(reverse(a[j]), reverse(b[j]), reverse(b[j+1]), reverse(a[j+1]), colors[j], gloss[j], dir + j*.39F);
            }
            quad(a[last], b[last], reverse(b[last]), reverse(a[last]), SPINE, .45F, dir);
         }
      }

      private static Point reverse(Point p) { return new Point(p.x(), p.y(), -p.z()); }

      // Polygonal cross-sections with separate side, lip and cap materials.
      final void body(float y0, float y1, float rx, float rz, int facets, int side, int cap) {
         for (int i = 0; i < facets; i++) {
            float a = (float)((i+.5)*Math.PI*2/facets), b = (float)((i+1.5)*Math.PI*2/facets);
            float x0 = (float)Math.cos(a)*rx, z0 = (float)Math.sin(a)*rz;
            float x1 = (float)Math.cos(b)*rx, z1 = (float)Math.sin(b)*rz;
            Point p = new Point(x0,y0,z0), q = new Point(x1,y0,z1);
            Point r = new Point(x1,y1,z1), s = new Point(x0,y1,z0);
            quad(p,q,r,s,side,side == BLACK ? .06F : .47F,a);
            Point top = new Point(0,y0,0), base = new Point(0,y1,0);
            quad(top,p,q,top,cap,.24F,a);
            quad(base,r,s,base,cap,.24F,a);
         }
      }

      final void plate(float x, float y, float w, float h, float z, int color, float shine) {
         quad(new Point(x-w,y-h,z),new Point(x+w,y-h,z),new Point(x+w,y+h,z),new Point(x-w,y+h,z),
            color,shine,y*.048F);
      }
   }

   private static final class Katana extends Metal {
      @Override float bandAt(float y) { return (76-y)/421; }

      Katana() {
         // A gradually curved spine and a distinct tip bevel. The temper line undulates along the edge.
         Point[][] rows = new Point[57][];
         for (int i = 0; i < rows.length; i++) {
            float t = i/56F, tip = Math.max(0, (i-50)/6F);
            float x = 33*t*t + 12 - 4*t, y = -62-283*t;
            float w = (24-6*t)*(1-tip*tip), z = (3.4F-t)*(1-tip);
            float wave = (.69F + .048F*(float)Math.sin(t*46))*w;
            rows[i] = new Point[]{
               new Point(x-w,y,0), new Point(x-.93F*w,y,.28F*z),
               new Point(x-wave,y,.76F*z), new Point(x-wave+.05F*w,y,.81F*z),
               new Point(x-.27F*w,y,z), new Point(x-.16F*w,y,.72F*z),
               new Point(x-.09F*w,y,z), new Point(x,y,.76F*z)
            };
         }
         grind(rows, new int[]{EDGE,BEVEL,RIM,FACE,SPINE,RECESS,RIM}, new float[]{.84F,.7F,.6F,.53F,.13F,.34F,.82F});
         body(-65,-54,16,8,8,BRASS,GOLD);
         body(-63,-61,16.3F,8.2F,8,GOLD,GOLD);
         body(-56,-48,32,21,24,BLACK,DARK);
         body(-55,-53.8F,32.35F,21.3F,24,GOLD,BRASS);
         body(-50,-48.7F,32.35F,21.3F,24,BRASS,BRASS);
         body(-48,-43,12,10,8,BRASS,GOLD);
         body(-43,70,11,9,8,BLACK,DARK);
         body(70,73,11.8F,9.5F,8,GOLD,BRASS);
         body(73,77,11.8F,9.5F,8,DARK,BRASS);
         for (int side : new int[]{-1,1}) {
            float z = side*8.46F;
            for (int i=0; i<10; i++) {
               float y = -36.5F+i*11;
               quad(new Point(0,y-4.1F,z),new Point(3.9F,y,z),new Point(0,y+4.1F,z),new Point(-3.9F,y,z),
                  i==1 || i==8 ? GOLD : FACE,.3F,i*.2F);
               quad(new Point(-6,y-3,z),new Point(-6,y-5,z),new Point(6,y+4,z),new Point(6,y+6,z),DARK,.13F,i*.3F);
            }
         }
      }
   }

   private static final class Butterfly extends Metal {
      @Override float bandAt(float y) { return (10-y)/224; }

      Butterfly() {
         // A clip point with a broad lower bevel, swedge and a central ridge.
         float[][] profile = {{6,-9,9},{-8,-10,11},{-12,-12,11},{-16,-11,11},{-28,-10,10},
            {-40,-11,10},{-53,-12,10},{-65,-12,9},{-75,-11,7},{-85,-9,4},{-96,-5,2},{-108,1,1}};
         Point[][] rows = new Point[profile.length][];
         for (int i=0; i<rows.length; i++) {
            float[] p = profile[i];
            float y = p[0], x = p[1], w = p[2]-x, d = Math.min(1,w/14);
            rows[i] = new Point[]{
               new Point(x,y,0), new Point(x+w*.07F,y,.58F*d), new Point(x+w*.41F,y,2.52F*d),
               new Point(x+w*.46F,y,2.68F*d), new Point(x+w*.74F,y,2.68F*d),
               new Point(x+w*.82F,y,2.4F*d), new Point(p[2],y,1.12F*d)
            };
         }
         grind(rows, new int[]{EDGE,BEVEL,RIM,FACE,RECESS,SPINE}, new float[]{.83F,.51F,.91F,.55F,.32F,.4F});
         body(-7,6,14,2.7F,8,SPINE,RECESS);
      }
   }

   private static final class Handle extends Metal {
      @Override float bandAt(float y) { return (109+y)/228; }

      Handle() {
         // Two scales leave a channel for the blade when folded.
         for (int side : new int[]{-1,1}) {
            float z = side*6.6F, back = side*2.85F;
            float[][] outline = {{-6,3},{-3,6.6F},{5,6.6F},{11,5.6F},{21,6.5F},
               {88,6.4F},{105,7.25F},{116,7.25F},{120,4.6F}};
            for (int i=1;i<outline.length;i++) {
               float a=outline[i-1][0], l=outline[i-1][1], b=outline[i][0], r=outline[i][1];
               quad(new Point(-l,a,z),new Point(l,a,z),new Point(r,b,z),new Point(-r,b,z),DARK,.23F,a*.014F);
               quad(new Point(-l,a,back),new Point(l,a,back),new Point(r,b,back),new Point(-r,b,back),BLACK,.13F,a*.014F);
               for(int e : new int[]{-1,1}) {
                  quad(new Point(e*l,a,z),new Point(e*l,a,back),new Point(e*r,b,back),new Point(e*r,b,z),RECESS,.36F,a*.031F);
                  quad(new Point(e*l,a,z),new Point(e*(l-1.6F),a,z+side*.3F),
                       new Point(e*(r-1.6F),b,z+side*.3F),new Point(e*r,b,z),RIM,.62F,b*.025F);
               }
            }
            for (int end : new int[]{0,outline.length-1}) {
               float y=outline[end][0], w=outline[end][1];
               quad(new Point(-w,y,z),new Point(w,y,z),new Point(w,y,back),new Point(-w,y,back),RECESS,.45F,0);
            }
            float face = side*6.91F;
            for (int j=0; j<5; j++) {
               float y=19+j*18;
               plate(0,y,3.55F,6.65F,face,RECESS,.25F);
               plate(0,y,2.8F,5.65F,face+side*.23F,0x080c16,.02F);
               plate(0,y+5,2.6F,.56F,face+side*.42F,BEVEL,.31F);
            }
            for (int y : new int[]{0,111}) {
               band(0,y,0,face,4.9F,face,BLACK,.04F,12);
               band(0,y,4.45F,face,3.3F,face+side,RIM,.7F,12);
               band(0,y,3.3F,face+side,0,face+side,RECESS,.38F,12);
               band(0,y,1.75F,face+side*1.2F,0,face+side*1.2F,BLACK,.04F,6);
            }
         }
         body(108,117,6,6.3F,8,SPINE,RECESS);
         body(-4,4,5,5.2F,8,RECESS,SPINE);
      }
   }
}
