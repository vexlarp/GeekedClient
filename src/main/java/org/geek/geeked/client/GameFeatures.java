package org.geek.geeked.client;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.client.MinecraftClient;

public final class GameFeatures {
   public static void tick(MinecraftClient client) {
      if (client.player != null) {
         StatusEffectInstance now = client.player.getStatusEffect(StatusEffects.NIGHT_VISION);
         if (MenuConfig.fullbright) {
            if (now == null) {
               client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
            }
         } else if (now != null && now.isInfinite() && !now.shouldShowIcon()) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
         }
      }
   }
}
