package org.geek.geeked.mixin;

import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({LevelLoadingScreen.class})
public interface LevelLoadingScreenAccessor {
   @Accessor("loadProgress")
   float geeked$loadProgress();
}
