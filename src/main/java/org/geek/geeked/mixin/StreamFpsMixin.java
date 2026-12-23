package org.geek.geeked.mixin;

import net.minecraft.client.option.InactivityFpsLimiter;
import org.geek.geeked.client.GeekedConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InactivityFpsLimiter.class)
public abstract class StreamFpsMixin {
    // Limit only the effective return value. Preserve lower AFK and game limits.
    @Inject(method="update", at=@At("RETURN"), cancellable=true)
    private void geeked$streamCap(CallbackInfoReturnable<Integer> cir) {
        int game = cir.getReturnValueI();
        int cap = GeekedConfig.limitFps(game);
        if (cap < game) cir.setReturnValue(cap);
    }
}
