package org.geek.geeked.client.halo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.EntityType;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.KeyBinding.Category;
import org.geek.geeked.client.GeekedClient;
import org.geek.geeked.client.cosmetic.CosmeticRenderer;
import org.geek.geeked.client.cosmetic.Inspector;
import net.minecraft.client.util.InputUtil.Type;

public class HaloClient implements ClientModInitializer {
   public void onInitializeClient() {
      HaloConfig.load();
      Inspector.register();
      LivingEntityFeatureRendererRegistrationCallback.EVENT.register((LivingEntityFeatureRendererRegistrationCallback)(type, renderer, helper, context) -> {
         if (type == EntityType.PLAYER && renderer instanceof PlayerEntityRenderer<?> player) {
            helper.register(new PlayerPreview.Layer(player));
         }
      });
      KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.geeked.halos", Type.KEYSYM, 72, GeekedClient.CATEGORY));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (key.wasPressed()) {
            if (client.currentScreen == null) {
               client.setScreen(new HaloScreen(null));
            }
         }

         JumpCircles.tick(client);
      });
      WorldRenderEvents.BEFORE_TRANSLUCENT.register(CosmeticRenderer::render);
      WorldRenderEvents.BEFORE_TRANSLUCENT.register(JumpCircleRenderer::render);
   }
}
