package org.geek.geeked.client.spotify;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.gui.LiquidGlass;

/** Draw and hit-test in the same card-local coordinates, independent of HUD scale. */
final class SpotifyCard {
   static final int WIDTH = 250;
   static final int VOLUME_LEFT = 138;
   static final int VOLUME_WIDTH = 67;
   private static final float[] OPACITY = {.68f, .88f, 1f};
   private static final Style TRACK = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("geeked","track")));
   private static final Identifier FACE = asset("card");
   private static final Identifier WASH = asset("card_light");
   private static final Identifier DECK = asset("deck");
   private static final Identifier DECK_WASH = asset("deck_light");
   private static final Identifier RECORD = asset("record");
   private static final Identifier SHEEN = asset("reflection");
   private static final Identifier ARM = asset("arm");
   private static final Identifier SPINDLE = asset("spindle");
   private static final Identifier COVER = asset("cover");
   private static final Identifier LABEL = asset("label");
   private static final Identifier MARK = asset("spotify");
   private static final Identifier[] VOLUME = {asset("volume0"),asset("volume1"),asset("volume2")};
   private static final Identifier PLAY = Identifier.of("geeked","textures/gui/play.png");
   private static final Identifier NEXT = Identifier.of("geeked","textures/gui/next.png");
   private static final Identifier PREV = Identifier.of("geeked","textures/gui/prev.png");

   private float angle, rate, arm, phase;
   private final float[] hover = new float[3];
   private int pressed = -1;
   private long pressedAt, titleSince, lineSince;
   private String lastName = "", lastArtist = "", lastLine = "", oldPrev = "", lastPrev = "";
   private Text title = Text.empty(), artistText = Text.empty(), brand = Text.empty(), pausedText = Text.empty();
   private int textScale = -1;
   private boolean idle;
   private boolean wasVinyl;
   private int timeScale, shownVolume = -1;
   private long shownElapsed = -1, shownRemaining = -1;
   private Text elapsed = Text.empty(), remaining = Text.empty(), percent = Text.empty();

   private static Identifier asset(String name) {
      return Identifier.of("geeked","textures/gui/music/" + name + ".png");
   }

   static boolean vinyl() { return GeekedConfig.spotifyMode == 1; }
   static int height() { return vinyl() ? 164 : 134; }
   private static int controlsY() { return height()-21; }

   private static int buttonX(int i,int volume) {
      return volume >= 0 ? 54+(i-1)*31 : WIDTH/2+(i-1)*36;
   }

   static int buttonAt(double x,double y,int volume) {
      for (int i=0;i<3;i++) {
         if (Math.hypot(x-buttonX(i,volume), y-controlsY()) <= (i==1 ? 14 : 12)) return i;
      }
      return -1;
   }

   static boolean onVolume(double x,double y,int volume) {
      return volume >= 0 && x >= VOLUME_LEFT-5 && x <= VOLUME_LEFT+VOLUME_WIDTH+5 && Math.abs(y-controlsY())<=8;
   }

   static int volumeAt(double x) {
      return (int)Math.round(Math.clamp((x-VOLUME_LEFT)/VOLUME_WIDTH,0,1)*100);
   }

   void press(int index) {
      pressed = index;
      pressedAt = System.nanoTime();
   }

   void draw(DrawContext ctx, TrackState track, long now, float dt, int rgb, int volume,
             double mx, double my, boolean volumeDrag) {
      boolean playing = track != null && track.playing();
      boolean hasArt = track != null && Artwork.ready();
      long duration = track == null ? 0 : Math.max(0,track.durationMs());
      long position = track == null ? 0 : Math.max(0,track.position());
      float progress = duration == 0 ? 0 : GeekedGfx.clamp((float)position / duration);
      int accent = 0xff000000 | rgb;
      int ink = GeekedGfx.blend(accent,0xffffffff,.50f);
      int meter = GeekedGfx.blend(accent,0xffffffff,.25f);
      float opacity = OPACITY[GeekedConfig.hudGlass];
      TextRenderer font = MinecraftClient.getInstance().textRenderer;

      if (LiquidGlass.enabled()) {
         LiquidGlass.music(ctx,WIDTH,height(),accent,opacity);
      } else if (org.geek.geeked.client.gui.OutlineLook.on()) {
         org.geek.geeked.client.gui.OutlineLook.panel(ctx,0,0,WIDTH,height(),16,accent,opacity);
      } else {
         // The shadow margin belongs only to the non-glass textures.
         sprite(ctx,vinyl() ? DECK : FACE,-8,-8,WIDTH+16,height()+16,GeekedGfx.withAlpha(-1,opacity));
         sprite(ctx,vinyl() ? DECK_WASH : WASH,0,0,WIDTH,height(),GeekedGfx.withAlpha(accent,.48f*opacity));
      }
      rate += ((playing ? 1f : 0f)-rate)*(1-(float)Math.exp(-dt*(playing ? 4.8 : 2.8)));
      phase = (phase+dt*rate*6) % (float)(Math.PI*20);
      angle = (angle+dt*rate*1.39f) % (float)(Math.PI*2);
      if (vinyl()) {
         turntable(ctx,hasArt,playing,progress,dt,accent);
      } else {
         if (GeekedConfig.coverGlow) GeekedGfx.glowEllipse(ctx,5,4,80,80,accent,.45f);
         GeekedGfx.roundedRect(ctx,13,14,64,64,10,0x39000000);
         sprite(ctx,hasArt ? Artwork.ID : COVER,13,12,64,64,-1);
         GeekedGfx.roundedRing(ctx,13,12,64,64,10,.5f,0x42ffffff,0x17ffffff);
      }
      metadata(ctx,font,track,position,now,playing,ink);
      timeline(ctx,font,track!=null,position,duration,progress,meter,volume);
      controls(ctx,font,playing,volume,mx,my,volumeDrag,dt,ink);
   }

   private void turntable(DrawContext ctx,boolean hasArt,boolean playing,float progress,float dt,int accent) {
      if (GeekedConfig.coverGlow) GeekedGfx.glowEllipse(ctx,5,4,110,110,accent,.55f);
      // The light stays in the room while the label turns under it.
      sprite(ctx,RECORD,8,7,104,104,-1);
      var matrices = ctx.getMatrices();
      matrices.pushMatrix();
      matrices.translate(60,59);
      matrices.rotate(.065f*(float)Math.sin(angle));
      sprite(ctx,SHEEN,-52,-52,104,104,-1);
      matrices.popMatrix();
      matrices.pushMatrix();
      matrices.translate(60,59);
      matrices.rotate(angle);
      sprite(ctx,hasArt ? Artwork.LABEL : LABEL,-18,-18,36,36,-1);
      matrices.popMatrix();
      sprite(ctx,SPINDLE,56,55,8,8,-1);

      // Triangle from spindle to pivot to stylus. The arm is rigid and its
      // endpoint travels from the lead-in to the last groove as the song advances.
      double d = Math.hypot(50,39);
      double radius = 43.5 - progress*20;
      double sweep = Math.atan2(50,39)-Math.acos((d*d + 63*63 - radius*radius)/(2*d*63));
      double target = playing ? sweep : -.026;
      arm += (float)((target-arm)*(1-Math.exp(-dt*5.2)));
      matrices.pushMatrix();
      matrices.translate(110,20);
      matrices.rotate(arm);
      sprite(ctx,ARM,-15,-15,30,88,-1);
      matrices.popMatrix();
   }

   private void metadata(DrawContext ctx,TextRenderer font,TrackState track,long position,long now,
                         boolean playing,int ink) {
      int x = vinyl() ? 127 : 90;
      int w = WIDTH-13-x;
      boolean showLyrics = track != null && GeekedConfig.lyrics;
      int top = (vinyl()?20:18) + (showLyrics ? 0 : vinyl()?15:6);
      int scale = MinecraftClient.getInstance().getWindow().getScaleFactor();
      boolean resized = textScale != scale;
      if (resized) {
         textScale = scale;
         brand = GeekedGfx.small("SPOTIFY");
         pausedText = GeekedGfx.small("PAUSED");
      }
      sprite(ctx,MARK,x,top-5,10,10,ink);
      drawText(ctx,font,brand,x+14,top,5,ink);
      if (playing) {
         for (int i=0;i<5;i++) {
            float pulse = (float)Math.sin(phase*(1+.1*i)+i*1.7);
            float h = 2+rate*(4+3.4f*pulse);
            GeekedGfx.roundedRect(ctx,WIDTH-27+i*3,top-h/2,1.8f,h,.9f,ink);
         }
      } else if (track != null) {
         drawText(ctx,font,pausedText,x+w-GeekedGfx.width(font,pausedText),top,5,0xa0ffffff);
      }
      String name = track == null ? "No track" : track.title();
      String artist = track == null ? SpotifyService.message() : track.artist();
      if (artist == null || artist.isBlank()) artist = track == null ? "" : track.album();
      if (artist == null) artist = "";
      if (name == null || name.isBlank()) name = "Untitled";
      if (resized || idle != (track == null) || !name.equals(lastName) || !artist.equals(lastArtist) || wasVinyl != vinyl()) {
         idle = track == null;
         artistText = idle ? GeekedGfx.small(artist) : GeekedGfx.ui(Text.literal(artist));
         lastName = name;
         lastArtist = artist;
         wasVinyl = vinyl();
         title = Text.literal(name).setStyle(TRACK);
         titleSince = now;
         oldPrev = lastPrev = lastLine = "";
      }
      float ms = (now-titleSince)*1e-6f;
      marquee(ctx,font,title,x,top+19,10,w,-1,ms);
      marquee(ctx,font,artistText,x,top+34,track==null?5:7,w,0xffd5d5e0,ms);
      if (showLyrics) lyrics(ctx,font,position,x,vinyl()?86:69,w,now,ink);
   }

   private void lyrics(DrawContext ctx, TextRenderer font, long position, int left, int cy, int width, long now, int ink) {
      Lyrics.Current current = Lyrics.current(position);
      String[] near = vinyl() ? Lyrics.around(position) : null;
      if (!lastLine.equals(current.text())) {
         oldPrev = lastPrev;
         lastPrev = near == null ? "" : near[0];
         lastLine = current.text();
         lineSince = now;
      }
      float t = GeekedGfx.easeOut((now-lineSince)/270000000f);
      float shift = (vinyl()?13:5)*(1-t);
      int half = vinyl()?19:8;
      ctx.enableScissor(left,cy-half,left+width,cy+half);
      if (near != null) {
         if (t<1 && !oldPrev.isEmpty()) {
            drawText(ctx,font,GeekedGfx.fit(font,oldPrev,true,width),left,cy-26+shift,5,GeekedGfx.withAlpha(-1,.35f*(1-t)));
         }
         if (!near[0].isEmpty()) drawText(ctx,font,GeekedGfx.fit(font,near[0],true,width),left,cy-13+shift,5,0x78ffffff);
         if (!near[1].isEmpty()) drawText(ctx,font,GeekedGfx.fit(font,near[1],true,width),left,cy+13+shift,5,0x90ffffff);
      }
      Text line = current.sweep() ? GeekedGfx.small(current.text()) : GeekedGfx.fit(font,current.text(),true,width);
      float length = GeekedGfx.width(font,line);
      float x = left - Math.max(0,length-width)*GeekedGfx.easeInOut((current.progress()-.12f)/.70f);
      drawText(ctx,font,line,x,cy+shift,5,GeekedGfx.withAlpha(ink,.55f+.40f*t));
      if (current.sweep() && current.progress()>0) {
         int edge = Math.clamp((int)Math.ceil(x+length*current.progress()),left,left+width);
         if (edge>left) {
            ctx.enableScissor(left,cy-half,edge,cy+half);
            drawText(ctx,font,line,x,cy+shift,5,GeekedGfx.withAlpha(-1,t));
            ctx.disableScissor();
         }
      }
      ctx.disableScissor();
   }

   private void timeline(DrawContext ctx,TextRenderer font,boolean active,long position,long duration,
                         float fraction,int fill,int volume) {
      int scale = MinecraftClient.getInstance().getWindow().getScaleFactor();
      long seconds = active ? position/1000 : -1;
      long left = duration>0 ? Math.max(0,duration-position)/1000 : -1;
      if (seconds!=shownElapsed || left!=shownRemaining || timeScale!=scale || volume!=shownVolume) {
         shownElapsed = seconds;
         shownRemaining = left;
         timeScale = scale;
         shownVolume = volume;
         elapsed = GeekedGfx.small(active ? format(position) : "--:--");
         remaining = GeekedGfx.small(left<0 ? "--:--" : "-"+format(duration-position));
         percent = GeekedGfx.small(volume<0 ? "" : volume+"%");
      }
      float cy = height()-46;
      float endWidth = GeekedGfx.width(font,remaining);
      float pad = Math.max(40,20+Math.max(endWidth,GeekedGfx.width(font,elapsed)));
      float span = WIDTH-2*pad;
      drawText(ctx,font,elapsed,13,cy,5,0xd7ffffff);
      drawText(ctx,font,remaining,WIDTH-13-endWidth,cy,5,0xd7ffffff);
      GeekedGfx.roundedRect(ctx,pad,cy-1.5f,span,3,1.5f,0x33ffffff);
      if (duration>0) {
         float at = fraction*span;
         GeekedGfx.roundedRect(ctx,pad,cy-1.5f,at,3,1.5f,fill);
         GeekedGfx.circle(ctx,pad+at,cy,3.2f,0xfffcfbff);
      }
   }

   private void controls(DrawContext ctx,TextRenderer font,boolean playing,int volume,double mx,double my,
                         boolean volumeDrag,float dt,int ink) {
      int over = buttonAt(mx,my,volume);
      int y = controlsY();
      for(int i=0;i<3;i++) {
         int x = buttonX(i,volume);
         hover[i] += ((i==over?1:0)-hover[i])*(1-(float)Math.exp(-dt*20));
         float flash = (i==pressed) ? 1-GeekedGfx.easeOut(GeekedGfx.millisSince(pressedAt)/220) : 0;
         float k = 1+.08f*hover[i]-.14f*flash;
         if(i==1) {
            GeekedGfx.circle(ctx,x,y+1,13.7f*k,0x48000000);
            GeekedGfx.circle(ctx,x,y,13.5f*k,GeekedGfx.blend(0xfffaf9ff,ink,hover[i]*.72f));
            int dark = 0xff101017;
            if(playing) {
               GeekedGfx.roundedRect(ctx,x-4*k,y-4.8f*k,2.9f*k,9.6f*k,1,dark);
               GeekedGfx.roundedRect(ctx,x+1.1f*k,y-4.8f*k,2.9f*k,9.6f*k,1,dark);
            } else {
               GeekedGfx.icon(ctx,PLAY,x+.9f,y,11.5f*k,dark);
            }
         } else {
            float alpha = hover[i]*.14f+flash*.2f;
            if(alpha>.005f) GeekedGfx.circle(ctx,x,y,11,GeekedGfx.withAlpha(-1,alpha));
            GeekedGfx.icon(ctx,i==0?PREV:NEXT,x,y,12*k,-1);
         }
      }
      if(volume<0) return;
      int icon = volume==0?0:volume>50?2:1;
      sprite(ctx,VOLUME[icon],116,y-6,12,12,0xffe6e5f1);
      float at = VOLUME_WIDTH*volume/100f;
      boolean hot = volumeDrag || onVolume(mx,my,volume);
      GeekedGfx.roundedRect(ctx,VOLUME_LEFT,y-1.25f,VOLUME_WIDTH,2.5f,1.25f,0x36ffffff);
      GeekedGfx.roundedRect(ctx,VOLUME_LEFT,y-1.25f,at,2.5f,1.25f,hot?ink:0xe6ffffff);
      GeekedGfx.circle(ctx,VOLUME_LEFT+at,y,hot?3.7f:2.6f,-1);
      drawText(ctx,font,percent,WIDTH-13-GeekedGfx.width(font,percent),y,5,0xd7ffffff);
   }

   private static void sprite(DrawContext ctx,Identifier id,int x,int y,int w,int h,int argb) {
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,w,h,w,h,w,h,argb);
   }

   private static void marquee(DrawContext context, TextRenderer font, Text text, float left, float cy, float cap, float width, int color, float ms) {
      float textWidth = GeekedGfx.width(font, text);
      if (textWidth <= width) {
         drawText(context, font, text, left, cy, cap, color);
      } else if (textWidth <= width * 1.20F) {
         // Keep modestly long titles fully visible instead of panning off their first letter.
         float fit = (width-1) / textWidth;
         var matrices = context.getMatrices();
         matrices.pushMatrix();
         matrices.translate(left,cy);
         matrices.scale(fit,fit);
         drawText(context,font,text,0,0,cap,color);
         matrices.popMatrix();
      } else {
         float overflow = textWidth - width;
         float pause = 1800.0F;
         float glide = overflow / 22.0F * 1000.0F;
         float half = pause + glide;
         float p = ms % (2.0F * half);
         boolean back = p >= half;
         float q = back ? p - half : p;
         float k = q < pause ? 0.0F : (q - pause) / glide;
         float offset = overflow * GeekedGfx.easeInOut(back ? 1.0F - k : k);
         context.enableScissor((int)Math.floor(left), (int)Math.floor(cy - 10.0F), (int)Math.ceil(left + width), (int)Math.ceil(cy + 10.0F));
         drawText(context, font, text, left - offset, cy, cap, color);
         context.disableScissor();
      }
   }

   private static String format(long millis) {
      long seconds = Math.max(0L, millis / 1000L);
      return seconds / 60L + ":" + (seconds % 60L < 10L ? "0" : "") + seconds % 60L;
   }

   private static void drawText(DrawContext context, TextRenderer font, Text text, float x, float centerY, float cap, int color) {
      GeekedGfx.drawTextF(context, font, text, x, GeekedGfx.textY(centerY, cap), color);
   }
}
