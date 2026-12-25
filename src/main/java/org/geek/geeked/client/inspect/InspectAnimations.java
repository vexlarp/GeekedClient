package org.geek.geeked.client.inspect;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.ActionResult;
import org.geek.geeked.client.GeekedConfig;

public final class InspectAnimations {
   private static ClientPlayerEntity owner;
   private static float start;
   private static boolean captured;
   private static int slot;
   private static int weapon;
   private static Item sword;
   private static InspectSounds sounds;

   private InspectAnimations() {
   }

   public static void register() {
      ClientTickEvents.END_CLIENT_TICK.register(InspectAnimations::tick);
      AttackEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
         if (world.isClient() && player == MinecraftClient.getInstance().player) Motion.struck(player.age);
         return ActionResult.PASS;
      });
   }

   private static boolean available(MinecraftClient client) {
      return GeekedConfig.inspectAnimations
         && client.player != null
         && client.world != null
         && client.currentScreen == null
         && client.getOverlay() == null
         && client.options.getPerspective().isFirstPerson()
         && !client.options.hudHidden
         && client.getCameraEntity() == client.player
         && client.player.isAlive()
         && client.player.getMainHandStack().isIn(ItemTags.SWORDS)
         && !client.player.isSpectator()
         && !client.player.isSleeping();
   }

   public static boolean key(MinecraftClient client, int action, KeyInput input) {
      if (input.key() != 70) {
         return false;
      } else if (action == 0) {
         captured = false;
         return false;
      } else if (action != 2) {
         captured = false;
         int modifiers = 15;
         if ((input.modifiers() & modifiers) == 0 && available(client) && !client.options.debugModifierKey.isPressed()) {
            captured = true;
            if (owner == null && !client.player.isUsingItem() && !client.options.attackKey.isPressed()) {
               owner = client.player;
               weapon = GeekedConfig.inspectWeapon;
               sounds = new InspectSounds(client.getSoundManager(), weapon);
               sword = owner.getMainHandStack().getItem();
               slot = owner.getInventory().getSelectedSlot();
               start = owner.age + client.getRenderTickCounter().getTickProgress(false);
            }

            return true;
         } else {
            return false;
         }
      } else {
         return captured && client.currentScreen == null;
      }
   }

   private static void tick(MinecraftClient client) {
      if (owner == null
         || owner == client.player
            && weapon == GeekedConfig.inspectWeapon
            && available(client)
            && !owner.isUsingItem()
            && !client.options.attackKey.isPressed()
            && !client.options.useKey.isPressed()
            && !(owner.handSwinging && owner.handSwingTicks == 0)
            && owner.getMainHandStack().isOf(sword)
            && owner.getInventory().getSelectedSlot() == slot
            && !(frame(owner, 0.0F) >= BladeView.duration(weapon))) {
         if (sounds != null && !GeekedConfig.sounds) {
            sounds.silence();
         }
      } else {
         sounds.silence();
         sounds = null;
         owner = null;
         sword = null;
      }

      BladeView.tick(client.player);
   }

   static void playSounds(float frame) {
      if (sounds != null && Float.isFinite(frame)) {
         sounds.advance(frame);
      }
   }

   public static float frame(ClientPlayerEntity player, float delta) {
      return player == owner ? Math.max(0.0F, (player.age - start + delta) * 1.5F) : Float.NaN;
   }
}
