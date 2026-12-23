package org.geek.geeked.client;

import org.geek.geeked.client.gui.FixedScreen;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.input.AbstractInput;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.gui.GeekedSettingsScreen;
import org.geek.geeked.client.gui.LiquidGlass;

public class GeekedSettingsButton extends PressableWidget {
   private static final Identifier GEAR = Identifier.of("geeked", "textures/gui/settings.png");
   private final Screen parent;
   private final float idleAlpha;
   private final boolean inHeader;
   private float hover;
   private boolean wasHovered;
   private long lastNanos = System.nanoTime();

   public GeekedSettingsButton(Screen parent, float idleAlpha) {
      this(parent, idleAlpha, false);
   }

   public GeekedSettingsButton(Screen parent, float idleAlpha, boolean inHeader) {
      super(8, 8, 24, 24, Text.literal(GeekedLang.t("Settings")));
      this.parent = parent;
      this.idleAlpha = idleAlpha;
      this.inHeader = inHeader;
   }

   public void playDownSound(SoundManager soundManager) {
      GeekedSounds.click();
   }

   public void onPress(AbstractInput input) {
      MinecraftClient.getInstance().setScreen(new GeekedSettingsScreen(this.parent));
   }

   protected void drawIcon(DrawContext context, int mouseX, int mouseY, float delta) {
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (float)(now - this.lastNanos) / 1.0E9F);
      this.lastNanos = now;
      float target = this.active && this.isSelected() ? 1.0F : 0.0F;
      if (this.isHovered() && !this.wasHovered && this.active) {
         GeekedSounds.hover();
      }

      this.wasHovered = this.isHovered();
      this.hover += (target - this.hover) * (1.0F - (float)Math.exp(-dt * 17.0F));
      if (Math.abs(this.hover - target) < .002F) this.hover = target;
      TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
      Text label = GeekedGfx.ui(this.getMessage());
      float w = 24.0F;
      if (!inHeader && this.hover > 0) w += (GeekedGfx.width(renderer, label) + 12) * this.hover;
      this.setWidth(Math.round(w));
      float alpha = (this.idleAlpha + (1.0F - this.idleAlpha) * this.hover) * this.alpha;
      float x = this.getX();
      float y = this.getY();
      int back = GeekedGfx.blend(0xED211A36, 0xFF483270, this.hover);
      if (LiquidGlass.enabled()) {
         int tint = GeekedGfx.blend(0xFF302A50, 0xFF000000 | MenuConfig.accentRgb, this.hover);
         LiquidGlass.bubble(context, x, y, w, 24, tint, alpha, true);
      } else {
         GeekedGfx.roundedRect(context, x, y, w, 24, 12, GeekedGfx.withAlpha(back, alpha));
         GeekedGfx.roundedRing(context, x, y, w, 24, 12, .75F,
            GeekedGfx.withAlpha(0xFFDCD1FF, alpha * (.5F + .5F * this.hover)),
            GeekedGfx.withAlpha(0xFFAA83FF, alpha * (.24F + .52F * this.hover)));
      }

      // Rotate through just one tooth, then settle back onto the pixel grid.
      int scale = parent instanceof FixedScreen ? org.geek.geeked.client.gui.UiScale.PIXELS : Math.clamp(MinecraftClient.getInstance().getWindow().getScaleFactor(), 1, 4);
      int size = 16 * scale;
      int u = size == 64 ? 0 : size == 16 ? 96 : 64;
      int v = size <= 32 ? 48 : 0;
      var matrices = context.getMatrices();
      matrices.pushMatrix();
      matrices.translate(x + 12, y + 12);
      if (this.hover > 0 && this.hover < 1) matrices.rotate(this.hover * (float)Math.PI / 4);
      context.drawTexture(RenderPipelines.GUI_TEXTURED, GEAR, -8, -8, u, v, 16, 16,
         size, size, 112, 80, GeekedGfx.withAlpha(-1, .6F * this.alpha + .4F * alpha));
      matrices.popMatrix();
      if (!inHeader && this.hover > .05F) {
         context.enableScissor((int)x + 24, (int)y, (int)x + Math.round(w) - 1, (int)y + 24);
         GeekedGfx.drawTextF(context, renderer, label, x + 26, GeekedGfx.textY(y + 12, 6), GeekedGfx.withAlpha(-1, this.hover));
         context.disableScissor();
      }
   }

   protected void appendClickableNarrations(NarrationMessageBuilder builder) {
      this.appendDefaultNarrations(builder);
   }
}
