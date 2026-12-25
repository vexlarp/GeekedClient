package org.geek.geeked.client.clean;

import org.geek.geeked.client.gui.UiScale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.bar.*;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.*;
import org.geek.geeked.client.gui.LiquidGlass;
import org.geek.geeked.client.gui.OutlineLook;

/** Shared dock for every theme. All dimensions are in fixed Geeked UI units. */
public final class SurvivalHud {
   private static final Identifier GLYPHS=Identifier.of("geeked","textures/gui/vitals.png");
   private static final int PANEL=0xf11a1729;
   private static final int TRACK=0x40ffffff;
   private static final String[] NUMBERS=new String[101];
   private static final net.minecraft.text.Text[] VALUES=new net.minecraft.text.Text[NUMBERS.length];
   private static final float[] WIDTHS=new float[NUMBERS.length];
   private static int scale;
   private static long last;
   private static float slot;
   private static int playerId;
   static {for(int i=0;i<NUMBERS.length;i++)NUMBERS[i]=Integer.toString(i);}
   private SurvivalHud(){}

   private static void icon(DrawContext ctx,int id,int x,int y){
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED,GLYPHS,x-5,y-5,id*64,0,10,10,64,64,320,64,-1);
   }
   private static void number(DrawContext ctx,int n,int cx,int cy,int w,int color){
      var font=MinecraftClient.getInstance().textRenderer;
      int current=MinecraftClient.getInstance().getWindow().getScaleFactor();
      if(current!=scale){java.util.Arrays.fill(VALUES,null);scale=current;}
      if(n>=0 && n<VALUES.length){
         if(VALUES[n]==null){
            VALUES[n]=GeekedGfx.small(NUMBERS[n]);WIDTHS[n]=GeekedGfx.width(font,VALUES[n]);
         }
         GeekedGfx.drawTextF(ctx,font,VALUES[n],cx-WIDTHS[n]*.5f,GeekedGfx.textY(cy,6),color);
      }else{
         var text=GeekedGfx.fit(font,Integer.toString(n),true,w);
         GeekedGfx.drawTextF(ctx,font,text,cx-GeekedGfx.width(font,text)*.5f,GeekedGfx.textY(cy,6),color);
      }
   }
   private static void meter(DrawContext ctx,float x,float y,float width,float height,float ratio,int color) {
      GeekedGfx.roundedRect(ctx,x,y,width,height,height*.5f,TRACK);
      if(ratio>0)GeekedGfx.roundedRect(ctx,x,y,Math.max(1,width*GeekedGfx.clamp(ratio)),height,height*.5f,color);
   }
   public static int offhand(PlayerEntity p){return p.getMainArm()==Arm.RIGHT?-1:1;}

   public static void hotbar(DrawContext ctx,PlayerEntity p,int cx,int y){
      int selected=p.getInventory().getSelectedSlot(),accent=MenuConfig.accentRgb;
      long now=System.nanoTime();
      float dt=(now-last)*1e-9f;
      if(dt>.3f || playerId!=p.getId() || CleanConfig.calm || Math.abs(slot-selected)>4)slot=selected;
      else slot+=(selected-slot)*(1-(float)Math.exp(-36*dt));
      playerId=p.getId();last=now;
      int left=cx-99;
      LiquidGlass.panel(ctx,left,y-5,198,26,10,PANEL);
      for(int i=1;i<9;i++){
         int x=cx-95+i*21;
         if(Math.abs(i-.5f-slot)>.58f)ctx.fill(x,y+3,x+1,y+13,0x27ffffff);
      }
      float x=cx+(slot-4)*21-10;
      if(LiquidGlass.styled())LiquidGlass.bubble(ctx,x,y-2,20,20,accent,1,true);
      else GeekedGfx.roundedRect(ctx,x,y-2,20,20,GeekedConfig.theme==1?2:6,0xff000000|GeekedTheme.button(accent));
      if(!OutlineLook.on())GeekedGfx.roundedRing(ctx,x,y-2,20,20,LiquidGlass.enabled()?10:GeekedConfig.theme==1?2:6,.7f,0xbfffffff,0x62ffffff);
      int side=offhand(p);
      if(!p.getOffHandStack().isEmpty())LiquidGlass.panel(ctx,cx+side*115-12,y-4,24,24,9,PANEL);
      var client=MinecraftClient.getInstance();
      if(client.options.getAttackIndicator().getValue()==AttackIndicator.HOTBAR){
         float strength=client.player.getAttackCooldownProgress(0);
         if(strength<1){
            int ax=cx-side*107;
            LiquidGlass.panel(ctx,ax-4,y-4,8,24,4,PANEL);
            GeekedGfx.roundedRect(ctx,ax-1.5f,y+17-18*strength,3,18*strength,1.5f,-1);
         }
      }
   }

   public static void vitals(DrawContext ctx,PlayerEntity p){
      int cx=UiScale.width()/2, y=UiScale.height()-48;
      int hp=(int)Math.ceil(p.getHealth()), bonus=(int)Math.ceil(p.getAbsorptionAmount());
      int health=p.hasStatusEffect(StatusEffects.POISON)?0xff9dda6b:p.hasStatusEffect(StatusEffects.WITHER)?0xffb899dd:
         p.isFrozen()?0xff74e5ff:p.hasStatusEffect(StatusEffects.REGENERATION)?0xffff89c5:0xffff728b;
      if(!CleanConfig.calm && p.hurtTime>0)health=GeekedGfx.blend(health,-1,p.hurtTime*.07f);
      int food=p.getHungerManager().getFoodLevel();
      float sat=p.getHungerManager().getSaturationLevel();
      int left=cx-99,right=cx+15;
      LiquidGlass.panel(ctx,left,y-8,84,16,8,PANEL);
      LiquidGlass.panel(ctx,right,y-8,84,16,8,PANEL);
      icon(ctx,0,left+9,y);
      number(ctx,hp,left+24,y,19,-1);
      meter(ctx,left+36,y-2,41,4,p.getHealth()/Math.max(1,p.getMaxHealth()),health);
      icon(ctx,1,right+75,y);
      number(ctx,food,right+61,y,16,-1);
      meter(ctx,right+7,y-3,42,3,food/20f,p.hasStatusEffect(StatusEffects.HUNGER)?0xff9fb36b:0xffffad66);
      meter(ctx,right+7,y+2,42,1.75f,sat/20f,0xffffe490);
      int armor=p.getArmor();
      boolean breath=p.getAir()<p.getMaxAir()||p.isSubmergedIn(FluidTags.WATER);
      if(armor>0)chip(ctx,left,y-17,2,armor,0xffc7d9ff);
      if(bonus>0)chip(ctx,left+(armor>0?43:0),y-17,0,bonus,0xffffd66b);
      if(breath)chip(ctx,cx+58,y-17,3,(int)Math.ceil(Math.max(0,p.getAir())/20f),0xff99ecff);
   }

   private static void chip(DrawContext ctx,int x,int y,int glyph,int value,int tint) {
      LiquidGlass.panel(ctx,x,y-6,41,13,6,PANEL);
      icon(ctx,glyph,x+9,y);
      number(ctx,value,x+27,y,23,tint);
   }

   public static void mount(DrawContext ctx,LivingEntity mount){
      int cx=UiScale.width()/2, y=UiScale.height()-65;
      chip(ctx,cx+15,y,4,(int)Math.ceil(mount.getHealth()),0xffefcbac);
   }

   public static void level(DrawContext ctx,int xp){
      int cx=UiScale.width()/2,y=UiScale.height()-48;
      LiquidGlass.panel(ctx,cx-12,y-8,24,16,8,PANEL);
      number(ctx,xp,cx,y,23,0xffbcffd6);
   }

   public static boolean bar(DrawContext ctx,Bar bar){
      var p=MinecraftClient.getInstance().player;
      if(p==null||p.isSpectator())return false;
      int x=UiScale.width()/2-96,y=UiScale.height()-37;
      float amount;
      int color;
      if(bar instanceof ExperienceBar){
         amount=p.experienceProgress;color=0xff89f1c2;
      }else if(bar instanceof JumpBar){
         boolean cooldown=p.getJumpingMount()!=null && p.getJumpingMount().getJumpCooldown()>0;
         amount=cooldown?1:p.getMountJumpStrength();
         color=cooldown?0xffa999be:0xff9fdfff;
      }else if(bar instanceof LocatorBar){
         LiquidGlass.panel(ctx,x+5,y,182,5,3,PANEL);
         return true;
      }else return false;
      LiquidGlass.panel(ctx,x-1,y,194,5,3,PANEL);
      meter(ctx,x,y+1,192,3,amount,color);
      return true;
   }
}
