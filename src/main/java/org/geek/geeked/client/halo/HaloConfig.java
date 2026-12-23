package org.geek.geeked.client.halo;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class HaloConfig {
   public static final String[] HALO_STYLES = new String[]{"Classic", "Double", "Crown", "Orbit", "Seraph"};
   public static final String[] CIRCLE_STYLES = new String[]{"Ripple", "Double Ripple", "Rune"};
   public static final String[] COLORS = new String[]{"Gold", "White", "Purple", "Cyan", "Pink", "Red", "Rainbow", "Theme"};
   public static boolean halo = true;
   public static boolean circles = true;
   public static boolean landing = true;
   public static boolean glow = true;
   public static boolean others = false;
   public static boolean firstPerson = false;
   public static int haloStyle = 0;
   public static int haloColor = 16766034;
   public static int circleStyle = 0;
   public static int circleColor = 10185727;
   public static float size = 1.0F;
   public static float height = 1.0F;
   public static float spin = 1.0F;
   public static float radius = 1.4F;
   public static float duration = 0.8F;

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("geeked-halos.properties");
   }

   public static void load() {
      if (Files.exists(file())) {
         try (InputStream in = Files.newInputStream(file())) {
            Properties p = new Properties();
            p.load(in);
            halo = bool(p, "halo", halo);
            circles = bool(p, "circles", circles);
            landing = bool(p, "landing", landing);
            glow = bool(p, "glow", glow);
            others = bool(p, "others", others);
            firstPerson = bool(p, "firstPerson", firstPerson);
            haloStyle = index(p, "haloStyle", haloStyle, HALO_STYLES.length);
            haloColor = whole(p, "haloRgb", haloColor);
            circleStyle = index(p, "circleStyle", circleStyle, CIRCLE_STYLES.length);
            circleColor = whole(p, "circleRgb", circleColor);
            size = num(p, "size", size, 0.5F, 2.0F);
            height = num(p, "height", height, 0.5F, 2.0F);
            spin = num(p, "spin", spin, 0.0F, 3.0F);
            radius = num(p, "radius", radius, 0.6F, 3.0F);
            duration = num(p, "duration", duration, 0.3F, 2.0F);
         } catch (Exception var5) {
         }
      }
   }

   public static void save() {
      Properties p = new Properties();
      p.setProperty("halo", halo + "");
      p.setProperty("circles", circles + "");
      p.setProperty("landing", landing + "");
      p.setProperty("glow", glow + "");
      p.setProperty("others", others + "");
      p.setProperty("firstPerson", firstPerson + "");
      p.setProperty("haloStyle", haloStyle + "");
      p.setProperty("haloRgb", haloColor + "");
      p.setProperty("circleStyle", circleStyle + "");
      p.setProperty("circleRgb", circleColor + "");
      p.setProperty("size", size + "");
      p.setProperty("height", height + "");
      p.setProperty("spin", spin + "");
      p.setProperty("radius", radius + "");
      p.setProperty("duration", duration + "");

      try (OutputStream out = Files.newOutputStream(file())) {
         p.store(out, "Geeked halos and jump circles");
      } catch (Exception var6) {
      }
   }

   private static boolean bool(Properties p, String key, boolean fallback) {
      return Boolean.parseBoolean(p.getProperty(key, fallback + ""));
   }

   private static int whole(Properties p, String key, int fallback) {
      try {
         return Integer.parseInt(p.getProperty(key, "").trim());
      } catch (NumberFormatException var4) {
         return fallback;
      }
   }

   private static int index(Properties p, String key, int fallback, int count) {
      return Math.floorMod(whole(p, key, fallback), count);
   }

   private static float num(Properties p, String key, float fallback, float min, float max) {
      try {
         float value = Float.parseFloat(p.getProperty(key, "").trim());
         return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
      } catch (NumberFormatException var6) {
         return fallback;
      }
   }
}
