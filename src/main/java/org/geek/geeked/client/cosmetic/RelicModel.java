package org.geek.geeked.client.cosmetic;

import org.geek.geeked.client.relic.RelicConfig;
import static org.geek.geeked.client.cosmetic.Mesh.*;

final class RelicModel {
   private static final double[] PLATE_X = {-.33,.33,.51,.51,.33,-.33,-.51,-.51};
   private static final double[] PLATE_Y = {-.84,-.84,-.64,.64,.84,.84,.64,-.64};
   private RelicModel() {}

   static void build(Mesh m, int id, double time, double orbit) {
      m.glow = RelicConfig.glow;
      int count = RelicConfig.count;
      double r = RelicConfig.radius;
      double scale = .185 * RelicConfig.size;
      for (int i = 0; i < count; i++) {
         double slot = i*TAU/count;
         double angle = orbit + slot + id*2.39996;
         double beat = time*1.72 + slot + id;
         double y = height(angle, beat, slot, scale);
         int c = tint(RelicConfig.color, i/(double)count + time*.105);
         int kind = RelicConfig.style == 0 ? 1 + i%(RelicConfig.STYLES.length-1) : RelicConfig.style;
         if (RelicConfig.trails && RelicConfig.speed > 0 && m.detail > 0) {
            trail(m,r,angle,beat,slot,scale,c);
         }
         m.push().move(Math.cos(angle)*r,y,Math.sin(angle)*r).scale(scale);
         // Flat pieces face outwards. Sway them gently so their relief is visible.
         double facing = Math.PI*.5-angle + .38*Math.sin(beat*.65);
         m.yaw(kind == 1 || kind == 3 || kind == 4 ? time*.94+slot : facing)
            .roll(.14*Math.sin(beat)).pitch(.14*Math.cos(beat));
         model(m,kind,c,beat);
         m.pop();
      }
   }

   private static double height(double angle, double beat, double slot, double scale) {
      double base = .99*RelicConfig.height;
      double wave = .18 * Math.sin(angle + slot*.5) + .105 * Math.sin(beat);
      return Math.max(scale*1.33+.045, base+wave);
   }

   private static void trail(Mesh m, double r, double angle, double beat, double slot, double scale, int c) {
      int n = m.detail == 2 ? 14 : 7;
      double span = Math.min(1.05, TAU*.77/RelicConfig.count) * Math.min(1, RelicConfig.speed);
      double width = .109*scale;
      double x = Math.cos(angle)*r, z = Math.sin(angle)*r, y = height(angle,beat,slot,scale);
      double w = width;
      int start = alpha(mix(c,WHITE,.6),.74);
      for (int j=1; j<=n; j++) {
         double t = (double)j/n, a = angle-span*t;
         double past = beat - 1.72*span*t/(.72*RelicConfig.speed);
         double nx = r*Math.cos(a), nz = r*Math.sin(a), ny = height(a,past,slot,scale);
         int end = alpha(mix(c,WHITE,.6*(1-t)),.74*(1-t)*(1-t));
         double next = width*(1-t);
         m.light.v(x,y-w,z,start);
         m.light.v(x,y+w,z,start);
         m.light.v(nx,ny+next,nz,end);
         m.light.v(nx,ny-next,nz,end);
         x = nx; y = ny; z = nz; w = next; start = end;
      }
   }

   static void model(Mesh m, int kind, int c, double beat) {
      int dark = mix(c,INK,.77), pale = mix(c,WHITE,.77);
      int trim = mix(GOLD,c,.24);
      switch (kind) {
         case 2 -> tablet(m,c,dark,pale,trim);
         case 3 -> orb(m,c,dark,pale,trim,beat);
         case 4 -> {
            // Three pieces of a fractured blade, split along a luminous seam.
            m.push().roll(-.29);
            blade(m,.31,.94,1.22,dark,pale);
            m.push().move(-.37,.14,0).roll(.48);
            blade(m,.146,.77,.49,c,pale);
            m.pop();
            m.push().move(.315,-.18,.08).roll(.26);
            blade(m,.128,.44,.68,dark,c);
            m.pop();
            m.push().move(0,.05,.29);
            m.star(.235,pale);
            m.pop();
            m.pop();
         }
         case 5 -> {
            // Pommel, leather grip, swept guard, then the two bevels of the blade.
            m.cut(6,.105,.36,.105,.9,dark,INK);
            m.push().move(0,.99,0);
            m.gem(.168,.185,trim);
            m.pop();
            m.push().move(0,.35,0).scale(1,1,.52);
            blade(m,.246,.04,1.57,c,pale);
            m.pop();
            for (int s=-1; s<=1; s+=2) {
               m.push().move(s*.25,.35,0).roll(s*1.21).scale(.13,.41,.13);
               m.gem(1,1,trim);
               m.pop();
            }
            m.push().move(0,.36,0);
            m.gem(.235,.26,c);
            m.bloom(.59,c,.47);
            m.pop();
         }
         case 6 -> moon(m,c,pale,trim,beat);
         default -> {
            // Long prism faces between the two cut ends distinguish this from a shard.
            m.cut(6,0,-1.03,.47,-.28,dark,c);
            m.cut(6,.47,-.28,.47,.45,c,mix(c,WHITE,.37));
            m.cut(6,.47,.45,0,1.08,c,WHITE);
            m.push().roll(.42);
            m.ring(.534,.05,.056,trim,m.detail > 0 ? 12 : 8,false,0);
            for (int s=-1; s<=1; s+=2) {
               m.push().move(s*.64,0,0);
               m.gem(.132,.22,pale);
               m.pop();
            }
            m.pop();
         }
      }
      m.bloom(1.48,c,.31+.06*Math.sin(beat));
   }

   private static void blade(Mesh m, double width, double up, double down, int c, int edge) {
      for (int side=-1; side<=1; side+=2) {
         for (int face=-1; face<=1; face+=2) {
            int flank = side == face ? mix(c,INK,.57) : c;
            m.solid.tri(0,up,0,edge, side*width,0,0,flank, 0,0,face*width,edge);
            m.solid.tri(0,-down,0,edge, side*width,0,0,flank, 0,0,face*width,edge);
         }
      }
   }

   private static void orb(Mesh m, int c, int dark, int pale, int trim, double beat) {
      int lon = m.detail == 2 ? 12 : 8;
      int lat = m.detail == 2 ? 8 : 4;
      for (int i=0; i<lat; i++) {
         double a = Math.PI*i/lat-Math.PI/2, b = Math.PI*(i+1)/lat-Math.PI/2;
         int low = i < lat/2 ? mix(dark,c,1+Math.sin(a)) : mix(c,pale,Math.sin(a));
         int high = i < lat/2 ? mix(dark,c,1+Math.sin(b)) : mix(c,pale,Math.sin(b));
         m.cut(lon,.62*Math.cos(a),.62*Math.sin(a),.62*Math.cos(b),.62*Math.sin(b),low,high);
      }
      m.push().roll(.48).pitch(.35);
      m.ring(.94,.048,.045,trim,m.detail > 0 ? lon*2 : 8,false,beat*.2);
      m.yaw(beat*1.2).move(.94,0,0);
      m.gem(.144,.17,pale);
      m.bloom(.44,c,.49);
      m.pop();
      if (m.detail > 0) {
         m.push().roll(-.86).pitch(-.37);
         m.ring(.81,.021,.022,pale,lon*2,false,0);
         m.pop();
      }
   }

   private static void tablet(Mesh m, int c, int dark, int pale, int trim) {
      for (int i=0; i<8; i++) {
         int j = (i+1)%8;
         double x = PLATE_X[i], y = PLATE_Y[i], u = PLATE_X[j], v = PLATE_Y[j];
         int metal = i%2 == 0 ? trim : mix(trim,INK,.5);
         m.solid.v(x,y,-.12,dark);
         m.solid.v(u,v,-.12,dark);
         m.solid.v(u,v,.12,metal);
         m.solid.v(x,y,.12,metal);
         for (int s=-1; s<=1; s+=2) {
            m.solid.v(x,y,s*.12,metal);
            m.solid.v(u,v,s*.12,metal);
            m.solid.v(.84*u,.86*v,s*.18,trim);
            m.solid.v(.84*x,.86*y,s*.18,trim);
            m.solid.tri(0,0,s*.18,dark, .84*u,.86*v,s*.18,INK, .84*x,.86*y,s*.18,INK);
         }
      }
      for (int face=-1; face<=1; face+=2) {
         m.push().move(0,0,.19*face).scale(1,1,face);
         for (int s=-1; s<=1; s+=2) {
            // Mitered corners meet exactly, with no overlapping coplanar strokes.
            m.solid.v(0,.64,0,c);
            m.solid.v(.32*s,.16,0,c);
            m.solid.v(.20*s,.16,0,pale);
            m.solid.v(0,.46,0,pale);
            m.solid.v(.32*s,.16,0,c);
            m.solid.v(0,-.26,0,pale);
            m.solid.v(0,-.09,0,pale);
            m.solid.v(.20*s,.16,0,pale);
            m.solid.v(.28*s,-.17,0,c);
            m.solid.v(.28*s,-.28,0,c);
            m.solid.v(.045*s,-.48,0,pale);
            m.solid.v(.045*s,-.36,0,pale);
         }
         m.solid.v(-.045,-.20,0,pale);
         m.solid.v(.045,-.20,0,pale);
         m.solid.v(.045,-.60,0,pale);
         m.solid.v(-.045,-.60,0,pale);
         m.push().move(0,.16,.012);
         m.star(.141,pale);
         m.move(0,0,.115).bloom(.48,c,.39);
         m.pop();
         m.pop();
      }
   }

   private static void moon(Mesh m, int c, int pale, int trim, double beat) {
      m.push().roll(-.36);
      int n = m.detail > 0 ? 20 : 10;
      // The outside arc and the inset curve share both endpoints.
      for (int i=0; i<n; i++) {
         double a = Math.PI*i/n, b = Math.PI*(i+1)/n;
         double y = .96*Math.cos(a), v = .96*Math.cos(b);
         double x = .4-1.22*Math.sin(a), u = .4-1.22*Math.sin(b);
         double ix = .4-.64*Math.sin(a), iu = .4-.64*Math.sin(b);
         double z = .17*Math.sin(a), w = .17*Math.sin(b);
         for (int s=-1; s<=1; s+=2) {
            m.solid.v(x,y,0,trim);
            m.solid.v(u,v,0,trim);
            m.solid.v(u+.14*Math.sin(b),v,s*w,c);
            m.solid.v(x+.14*Math.sin(a),y,s*z,c);
            m.solid.v(x+.14*Math.sin(a),y,s*z,c);
            m.solid.v(u+.14*Math.sin(b),v,s*w,c);
            m.solid.v(iu,v,0,pale);
            m.solid.v(ix,y,0,pale);
         }
      }
      m.move(.32,.08*Math.sin(beat),0).roll(.36);
      m.star(.405,trim);
      m.bloom(.7,pale,.38);
      m.pop();
   }
}
