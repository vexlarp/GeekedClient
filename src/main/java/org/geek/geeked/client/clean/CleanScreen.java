package org.geek.geeked.client.clean;

import net.minecraft.client.gui.screen.Screen;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.MenuConfig;
import org.geek.geeked.client.gui.GlassScreen;
import org.geek.geeked.client.halo.HaloConfig;

public class CleanScreen extends GlassScreen {
   public CleanScreen(Screen parent) {
      super(parent,"Pay Pop-ups");
      this.option("Learn log", () -> onOff(CleanConfig.learnLog), () -> CleanConfig.learnLog = !CleanConfig.learnLog);
      this.option("Reduce motion", () -> onOff(CleanConfig.calm), () -> CleanConfig.calm = !CleanConfig.calm);
   }

   private static String onOff(boolean on) {
      return on ? "On" : "Off";
   }

   @Override
   protected String note() {
      return "Unmatched $ lines go to config/geeked-unmatched.txt";
   }

   @Override
   protected void save() {
      CleanConfig.save();
      GeekedConfig.save();
      MenuConfig.save();
      HaloConfig.save();
   }
}
