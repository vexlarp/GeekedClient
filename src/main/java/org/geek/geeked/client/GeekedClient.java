package org.geek.geeked.client;

import org.geek.geeked.client.gui.UiScale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.AfterKeyPress;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseClick;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseScroll;
import net.minecraft.util.Identifier;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding.Category;
import net.minecraft.client.util.InputUtil.Type;
import org.geek.geeked.client.clean.HudEditor;
import org.geek.geeked.client.gui.GeekedClickGui;
import org.geek.geeked.client.spotify.SpotifyHud;
import org.geek.geeked.client.spotify.SpotifyService;

public class GeekedClient implements ClientModInitializer {
   public static final Category CATEGORY = Category.create(Identifier.of("geeked", "main"));
   public static KeyBinding menuKey;

   public void onInitializeClient() {
      GeekedConfig.load();
      ClientTickEvents.END_CLIENT_TICK.register(org.geek.geeked.client.inspect.InspectAnimations::tick);
      SpotifyService.setActive(GeekedConfig.spotifyHud);
      Cosmetics.init();
      org.geek.geeked.client.spotify.CloseLyrics.register();
      menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.geeked.menu", Type.KEYSYM, 344, GeekedClient.CATEGORY));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (menuKey.wasPressed()) {
            if (client.currentScreen == null) {
               client.setScreen(new GeekedClickGui(null));
            }
         }
      });
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> SpotifyService.shutdown());
      HudElementRegistry.addLast(Identifier.of("geeked", "spotify_hud"), (context, tickCounter) -> {
         if (GeekedConfig.spotifyHud && !(MinecraftClient.getInstance().currentScreen instanceof GeekedClickGui)) {
            UiScale.push(context);
            try { SpotifyHud.render(context, -1, -1); }
            finally { context.getMatrices().popMatrix(); }
         }
      });
      ScreenEvents.AFTER_INIT
         .register(
            (AfterInit)(client, screen, scaledWidth, scaledHeight) -> {
               if (client.world != null && (screen instanceof GameMenuScreen || screen instanceof OptionsScreen)) {
                  Screens.getButtons(screen).add(new GeekedSettingsButton(screen, 0.55F));
               }

               if (screen instanceof TitleScreen) {
                  client.execute(() -> {
                     if (client.currentScreen == screen) {
                        client.setScreen(new GeekedTitleScreen());
                     }
                  });
               } else if (screen instanceof GeekedTitleScreen) {
                  ScreenKeyboardEvents.afterKeyPress(screen).register((AfterKeyPress)(current, input) -> {
                     if (menuKey.matchesKey(input)) {
                        client.setScreen(new GeekedClickGui(current));
                     }
                  });
               } else if (screen instanceof ChatScreen) {
                  ScreenMouseEvents.allowMouseClick(screen)
                     .register(
                        (AllowMouseClick)(current, click) -> click.button() != 0
                           || !((GeekedConfig.spotifyHud && SpotifyHud.chatClick(UiScale.x(click.x()), UiScale.y(click.y())))
                              || HudEditor.press(UiScale.x(click.x()), UiScale.y(click.y())))
                     );
                  ScreenMouseEvents.allowMouseScroll(screen)
                     .register(
                        (AllowMouseScroll)(current, mouseX, mouseY, horizontal, vertical) -> !GeekedConfig.spotifyHud
                           || !SpotifyHud.chatScroll(UiScale.x(mouseX), UiScale.y(mouseY), vertical)
                     );
               }
            }
         );
   }
}
