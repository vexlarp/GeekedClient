package org.geek.geeked.mixin;

import net.minecraft.text.Text;
import net.minecraft.client.gui.screen.ProgressScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ProgressScreen.class})
public interface ProgressScreenAccessor {
   @Accessor("title")
   Text geeked$title();

   @Accessor("task")
   Text geeked$task();

   @Accessor("progress")
   int geeked$progress();

   @Accessor("done")
   boolean geeked$done();

   @Accessor("closeAfterFinished")
   boolean geeked$closeAfterFinished();
}
