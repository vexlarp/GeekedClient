package org.geek.geeked.client.cosmetic;

import java.awt.Color;
import java.util.Arrays;
import org.joml.Matrix4fStack;

/** Reusable buffers for shaded facets, trailing ribbons and soft lights. All dimensions in the modelling routines are local. */
final class Mesh {
   static final double TAU = Math.PI * 2;
   static final int INK = 0xff191329;
   static final int GOLD = 0xffffce7a;
   static final int WHITE = 0xfffff9ef;
   private final Matrix4fStack pose = new Matrix4fStack(12);
   final Part solid = new Part();
   final Part light = new Part();
   final Part flares = new Part();
   float[] radii = new float[128];
   boolean glow;
   int detail;

   final class Part {
      int count;
      float[] xyz = new float[3072];
      int[] colors = new int[1024];

      void v(double x, double y, double z, int color) {
         if (count == colors.length) {
            xyz = Arrays.copyOf(xyz, xyz.length * 2);
            colors = Arrays.copyOf(colors, colors.length * 2);
         }
         int i = count * 3;
         xyz[i]     = (float)(pose.m00()*x + pose.m10()*y + pose.m20()*z + pose.m30());
         xyz[i + 1] = (float)(pose.m01()*x + pose.m11()*y + pose.m21()*z + pose.m31());
         xyz[i + 2] = (float)(pose.m02()*x + pose.m12()*y + pose.m22()*z + pose.m32());
         colors[count++] = color;
      }

      void tri(double ax, double ay, double az, int a, double bx, double by, double bz, int b,
               double cx, double cy, double cz, int c) {
         v(ax, ay, az, a);
         v(bx, by, bz, b);
         v(cx, cy, cz, c);
         v(cx, cy, cz, c);
      }
   }

   void clear() {
      solid.count = light.count = flares.count = 0;
      pose.clear();
   }

   Mesh push() { pose.pushMatrix(); return this; }
   void pop() { pose.popMatrix(); }
   Mesh move(double x, double y, double z) { pose.translate((float)x, (float)y, (float)z); return this; }
   Mesh scale(double s) { pose.scale((float)s); return this; }
   Mesh scale(double x, double y, double z) { pose.scale((float)x, (float)y, (float)z); return this; }
   Mesh yaw(double a) { pose.rotateY((float)a); return this; }
   Mesh roll(double a) { pose.rotateZ((float)a); return this; }
   Mesh pitch(double a) { pose.rotateX((float)a); return this; }

   static int tint(int choice, double phase) {
      return choice < 0 ? Color.HSBtoRGB((float)(phase - Math.floor(phase)), 0.62f, 1f) : 0xff000000 | choice;
   }

   static int alpha(int c, double a) {
      return (int)(Math.clamp(a, 0, 1) * 255 + 0.5) << 24 | c & 0xffffff;
   }

   static int mix(int a, int b, double f) {
      int t = (int)(Math.clamp(f, 0, 1) * 256);
      int u = 256 - t;
      int rb = ((a & 0xff00ff) * u + (b & 0xff00ff) * t) >>> 8 & 0xff00ff;
      int g = ((a & 0xff00) * u + (b & 0xff00) * t) >>> 8 & 0xff00;
      return 0xff000000 | rb | g;
   }

   // Bevelled annulus. A signed colour of -1 is meaningful only on the rainbow path.
   void ring(double r, double w, double h, int color, int segments, boolean rainbow, double phase) {
      double ca = 1, sa = 0;
      int a = rim(color, rainbow, 0, phase);
      for (int i = 1; i <= segments; i++) {
         double u = (double)i / segments;
         double cb = Math.cos(TAU*u), sb = Math.sin(TAU*u);
         int b = rim(color, rainbow, u, phase);
         // top, bright upper bevel, coloured wall, dark lower bevel, underside and inner rim
         edge(solid, ca,sa,cb,sb, r-w,h,r+w*.5,h, mix(a,WHITE,.55),mix(b,WHITE,.55));
         edge(solid, ca,sa,cb,sb, r+w*.5,h,r+w,h*.38, mix(a,WHITE,.9),mix(b,WHITE,.9));
         edge(solid, ca,sa,cb,sb, r+w,h*.38,r+w,-h*.55, a,b);
         edge(solid, ca,sa,cb,sb, r+w,-h*.55,r+w*.6,-h, mix(a,INK,.55),mix(b,INK,.55));
         edge(solid, ca,sa,cb,sb, r+w*.6,-h,r-w,-h, mix(a,INK,.19),mix(b,INK,.19));
         edge(solid, ca,sa,cb,sb, r-w,-h,r-w,h, mix(a,WHITE,.22),mix(b,WHITE,.22));
         if (glow && detail > 0) {
            double spread = Math.max(4.8*Math.max(w,h), r*TAU*2.15/segments);
            flare(ca*r,0,sa*r,spread,a,.22*r*TAU/(segments*spread));
         }
         ca = cb;
         sa = sb;
         a = b;
      }
   }

   private static int rim(int color, boolean rainbow, double u, double phase) {
      int c = rainbow ? tint(-1, u + phase) : color;
      double s = Math.max(0, Math.cos(TAU*(u*2 - phase)));
      s *= s;
      return mix(c, WHITE, s*s*s*s * .72);
   }

   private static void edge(Part p, double ca, double sa, double cb, double sb,
                            double r0, double y0, double r1, double y1, int a, int b) {
      p.v(ca*r0,y0,sa*r0,a);
      p.v(ca*r1,y1,sa*r1,a);
      p.v(cb*r1,y1,sb*r1,b);
      p.v(cb*r0,y0,sb*r0,b);
   }

   // Revolved, faceted solids. A zero radius closes one end with triangles.
   void cut(int sides, double r0, double y0, double r1, double y1, int bottom, int top) {
      double ca = 1, sa = 0;
      for (int i = 1; i <= sides; i++) {
         double cb = Math.cos(i*TAU/sides), sb = Math.sin(i*TAU/sides);
         double shine = .35*(ca - sa) + (i % 2 == 0 ? .12 : -.13);
         int a = mix(bottom, shine > 0 ? WHITE : INK, Math.abs(shine));
         int b = mix(top, shine > 0 ? WHITE : INK, Math.abs(shine));
         solid.v(r0*ca,y0,r0*sa,a);
         solid.v(r0*cb,y0,r0*sb,a);
         solid.v(r1*cb,y1,r1*sb,b);
         solid.v(r1*ca,y1,r1*sa,b);
         ca = cb;
         sa = sb;
      }
   }

   void gem(double radius, double tall, int c) {
      int glint = mix(c, WHITE, .86);
      cut(4,0,-tall,radius,0,mix(c,INK,.36),c);
      cut(4,radius,0,0,tall,c,glint);
   }

   /** Four long points and short inset corners, with a raised centre on both faces. */
   void star(double radius, int c) {
      push().scale(radius);
      for (int i = 0; i < 8; i++) {
         double a = i*TAU/8, b = (i+1)*TAU/8;
         double r = i%2 == 0 ? 1 : .29, s = i%2 == 0 ? .29 : 1;
         int shade = i%2 == 0 ? mix(c,WHITE,.65) : mix(c,INK,.23);
         for (int side = -1; side <= 1; side += 2) {
            solid.tri(0,0,side*.26,WHITE, r*Math.cos(a),r*Math.sin(a),0,shade, s*Math.cos(b),s*Math.sin(b),0,shade);
         }
      }
      pop();
   }

   // Store one centre per glow. Expand each into a camera-facing sprite after
   // the world or GUI transform so the fade has no hard edge at grazing angles.
   void bloom(double r, int color, double strength) {
      if (glow && detail > 0) flare(0,0,0,r*1.28,color,strength);
   }

   private void flare(double x, double y, double z, double radius, int color, double strength) {
      if (flares.count == radii.length) radii = Arrays.copyOf(radii,radii.length*2);
      double scale = Math.sqrt(pose.m00()*pose.m00()+pose.m01()*pose.m01()+pose.m02()*pose.m02());
      radii[flares.count] = (float)(radius*scale);
      flares.v(x,y,z,alpha(color,strength));
   }
}
