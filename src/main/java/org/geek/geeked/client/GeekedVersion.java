package org.geek.geeked.client;

import net.fabricmc.loader.api.FabricLoader;

/** The client version as shown in game: mod_version 1.8.0 reads as v1.8. */
public final class GeekedVersion {
   private GeekedVersion() {
   }

   public static String display() {
      String v = FabricLoader.getInstance()
         .getModContainer("geeked")
         .map(c -> c.getMetadata().getVersion().getFriendlyString())
         .orElse("1.0.0");
      String[] p = v.split("\\.");
      return p.length >= 3 && p[2].equals("0") ? "v" + p[0] + "." + p[1] : "v" + v;
   }
}
