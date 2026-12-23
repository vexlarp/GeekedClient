package org.geek.geeked.client.gui;

import net.minecraft.client.gui.screen.Screen;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedLang;

public final class InspectScreen extends GlassScreen {
   private static final String[] WEAPONS = {"Karambit", "Katana", "Butterfly Knife"};
   private static final String[] POSES = {"Low right", "Upright", "Close-up"};

   public InspectScreen(Screen parent) {
      super(parent, "Inspect Animations");
      for (int i = 0; i < WEAPONS.length; i++) {
         int weapon = i;
         choice(WEAPONS[i], null, () -> GeekedConfig.inspectWeapon == weapon, () -> {
            GeekedConfig.inspectWeapon = weapon;
            GeekedConfig.inspectAnimations = true;
         });
      }
      option("Hand position", () -> GeekedLang.t(POSES[GeekedConfig.karambitPose]),
         () -> GeekedConfig.karambitPose = (GeekedConfig.karambitPose + 1) % POSES.length);
   }

   @Override
   protected String note() {
      return GeekedLang.t(GeekedConfig.inspectAnimations ? "Hold a sword and press F" : "Choose an item to enable");
   }

   @Override
   protected void save() {
      GeekedConfig.save();
   }
}
