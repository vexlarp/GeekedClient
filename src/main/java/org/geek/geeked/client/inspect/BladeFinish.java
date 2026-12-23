package org.geek.geeked.client.inspect;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

// Edge, bevel, face, fuller, spine, and the polished rim of the ring.
record BladeFinish(int edge, int bevel, int face, int recess, int spine, int rim) {
   private static final BladeFinish WOOD = new BladeFinish(0xffe6ab, 0xd79c56, 0x965328, 0x6a391e, 0x422316, 0xe9b877);
   private static final BladeFinish STONE = new BladeFinish(0xe4e3db, 0xabaea9, 0x727774, 0x505555, 0x313537, 0xc2c5bd);
   private static final BladeFinish COPPER = new BladeFinish(0xffe2c8, 0xffae76, 0xd86b40, 0x9a4227, 0x6a2c20, 0xff9560);
   private static final BladeFinish IRON = new BladeFinish(0xffffff, 0xe1ecf5, 0xa6bacd, 0x697f99, 0x465b73, 0xd1e4f8);
   private static final BladeFinish GOLD = new BladeFinish(0xfffcd3, 0xffea65, 0xffb918, 0xc37908, 0x80410a, 0xffd534);
   static final BladeFinish DIAMOND = new BladeFinish(0xe6ffff, 0x83fffb, 0x16dfd2, 0x0b928f, 0x005466, 0x48fff0);
   private static final BladeFinish NETHERITE = new BladeFinish(0xdacfea, 0x9789a9, 0x4c405b, 0x32283e, 0x201c2b, 0xb5a0ca);

   static BladeFinish of(ItemStack stack) {
      var dyed = stack.get(DataComponentTypes.DYED_COLOR);
      if (dyed != null) {
         int rgb = dyed.rgb();
         return new BladeFinish(mix(rgb, 0xffffff, .83F), mix(rgb, 0xffffff, .36F), rgb,
            mix(rgb, 0, .35F), mix(rgb, 0, .56F), mix(rgb, 0xffffff, .25F));
      }
      if (stack.isOf(Items.DIAMOND_SWORD)) return DIAMOND;
      if (stack.isOf(Items.NETHERITE_SWORD)) return NETHERITE;
      if (stack.isOf(Items.COPPER_SWORD)) return COPPER;
      if (stack.isOf(Items.WOODEN_SWORD)) return WOOD;
      if (stack.isOf(Items.GOLDEN_SWORD)) return GOLD;
      if (stack.isOf(Items.STONE_SWORD)) return STONE;
      return IRON;
   }

   static int mix(int a, int b, float weight) {
      int r = a >> 16 & 255, g = a >> 8 & 255, blue = a & 255;
      return (int)(r+((b>>16 & 255)-r)*weight)<<16 | (int)(g+((b>>8 & 255)-g)*weight)<<8
         | (int)(blue+((b & 255)-blue)*weight);
   }
}
