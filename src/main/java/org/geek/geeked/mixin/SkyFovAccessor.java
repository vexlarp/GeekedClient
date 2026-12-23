package org.geek.geeked.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface SkyFovAccessor {
   @Invoker("getFov")
   float geeked$worldFov(Camera camera, float tickProgress, boolean changingFov);
}
