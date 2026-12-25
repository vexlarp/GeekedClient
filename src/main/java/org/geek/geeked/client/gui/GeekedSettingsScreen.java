package org.geek.geeked.client.gui;

import net.minecraft.client.gui.screen.Screen;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedLang;
import org.geek.geeked.client.MenuConfig;

public class GeekedSettingsScreen extends GlassScreen {
   public GeekedSettingsScreen(Screen parent) {
      super(parent, "Settings");
      this.colour("Colour", () -> MenuConfig.accentRgb, v -> MenuConfig.accentRgb = v, false);
      this.themeChooser();
      this.layoutChooser();
      this.option(
         "Language", () -> GeekedLang.NAMES[GeekedConfig.language], () -> GeekedConfig.language = (GeekedConfig.language + 1) % GeekedLang.NAMES.length
      );
      this.option("Sounds", () -> GeekedLang.t(GeekedConfig.sounds ? "On" : "Off"), () -> GeekedConfig.sounds = !GeekedConfig.sounds);
   }

   @Override
   protected boolean wide() { return true; }

   @Override
   protected int rowLimit() { return 5; }

   @Override
   protected void save() {
      GeekedConfig.save();
      MenuConfig.save();
   }

   @Override
   public boolean shouldPause() {
      return this.client.world != null;
   }
}
