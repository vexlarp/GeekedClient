package org.geek.geeked.client.spotify;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.mixin.SkyFovAccessor;
import org.joml.Matrix4f;

/** A camera-relative group of glyphs painted into the sky before the terrain pass. */
public final class SkyLyrics {
   private static final Style MAIN = font("track");
   private static final Style SECONDARY = font("ui_4");
   // The glyph shader discards low alpha, which gives a soft halo a hard edge.
   private static final RenderLayer GLOW = RenderLayer.of("geeked_sky_glow",
      RenderSetup.builder(RenderPipelines.register(RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/sky_glow"))
         .withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false).build()))
         .texture("Sampler0", Identifier.of("geeked", "textures/gui/glow.png")).build());
   private static final int LIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
   private static final float DISTANCE = 48f;
   private static final float HEIGHT = 400f;
   private static BufferAllocator storage;
   private static VertexConsumerProvider.Immediate buffers;
   private static long lastFrame, lineStart;
   private static float lastYaw, lastPitch, yawLag, pitchLag;
   private static String lastTrack = "", lastLine = "";
   private static int accent = 0xff9860ed;

   private SkyLyrics() {}

   private static Style font(String name) {
      return Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("geeked", name)));
   }

   public static void close() {
      if (storage != null) storage.close();
      storage = null;
      buffers = null;
      lastFrame = 0;
   }

   public static void render() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (!GeekedConfig.spotifyHud || GeekedConfig.spotifyMode != 2 || !GeekedConfig.lyrics || client.options.hudHidden) {
         lastFrame = 0;
         return;
      }
      Camera camera = client.gameRenderer.getCamera();
      if (!camera.isReady() || client.world == null) return;
      long now = System.nanoTime();
      float dt = (now - lastFrame) * 1e-9f;
      boolean reset = lastFrame == 0 || dt > .25f;
      lastFrame = now;
      float yaw = camera.getYaw(), pitch = camera.getPitch();
      float fov = ((SkyFovAccessor)client.gameRenderer).geeked$worldFov(camera,
         client.getRenderTickCounter().getTickProgress(true), true);
      float tangent = (float)Math.tan(Math.toRadians(Math.clamp(fov, 1f, 160f)) * .5);
      float width = HEIGHT * client.getWindow().getFramebufferWidth() / Math.max(1, client.getWindow().getFramebufferHeight());

      // Follow the rendered camera, including third-person front view. Only the small
      // residual motion is damped. A complete turn can never strand the lyrics behind us.
      float turn = MathHelper.wrapDegrees(yaw - lastYaw);
      float tilt = pitch - lastPitch;
      lastYaw = yaw;
      lastPitch = pitch;
      if (reset || Math.abs(turn) > 90 || Math.abs(tilt) > 60) {
         yawLag = pitchLag = 0;
      } else {
         float decay = (float)Math.exp(-dt * 9f);
         yawLag = Math.clamp(yawLag * decay - turn * .45f, -8f, 8f);
         pitchLag = Math.clamp(pitchLag * decay + tilt * .38f, -4f, 4f);
      }
      float focal = HEIGHT / (2 * tangent);
      float x = Math.clamp(focal * tan(yawLag), -width * .075f, width * .075f);
      float y = HEIGHT * .25f + focal * tan(pitchLag);
      // Keep the text above the horizon as the player looks down. Let it leave
      // the view with the sky instead of pinning it to the ground.
      float horizon = focal * tan(Math.clamp(pitch, 0f, 89f));
      y = Math.max(Math.clamp(y, HEIGHT * .19f, HEIGHT * .33f), horizon + 28);
      if (y > HEIGHT * .5f + 60) return;

      float unit = DISTANCE / focal;
      Matrix4f plane = new Matrix4f().rotation(camera.getRotation())
         .translate(x * unit, y * unit, -DISTANCE).scale(unit, -unit, unit);
      if (storage == null) {
         storage = new BufferAllocator(65536);
         buffers = VertexConsumerProvider.immediate(storage);
      }

      TrackState track = SpotifyService.state();
      String song = track == null ? "" : track.key();
      String current = SpotifyService.message(), previous = "", next = "", info = "";
      if (track != null) {
         long position = track.position();
         Lyrics.Current line = Lyrics.current(position);
         String[] nearby = Lyrics.around(position);
         previous = nearby[0];
         current = line.text();
         next = nearby[1];
         info = track.title() + "  •  " + track.artist();
      }
      if (!current.equals(lastLine) || !song.equals(lastTrack)) {
         lineStart = now;
         lastLine = current;
         lastTrack = song;
      }
      float t = GeekedGfx.easeOut((now - lineStart) / 280000000f);
      float offset = (1 - t) * 7;
      TextRenderer font = client.textRenderer;
      float max = width * .77f;
      Text headline = Text.literal(current).setStyle(MAIN);
      float length = GeekedGfx.width(font, headline);
      float scale = Math.min(1.34f, max / Math.max(1, length));
      if (scale < .8f) {
         headline = GeekedGfx.fit(font, current, false, max);
         length = GeekedGfx.width(font, headline);
         scale = 1;
      }
      int target = track != null && Artwork.ready() ? Artwork.accent() : 0x9860ed;
      accent = GeekedGfx.blend(accent, 0xff000000 | target, reset ? 1f : 1 - (float)Math.exp(-dt * 6f));
      if (GeekedConfig.coverGlow) glow(plane, length * scale, accent);
      secondary(plane, font, previous, -24 + offset, max, 1.03f, .52f);
      draw(plane, font, headline, offset, scale, .62f + .38f * t);
      secondary(plane, font, next, 24 + offset, max, 1.03f, .64f);
      secondary(plane, font, info, 44, max, .85f, .66f);
      buffers.draw();
   }

   private static float tan(float degrees) {
      return (float)Math.tan(Math.toRadians(degrees));
   }

   private static void secondary(Matrix4f plane, TextRenderer font, String value, float y, float max, float scale, float alpha) {
      if (value.isBlank()) return;
      Text text = Text.literal(value).setStyle(SECONDARY);
      if (GeekedGfx.width(font, text) * scale > max) text = GeekedGfx.fit(font, value, false, max / scale);
      draw(plane, font, text, y, scale, alpha);
   }

   private static void draw(Matrix4f plane, TextRenderer font, Text text, float y, float scale, float alpha) {
      Matrix4f model = new Matrix4f(plane).translate(0, y, 0).scale(scale);
      float left = -.5f * GeekedGfx.width(font, text);
      // This layer does not write depth. The world rendered afterwards occludes the glyphs.
      font.draw(text, left + .55f, -2.7f, GeekedGfx.withAlpha(0xff120d24, alpha * .7f), false,
         model, buffers, TextRenderer.TextLayerType.SEE_THROUGH, 0, LIGHT);
      // Keep translucent quad sorting from putting the shadow on top of the letters.
      buffers.drawCurrentLayer();
      font.draw(text, left, -3.5f, GeekedGfx.withAlpha(-1, alpha), false,
         model, buffers, TextRenderer.TextLayerType.SEE_THROUGH, 0, LIGHT);
   }

   private static void glow(Matrix4f plane, float width, int color) {
      VertexConsumer out = buffers.getBuffer(GLOW);
      float x = width * .72f + 42;
      int tint = GeekedGfx.withAlpha(color, .32f);
      out.vertex(plane, -x, -41, 0).texture(0, 0).color(tint);
      out.vertex(plane, -x,  41, 0).texture(0, 1).color(tint);
      out.vertex(plane,  x,  41, 0).texture(1, 1).color(tint);
      out.vertex(plane,  x, -41, 0).texture(1, 0).color(tint);
   }
}
