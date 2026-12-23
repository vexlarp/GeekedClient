package org.geek.geeked.client.relic;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.screen.Screen;
import org.geek.geeked.client.GeekedSounds;
import org.geek.geeked.client.halo.CosmeticScreen;

public class RelicScreen extends CosmeticScreen {
   public RelicScreen(Screen parent) {
      super(parent, "Relics", RELICS);
      this.toggle("Relics", () -> RelicConfig.relics, v -> RelicConfig.relics = v);
      this.option("Style", () -> RelicConfig.STYLES[RelicConfig.style], () -> RelicConfig.style = (RelicConfig.style + 1) % RelicConfig.STYLES.length);
      this.colour("Relic colour", () -> RelicConfig.color, v -> RelicConfig.color = v, true);
      this.slider("Count", 1.0F, 8.0F, () -> (float)RelicConfig.count, v -> RelicConfig.count = Math.round(v));
      this.slider("Orbit radius", 0.6F, 2.5F, () -> RelicConfig.radius, v -> RelicConfig.radius = v);
      this.slider("Speed", 0.0F, 3.0F, () -> RelicConfig.speed, v -> RelicConfig.speed = v);
      this.slider("Size", 0.5F, 2.0F, () -> RelicConfig.size, v -> RelicConfig.size = v);
      this.slider("Height", 0.5F, 1.5F, () -> RelicConfig.height, v -> RelicConfig.height = v);
      this.toggle("Trails", () -> RelicConfig.trails, v -> RelicConfig.trails = v);
      this.toggle("Glow", () -> RelicConfig.glow, v -> RelicConfig.glow = v);
      this.toggle("First person", () -> RelicConfig.firstPerson, v -> RelicConfig.firstPerson = v);
      this.toggle("Other players", () -> RelicConfig.others, v -> RelicConfig.others = v);
   }

   private void toggle(String name, Supplier<Boolean> get, Consumer<Boolean> set) {
      this.option(name, () -> get.get() ? "On" : "Off", () -> {
         set.accept(!get.get());
         GeekedSounds.toggle(get.get());
      });
   }

   @Override
   protected void save() {
      RelicConfig.save();
   }
}
