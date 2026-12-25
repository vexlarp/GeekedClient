package org.geek.geeked.client.sky;

public enum SkyStyle {
   // The number of each sky is its place in this list, both in the settings file and in the shaders.
   BLOSSOM("Blossom", 0x391a3c, 0x070820, 0xff82b6, 0xffc7dc),
   NEBULA("Nebula", 0x1b0d2a, 0x080616, 0xff5aa0, 0x5a8cff),
   AURORA("Aurora", 0x031616, 0x02040c, 0x2ee6a0, 0x9a5cff),
   GALAXY("Galaxy", 0x090b1c, 0x03040f, 0x6f8cff, 0xffd9a8),
   ECLIPSE("Eclipse", 0x452016, 0x04070f, 0xe8edff, 0xff9a4a),
   SUNSET("Sunset", 0xa84f3b, 0x221a42, 0xff8a4c, 0xffd28a);

   private static final SkyStyle[] ALL = values();

   public final String title;
   /** What the menu shows for this sky. */
   public final net.minecraft.util.Identifier picture = net.minecraft.util.Identifier.of("geeked", "textures/gui/" + name().toLowerCase(java.util.Locale.ROOT) + ".png");
   public final int horizon;
   public final int zenith;
   public final int accent;
   public final int glow;

   private SkyStyle(String title, int horizon, int zenith, int accent, int glow) {
      this.title = title;
      this.horizon = horizon;
      this.zenith = zenith;
      this.accent = accent;
      this.glow = glow;
   }

   public static SkyStyle current() {return ALL[org.geek.geeked.client.GeekedConfig.sky];}
}

