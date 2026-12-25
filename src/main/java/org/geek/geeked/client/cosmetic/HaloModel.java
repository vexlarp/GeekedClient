package org.geek.geeked.client.cosmetic;

import org.geek.geeked.client.halo.HaloConfig;
import static org.geek.geeked.client.cosmetic.Mesh.*;

final class HaloModel {
   private HaloModel() {}

   static void build(Mesh m, double eye, int id, double time, double turn) {
      m.glow = HaloConfig.glow;
      double size = .32*HaloConfig.size;
      double wobble = Math.sin(time*1.35 + id);
      double lift = Math.max(.42*HaloConfig.height, .20 + size*.33);
      m.push().move(0, eye + lift + .018*wobble, 0).scale(size);
      shape(m, time, turn, wobble);
      m.pop();
   }

   static void shape(Mesh m, double time, double turn, double wobble) {
      double phase = time*.12;
      switch (HaloConfig.haloStyle) {
         case 1 -> {
            // Two slim rings lean through each other, with a pearl where they cross.
            for (int i = 0; i < 2; i++) {
               int side = i*2-1;
               m.push().yaw(turn*.6).roll(side*(.27+.02*wobble));
               ring(m,1,.040,.036,phase+i*.42);
               aura(m,1,.17,.30,phase+i*.42);
               m.pop();
            }
            m.push().yaw(turn*.6);
            for (int s = -1; s <= 1; s += 2) pearl(m,0,0,s,.088,colour(phase+.2+s*.2));
            m.pop();
         }
         case 2 -> {
            m.yaw(turn*.45);
            crown(m,phase);
         }
         case 3 -> {
            // A small sun ring with three planets on one thin tilted path.
            m.push().yaw(turn*.5).pitch(.05*wobble);
            ring(m,.80,.050,.042,phase);
            aura(m,.80,.19,.38,phase);
            m.pop();
            m.push().pitch(.20).roll(.10).yaw(-turn*1.2);
            ring(m,1.32,.009,.009,phase+.5);
            for (int i = 0; i < 3; i++) {
               double a = i*TAU/3;
               int c = colour(phase+i/3.0);
               if (m.glow && m.detail > 0 && HaloConfig.spin > 0) comet(m,a,c);
               m.push().yaw(-a).move(1.32,0,0);
               m.sphere(.135-.026*i,c);
               if (i == 1) {
                  m.push().roll(.45).pitch(.3);
                  m.torus(.205,.040,.007,mix(c,WHITE,.45),m.detail == 2 ? 24 : 14,4,false,0);
                  m.pop();
               }
               m.bloom(.30,c,.42);
               m.pop();
            }
            m.pop();
         }
         case 4 -> {
            // Four long feathers fan out from each side of the ring.
            m.yaw(Math.sin(turn*.35)*.35);
            ring(m,.86,.046,.042,phase);
            ring(m,.72,.010,.010,phase+.3);
            aura(m,.86,.20,.40,phase);
            for (int side = -1; side <= 1; side += 2) {
               m.push().scale(side,1,1).move(.86,.01,0);
               for (int i = 3; i >= 0; i--) {
                  int c = colour(phase+.07*i+(side+1)*.25);
                  double beat = .045*Math.sin(time*1.7-i*.45);
                  m.push().move(-.02*i,.03-.022*i,-.03*i).roll(-.50-i*.33-beat);
                  m.feather(.94-.115*i,.125-.008*i,.22,mix(c,WHITE,.10),mix(c,WHITE,.72));
                  m.pop();
               }
               pearl(m,0,0,0,.082,colour(phase+.1));
               m.pop();
            }
         }
         default -> {
            // One polished ring, a hairline inside it and the light it gives off.
            m.yaw(turn).pitch(wobble*.048);
            ring(m,1,.070,.056,phase);
            ring(m,.825,.011,.011,phase+.25);
            aura(m,1,.27,.46,phase);
         }
      }
   }

   private static int colour(double phase) {
      return tint(HaloConfig.haloColor, phase);
   }

   private static void ring(Mesh m, double r, double w, double h, double phase) {
      int n = m.detail == 2 ? 52 : m.detail == 1 ? 32 : 20;
      int sides = w < .02 || h < .03 ? 4 : m.detail == 2 ? 8 : 6;
      m.torus(r,w,h,colour(phase),n,sides,HaloConfig.haloColor<0,phase);
   }

   private static void aura(Mesh m, double r, double spread, double strength, double phase) {
      m.aura(r,spread,colour(phase),strength,HaloConfig.haloColor<0,phase);
   }

   private static void pearl(Mesh m, double x, double y, double z, double r, int c) {
      m.push().move(x,y,z);
      m.sphere(r,mix(c,WHITE,.45));
      m.bloom(r*3,c,.45);
      m.pop();
   }

   private static void crown(Mesh m, double phase) {
      ring(m,1,.040,.092,phase);
      for (int s = -1; s <= 1; s += 2) {
         m.push().move(0,s*.098,0);
         ring(m,1,.060,.022,phase+.08);
         m.pop();
      }
      aura(m,1,.20,.32,phase);
      for (int i = 0; i < 10; i++) {
         int c = colour(phase+i/10.0);
         boolean tall = i%2 == 0;
         double h = tall ? .54 : .33, thick = tall ? .076 : .056;
         m.push().yaw(-i*TAU/10);
         // Each point swells, leans out a little and narrows to a pearl.
         m.tube(t -> 1+.13*t*t, t -> .09+h*t, t -> 0, t -> thick*(1-t)*(1+.5*t)+.012,
            c, mix(c,WHITE,.5), m.detail == 2 ? 6 : 3, m.detail == 2 ? 7 : 5);
         m.push().move(1.13,.09+h+.02,0);
         m.sphere(tall ? .056 : .042,mix(c,WHITE,.6));
         if (tall) m.bloom(.17,c,.4);
         m.pop();
         m.yaw(-TAU/20);
         m.push().move(1.042,0,0);
         m.sphere(.040,mix(c,WHITE,.7));
         m.pop();
         m.pop();
      }
   }

   private static void comet(Mesh m, double a, int c) {
      for (int i=0; i<12; i++) {
         double t = i/12.0, s = (i+1)/12.0;
         double x = a-t*1.28, y = a-s*1.28;
         int b0 = alpha(c,(1-t)*.75), b1 = alpha(c,(1-s)*.75);
         m.light.v(Math.cos(x)*1.32,.055*(1-t),Math.sin(x)*1.32,b0);
         m.light.v(Math.cos(x)*1.32,-.055*(1-t),Math.sin(x)*1.32,b0);
         m.light.v(Math.cos(y)*1.32,-.055*(1-s),Math.sin(y)*1.32,b1);
         m.light.v(Math.cos(y)*1.32,.055*(1-s),Math.sin(y)*1.32,b1);
      }
   }
}
