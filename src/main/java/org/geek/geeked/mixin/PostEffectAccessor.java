package org.geek.geeked.mixin;

import java.util.Map;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({PostEffectProcessor.class})
public interface PostEffectAccessor {
   @Accessor("framebuffers")
   Map<Identifier, Framebuffer> geeked$framebuffers();
}
