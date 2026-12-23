package org.geek.geeked.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.geek.geeked.client.*;
import org.geek.geeked.client.clean.CleanConfig;
import org.geek.geeked.client.cosmetic.Inspector;
import org.geek.geeked.client.halo.*;
import org.geek.geeked.client.relic.RelicConfig;
import org.geek.geeked.client.sky.SkyStyle;
import org.geek.geeked.client.spotify.SpotifyHud;
import org.geek.geeked.client.spotify.SpotifyService;

/** GUI-only preview. Trying an inactive cosmetic never enables it in the world. */
final class PreviewPane {
   private static final net.minecraft.util.Identifier BLOSSOM = net.minecraft.util.Identifier.of("geeked", "textures/gui/blossom.png");
   private static final net.minecraft.util.Identifier WORDS = net.minecraft.util.Identifier.of("geeked", "textures/gui/words.png");
   private static final net.minecraft.util.Identifier FADE = net.minecraft.util.Identifier.of("geeked", "textures/gui/words_fade.png");
   private final PlayerPreview avatar=new PlayerPreview();
   private String module="";
   private int x,y,w,h;
   private float yaw=15,target=15,pitch;
   private boolean dragging,detail,rotates,solo;
   private double lastX,lastY;
   private long start;

   void reset(String name) {
      module=name;
      dragging=detail=false;
      solo=name.equals("Wings");
      yaw=target=name.equals("Wings")?165:15;
      pitch=name.equals("Relics")?.2f:.42f;
      start=System.nanoTime();
   }

   private boolean lens(){return module.equals("Halo")||module.equals("Relics");}
   private void label(DrawContext ctx,String value,int cx,int cy,int width,int tint) {
      var font=MinecraftClient.getInstance().textRenderer;
      var text=GeekedGfx.fit(font,value,true,width);
      GeekedUi.text(ctx,text,cx-GeekedGfx.width(font,text)/2,cy,tint);
   }

   void draw(DrawContext ctx,int x,int y,int w,int h,int mx,int my,float alpha,float follow) {
      this.x=x;this.y=y;this.w=w;this.h=h;
      int cx=x+w/2,cy=y+h/2;
      int white=GeekedGfx.withAlpha(-1,alpha);
      int accent=MenuConfig.accentRgb;
      yaw+= (target-yaw)*follow;
      boolean blade=module.equals("Inspect Animations");
      rotates=switch(module){case "","Wings","Halo","Relics","Jump Circles","Inspect Animations"->true;default->false;};
      ctx.enableScissor(x,y,x+w,y+h);
      GeekedGfx.glowEllipse(ctx,x-w*.15f,y-h*.09f,w*1.3f,h*1.1f,accent,.34f*alpha);
      if(!rotates){
         example(ctx,cx,cy,white);
         ctx.disableScissor();
         return;
      }
      boolean relic=module.equals("Relics");
      boolean circle=module.equals("Jump Circles");
      int top=y+7,end=y+h-26;
      boolean wing=module.equals("Wings");
      if(lens()||wing){
         String title=wing?(solo?"Full outfit":"Wings only"):(detail?"On player":"Close-up");
         if(LiquidGlass.enabled())LiquidGlass.bubble(ctx,cx-34,y+5,68,17,accent,alpha,false);
         else GeekedGfx.roundedRect(ctx,cx-34,y+5,68,17,8,GeekedGfx.withAlpha(0x24ffffff,alpha));
         label(ctx,title,cx,y+13,64,white);
         top=y+24;
      }
      if(blade) {
         float tilt=GeekedConfig.inspectWeapon==0
            ? switch(GeekedConfig.karambitPose){case 1->3.05f;case 2->.52f;default->1.49f;}
            : switch(GeekedConfig.karambitPose){case 1->.1f;case 2->1.12f;default->.67f;};
         Inspector.blade(ctx,x+3,top,w-6,end-top,tilt,(float)Math.toRadians(yaw));
      }else if(detail){
         Inspector.add(ctx,x+2,top,w-4,end-top,relic,(float)Math.toRadians(yaw),pitch);
      }else{
         GeekedGfx.glowEllipse(ctx,cx-w*.37f,end-15,w*.74f,24,0x040411,.82f*alpha);
         avatar.draw(ctx,x+5,top,x+w-5,end,yaw,GeekedConfig.wings||module.equals("Wings"),
             !solo&&(HaloConfig.halo||module.equals("Halo")),circle,!solo&&(RelicConfig.relics||relic));
      }
      for(int side=-1;side<=1;side+=2){
         int ax=side<0?x+14:x+w-14;
         boolean hot=Math.abs(mx-ax)<11 && Math.abs(my-cy)<11;
         if(LiquidGlass.enabled())LiquidGlass.bubble(ctx,ax-10,cy-10,20,20,accent,alpha,hot);
         else GeekedGfx.circle(ctx,ax,cy,10,GeekedGfx.withAlpha(hot?0x55ffffff:0x21ffffff,alpha));
         MenuIcons.draw(ctx,side<0?"left":"right",ax,cy,11,alpha);
      }
      MenuIcons.draw(ctx,"turn",cx-32,y+h-13,12,alpha);
      label(ctx,"Drag to rotate",cx+8,y+h-13,w-24,white);
      ctx.disableScissor();
   }

   private void example(DrawContext ctx,int cx,int cy,int white){
      int width=Math.min(w-18,195);
      if(module.equals("Spotify HUD") && GeekedConfig.spotifyMode<2){
         SpotifyHud.preview(ctx,cx,cy,w-14,h-16);return;
      }
      if(module.equals("Atmosphere")||module.equals("Spotify HUD")||module.equals("Stream mode")){
         SkyStyle sky=SkyStyle.current();
         // One static capture per style avoids running another live sky in the menu.
         int pw=Math.max(w,(h*4+2)/3), ph=Math.max(h,(w*3+3)/4);
         if (module.equals("Spotify HUD") && GeekedConfig.spotifyMode == 3) {
            ctx.fillGradient(x,y,x+w,y+h,0xff050617,0xff171528);
            int cardW=Math.min(w,4*h/3), cardH=cardW*3/4;
            int left=cx-cardW/2, top=cy-cardH/2-8;
            ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, WORDS,
                left,top,0,0,cardW,cardH,640,480,640,480,0xff000000|GeekedConfig.lyricColour);
            if (GeekedConfig.lyricGradient)
               ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, FADE,
                  left,top,0,0,cardW,cardH,640,480,640,480,0xff000000|GeekedConfig.lyricEndColour);
            label(ctx,"Up close 3D",cx,y+h-36,width,white);
            label(ctx,SpotifyService.lyricStatus(),cx,y+h-18,width,0xffc7c3e1);
            return;
         }
         ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, BLOSSOM,
            cx-pw/2,cy-ph/2,0,0,pw,ph,320,240,320,240,-1);
         ctx.fillGradient(x,y+h-48,x+w,y+h,0x00000000,0xd5060516);
         if(module.equals("Stream mode")) {
            int cap=GeekedConfig.fpsCeiling();
            ctx.fillGradient(x,y+h-92,x+w,y+h,0x00000000,0xd8090516);
            label(ctx,GeekedConfig.streamMode?"Stream mode on":"Stream mode off",cx,y+h-52,width,white);
            label(ctx,cap==0?"Game FPS limit":"Up to "+cap+" FPS",cx,y+h-36,width,white);
            label(ctx,"Pauses blur and limits particles",cx,y+h-20,width,white);
         } else if(module.equals("Spotify HUD"))label(ctx,GeekedConfig.spotifyMode==3?"Up close 3D":"Lyrics in sky",cx,y+h-16,width,white);
         else label(ctx,sky.title,cx,y+h-16,width,white);
      }else if(module.equals("Motion Blur") && GeekedConfig.streamMode){
         label(ctx,"Blur paused",cx,cy,width,white);
      }else if(module.equals("Hit Particles")){
         float age=(float)((System.nanoTime()-start)*1e-9%(GeekedConfig.particleLife+.25f));
         HitParticles.preview(ctx,cx,cy,w,h,age);
         label(ctx,HitParticles.SHAPES[GeekedConfig.particleShape],cx,y+h-14,width,white);
      }else if(module.equals("Pay Pop-ups")){
         float age=CleanConfig.calm?1:Math.min(1,GeekedGfx.millisSince(start)/400f);
         int top=cy-12+(int)(14*(1-GeekedGfx.easeOut(age)));
         LiquidGlass.panel(ctx,cx-width/2,top,width,24,9,0xee242034);
         label(ctx,"+ $250.00",cx,top+12,width,0xff95f7cf);
      }else{
         double t=CleanConfig.calm?1:GeekedGfx.millisSince(start)*.003;
         for(int i=MenuConfig.blurStrength;i>=0;i--){
            int pos=cx+(int)(Math.sin(t-i*.05)*width*.36);
            GeekedGfx.circle(ctx,pos,cy,10,i==0?white:GeekedGfx.withAlpha(0xabab94ff,1f/(i+1)));
         }
      }
   }

   boolean click(int mx,int my,int button){
      if(!rotates || button!=0 || !GeekedUi.inside(mx,my,x,y,w,h))return false;
      if(module.equals("Wings")&&Math.abs(mx-x-w/2)<=35 && Math.abs(my-y-13)<=10){
         solo=!solo;
         GeekedSounds.click();
      }else if(lens()&&Math.abs(mx-x-w/2)<=35 && Math.abs(my-y-13)<=10){
         detail=!detail;
         yaw=target=15;
         GeekedSounds.click();
      }else if(Math.abs(my-y-h/2)<=12 && (mx<x+26 || mx>x+w-26)){
         target+=mx<x+w/2?-45:45;
      }else{dragging=true;lastX=mx;lastY=my;}
      return true;
   }
   boolean drag(double mx,double my){
      if(!dragging)return false;
      yaw=target+=(float)(mx-lastX)*(detail?1.2f:-1.45f);
      if(detail)pitch=Math.clamp(pitch+(float)(my-lastY)*.012f,-1.45f,1.45f);
      lastX=mx;lastY=my;return true;
   }
   void release(){dragging=false;}
}

