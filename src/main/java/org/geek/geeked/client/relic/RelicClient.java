package org.geek.geeked.client.relic;

import net.fabricmc.api.ClientModInitializer;

public class RelicClient implements ClientModInitializer {
   public void onInitializeClient() {
      RelicConfig.load();
   }
}
