package org.geek.geeked.client.gui;

import net.minecraft.client.gui.screen.Screen;
import java.util.List;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedLang;
import org.geek.geeked.client.MenuConfig;
import org.geek.geeked.client.sky.SkyStyle;


public class GeekedModuleScreen extends GlassScreen {
   private List<Item> cardSettings, solidSettings, gradientSettings;

   public GeekedModuleScreen(Screen parent, boolean spotify) {
      this(parent, spotify ? 0 : 1);
   }

   public GeekedModuleScreen(Screen parent, int module) {
      super(parent, module == 4 ? "Stream mode" : module == 3 ? "Motion Blur" : (module == 2 ? "Wings" : (module == 0 ? "SpotifyHUD" : "Atmosphere")));
      if (module == 4) {
         this.option("FPS limit", () -> GeekedConfig.fpsCeiling() == 0 ? "Game" : Integer.toString(GeekedConfig.fpsCeiling()), GeekedConfig::cycleFps);
         this.option("Full sky detail", () -> onOff(GeekedConfig.streamFullSky), () -> GeekedConfig.streamFullSky = !GeekedConfig.streamFullSky);
         this.option("Others' cosmetics", () -> onOff(GeekedConfig.streamOthers), () -> GeekedConfig.streamOthers = !GeekedConfig.streamOthers);
      } else if (module == 3) {
         this.option("Stream mode", () -> onOff(GeekedConfig.streamMode), () -> GeekedConfig.streamMode = !GeekedConfig.streamMode);
         this.slider("Strength", 1.0F, 10.0F, () -> (float)MenuConfig.blurStrength, v -> MenuConfig.blurStrength = Math.round(v));
      } else if (module == 2) {
         this.colour("Colour", () -> MenuConfig.wingRgb, v -> MenuConfig.wingRgb = v, false);
         this.slider("Size",.5f,1.5f,()->GeekedConfig.wingSize,v->GeekedConfig.wingSize=v);
         this.slider("Flap speed",0,2,()->GeekedConfig.wingSpeed,v->GeekedConfig.wingSpeed=v);
         this.slider("Spread",.4f,1.35f,()->GeekedConfig.wingSpread,v->GeekedConfig.wingSpread=v);
         this.slider("Height",.5f,1.5f,()->GeekedConfig.wingHeight,v->GeekedConfig.wingHeight=v);
         this.option("Wing settings",()->"Reset",()->{
            GeekedConfig.wingSize=.70f;
            GeekedConfig.wingSpeed=GeekedConfig.wingSpread=GeekedConfig.wingHeight=1;
            MenuConfig.wingRgb=16052479;
         });
      } else if (module == 0) {
         String[] glass = new String[]{"Light", "Medium", "Solid"};
         String[] styles = new String[]{"Regular", "Vinyl", "Lyrics in sky", "Up close 3D"};
         this.option("Style", () -> styles[Math.floorMod(GeekedConfig.spotifyMode, styles.length)], () -> GeekedConfig.spotifyMode = (GeekedConfig.spotifyMode + 1) % styles.length);
         this.option("Lyrics", () -> onOff(GeekedConfig.lyrics), () -> GeekedConfig.lyrics = !GeekedConfig.lyrics);
         this.colour("Lyric colour", () -> GeekedConfig.lyricColour,
            rgb -> GeekedConfig.lyricColour = rgb & 0xffffff, false);
         this.option("Gradient", () -> onOff(GeekedConfig.lyricGradient),
            () -> GeekedConfig.lyricGradient = !GeekedConfig.lyricGradient);
         this.colour("End colour", () -> GeekedConfig.lyricEndColour,
            rgb -> GeekedConfig.lyricEndColour = rgb & 0xffffff, false);
         this.option("Audio sync", () -> onOff(GeekedConfig.audioSync),
            () -> GeekedConfig.audioSync = !GeekedConfig.audioSync);
         this.slider("Timing", -750, 750, () -> (float)GeekedConfig.lyricOffsetMs,
            ms -> GeekedConfig.lyricOffsetMs = Math.round(ms / 10f) * 10);
         this.option("Cover glow", () -> onOff(GeekedConfig.coverGlow), () -> GeekedConfig.coverGlow = !GeekedConfig.coverGlow);
         this.option("Opacity", () -> GeekedLang.t(glass[GeekedConfig.hudGlass]), () -> GeekedConfig.hudGlass = (GeekedConfig.hudGlass + 1) % 3);
         this.slider("Size", .6f, 1.6f, () -> GeekedConfig.hudScale, value -> GeekedConfig.hudScale = value);
         this.option("Position", () -> GeekedLang.t("Reset"), () -> {
            GeekedConfig.hudX = 8;
            GeekedConfig.hudY = 8;
            GeekedConfig.hudScale = 1.0F;
         });
         this.option("3D settings", () -> GeekedLang.t("Reset"), () -> {
            GeekedConfig.lyricColour = 0x70ffff;
            GeekedConfig.lyricEndColour = 0x3282ff;
            GeekedConfig.lyricGradient = true;
            GeekedConfig.audioSync = true;
            GeekedConfig.lyricOffsetMs = 0;
            GeekedConfig.hudScale = 1;
         });
         List<Item> rows = super.shown();
         cardSettings = rows.stream().filter(row -> switch (row.name) {
            case "Lyric colour", "Gradient", "End colour", "Audio sync", "Timing", "3D settings" -> false;
            default -> true;
         }).toList();
         gradientSettings = rows.stream().filter(row -> switch (row.name) {
            case "Cover glow", "Opacity", "Position" -> false;
            default -> true;
         }).toList();
         solidSettings = gradientSettings.stream().filter(row -> !row.name.equals("End colour")).toList();
      } else {
         this.category("Skies");
         for (SkyStyle style : SkyStyle.values()) {
            this.choice(style.title, () -> style, () -> GeekedConfig.sky == style.ordinal(), () -> GeekedConfig.sky = style.ordinal());
         }
         this.category("Settings");
         this.slider("Petals",0f,1.5f,()->GeekedConfig.petals,v->GeekedConfig.petals=v);
         this.slider("Moon size",.65f,1.4f,()->GeekedConfig.moonScale,v->GeekedConfig.moonScale=v);
         this.option("Hide clouds", () -> onOff(GeekedConfig.hideClouds), () -> GeekedConfig.hideClouds = !GeekedConfig.hideClouds);
         this.option("Sky fog", () -> onOff(GeekedConfig.purpleFog), () -> GeekedConfig.purpleFog = !GeekedConfig.purpleFog);
         this.option("Stream mode", () -> onOff(GeekedConfig.streamMode), () -> GeekedConfig.streamMode = !GeekedConfig.streamMode);
      }
   }

   @Override
   List<Item> shown() {
      if (cardSettings == null) {
         List<Item> rows = super.shown();
         // Only Blossom has petals and a moon.
         return SkyStyle.current() == SkyStyle.BLOSSOM ? rows
            : rows.stream().filter(row -> !row.name.equals("Petals") && !row.name.equals("Moon size")).toList();
      }
      if (GeekedConfig.spotifyMode != 3) return cardSettings;
      return GeekedConfig.lyricGradient ? gradientSettings : solidSettings;
   }

   @Override
   protected String note() {
      if (this.title.getString().equals("SpotifyHUD") && GeekedConfig.spotifyMode == 3)
         return GeekedConfig.lyrics ? "Timing   − later     + earlier" : "Turn on Lyrics for 3D words";
      if (this.title.getString().equals("Stream mode")) return GeekedConfig.fpsCeiling() == 0 ? "Using your Minecraft FPS limit" : "Lower Minecraft limits still apply";
      if (this.title.getString().equals("Motion Blur") && GeekedConfig.streamMode) return "Blur paused by Stream mode";
      return this.title.getString().equals("Motion Blur") ? "Strength: " + MenuConfig.blurStrength + " / 10" : "";
   }

   private static String onOff(boolean on) {
      return GeekedLang.t(on ? "On" : "Off");
   }

   @Override
   protected void save() {
      GeekedConfig.save();
      MenuConfig.save();
   }
}


