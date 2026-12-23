package org.geek.geeked.client;

import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;

public final class GeekedSounds {
   private GeekedSounds() {
   }

   public static void click() {
      play("ui.click");
   }

   public static void hover() {
      play("ui.hover");
   }

   public static void open() {
      play("ui.open");
   }

   public static void toggle(boolean on) {
      play(on ? "ui.on" : "ui.off");
   }

   private static void play(String name) {
      if (GeekedConfig.sounds) {
         MinecraftClient.getInstance()
            .getSoundManager()
            .play(PositionedSoundInstance.ui(SoundEvent.of(Identifier.of("geeked", name)), 1.0F, 1.0F));
      }
   }
}
