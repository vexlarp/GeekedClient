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
   private static final double[][] WHEELS = new double[97][];
   private float[] rim = new float[768];
   private int[] rimColour = new int[256];
   boolean glow;
   /** The close-up in menus is drawn upside down, so its light has to be turned over as well. */
   boolean flipped;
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

   // One soft studio light from above. Normals follow the pose, so a turning piece catches the light.
   int shade(int c, double nx, double ny, double nz) {
      double x = pose.m00()*nx + pose.m10()*ny + pose.m20()*nz;
      double y = pose.m01()*nx + pose.m11()*ny + pose.m21()*nz;
      double z = pose.m02()*nx + pose.m12()*ny + pose.m22()*nz;
      double k = 1/Math.max(1e-6, Math.sqrt(x*x + y*y + z*z));
      x *= k;
      y *= flipped ? -k : k;
      z *= flipped ? -k : k;
      double h = .5 + .5*(.36*x + .80*y + .48*z);
      int tone = h < .5 ? mix(mix(c,INK,.66),c,h*2) : mix(c,WHITE,(h-.5)*.92);
      double s = Math.max(0, .24*x + .62*y + .747*z);
      s *= s; s *= s; s *= s; s *= s;
      return mix(tone, WHITE, s*s*.9);
   }

   private void lit(double x, double y, double z, double nx, double ny, double nz, int c) {
      solid.v(x,y,z,shade(c,nx,ny,nz));
   }

   /** One flat facet, lit on the side that faces away from the middle of the piece. */
   void facet(double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz, int c) {
      double ux = bx-ax, uy = by-ay, uz = bz-az, vx = cx-ax, vy = cy-ay, vz = cz-az;
      double nx = uy*vz-uz*vy, ny = uz*vx-ux*vz, nz = ux*vy-uy*vx;
      if (nx*(ax+bx+cx) + ny*(ay+by+cy) + nz*(az+bz+cz) < 0) { nx = -nx; ny = -ny; nz = -nz; }
      int tone = shade(c,nx,ny,nz);
      solid.tri(ax,ay,az,tone, bx,by,bz,mix(tone,c,.18), cx,cy,cz,mix(tone,WHITE,.10));
   }

   /** Cosines and sines of a circle cut into {@code n} steps, kept because the same few are needed every frame. */
   private static double[] wheel(int n) {
      double[] w = WHEELS[n];
      if (w == null) {
         w = new double[(n+1)*2];
         for (int i = 0; i <= n; i++) {
            w[i*2] = Math.cos(TAU*i/n);
            w[i*2+1] = Math.sin(TAU*i/n);
         }
         WHEELS[n] = w;
      }
      return w;
   }

   private void room(int points) {
      if (rimColour.length >= points) return;
      rim = new float[points*3];
      rimColour = new int[points];
   }

   // Keeps the last slice of a surface, and joins each new point to it.
   private void weave(int i, int k, int across, double x, double y, double z, int c) {
      int at = k*3, old = (across+1+k)*3;
      if (k == 0 && i > 0) {
         System.arraycopy(rim,0,rim,(across+1)*3,(across+1)*3);
         System.arraycopy(rimColour,0,rimColour,across+1,across+1);
      }
      rim[at] = (float)x; rim[at+1] = (float)y; rim[at+2] = (float)z;
      rimColour[k] = c;
      if (i == 0 || k == 0) return;
      solid.v(rim[old-3],rim[old-2],rim[old-1],rimColour[across+k]);
      solid.v(rim[old],rim[old+1],rim[old+2],rimColour[across+1+k]);
      solid.v(x,y,z,c);
      solid.v(rim[at-3],rim[at-2],rim[at-1],rimColour[k-1]);
   }

   /** A smooth ring lying flat. {@code w} is half its width and {@code h} half its height. */
   void torus(double r, double w, double h, int color, int segments, int sides, boolean rainbow, double phase) {
      room((sides+1)*2);
      double[] around = wheel(segments), across = wheel(sides);
      for (int i = 0; i <= segments; i++) {
         double u = (double)i/segments, ca = around[i*2], sa = around[i*2+1];
         int c = rainbow ? tint(-1,u+phase) : color;
         for (int k = 0; k <= sides; k++) {
            double p = across[k*2], q = across[k*2+1];
            weave(i,k,sides,(r+w*p)*ca,h*q,(r+w*p)*sa,shade(c,p*h*ca,q*w,p*h*sa));
         }
      }
   }

   void sphere(double r, int c) {
      // Beads need far fewer faces than a sphere anyone looks at closely.
      int lon = r < .07 ? 6 : detail == 2 ? 14 : 8, lat = r < .07 ? 4 : detail == 2 ? 9 : 5;
      double[] around = wheel(lon), down = wheel(lat*2);
      room((lon+1)*2);
      for (int i = 0; i <= lat; i++) {
         double y = down[i*2], s = down[i*2+1];
         for (int k = 0; k <= lon; k++) {
            double x = s*around[k*2], z = s*around[k*2+1];
            weave(i,k,lon,r*x,r*y,r*z,shade(c,x,y,z));
         }
      }
   }

   interface Curve { double at(double t); }

   /** A round tube along a curve that stays close to the XY plane. */
   void tube(Curve px, Curve py, Curve pz, Curve radius, int from, int to, int segments, int sides) {
      room((sides+1)*2);
      double[] across = wheel(sides);
      for (int i = 0; i <= segments; i++) {
         double t = (double)i/segments, e = .004;
         double tx = px.at(t+e)-px.at(t-e), ty = py.at(t+e)-py.at(t-e);
         double k = 1/Math.max(1e-9, Math.hypot(tx,ty)), nx = ty*k, ny = -tx*k;
         double x = px.at(t), y = py.at(t), z = pz.at(t), r = radius.at(t);
         int c = mix(from,to,t);
         for (int s = 0; s <= sides; s++) {
            double p = across[s*2], q = across[s*2+1];
            weave(i,s,sides,x+r*p*nx,y+r*p*ny,z+r*q,shade(c,p*nx,p*ny,q));
         }
      }
   }

   /** A feather: narrow at the root, full in the middle and pointed at the tip, with a raised spine. */
   void feather(double length, double width, double bend, int root, int tip) {
      int n = detail == 2 ? 12 : detail == 1 ? 7 : 4;
      for (int side = -1; side <= 1; side += 2) {
         for (int face = -1; face <= 1; face += 2) {
            double x = 0, y = 0, w = 0;
            int edge = 0, spine = 0;
            for (int i = 0; i <= n; i++) {
               double t = (double)i/n, u = bend*length*t*t, v = length*t;
               double half = width*Math.pow(Math.sin(Math.PI*(.10+.90*Math.pow(t,.86))),.72);
               if (i == n) half = 0;
               int c = mix(root,tip,t);
               int e = mix(shade(c,side*.75,.15,face*.65),WHITE,.16), s = shade(c,side*.18,.1,face);
               if (i > 0) {
                  solid.v(x,y,face*w*.30,spine);
                  solid.v(x+side*w,y,0,edge);
                  solid.v(u+side*half,v,0,e);
                  solid.v(u,v,face*half*.30,s);
               }
               x = u; y = v; w = half; edge = e; spine = s;
            }
         }
      }
   }

   /** Light spilling off a ring: brightest at the metal and gone at {@code spread}. */
   void aura(double r, double spread, int color, double strength, boolean rainbow, double phase) {
      if (!glow || detail == 0) return;
      int n = detail == 2 ? 48 : 28;
      double[] around = wheel(n);
      for (int i = 0; i < n; i++) {
         double u = (double)i/n, v = (double)(i+1)/n;
         double ca = around[i*2], sa = around[i*2+1], cb = around[i*2+2], sb = around[i*2+3];
         int a = alpha(rainbow ? tint(-1,u+phase) : color,strength), b = alpha(rainbow ? tint(-1,v+phase) : color,strength);
         for (int s = 0; s < 4; s++) {
            double away = s < 2 ? (s*2-1)*spread : 0, up = s > 1 ? (s*2-5)*spread*.8 : 0;
            light.v(ca*r,0,sa*r,a);
            light.v(cb*r,0,sb*r,b);
            light.v(cb*(r+away),up,sb*(r+away),b & 0xffffff);
            light.v(ca*(r+away),up,sa*(r+away),a & 0xffffff);
         }
      }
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
