package org.geek.geeked.mixin;

import net.minecraft.text.Text;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ConnectScreen.class})
public interface ConnectScreenAccessor {
   @Accessor("status")
   Text geeked$status();
}
