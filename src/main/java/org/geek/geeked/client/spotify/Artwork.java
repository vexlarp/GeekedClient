package org.geek.geeked.client.spotify;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;

final class Artwork {
   static final Identifier ID = Identifier.of("geeked", "spotify_cover");
   static final Identifier LABEL = Identifier.of("geeked", "spotify_label");
   static final int SIZE = 176;
   private static String lastUrl = "";
   private static int lastHash;
   private static String key = "";
   private static volatile boolean ready;
   private static volatile int accent = 9133302;

   private Artwork() {
   }

   static boolean ready() {
      return ready;
   }

   static int accent() {
      return accent;
   }

   // Pick a family of neighbouring hues rather than averaging opposing colours
   // into grey. Keep monochrome sleeves neutral.
   private static int dominant(BufferedImage image) {
      final int bins = 24;
      double[] energy = new double[bins];
      float[] hsb = new float[3];
      double total = 0;
      for (int y=0;y<SIZE;y+=4) {
         for (int x=0;x<SIZE;x+=4) {
            int p = image.getRGB(x,y);
            Color.RGBtoHSB(p>>16&255,p>>8&255,p&255,hsb);
            double weight = hsb[1]*hsb[1]*hsb[2]*(p>>>24)/255.0;
            int bin = Math.round(hsb[0]*bins)%bins;
            energy[bin] += weight;
            energy[(bin+1)%bins] += weight*.45;
            energy[(bin+bins-1)%bins] += weight*.45;
            total += weight;
         }
      }
      if (total < 14) return 0xaaaebc;
      int best = 0;
      for (int i=1;i<bins;i++) if (energy[i]>energy[best]) best = i;
      return Color.HSBtoRGB((float)best/bins,.62f,.92f)&0xffffff;
   }

   /** Bilinear downsampling keeps small details stable as the centre label spins. */
   private static final class SleeveTexture extends NativeImageBackedTexture {
      SleeveTexture(String name, NativeImage image) {
         super(() -> name,image);
         sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
      }
   }

   static void update(String trackKey, byte[] bytes, String url) {
      boolean changed = !trackKey.equals(key);
      key = trackKey;

      try {
         if (bytes != null) {
            int hash = Arrays.hashCode(bytes);
            if (hash != lastHash || !ready) {
               lastHash = hash;
               upload(ImageIO.read(new ByteArrayInputStream(bytes)), true);
            }
         } else if (url != null && (url.startsWith("https://") || url.startsWith("http://"))) {
            if (!url.equals(lastUrl) || (changed && !ready)) {
               lastUrl = url;
               URLConnection connection = URI.create(url).toURL().openConnection();
               connection.setConnectTimeout(3000);
               connection.setReadTimeout(3000);

               try (InputStream in = connection.getInputStream()) {
                  upload(ImageIO.read(in), false);
               }
            }
         } else if (changed) {
            ready = false;
            lastHash = 0;
            lastUrl = "";
         }
      } catch (Exception var10) {
         ready = false;
      }
   }

   private static void upload(BufferedImage source, boolean fromWindows) {
      if (source == null) {
         ready = false;
      } else {
         if (fromWindows && source.getWidth() == 300 && source.getHeight() == 300) {
            source = source.getSubimage(33, 0, 234, 234);
         }

         BufferedImage scaled = new BufferedImage(176, 176, 2);
         Graphics2D g = scaled.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         g.drawImage(source, 0, 0, 176, 176, null);
         g.dispose();
         accent = dominant(scaled);
         NativeImage image = masked(scaled, 28.16F);
         NativeImage label = masked(scaled, 88.0F);
         MinecraftClient client = MinecraftClient.getInstance();
         client.execute(() -> {
            client.getTextureManager().registerTexture(ID, new SleeveTexture("Spotify cover",image));
            client.getTextureManager().registerTexture(LABEL, new SleeveTexture("Spotify label",label));
            ready = true;
         });
      }
   }

   private static NativeImage masked(BufferedImage scaled, float radius) {
      NativeImage image = new NativeImage(176, 176, false);

      for (int y = 0; y < 176; y++) {
         for (int x = 0; x < 176; x++) {
            float dx = Math.max(0.0F, Math.max(radius - (x + 0.5F), x + 0.5F - (176.0F - radius)));
            float dy = Math.max(0.0F, Math.max(radius - (y + 0.5F), y + 0.5F - (176.0F - radius)));
            float coverage = Math.max(0.0F, Math.min(1.0F, radius - (float)Math.sqrt(dx * dx + dy * dy) + 0.5F));
            image.setColorArgb(x, y, Math.round(coverage * 255.0F) << 24 | scaled.getRGB(x, y) & 16777215);
         }
      }

      return image;
   }
}
