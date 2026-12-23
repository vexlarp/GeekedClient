package org.geek.geeked.client.clean;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Text;
import org.geek.geeked.client.GeekedGfx;

/**
 * Parses chat/system lines into small "Received $X (tax $Y)" pop-ups.
 * The regexes are in geeked-clean.properties (payRegex / taxRegex) so you can fit them to the
 * server's real wording without recompiling. Group 1 of each regex = the amount.
 */
public final class Payments {
   private static final long HOLD_MS = 3600L;
   private static final long TAX_WAIT_MS = 1500L;
   private static final int MAX_TOASTS = 3;
   private static final int MAX_LEARN_LINES = 120;
   private static final List<Toast> TOASTS = new ArrayList<>();
   private static String payKey = "";
   private static String taxKey = "";
   private static Pattern pay;
   private static Pattern tax;
   private static int learned;

   private static final class Toast {
      final String amount;
      String taxAmount;
      final long born = System.currentTimeMillis();
      final Spring slide = new Spring(0.0F, 190.0F, 15.0F);
      boolean leaving;

      Toast(String amount, String taxAmount) {
         this.amount = amount;
         this.taxAmount = taxAmount;
         this.slide.to(1.0F);
      }
   }

   private Payments() {
   }

   private static void compile() {
      if (!CleanConfig.payRegex.equals(payKey)) {
         payKey = CleanConfig.payRegex;
         try {
            pay = Pattern.compile(payKey);
         } catch (Exception e) {
            pay = null;
         }
      }
      if (!CleanConfig.taxRegex.equals(taxKey)) {
         taxKey = CleanConfig.taxRegex;
         try {
            tax = Pattern.compile(taxKey);
         } catch (Exception e) {
            tax = null;
         }
      }
   }

   private static String grab(Pattern p, String line) {
      if (p == null) {
         return null;
      }
      Matcher m = p.matcher(line);
      return m.find() && m.groupCount() >= 1 && m.group(1) != null ? m.group(1).replaceAll("\\s+", "") : null;
   }

   private static String money(String raw) {
      return raw.startsWith("$") ? raw : "$" + raw;
   }

   public static void onMessage(Text message) {
      if (!CleanConfig.payments) {
         return;
      }
      compile();
      String line = message.getString();
      if (line.length() > 400) {
         return;
      }
      String got = grab(pay, line);
      String taxed = grab(tax, line);
      if (got != null) {
         TOASTS.add(new Toast(money(got), taxed == null ? null : money(taxed)));
         while (TOASTS.size() > MAX_TOASTS) {
            TOASTS.remove(0);
         }
      } else if (taxed != null && !TOASTS.isEmpty()) {
         // tax line arriving right after the payment line
         Toast last = TOASTS.get(TOASTS.size() - 1);
         if (last.taxAmount == null && System.currentTimeMillis() - last.born < TAX_WAIT_MS) {
            last.taxAmount = money(taxed);
         }
      } else if (CleanConfig.learnLog && line.indexOf('$') >= 0 && learned < MAX_LEARN_LINES) {
         learn(line);
      }
   }

   /** Unmatched lines with a "$" go to config/geeked-unmatched.txt so the regex can be fitted to them. */
   private static void learn(String line) {
      learned++;
      try {
         Path file = FabricLoader.getInstance().getConfigDir().resolve("geeked-unmatched.txt");
         Files.writeString(file, line + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
      } catch (Exception e) {
      }
   }

   public static void render(DrawContext context, int sw, int top) {
      if (TOASTS.isEmpty()) {
         return;
      }
      MinecraftClient client = MinecraftClient.getInstance();
      TextRenderer tr = client.textRenderer;
      long now = System.currentTimeMillis();
      int row = 0;
      Iterator<Toast> it = TOASTS.iterator();
      while (it.hasNext()) {
         Toast t = it.next();
         long hold = t.taxAmount == null ? HOLD_MS : HOLD_MS + 600L;
         if (!t.leaving && now - t.born > hold) {
            t.leaving = true;
            t.slide.to(0.0F);
         }
         float s = t.slide.get();
         if (t.leaving && s < 0.02F) {
            it.remove();
            continue;
         }
         Text label = GeekedGfx.small("Received");
         Text amount = GeekedGfx.ui(Text.literal(t.amount));
         Text taxText = t.taxAmount == null ? null : GeekedGfx.small("(tax " + t.taxAmount + ")");
         float lw = GeekedGfx.width(tr, label);
         float aw = GeekedGfx.width(tr, amount);
         float tw = taxText == null ? 0.0F : GeekedGfx.width(tr, taxText) + 5.0F;
         float w = 10.0F + lw + 5.0F + aw + tw + 4.0F;
         float h = 17.0F;
         float slideIn = Math.max(0.0F, s);
         float x = sw - w - 6.0F + (1.0F - slideIn) * (w + 14.0F);
         float y = top + row * (h + 4.0F);
         float alpha = GeekedGfx.clamp(slideIn * 1.4F);
         org.geek.geeked.client.gui.LiquidGlass.panel(context, x, y, w, h, 4.0F, GeekedGfx.withAlpha(0xFF0D0A13, 0.82F * alpha));
         GeekedGfx.roundedRect(context, x + 3.0F, y + 4.0F, 1.5F, h - 8.0F, 0.7F, GeekedGfx.withAlpha(GeekedGfx.PURPLE, alpha));
         float cy = y + h / 2.0F;
         float tx = x + 9.0F;
         GeekedGfx.drawTextF(context, tr, label, tx, GeekedGfx.textY(cy, 6.0F), GeekedGfx.withAlpha(0xFF9A93A8, alpha));
         tx += lw + 5.0F;
         GeekedGfx.drawTextF(context, tr, amount, tx, GeekedGfx.textY(cy, 6.0F), GeekedGfx.withAlpha(0xFFFFFFFF, alpha));
         tx += aw + 5.0F;
         if (taxText != null) {
            GeekedGfx.drawTextF(context, tr, taxText, tx, GeekedGfx.textY(cy, 6.0F), GeekedGfx.withAlpha(0xFF8A8497, alpha));
         }
         row++;
      }
   }
}
