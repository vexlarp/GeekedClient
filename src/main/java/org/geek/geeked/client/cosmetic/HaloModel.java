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
      int n = m.detail == 2 ? 56 : m.detail == 1 ? 36 : 20;
      switch (HaloConfig.haloStyle) {
         case 1 -> {
            // A pair of independently inclined orbits meet at opposing nodes.
            m.push().yaw(turn).pitch(.23);
            band(m,1,.046,.048,n,phase);
            stone(m,1,0,.115,colour(phase));
            stone(m,1,Math.PI,.115,colour(phase+.5));
            m.pop();
            m.push().yaw(-turn*.8).roll(.32);
            band(m,.82,.039,.037,n,phase+.38);
            m.pop();
         }
         case 2 -> {
            m.yaw(turn*.55);
            band(m,1,.073,.085,n,phase);
            crown(m,phase);
         }
         case 3 -> {
            m.push().yaw(turn).pitch(.06*wobble);
            band(m,.91,.059,.055,n,phase);
            m.pop();
            m.push().pitch(.19).yaw(-turn*1.65);
            for (int i = 0; i < 3; i++) {
               double a = i*TAU/3;
               int c = colour(phase+i/3.0);
               if (m.glow && m.detail > 0 && HaloConfig.spin > 0) comet(m,a,c);
               stone(m,1.32,a,.155,c);
            }
            m.pop();
         }
         case 4 -> {
            m.yaw(turn*.45);
            band(m,.96,.058,.068,n,phase);
            // Opposing crests keep a feathered silhouette on either side of the player.
            for (int side=-1; side<=1; side+=2) {
               m.push().move(side*.91,0,0).scale(side,1,1);
               for (int i = 0; i < 3; i++) {
                  int c = colour(phase+.08*i+(side+1)*.25);
                  m.push().move(.06*i,-.044*i,0).roll(-.73+i*.28).scale(.135,.82-i*.14,.074);
                  m.move(0,.82,0);
                  m.cut(4,0,-1,1,-.28,mix(c,INK,.45),c);
                  m.cut(4,1,-.28,0,1,c,WHITE);
                  m.pop();
               }
               m.star(.235,colour(phase));
               m.bloom(.42,colour(phase),.5);
               m.pop();
            }
            stone(m,.96,Math.PI*.5,.13,colour(phase+.25));
            stone(m,.96,-Math.PI*.5,.13,colour(phase+.75));
         }
         default -> {
            m.yaw(turn).pitch(wobble*.048);
            band(m,1,.076,.068,n,phase);
            for (int i = 0; i < 4; i++) {
               int c = colour(phase+i*.25);
               m.push().yaw(-i*TAU/4).move(1.09,0,0).yaw(Math.PI/2);
               m.star(i%2==0 ? .177 : .122,c);
               m.bloom(.34,c,.54);
               m.pop();
            }
         }
      }
   }

   private static int colour(double phase) {
      return tint(HaloConfig.haloColor, phase);
   }

   private static void band(Mesh m, double r, double w, double h, int n, double phase) {
      m.ring(r,w,h,colour(phase),n,HaloConfig.haloColor<0,phase);
   }

   private static void stone(Mesh m, double r, double a, double height, int c) {
      m.push().yaw(-a).move(r,0,0).yaw(.65);
      m.gem(height*.7,height,c);
      m.bloom(height*2.35,c,.5);
      m.pop();
   }

   private static void crown(Mesh m, double phase) {
      for (int i = 0; i < 8; i++) {
         int c = colour(phase+i/8.0);
         double h = i%2 == 0 ? .47 : .28;
         m.push().yaw(-i*TAU/8);
         // A folded triangular plate with a bright edge and a raised jewel at each tip.
         for (int side = -1; side <= 1; side += 2) {
            int face = side == 1 ? mix(c,INK,.35) : c;
            m.solid.tri(1.075,.046,0,face, .965,.046,side*.4,face, 1.04,h,0,mix(c,WHITE,.6));
            m.solid.tri(.965,.046,side*.4,WHITE, 1.04,h,0,WHITE, .986,.046,side*.335,c);
         }
         m.push().move(1.044,h,0).yaw(.69);
         m.gem(.082,.125,mix(c,WHITE,.47));
         m.bloom(.255,c,.45);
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
