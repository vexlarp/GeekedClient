package org.geek.geeked.client.halo;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.screen.Screen;
import org.geek.geeked.client.GeekedSounds;

public class HaloScreen extends CosmeticScreen {
   public HaloScreen(Screen parent) {
      this(parent, 0);
   }

   public HaloScreen(Screen parent, int mode) {
      super(parent, mode == 1 ? "Halo" : (mode == 2 ? "Jump Circles" : "Halos & Circles"), mode);
      if (mode != 2) {
         this.toggle("Halo", () -> HaloConfig.halo, v -> HaloConfig.halo = v);
         this.cycle("Style", HaloConfig.HALO_STYLES, () -> HaloConfig.haloStyle, v -> HaloConfig.haloStyle = v);
         this.colour("Halo colour", () -> HaloConfig.haloColor, v -> HaloConfig.haloColor = v, true);
         this.slider("Size", 0.5F, 2.0F, () -> HaloConfig.size, v -> HaloConfig.size = v);
         this.slider("Height", 0.5F, 2.0F, () -> HaloConfig.height, v -> HaloConfig.height = v);
         this.slider("Spin", 0.0F, 3.0F, () -> HaloConfig.spin, v -> HaloConfig.spin = v);
         this.toggle("First person", () -> HaloConfig.firstPerson, v -> HaloConfig.firstPerson = v);
      }

      if (mode != 1) {
         this.toggle("Jump circles", () -> HaloConfig.circles, v -> HaloConfig.circles = v);
         this.cycle(mode == 0 ? "Circle style" : "Style", HaloConfig.CIRCLE_STYLES, () -> HaloConfig.circleStyle, v -> HaloConfig.circleStyle = v);
         this.colour("Circle colour", () -> HaloConfig.circleColor, v -> HaloConfig.circleColor = v, true);
         this.slider("Radius", 0.6F, 3.0F, () -> HaloConfig.radius, v -> HaloConfig.radius = v);
         this.slider("Duration", 0.3F, 2.0F, () -> HaloConfig.duration, v -> HaloConfig.duration = v);
         this.toggle("Landing rings", () -> HaloConfig.landing, v -> HaloConfig.landing = v);
      }

      this.toggle("Other players", () -> HaloConfig.others, v -> HaloConfig.others = v);
      this.toggle("Glow", () -> HaloConfig.glow, v -> HaloConfig.glow = v);
   }

   private void toggle(String name, Supplier<Boolean> get, Consumer<Boolean> set) {
      this.option(name, () -> get.get() ? "On" : "Off", () -> {
         set.accept(!get.get());
         GeekedSounds.toggle(get.get());
      });
   }

   private void cycle(String name, String[] values, Supplier<Integer> get, Consumer<Integer> set) {
      this.option(name, () -> values[get.get()], () -> set.accept((get.get() + 1) % values.length));
   }

   @Override
   protected void save() {
      HaloConfig.save();
   }
}
