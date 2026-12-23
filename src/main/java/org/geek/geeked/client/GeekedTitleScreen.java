package org.geek.geeked.client;

import org.geek.geeked.client.gui.FixedScreen;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;

public class GeekedTitleScreen extends FixedScreen {
   private static final String NAME = "GEEKEDCLIENT";
   private static final String TAGLINE = "MINECRAFT  /  JAVA EDITION";
   private static final float RUN_START = 2100.0F;
   private static final float RUN_MS = 3200.0F;
   private static final float TURN_MS = 900.0F;
   private final long openedAt = System.nanoTime();
   private long lastFrame = this.openedAt;
   private float parallaxX;
   private float parallaxY;
   private GeekedMenuButton[] buttons = new GeekedMenuButton[0];
   private int[] baseX = new int[0];
   private int titleCenterY;
   private int accentY;
   private int taglineY;
   private float headerCenterX;
   private float menuRight;
   private float finalShift;
   private int characterUnit;
   private int characterFeetY;
   private float characterFinalX;

   public GeekedTitleScreen() {
      super(Text.literal("Geeked"));
   }

   protected void init() {
      super.init();
      boolean compact = this.uiHeight < 300;
      int buttonWidth = Math.min(230, Math.max(80, this.uiWidth - 48));
      int buttonHeight = compact ? 22 : 28;
      int gap = compact ? 6 : 9;
      int menuHeight = buttonHeight * 4 + gap * 3;
      int headerHeight = compact ? 62 : 78;
      int blockHeight = headerHeight + (compact ? 18 : 28) + menuHeight;
      int top = Math.max(10, (this.uiHeight - blockHeight) / 2 - 4);
      this.titleCenterY = top + 12;
      this.accentY = top + 36;
      this.taglineY = this.accentY + 13;
      int menuY = top + headerHeight + (compact ? 18 : 28) - 8;
      int menuX = (this.uiWidth - buttonWidth) / 2;
      this.headerCenterX = menuX + buttonWidth / 2.0F;
      this.menuRight = menuX + buttonWidth + 8;
      int menuFinalX = Math.max(24, (int)(this.uiWidth * 0.09F));
      this.finalShift = menuFinalX - menuX;
      int finalRight = menuFinalX + buttonWidth;
      this.characterUnit = Math.max(2, Math.min(9, (int)(this.uiHeight * 0.46F / 32.0F)));
      this.characterFeetY = menuY + menuHeight;
      this.characterFinalX = finalRight + (this.uiWidth - finalRight) / 2.0F;
      if (this.uiWidth - finalRight < this.characterUnit * 16 + 70 || this.finalShift > -12.0F) {
         this.characterUnit = 0;
         this.finalShift = 0.0F;
      }

      this.addDrawableChild(new GeekedSettingsButton(this, 1.0F));
      this.buttons = new GeekedMenuButton[4];
      this.baseX = new int[4];
      Runnable[] actions = new Runnable[]{
         () -> this.client.setScreen(new SelectWorldScreen(this)),
         () -> this.client.setScreen(new MultiplayerScreen(this)),
         () -> this.client.setScreen(new OptionsScreen(this, this.client.options)),
         this.client::scheduleStop
      };
      String[] keys = new String[]{"menu.singleplayer", "menu.multiplayer", "menu.options", "menu.quit"};

      for (int i = 0; i < 4; i++) {
         this.baseX[i] = menuX;
         this.buttons[i] = (GeekedMenuButton)this.addDrawableChild(
            new GeekedMenuButton(
               menuX,
               menuY + (buttonHeight + gap) * i,
               buttonWidth,
               buttonHeight,
               Text.translatable(keys[i]),
               i == 0,
               this.openedAt,
               300L + i * 110L,
               actions[i]
            )
         );
      }
   }

   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
   }

   protected void renderUi(DrawContext context, int mouseX, int mouseY, float delta) {
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      float follow = 1.0F - (float)Math.exp(-dt * 3.0F);
      this.parallaxX = this.parallaxX + (mouseX - this.uiWidth / 2.0F - this.parallaxX) * follow;
      this.parallaxY = this.parallaxY + (mouseY - this.uiHeight / 2.0F - this.parallaxY) * follow;
      float t = GeekedGfx.millisSince(this.openedAt);
      float u = GeekedGfx.clamp((t - 2100.0F) / 3200.0F);
      boolean hasCharacter = this.characterUnit > 0 && GeekedCharacter.available();
      float startX = this.uiWidth + this.characterUnit * 8.0F;
      float characterX = startX + (this.characterFinalX - startX) * GeekedGfx.easeOut(u);
      float shift = 0.0F;
      if (hasCharacter) {
         float front = characterX - this.characterUnit * 5.5F;
         shift = Math.max(this.finalShift, Math.min(0.0F, front - 10.0F - this.menuRight));
      }

      int rounded = Math.round(shift);

      for (int i = 0; i < this.buttons.length; i++) {
         this.buttons[i].setX(this.baseX[i] + rounded);
         this.buttons[i].setVisualOffset(shift - rounded);
      }

      GeekedBackdrop.render(context, this.uiWidth, this.uiHeight, this.parallaxX, this.parallaxY);
      this.renderHeader(context, t, this.headerCenterX + shift);
      if (hasCharacter) {
         this.renderCharacter(context, t, u, startX, characterX, mouseX, mouseY);
      }

      super.renderUi(context, mouseX, mouseY, delta);
      float fade = GeekedGfx.easeOut(t / 800.0F);
      if (fade < 1.0F) {
         context.fill(0, 0, this.uiWidth, this.uiHeight, GeekedGfx.withAlpha(-16777216, 1.0F - fade));
      }
   }

   public boolean shouldPause() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   private void renderHeader(DrawContext context, float t, float cx) {
      float glowIn = GeekedGfx.easeOut((t - 100.0F) / 900.0F);
      GeekedGfx.glow(context, Math.round(cx), this.titleCenterY, 100, 9133302, 0.26F * glowIn, 0);
      float spacing = 3.0F;
      float total = 0.0F;
      float[] widths = new float["GEEKEDCLIENT".length()];

      for (int i = 0; i < "GEEKEDCLIENT".length(); i++) {
         widths[i] = GeekedGfx.width(this.textRenderer, GeekedGfx.title(String.valueOf("GEEKEDCLIENT".charAt(i))));
         total += widths[i] + (i > 0 ? spacing : 0.0F);
      }

      float x = cx - total / 2.0F;

      for (int i = 0; i < "GEEKEDCLIENT".length(); i++) {
         float e = GeekedGfx.easeOut((t - 140.0F - i * 70.0F) / 650.0F);
         if (e > 0.03F) {
            int color = GeekedGfx.blend(-1, -3889409, (float)i / ("GEEKEDCLIENT".length() - 1));
            float y = GeekedGfx.textY(this.titleCenterY + (1.0F - e) * 12.0F, 24.0F);
            GeekedGfx.drawTextF(context, this.textRenderer, GeekedGfx.title(String.valueOf("GEEKEDCLIENT".charAt(i))), x, y, GeekedGfx.withAlpha(color, e));
         }

         x += widths[i] + spacing;
      }

      float lineIn = GeekedGfx.easeOut((t - 420.0F) / 600.0F);
      float lineWidth = 44.0F * lineIn;
      if (lineWidth > 1.0F) {
         GeekedGfx.roundedRect(context, cx - lineWidth / 2.0F, this.accentY, lineWidth, 3.0F, 1.5F, GeekedGfx.withAlpha(-7643914, lineIn));
      }

      float tagIn = GeekedGfx.easeOut((t - 520.0F) / 700.0F);
      if (tagIn > 0.03F) {
         Text tagline = GeekedGfx.small("MINECRAFT  /  JAVA EDITION");
         float tagWidth = GeekedGfx.width(this.textRenderer, tagline);
         GeekedGfx.drawTextF(
            context,
            this.textRenderer,
            tagline,
            cx - tagWidth / 2.0F,
            GeekedGfx.textY(this.taglineY + (1.0F - tagIn) * 6.0F, 5.0F),
            GeekedGfx.withAlpha(-7371096, tagIn)
         );
      }
   }

   private void renderCharacter(DrawContext context, float t, float u, float startX, float centerX, int mouseX, int mouseY) {
      int unit = this.characterUnit;
      if (!(centerX > this.uiWidth + unit * 9)) {
         float feet = this.characterFeetY;
         float speed = (1.0F - u) * (1.0F - u);
         float taper = GeekedGfx.clamp(speed * 4.0F);
         GeekedGfx.glow(context, Math.round(centerX), Math.round(feet - unit * 16), unit * 30, 9133302, 0.2F, 0);
         GeekedGfx.glowEllipse(context, centerX - unit * 10, feet - unit * 1.6F, unit * 20, unit * 3.4F, 9133302, 0.55F);
         float runYaw = -1.3F;
         if (u < 1.0F) {
            float distance = startX - centerX;
            float phase = distance / unit * 0.5F;
            float bob = Math.abs((float)Math.sin(phase)) * unit * 0.6F * taper;

            for (int i = 0; i < 5; i++) {
               float length = unit * (5.0F + i % 3 * 4.0F) * taper;
               if (length > 2.0F) {
                  float ly = feet - unit * (5.0F + i * 5.5F);
                  float lx = centerX + unit * 5.0F + i % 2 * unit * 2.0F;
                  GeekedGfx.roundedRect(context, lx, ly, length, 1.4F, 0.7F, GeekedGfx.withAlpha(-3885571, 0.35F * taper));
               }
            }

            GeekedCharacter.draw(context, centerX, feet - bob, unit, runYaw, -0.17F * taper, phase, 0.9F * taper, 0.0F, 0.0F, 1.0F);
         } else {
            float since = t - 5300.0F;
            float turn = GeekedGfx.easeInOut(since / 900.0F);
            float sway = (float)Math.sin(t * 9.0E-4) * 0.14F * turn;
            float yaw = runYaw + (-0.5F - runYaw) * turn + sway;
            float bob = (float)Math.sin(t * 0.0018) * unit * 0.3F * turn;
            float headYaw = Math.max(-1.0F, Math.min(1.0F, (mouseX - centerX) / (this.uiWidth * 0.5F))) * 0.5F * turn;
            float headPitch = Math.max(-1.0F, Math.min(1.0F, (feet - unit * 28 - mouseY) / (this.uiHeight * 0.6F))) * 0.35F * turn;
            GeekedCharacter.draw(context, centerX, feet - bob, unit, yaw, -0.17F * (1.0F - turn) * taper, 0.0F, 0.0F, headYaw, headPitch, 1.0F);
         }
      }
   }
}
