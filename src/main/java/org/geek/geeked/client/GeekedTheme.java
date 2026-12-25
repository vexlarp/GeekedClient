package org.geek.geeked.client;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

public final class GeekedTheme {
   public static final int[] ACCENTS = new int[]{-7643914, -12877066, -1292135, -1096636, -14498466};
   // Keep saved numeric theme IDs compatible. The visual selector lists Glass first.
   public static final String[] THEMES = {"Solid", "Flat", "Liquid Glass", "Outline"};
   public static final int[] DISPLAY_ORDER = {2, 0, 1, 3};
   private static final Map<Long, Integer> CACHE = new HashMap<>();

   private GeekedTheme() {
   }

   /** Keep the user's hue but leave enough contrast for white control labels. */
   public static int button(int rgb) {
      int color=0xff000000|rgb;
      float luminance=.2126f*(rgb>>16&255)+.7152f*(rgb>>8&255)+.0722f*(rgb&255);
      return luminance>119 ? GeekedGfx.blend(color,0xff000000,1-119/luminance) : color;
   }

   private static float hue(int color) {
      return Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null)[0];
   }

   public static int tint(int color) {
      if (MenuConfig.accentRgb == 9133302) {
         return color;
      } else {
         long key = (long)MenuConfig.accentRgb << 32 | color & 16777215;
         Integer rgb = CACHE.get(key);
         if (rgb == null) {
            if (CACHE.size() > 2048) {
               CACHE.clear();
            }

            rgb = shift(color & 16777215);
            CACHE.put(key, rgb);
         }

         return rgb | color & 0xFF000000;
      }
   }

   private static int shift(int color) {
      float[] hsb = Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null);
      if (!(hsb[1] < 0.08F) && !(hsb[0] < 0.66F) && !(hsb[0] > 0.8F)) {
         int rgb = MenuConfig.accentRgb;
         float[] pick = Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
         return Color.HSBtoRGB(hsb[0] + pick[0] - hue(ACCENTS[0]), hsb[1] * Math.min(1.0F, pick[1] * 1.4F), hsb[2] * (0.4F + 0.6F * pick[2])) & 16777215;
      } else {
         return color;
      }
   }

   public static int surface(int color) {
      color = tint(color);
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      if (Math.max(r, Math.max(g, b)) >= 64) {
         return color;
      } else if (GeekedConfig.theme == 1) {
         return color & 0xFF000000 | r * 2 / 5 << 16 | g * 2 / 5 << 8 | b * 2 / 5;
      } else {
         return GeekedConfig.theme == 2 ? GeekedGfx.withAlpha(color, 0.65F) : color;
      }
   }
}
