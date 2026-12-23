package org.geek.geeked.client.clean;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

public final class CleanConfig {
   private static final Set<String> ON = new HashSet<>();
   public static int hudCount;
   public static final List<List<String>> groups = new ArrayList<>();
   public static final Map<String, int[]> positions = new HashMap<>();
   public static boolean selfOutline = true;
   public static int outlineRgb = 0xC9B8FF;
   public static boolean payments = true;
   public static boolean learnLog = true;
   public static String payRegex = "(?i)(?:you\\s+(?:have\\s+)?(?:received|were\\s+paid)|received|paid\\s+you|sold\\b.*?\\bfor)\\D{0,12}\\$?\\s*([0-9][0-9,]*(?:\\.[0-9]+)?\\s*[KMBTkmbt]?)";
   public static String taxRegex = "(?i)\\btax\\b\\D{0,12}\\$?\\s*([0-9][0-9,]*(?:\\.[0-9]+)?\\s*[KMBTkmbt]?)";
   public static boolean calm = false;
   public static boolean flashyOff = false;
   public static String snapshot = "";

   private CleanConfig() {
   }

   public static boolean on(String id) {
      return ON.contains(id);
   }

   public static void toggle(String id) {
      if (!ON.remove(id)) {
         ON.add(id);
      }
      hudCount = ON.size();
   }

   public static int posX(String id, int fallback) {
      int[] p = positions.get(id);
      return p == null ? fallback : p[0];
   }

   public static int posY(String id, int fallback) {
      int[] p = positions.get(id);
      return p == null ? fallback : p[1];
   }

   public static void setPos(String id, int x, int y) {
      int[] p = positions.get(id);
      if (p == null) {
         positions.put(id, new int[]{x, y});
      } else {
         p[0] = x;
         p[1] = y;
      }
   }

   public static List<String> groupContaining(String id) {
      for (List<String> g : groups) {
         if (g.contains(id)) {
            return g;
         }
      }
      return null;
   }

   public static List<String> groupStarting(String id) {
      for (List<String> g : groups) {
         if (g.get(0).equals(id)) {
            return g;
         }
      }
      return null;
   }

   public static void ungroup() {
      groups.clear();
   }

   public static void resetPositions() {
      positions.clear();
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("geeked-clean.properties");
   }

   private static boolean flag(Properties p, String k, boolean d) {
      String v = p.getProperty(k);
      return v == null ? d : Boolean.parseBoolean(v.trim());
   }

   private static int num(Properties p, String k, int d) {
      try {
         return Integer.parseInt(p.getProperty(k, "").trim());
      } catch (NumberFormatException e) {
         return d;
      }
   }

   public static void load() {
      Properties p = new Properties();
      try (InputStream in = Files.newInputStream(file())) {
         p.load(in);
      } catch (Exception e) {
         return;
      }
      ON.clear();
      positions.clear();
      groups.clear();
      for (String name : p.stringPropertyNames()) {
         if (name.startsWith("group.")) {
            List<String> members = new ArrayList<>(Arrays.asList(p.getProperty(name).split(",")));
            if (members.size() > 1) {
               groups.add(members);
            }
         } else if (name.startsWith("hud.") && Boolean.parseBoolean(p.getProperty(name).trim())) {
            ON.add(name.substring(4));
         } else if (name.length() > 6 && name.startsWith("pos.") && name.endsWith(".x")) {
            String id = name.substring(4, name.length() - 2);
            positions.put(id, new int[]{num(p, name, 0), num(p, "pos." + id + ".y", 0)});
         }
      }
      hudCount = ON.size();
      selfOutline = flag(p, "selfOutline", selfOutline);
      outlineRgb = num(p, "outlineRgb", outlineRgb) & 0xFFFFFF;
      payments = flag(p, "payments", payments);
      learnLog = flag(p, "learnLog", learnLog);
      payRegex = p.getProperty("payRegex", payRegex);
      taxRegex = p.getProperty("taxRegex", taxRegex);
      calm = flag(p, "calm", calm);
      flashyOff = flag(p, "flashyOff", flashyOff);
      snapshot = p.getProperty("snapshot", snapshot);
   }

   public static void save() {
      Properties p = new Properties();
      for (String id : ON) {
         p.setProperty("hud." + id, "true");
      }
      positions.forEach((id, v) -> {
         p.setProperty("pos." + id + ".x", Integer.toString(v[0]));
         p.setProperty("pos." + id + ".y", Integer.toString(v[1]));
      });
      for (int i = 0; i < groups.size(); i++) {
         p.setProperty("group." + i, String.join(",", groups.get(i)));
      }
      p.setProperty("selfOutline", Boolean.toString(selfOutline));
      p.setProperty("outlineRgb", Integer.toString(outlineRgb));
      p.setProperty("payments", Boolean.toString(payments));
      p.setProperty("learnLog", Boolean.toString(learnLog));
      p.setProperty("payRegex", payRegex);
      p.setProperty("taxRegex", taxRegex);
      p.setProperty("calm", Boolean.toString(calm));
      p.setProperty("flashyOff", Boolean.toString(flashyOff));
      p.setProperty("snapshot", snapshot);
      try {
         Path path = file();
         Files.createDirectories(path.getParent());
         try (OutputStream out = Files.newOutputStream(path)) {
            p.store(out, "Geeked clean pack");
         }
      } catch (Exception e) {
         System.err.println("[Geeked] Could not save clean settings: " + e.getMessage());
      }
   }
}
