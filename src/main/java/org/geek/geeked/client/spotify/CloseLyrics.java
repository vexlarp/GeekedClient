package org.geek.geeked.client.spotify;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.gui.GeekedClickGui;
import org.geek.geeked.mixin.SkyFovAccessor;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CloseLyrics implements WordFlow.Draw {
    private static final RenderLayer LAYER=RenderLayer.of("geeked_words",
        RenderSetup.builder(RenderPipelines.register(RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
            .withLocation(Identifier.of("geeked","pipeline/words"))
            .withBlend(BlendFunction.TRANSLUCENT).withCull(false)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(true).build())).build());
    private final Matrix4f basis=new Matrix4f();
    private final Vector3f delta=new Vector3f();
    private float lastYaw,lastPitch,x,y,z;
    private double px,py,pz;
    private long lastFrame;
    private TrackState previous;
    private String song="";
    private VertexConsumer out;
    private CloseLyrics(){}
    public static void register(){WorldRenderEvents.BEFORE_TRANSLUCENT.register(new CloseLyrics()::draw);}
    private void draw(WorldRenderContext ctx){
        if(!GeekedConfig.spotifyHud || GeekedConfig.spotifyMode!=3 || !GeekedConfig.lyrics){
            previous=null; lastFrame=0; return;
        }
        var c=MinecraftClient.getInstance();
        var track=SpotifyService.state();
        if(track==null || c.options.hudHidden || c.currentScreen instanceof GeekedClickGui ||
           c.world==null || ctx.matrices()==null || ctx.consumers()==null){lastFrame=0;return;}
        if(track!=previous){song=track.key();previous=track;}
        var flow=Lyrics.words;
        if(flow.cues.length==0 || !song.equals(flow.key)){lastFrame=0;return;}
        var camera=c.gameRenderer.getCamera();
        if(!camera.isReady())return;
        var pos=ctx.worldState().cameraRenderState.pos;
        float yaw=camera.getYaw(),pitch=camera.getPitch();
        long now=System.nanoTime();float dt=(now-lastFrame)*1e-9f;
        float turn=MathHelper.wrapDegrees(yaw-lastYaw),tilt=pitch-lastPitch;
        delta.set((float)(pos.x-px),(float)(pos.y-py),(float)(pos.z-pz));
        if(lastFrame==0||dt>.25f||delta.lengthSquared()>4||Math.abs(turn)>80||Math.abs(tilt)>60){
            x=y=z=0;
        }else{
            // The camera catches up smoothly. Movement affects nearby words more than distant ones.
            camera.getRotation().transformInverse(delta);
            float damp=(float)Math.exp(-dt*5.7);
            x=Math.clamp(x*damp-turn*.018f-delta.x*.41f,-.21f,.21f);
            y=Math.clamp(y*damp+tilt*.016f-delta.y*.35f,-.14f,.14f);
            z=Math.clamp(z*damp-delta.z*.59f,-.47f,.47f);
        }
        lastFrame=now;lastYaw=yaw;lastPitch=pitch;px=pos.x;py=pos.y;pz=pos.z;
        float fov=((SkyFovAccessor)c.gameRenderer).geeked$worldFov(camera,c.getRenderTickCounter().getTickProgress(true),true);
        float tan=(float)Math.tan(Math.toRadians(Math.clamp(fov,1,160))*.5);
        float aspect=(float)c.getWindow().getFramebufferWidth()/Math.max(1,c.getWindow().getFramebufferHeight());
        basis.set(ctx.matrices().peek().getPositionMatrix()).rotate(camera.getRotation());
        float factor=Math.min(1,tan/.64f);
        int offset = GeekedConfig.lyricOffsetMs;
        long time = track.position() + offset;
        flow.sync(time, track, GeekedConfig.audioSync, offset);
        if(flow.latest(time)<0)return;
        WordMesh.setPalette(GeekedConfig.lyricColour,
            GeekedConfig.lyricGradient ? GeekedConfig.lyricEndColour : GeekedConfig.lyricColour);
        out=ctx.consumers().getBuffer(LAYER);
        try{
            flow.render(time,basis,tan,aspect,GeekedConfig.hudScale,GeekedConfig.streamMode,x*factor,y*factor,z,this);
        }finally{out=null;}
    }
    public void append(WordMesh mesh,Matrix4f pose,int alpha) {
        for(int i=0;i<mesh.count;i++)
            out.vertex(pose,mesh.x(i),mesh.y(i),mesh.z(i)).color((alpha<<24)|(mesh.color(i)&0xffffff));
    }
}
