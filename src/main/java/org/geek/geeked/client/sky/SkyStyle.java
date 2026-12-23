package org.geek.geeked.client.sky;

public enum SkyStyle {
   BLOSSOM("Blossom", 0x391a3c, 0x070820, 0xff82b6, 0xffc7dc);

   public final String title;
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

   public static SkyStyle current() {return BLOSSOM;}
}

