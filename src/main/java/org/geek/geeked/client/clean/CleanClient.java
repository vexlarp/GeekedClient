package org.geek.geeked.client.clean;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.GeekedClient;

public class CleanClient implements ClientModInitializer {
   public static KeyBinding cleanKey;

   @Override
   public void onInitializeClient() {
      CleanConfig.load();
      cleanKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.geeked.clean", InputUtil.Type.KEYSYM, -1, GeekedClient.CATEGORY));
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         while (cleanKey.wasPressed()) {
            CleanMode.toggle();
            if (client.player != null) {
               client.player.sendMessage(Text.literal(CleanMode.active() ? "Geeked: flashy effects off" : "Geeked: flashy effects restored"), true);
            }
         }
         CleanHud.tick(client);
      });
      HudElementRegistry.addLast(Identifier.of("geeked", "clean_hud"), (context, tickCounter) -> CleanHud.render(context));
      AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
         if (world.isClient()) {
            CleanHud.onAttack(entity);
         }
         return ActionResult.PASS;
      });
      ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
         if (!overlay) {
            Payments.onMessage(message);
         }
      });
   }
}
