package org.geek.geeked.client;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class MenuConfig {
   public static final String[] LAYOUTS = {"Side buttons", "Compact", "Top buttons"};
   public static int layout = 2;
   public static boolean fullbright;
   public static boolean motionBlur;
   public static int blurStrength = 5;
   public static int accentRgb = 9133302;
   public static int wingRgb = 16052479;

   private MenuConfig() {
   }

   private static int number(Properties p, String key, int fallback) {
      try {
         return Integer.parseInt(p.getProperty(key, "").trim());
      } catch (NumberFormatException var4) {
         return fallback;
      }
   }

   private static int rgb(Properties p, String key, int fallback) {
      return number(p, key, fallback) & 16777215;
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("geeked-menu.properties");
   }

   private static void load() {
      Properties p = new Properties();

      try (InputStream in = Files.newInputStream(file())) {
         p.load(in);
      } catch (Exception var6) {
         return;
      }

      fullbright = Boolean.parseBoolean(p.getProperty("fullbright", "false").trim());
      int saved = number(p, "layout", 2);
      layout = saved >= 0 && saved < LAYOUTS.length ? saved : 2;
      motionBlur = Boolean.parseBoolean(p.getProperty("motionBlur", "false").trim());
      blurStrength = Math.max(1, Math.min(10, number(p, "blurStrength", blurStrength)));
      accentRgb = rgb(p, "accentRgb", accentRgb);
      wingRgb = rgb(p, "wingRgb", wingRgb);
   }

   public static void save() {
      Properties p = new Properties();
      p.setProperty("fullbright", Boolean.toString(fullbright));
      p.setProperty("layout", Integer.toString(layout));
      p.setProperty("motionBlur", Boolean.toString(motionBlur));
      p.setProperty("blurStrength", Integer.toString(blurStrength));
      p.setProperty("accentRgb", Integer.toString(accentRgb));
      p.setProperty("wingRgb", Integer.toString(wingRgb));

      try (OutputStream out = Files.newOutputStream(file())) {
         p.store(out, "Geeked menu");
      } catch (Exception var6) {
      }
   }

   static {
      load();
   }
}
