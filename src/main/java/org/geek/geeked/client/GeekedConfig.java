package org.geek.geeked.client;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;


public final class GeekedConfig {
   public static volatile boolean spotifyHud = false;
   public static volatile boolean lyrics = true;
   public static volatile boolean audioSync = true;
   public static int lyricColour = 0x70ffff;
   public static int lyricEndColour = 0x3282ff;
   public static boolean lyricGradient = true;
   public static int lyricOffsetMs = 0;
   /** 0 = regular card, 1 = vinyl, 2 = lyrics in the sky, 3 = up close 3D */
   public static volatile int spotifyMode = 0;
   public static boolean atmosphere = false;
   /** Which SkyStyle the Atmosphere module shows. */
   public static int sky = 0;
   public static boolean streamMode = false;
   public static boolean streamFullSky = false;
   public static boolean streamOthers = false;
   private static final int[] STREAM_FPS = {120, 144, 165, 180, 240, 0, 60, 90};
   private static int streamLimit;

   public static int fpsCeiling() { return STREAM_FPS[streamLimit]; }

   public static void cycleFps() { streamLimit = (streamLimit + 1) % STREAM_FPS.length; }

   public static int limitFps(int game) {
      int cap = fpsCeiling();
      return streamMode && cap > 0 ? Math.min(game, cap) : game;
   }

   public static boolean localOnly() { return streamMode && !streamOthers; }
   public static boolean lightSky() { return streamMode && !streamFullSky; }
   public static int hudX = 8;
   public static int hudY = 8;
   public static float hudScale = 1.0F;
   public static int accent = 0;
   public static int theme = 0;
   public static int language = 0;
   public static boolean sounds = true;
   public static boolean coverGlow = true;
   public static int hudGlass = 1;
   public static float petals = 1f;
   public static float moonScale = 1f;
   public static boolean hideClouds = true;
   public static boolean purpleFog = true;
   public static boolean inspectAnimations;
   public static int karambitPose;
   /** 0 = Karambit, 1 = Katana, 2 = Butterfly Knife. All share the saved hand position. */
   public static int inspectWeapon;
   public static boolean wings = true;
   public static float wingSpeed=1, wingSize=.70f, wingSpread=1, wingHeight=1;
   public static boolean hitSparks = false;
   public static int particleShape=0,particleColor=0xb99aff,particleCount=14;
   public static float particleLife=.65f,particleSize=1,particleSpread=1;
   public static boolean particleGravity=true;
   public static boolean trails = false;
   public static int trailStyle = 0;
   public static boolean dotCrosshair = false;

   private GeekedConfig() {
   }

   private static boolean flag(Properties p, String key, boolean fallback) {
      String value = p.getProperty(key);
      return value == null ? fallback : Boolean.parseBoolean(value.trim());
   }

   private static int number(Properties p, String key, int fallback) {
      try {
         return Integer.parseInt(p.getProperty(key, "").trim());
      } catch (NumberFormatException var4) {
         return fallback;
      }
   }

   private static int wrapped(Properties p, String key, int fallback, int count) {
      return Math.floorMod(number(p, key, fallback), count);
   }

   private static int choice(Properties p, String key, int fallback, int count) {
      int value = number(p, key, fallback);
      return value >= 0 && value < count ? value : fallback;
   }

   private static float decimal(Properties p, String key, float fallback) {
      try {
         float value = Float.parseFloat(p.getProperty(key, "").trim());
         return Float.isFinite(value) ? value : fallback;
      } catch (NumberFormatException var4) {
         return fallback;
      }
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("geeked.properties");
   }

   public static void load() {
      if (Files.exists(file())) {
         Properties p = new Properties();

         try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
         } catch (Exception var6) {
            return;
         }

         inspectWeapon = choice(p, "inspectWeapon", 0, 3);
         karambitPose = choice(p, "karambitPose", 0, 3);
         inspectAnimations = flag(p, "inspectAnimations", false);
         wings = flag(p, "wings", wings);
         // Upgrade the original preset indices without changing an existing player's wings.
         float oldSpeed = new float[]{.65f,1,1.5f}[choice(p,"wingSpeed",1,3)];
         float oldSize = new float[]{.55f,.70f,.85f,1,1.25f}[choice(p,"angelSize",1,5)];
         wingSpeed=Math.clamp(decimal(p,"wingRate",oldSpeed),0,2);
         wingSize=Math.clamp(decimal(p,"wingScale",oldSize),.5f,1.5f);
         wingSpread=Math.clamp(decimal(p,"wingSpread",1),.4f,1.35f);
         wingHeight=Math.clamp(decimal(p,"wingHeight",1),.5f,1.5f);
         hitSparks = flag(p, "hitSparks", hitSparks);
         particleShape=choice(p,"particleShape",0,HitParticles.SHAPES.length);
         int rgb=number(p,"particleColor",0xb99aff);
         particleColor=rgb==-1?-1:rgb&0xffffff;
         particleCount=Math.clamp(number(p,"particleCount",14),1,48);
         particleLife=Math.clamp(decimal(p,"particleLife",.65f),.2f,1.8f);
         particleSize=Math.clamp(decimal(p,"particleSize",1f),.35f,2.5f);
         particleSpread=Math.clamp(decimal(p,"particleSpread",1f),.25f,2f);
         particleGravity=flag(p,"particleGravity",true);
         trails = flag(p, "trails", trails);
         trailStyle = choice(p, "trailStyle", trailStyle, 3);
         dotCrosshair = flag(p, "dotCrosshair", dotCrosshair);
         spotifyHud = flag(p, "spotifyHud", spotifyHud);
         lyrics = flag(p, "lyrics", lyrics);
         audioSync = flag(p, "audioSync", true);
         lyricColour = number(p, "lyricColour", 0x70ffff) & 0xffffff;
         lyricEndColour = number(p, "lyricEndColour", 0x3282ff) & 0xffffff;
         lyricGradient = flag(p, "lyricGradient", true);
         lyricOffsetMs = Math.clamp(number(p, "lyricOffsetMs", 0), -750, 750);
         spotifyMode = choice(p, "spotifyMode", spotifyMode, 4);
         atmosphere = flag(p, "atmosphere", atmosphere);
         sky = choice(p, "sky", 0, org.geek.geeked.client.sky.SkyStyle.values().length);
         streamMode = flag(p, "streamMode", streamMode);
         streamFullSky = flag(p, "streamFullSky", false);
         streamOthers = flag(p, "streamOthers", false);
         streamLimit = 0;
         int fps = number(p, "streamFps", 120);
         for (int i=0; i<STREAM_FPS.length; i++) if (STREAM_FPS[i] == fps) streamLimit = i;
         hudX = number(p, "hudX", hudX);
         hudY = number(p, "hudY", hudY);
         accent = wrapped(p, "accent", accent, GeekedTheme.ACCENTS.length);
         theme = wrapped(p, "theme", theme, GeekedTheme.THEMES.length);
         language = wrapped(p, "language", language, GeekedLang.NAMES.length);
         sounds = flag(p, "sounds", sounds);
         coverGlow = flag(p, "coverGlow", coverGlow);
         hudGlass = wrapped(p, "hudGlass", hudGlass, 3);
         petals = Math.clamp(decimal(p, "blossomPetals", 1f), 0f, 1.5f);
         moonScale = Math.clamp(decimal(p, "blossomMoon", 1f), .65f, 1.4f);
         hideClouds = flag(p, "hideClouds", hideClouds);
         purpleFog = flag(p, "purpleFog", purpleFog);
         // Upgrade the old GUI-relative scale once. Preserve smaller custom cards.
         float legacy = Math.min(1, decimal(p, "hudScale", .5f) * 2);
         hudScale = Math.clamp(decimal(p, "spotifyZoom", legacy), .60f, 1.6f);
      }
   }

   public static void save() {
      Properties p = new Properties();
      p.setProperty("inspectWeapon", Integer.toString(inspectWeapon));
      p.setProperty("karambitPose", Integer.toString(karambitPose));
      p.setProperty("inspectAnimations", Boolean.toString(inspectAnimations));
      p.setProperty("wings", Boolean.toString(wings));
      p.setProperty("wingRate",Float.toString(wingSpeed));
      p.setProperty("wingScale",Float.toString(wingSize));
      p.setProperty("wingSpread",Float.toString(wingSpread));
      p.setProperty("wingHeight",Float.toString(wingHeight));
      p.setProperty("hitSparks", Boolean.toString(hitSparks));
      p.setProperty("particleShape",Integer.toString(particleShape));
      p.setProperty("particleColor",Integer.toString(particleColor));
      p.setProperty("particleCount",Integer.toString(particleCount));
      p.setProperty("particleLife",Float.toString(particleLife));
      p.setProperty("particleSize",Float.toString(particleSize));
      p.setProperty("particleSpread",Float.toString(particleSpread));
      p.setProperty("particleGravity",Boolean.toString(particleGravity));
      p.setProperty("trails", Boolean.toString(trails));
      p.setProperty("trailStyle", Integer.toString(trailStyle));
      p.setProperty("dotCrosshair", Boolean.toString(dotCrosshair));
      p.setProperty("spotifyHud", Boolean.toString(spotifyHud));
      p.setProperty("lyrics", Boolean.toString(lyrics));
      p.setProperty("audioSync", Boolean.toString(audioSync));
      p.setProperty("lyricColour", Integer.toString(lyricColour));
      p.setProperty("lyricEndColour", Integer.toString(lyricEndColour));
      p.setProperty("lyricGradient", Boolean.toString(lyricGradient));
      p.setProperty("lyricOffsetMs", Integer.toString(lyricOffsetMs));
      p.setProperty("spotifyMode", Integer.toString(spotifyMode));
      p.setProperty("atmosphere", Boolean.toString(atmosphere));
      p.setProperty("sky", Integer.toString(sky));
      p.setProperty("streamMode", Boolean.toString(streamMode));
      p.setProperty("streamFullSky", Boolean.toString(streamFullSky));
      p.setProperty("streamOthers", Boolean.toString(streamOthers));
      p.setProperty("streamFps", Integer.toString(fpsCeiling()));
      p.setProperty("hudX", Integer.toString(hudX));
      p.setProperty("hudY", Integer.toString(hudY));
      p.setProperty("accent", Integer.toString(accent));
      p.setProperty("theme", Integer.toString(theme));
      p.setProperty("language", Integer.toString(language));
      p.setProperty("sounds", Boolean.toString(sounds));
      p.setProperty("coverGlow", Boolean.toString(coverGlow));
      p.setProperty("hudGlass", Integer.toString(hudGlass));
      p.setProperty("blossomPetals", Float.toString(petals));
      p.setProperty("blossomMoon", Float.toString(moonScale));
      p.setProperty("hideClouds", Boolean.toString(hideClouds));
      p.setProperty("purpleFog", Boolean.toString(purpleFog));
      p.setProperty("spotifyZoom", Float.toString(hudScale));

      try (OutputStream out = Files.newOutputStream(file())) {
         p.store(out, "Geeked");
      } catch (Exception var6) {
      }
   }
}
