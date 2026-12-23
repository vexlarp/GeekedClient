package org.geek.geeked.client.clean;

import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.MenuConfig;
import org.geek.geeked.client.halo.HaloConfig;
import org.geek.geeked.client.relic.RelicConfig;

/**
 * One switch for every flashy thing. ON  = remember current values, turn them all off.
 * OFF = put back exactly what the player had. Survives restarts (snapshot is saved).
 */
public final class CleanMode {
   private CleanMode() {
   }

   public static boolean active() {
      return CleanConfig.flashyOff;
   }

   public static void toggle() {
      if (!CleanConfig.flashyOff) {
         CleanConfig.snapshot = bits(GeekedConfig.wings, GeekedConfig.trails, GeekedConfig.hitSparks, GeekedConfig.coverGlow,
            GeekedConfig.atmosphere, MenuConfig.motionBlur, HaloConfig.halo, HaloConfig.circles, CleanConfig.calm, RelicConfig.relics);
         GeekedConfig.wings = false;
         GeekedConfig.trails = false;
         GeekedConfig.hitSparks = false;
         GeekedConfig.coverGlow = false;
         GeekedConfig.atmosphere = false;
         MenuConfig.motionBlur = false;
         HaloConfig.halo = false;
         HaloConfig.circles = false;
         RelicConfig.relics = false;
         CleanConfig.calm = true;
         CleanConfig.flashyOff = true;
      } else {
         String s = CleanConfig.snapshot;
         if (s.length() >= 9) {
            GeekedConfig.wings = s.charAt(0) == '1';
            GeekedConfig.trails = s.charAt(1) == '1';
            GeekedConfig.hitSparks = s.charAt(2) == '1';
            GeekedConfig.coverGlow = s.charAt(3) == '1';
            GeekedConfig.atmosphere = s.charAt(4) == '1';
            MenuConfig.motionBlur = s.charAt(5) == '1';
            HaloConfig.halo = s.charAt(6) == '1';
            HaloConfig.circles = s.charAt(7) == '1';
            CleanConfig.calm = s.charAt(8) == '1';
         }
         if (s.length() >= 10) RelicConfig.relics = s.charAt(9) == '1';
         CleanConfig.flashyOff = false;
      }
      GeekedConfig.save();
      MenuConfig.save();
      HaloConfig.save();
      RelicConfig.save();
      CleanConfig.save();
   }

   private static String bits(boolean... v) {
      StringBuilder b = new StringBuilder();
      for (boolean x : v) {
         b.append(x ? '1' : '0');
      }
      return b.toString();
   }
}
