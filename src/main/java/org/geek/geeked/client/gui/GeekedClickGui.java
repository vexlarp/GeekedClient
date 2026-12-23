package org.geek.geeked.client.gui;

import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.geek.geeked.client.GeekedClient;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedSounds;
import org.geek.geeked.client.GeekedVersion;
import org.geek.geeked.client.MenuConfig;
import org.geek.geeked.client.clean.CleanConfig;
import org.geek.geeked.client.clean.CleanMode;
import org.geek.geeked.client.clean.CleanScreen;
import org.geek.geeked.client.clean.Huds;
import org.geek.geeked.client.halo.HaloConfig;
import org.geek.geeked.client.halo.HaloScreen;
import org.geek.geeked.client.relic.RelicConfig;
import org.geek.geeked.client.relic.RelicScreen;
import org.geek.geeked.client.spotify.SpotifyHud;
import org.geek.geeked.client.spotify.SpotifyService;

public class GeekedClickGui extends GlassScreen {
   private boolean dragging;
   private double dragX;
   private double dragY;

   public GeekedClickGui(Screen parent) {
      super(parent, "GeekedClient");
      this.category("Player");
      this.module("Wings", () -> GeekedConfig.wings, () -> GeekedConfig.wings = !GeekedConfig.wings, () -> this.open(new GeekedModuleScreen(this, 2)));
      this.module("Halo", () -> HaloConfig.halo, () -> HaloConfig.halo = !HaloConfig.halo, () -> this.open(new HaloScreen(this, 1)));
      this.module("Jump Circles", () -> HaloConfig.circles, () -> HaloConfig.circles = !HaloConfig.circles, () -> this.open(new HaloScreen(this, 2)));
      this.module("Relics", () -> RelicConfig.relics, () -> RelicConfig.relics = !RelicConfig.relics, () -> this.open(new RelicScreen(this)));
      this.module("Inspect Animations", () -> GeekedConfig.inspectAnimations,
         () -> GeekedConfig.inspectAnimations = !GeekedConfig.inspectAnimations, () -> this.open(new InspectScreen(this)));
      this.category("Game");
      this.module("Stream mode", () -> GeekedConfig.streamMode, () -> GeekedConfig.streamMode = !GeekedConfig.streamMode,
         () -> this.open(new GeekedModuleScreen(this, 4)));
      this.module("Fullbright", () -> MenuConfig.fullbright, () -> MenuConfig.fullbright = !MenuConfig.fullbright, null);
      this.module(
         "Motion Blur", () -> MenuConfig.motionBlur && !GeekedConfig.streamMode, () -> MenuConfig.motionBlur = !MenuConfig.motionBlur, () -> this.open(new GeekedModuleScreen(this, 3))
      );
      this.module(
         "Atmosphere",
         () -> GeekedConfig.atmosphere,
         () -> GeekedConfig.atmosphere = !GeekedConfig.atmosphere,
         () -> this.open(new GeekedModuleScreen(this, 1))
      );
      this.module("Hit Particles",()->GeekedConfig.hitSparks,()->GeekedConfig.hitSparks=!GeekedConfig.hitSparks,
         ()->this.open(new ParticleScreen(this)));
      this.category("HUDs");
      this.sub("PvP");
      for (Huds.Def d : Huds.PVP) {
         this.module(d.name(), () -> CleanConfig.on(d.id()), () -> CleanConfig.toggle(d.id()), null);
      }
      this.sub("Info");
      for (Huds.Def d : Huds.INFO) {
         this.module(d.name(), () -> CleanConfig.on(d.id()), () -> CleanConfig.toggle(d.id()), null);
      }
      this.sub("Media");
      this.module("Spotify HUD", () -> GeekedConfig.spotifyHud, () -> {
         GeekedConfig.spotifyHud = !GeekedConfig.spotifyHud;
         SpotifyService.setActive(GeekedConfig.spotifyHud);
      }, () -> this.open(new GeekedModuleScreen(this, 0)));
      this.sub("Layout");
      this.option("Ungroup all", () -> "Reset", CleanConfig::ungroup);
      this.option("Reset positions", () -> "Reset", CleanConfig::resetPositions);
      this.category("Clean");
      this.module("Pay Pop-ups", () -> CleanConfig.payments, () -> CleanConfig.payments = !CleanConfig.payments, () -> this.open(new CleanScreen(this)));
      this.module("Self Outline", () -> CleanConfig.selfOutline, () -> CleanConfig.selfOutline = !CleanConfig.selfOutline, null);
      this.module("Reduce effects", CleanMode::active, CleanMode::toggle, null);
      GeekedSounds.open();
   }

   @Override
   protected void init() {
      String restore=menu==null?"":menu.selection();
      if(menu!=null)menu.release();
      super.init();
      this.dragging = false;
      this.addSettingsButton();
      this.menu = new ModuleMenu(this, MenuConfig.layout);
      this.menu.start();
      this.menu.reopen(restore);
   }

   void attach(TextFieldWidget field) { this.addSelectableChild(field); }
   void detach(TextFieldWidget field) {
      if (this.getFocused() == field) this.setFocused(null);
      this.remove(field);
   }

   @Override
   protected int rowLimit() {
      return 5;
   }

   @Override
   protected String note() {
      return "GeekedClient " + GeekedVersion.display();
   }

   private void open(Screen screen) {
      if (this.menu != null && screen instanceof GlassScreen controls) this.menu.configure(controls);
      else this.client.setScreen(screen);
   }

   void saveModule(String name) {
      switch(name) {
         case "Halo","Jump Circles" -> HaloConfig.save();
         case "Relics" -> RelicConfig.save();
         case "Fullbright","Motion Blur" -> MenuConfig.save();
         case "Stream mode","Wings","Inspect Animations","Spotify HUD","Atmosphere","Hit Particles" -> GeekedConfig.save();
         case "Reduce effects" -> {} // CleanMode persists the snapshot itself.
         default -> CleanConfig.save();
      }
   }

   @Override public void removed() {
      if(menu!=null)menu.release();
      super.removed();
   }

   @Override
   protected void save() {
      GeekedConfig.save();
      MenuConfig.save();
      HaloConfig.save();
      CleanConfig.save();
      RelicConfig.save();
   }

   @Override
   protected void renderUi(DrawContext context, int mx, int my, float delta) {
      if (GeekedConfig.spotifyHud && !menu.selection().equals("Spotify HUD")) {
         boolean covered = this.menu.contains(mx,my);
         SpotifyHud.render(context, covered ? -1 : mx, covered ? -1 : my);
      }
      super.renderUi(context, mx, my, delta);
   }

   @Override
   protected boolean clickUi(Click click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (click.button() == 0 && GeekedConfig.spotifyHud && !menu.configuring() && !this.menu.contains(mx,my) && SpotifyHud.contains(mx, my)) {
         if (!SpotifyHud.click(mx, my)) {
            this.dragging = true;
            this.dragX = mx - SpotifyHud.x();
            this.dragY = my - SpotifyHud.y();
         }

         return true;
      } else {
         return super.clickUi(click, doubled);
      }
   }

   @Override
   protected boolean scrollUi(double mx, double my, double horizontal, double vertical) {
      return GeekedConfig.spotifyHud && !menu.configuring() && !this.menu.contains(mx,my) && SpotifyHud.chatScroll(mx,my,vertical)
         || super.scrollUi(mx,my,horizontal,vertical);
   }

   @Override
   protected boolean dragUi(Click click, double dx, double dy) {
      if (!this.dragging) {
         return super.dragUi(click, dx, dy);
      } else {
         GeekedConfig.hudX = Math.max(0, Math.min(this.uiWidth - SpotifyHud.width(), (int)(click.x() - this.dragX)));
         GeekedConfig.hudY = Math.max(0, Math.min(this.uiHeight - SpotifyHud.height(), (int)(click.y() - this.dragY)));
         return true;
      }
   }

   @Override
   protected boolean releaseUi(Click click) {
      if (this.dragging) {
         this.dragging = false;
         GeekedConfig.save();
      }

      return super.releaseUi(click);
   }

   public boolean keyPressed(KeyInput input) {
      if (!GeekedClient.menuKey.matchesKey(input)) {
         return super.keyPressed(input);
      } else {
         this.close();
         return true;
      }
   }
}
