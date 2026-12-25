package org.geek.geeked.client.relic;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class RelicConfig {
   public static final String[] STYLES = new String[]{"Mixed", "Crystal", "Rune Tablet", "Orb", "Shard", "Dagger", "Moon",
      "Gem", "Cube", "Gyro", "Star", "Heart", "Infinity", "Clean Mix"};
   private static final int FIRST_CLEAN = 7;
   public static boolean relics = true;
   public static boolean trails = true;
   public static boolean glow = true;
   public static boolean others = false;
   public static boolean firstPerson = true;
   public static int style = 0;
   public static int color = 0xB07CFF;
   public static int count = 4;
   public static float radius = 1.3F;
   public static float speed = 1.0F;
   public static float size = 1.0F;
   public static float height = 1.0F;

   /** True for the two styles that show a different relic in every place. */
   public static boolean mixed() { return style == 0 || style == STYLES.length-1; }

   /** Which relic stands in place {@code i}. */
   public static int kind(int i) {
      if (style == 0) return 1 + i%(FIRST_CLEAN-1);
      return mixed() ? FIRST_CLEAN + i%(STYLES.length-1-FIRST_CLEAN) : style;
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("geeked-relics.properties");
   }

   public static void load() {
      if (Files.exists(file())) {
         try (InputStream in = Files.newInputStream(file())) {
            Properties p = new Properties();
            p.load(in);
            relics = Boolean.parseBoolean(p.getProperty("relics", relics + ""));
            trails = Boolean.parseBoolean(p.getProperty("trails", trails + ""));
            glow = Boolean.parseBoolean(p.getProperty("glow", glow + ""));
            others = Boolean.parseBoolean(p.getProperty("others", others + ""));
            firstPerson = Boolean.parseBoolean(p.getProperty("firstPerson", firstPerson + ""));
            style = Math.floorMod(whole(p, "style", style), STYLES.length);
            color = whole(p, "rgb", color);
            count = Math.max(1, Math.min(8, whole(p, "count", count)));
            radius = num(p, "radius", radius, 0.6F, 2.5F);
            speed = num(p, "speed", speed, 0.0F, 3.0F);
            size = num(p, "size", size, 0.5F, 2.0F);
            height = num(p, "height", height, 0.5F, 1.5F);
         } catch (Exception e) {
         }
      }
   }

   public static void save() {
      Properties p = new Properties();
      p.setProperty("relics", relics + "");
      p.setProperty("trails", trails + "");
      p.setProperty("glow", glow + "");
      p.setProperty("others", others + "");
      p.setProperty("firstPerson", firstPerson + "");
      p.setProperty("style", style + "");
      p.setProperty("rgb", color + "");
      p.setProperty("count", count + "");
      p.setProperty("radius", radius + "");
      p.setProperty("speed", speed + "");
      p.setProperty("size", size + "");
      p.setProperty("height", height + "");
      try (OutputStream out = Files.newOutputStream(file())) {
         p.store(out, "Geeked floating relics");
      } catch (Exception e) {
      }
   }

   private static int whole(Properties p, String key, int fallback) {
      try {
         return Integer.parseInt(p.getProperty(key, "").trim());
      } catch (NumberFormatException e) {
         return fallback;
      }
   }

   private static float num(Properties p, String key, float fallback, float min, float max) {
      try {
         float v = Float.parseFloat(p.getProperty(key, "").trim());
         return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
      } catch (NumberFormatException e) {
         return fallback;
      }
   }
}
