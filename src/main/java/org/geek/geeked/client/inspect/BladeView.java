package org.geek.geeked.client.inspect;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.geek.geeked.client.GeekedConfig;
import org.joml.Quaternionf;

public final class BladeView {
   private static final float RAD = (float) (Math.PI / 180.0);
   private static final float FOCAL = 180.0F / (float)Math.tan(0.61086524F);
   private static final Keyframes KATANA = new Keyframes(
      new float[][]{
         {0.0F, 510.0F, 296.0F, 399.0F, -20.0F, -17.0F, 14.0F, 31.0F, 12.0F},
         {6.0F, 486.0F, 286.0F, 375.0F, -6.0F, -10.0F, 6.0F, 42.0F, 8.0F},
         {12.0F, 480.0F, 278.0F, 358.0F, -3.0F, -6.0F, -8.0F, 47.0F, 4.0F},
         {17.0F, 485.0F, 281.0F, 356.0F, -2.0F, -6.0F, -5.0F, 48.0F, 4.0F},
         {19.0F, 507.0F, 285.0F, 355.0F, -8.0F, -8.0F, 4.0F, 48.0F, 12.0F},
         {21.0F, 474.0F, 280.0F, 349.0F, -22.0F, -9.0F, 17.0F, 51.0F, 22.0F},
         {23.0F, 387.0F, 271.0F, 345.0F, -43.0F, -15.0F, 33.0F, 55.0F, 37.0F},
         {25.0F, 264.0F, 263.0F, 361.0F, -75.0F, -24.0F, 62.0F, 62.0F, 58.0F},
         {27.0F, 213.0F, 257.0F, 376.0F, -93.0F, -31.0F, 81.0F, 70.0F, 67.0F},
         {29.0F, 228.0F, 249.0F, 388.0F, -94.0F, -36.0F, 82.0F, 72.0F, 64.0F},
         {31.0F, 289.0F, 228.0F, 409.0F, -89.0F, -49.0F, 74.0F, 71.0F, 52.0F},
         {33.0F, 354.0F, 209.0F, 446.0F, -75.0F, -57.0F, 67.0F, 68.0F, 42.0F},
         {35.0F, 388.0F, 198.0F, 462.0F, -70.0F, -57.0F, 48.0F, 66.0F, 31.0F},
         {40.0F, 377.0F, 203.0F, 460.0F, -72.0F, -56.0F, 51.0F, 65.0F, 29.0F},
         {43.0F, 364.0F, 208.0F, 439.0F, -68.0F, -46.0F, 46.0F, 60.0F, 25.0F},
         {45.0F, 373.0F, 213.0F, 408.0F, -46.0F, -26.0F, 28.0F, 54.0F, 17.0F},
         {48.0F, 415.0F, 241.0F, 401.0F, -26.0F, -14.0F, 8.0F, 47.0F, 8.0F},
         {51.0F, 463.0F, 264.0F, 377.0F, -9.0F, -9.0F, -2.0F, 45.0F, 4.0F},
         {55.0F, 482.0F, 282.0F, 360.0F, -3.0F, -6.0F, -6.0F, 47.0F, 5.0F},
         {60.0F, 479.0F, 278.0F, 358.0F, -4.0F, -6.0F, -8.0F, 47.0F, 6.0F},
         {62.0F, 453.0F, 275.0F, 353.0F, 11.0F, -9.0F, -12.0F, 42.0F, -4.0F},
         {64.0F, 376.0F, 267.0F, 326.0F, 29.0F, -11.0F, -17.0F, 34.0F, -13.0F},
         {66.0F, 288.0F, 262.0F, 303.0F, 42.0F, -5.0F, -17.0F, 26.0F, -20.0F},
         {69.0F, 243.0F, 261.0F, 288.0F, 48.0F, -2.0F, -12.0F, 20.0F, -21.0F},
         {73.0F, 238.0F, 264.0F, 286.0F, 48.0F, -1.0F, -9.0F, 19.0F, -18.0F},
         {80.0F, 239.0F, 263.0F, 287.0F, 48.0F, -1.0F, -5.0F, 20.0F, -17.0F},
         {82.0F, 231.0F, 254.0F, 283.0F, 45.0F, -4.0F, 4.0F, 23.0F, -8.0F},
         {85.0F, 243.0F, 269.0F, 288.0F, 50.0F, -3.0F, -12.0F, 21.0F, -24.0F},
         {89.0F, 240.0F, 262.0F, 286.0F, 48.0F, -1.0F, -8.0F, 19.0F, -18.0F},
         {95.0F, 246.0F, 262.0F, 292.0F, 48.0F, -1.0F, -9.0F, 20.0F, -18.0F},
         {99.0F, 388.0F, 267.0F, 333.0F, 26.0F, -9.0F, -11.0F, 34.0F, -10.0F},
         {103.0F, 480.0F, 279.0F, 358.0F, -3.0F, -6.0F, -6.0F, 46.0F, 7.0F},
         {108.0F, 482.0F, 281.0F, 359.0F, -2.0F, -6.0F, -8.0F, 47.0F, 7.0F},
         {110.0F, 484.0F, 279.0F, 361.0F, -14.0F, -13.0F, -18.0F, 51.0F, 14.0F},
         {112.0F, 485.0F, 277.0F, 339.0F, -41.0F, -16.0F, -34.0F, 61.0F, 28.0F},
         {114.0F, 477.0F, 258.0F, 335.0F, -70.0F, -12.0F, -56.0F, 71.0F, 43.0F},
         {116.0F, 474.0F, 218.0F, 321.0F, -88.0F, -10.0F, -78.0F, 77.0F, 58.0F},
         {118.0F, 486.0F, 170.0F, 295.0F, -93.0F, -8.0F, -80.0F, 73.0F, 62.0F},
         {121.0F, 506.0F, 132.0F, 270.0F, -90.0F, -3.0F, -42.0F, 66.0F, 42.0F},
         {124.0F, 517.0F, 116.0F, 253.0F, -92.0F, 0.0F, -9.0F, 64.0F, 21.0F},
         {128.0F, 514.0F, 120.0F, 255.0F, -92.0F, 0.0F, 6.0F, 63.0F, 15.0F},
         {138.0F, 506.0F, 125.0F, 261.0F, -91.0F, 1.0F, 21.0F, 61.0F, 4.0F},
         {141.0F, 518.0F, 115.0F, 254.0F, -87.0F, 2.0F, 43.0F, 63.0F, 12.0F},
         {144.0F, 526.0F, 114.0F, 260.0F, -87.0F, 1.0F, 65.0F, 64.0F, 27.0F},
         {148.0F, 512.0F, 123.0F, 267.0F, -89.0F, -4.0F, 48.0F, 62.0F, 16.0F},
         {153.0F, 505.0F, 127.0F, 269.0F, -91.0F, -5.0F, 23.0F, 60.0F, 6.0F},
         {159.0F, 501.0F, 130.0F, 280.0F, -90.0F, -4.0F, 3.0F, 60.0F, 0.0F},
         {164.0F, 506.0F, 161.0F, 315.0F, -88.0F, -7.0F, -28.0F, 65.0F, 21.0F},
         {167.0F, 503.0F, 210.0F, 342.0F, -79.0F, -13.0F, -64.0F, 69.0F, 45.0F},
         {170.0F, 476.0F, 249.0F, 353.0F, -39.0F, -18.0F, -39.0F, 58.0F, 31.0F},
         {174.0F, 475.0F, 276.0F, 357.0F, -6.0F, -10.0F, -8.0F, 44.0F, 2.0F},
         {177.0F, 480.0F, 281.0F, 355.0F, -2.0F, -8.0F, -3.0F, 43.0F, 0.0F},
         {182.0F, 500.0F, 296.0F, 387.0F, -16.0F, -16.0F, 11.0F, 33.0F, 9.0F},
         {186.0F, 510.0F, 296.0F, 399.0F, -20.0F, -17.0F, 14.0F, 31.0F, 12.0F}
      }
   );
   private static final Keyframes BUTTERFLY = new Keyframes(
      new float[][]{
         {0.0F, 501.0F, 274.0F, 292.0F, -29.0F, -10.0F, 9.0F, 26.0F, 12.0F, 0.0F, 0.0F, 0.0F},
         {5.0F, 512.0F, 268.0F, 296.0F, -20.0F, -16.0F, 16.0F, 23.0F, 18.0F, 0.0F, 0.0F, 0.0F},
         {8.0F, 488.0F, 246.0F, 311.0F, -32.0F, -12.0F, 20.0F, 27.0F, 22.0F, 0.0F, 26.0F, 0.0F},
         {11.0F, 449.0F, 224.0F, 326.0F, -52.0F, -6.0F, 12.0F, 34.0F, 16.0F, 7.0F, 77.0F, 0.0F},
         {14.0F, 421.0F, 202.0F, 330.0F, -62.0F, -3.0F, -4.0F, 39.0F, 3.0F, 43.0F, 137.0F, 0.0F},
         {16.0F, 412.0F, 189.0F, 327.0F, -57.0F, 1.0F, -14.0F, 36.0F, -8.0F, 98.0F, 163.0F, 0.0F},
         {18.0F, 414.0F, 183.0F, 314.0F, -44.0F, 8.0F, -21.0F, 30.0F, -15.0F, 156.0F, 177.0F, 0.0F},
         {20.0F, 423.0F, 182.0F, 302.0F, -30.0F, 11.0F, -24.0F, 26.0F, -18.0F, 180.0F, 180.0F, 0.0F},
         {23.0F, 433.0F, 201.0F, 293.0F, -16.0F, 8.0F, -17.0F, 24.0F, -14.0F, 180.0F, 180.0F, 0.2F},
         {25.0F, 431.0F, 212.0F, 291.0F, 8.0F, 4.0F, -9.0F, 27.0F, -4.0F, 180.0F, 180.0F, 0.67F},
         {27.0F, 421.0F, 218.0F, 294.0F, 58.0F, 1.0F, 1.0F, 31.0F, 10.0F, 180.0F, 180.0F, 1.0F},
         {29.0F, 404.0F, 210.0F, 310.0F, 119.0F, -4.0F, 14.0F, 34.0F, 21.0F, 172.0F, 174.0F, 1.0F},
         {31.0F, 391.0F, 196.0F, 319.0F, 181.0F, -7.0F, 21.0F, 32.0F, 28.0F, 133.0F, 156.0F, 1.0F},
         {33.0F, 386.0F, 182.0F, 323.0F, 236.0F, -8.0F, 17.0F, 26.0F, 23.0F, 74.0F, 128.0F, 1.0F},
         {35.0F, 391.0F, 172.0F, 327.0F, 282.0F, -3.0F, 9.0F, 21.0F, 13.0F, 30.0F, 97.0F, 0.9F},
         {37.0F, 407.0F, 171.0F, 323.0F, 317.0F, -1.0F, -3.0F, 18.0F, 5.0F, 5.0F, 56.0F, 0.6F},
         {39.0F, 423.0F, 184.0F, 311.0F, 338.0F, -2.0F, -11.0F, 17.0F, -4.0F, 0.0F, 15.0F, 0.18F},
         {40.0F, 429.0F, 194.0F, 299.0F, 343.0F, -4.0F, -15.0F, 18.0F, -7.0F, 0.0F, 0.0F, 0.0F},
         {43.0F, 444.0F, 216.0F, 281.0F, 331.0F, -4.0F, -18.0F, 25.0F, -12.0F, 0.0F, 0.0F, 0.0F},
         {46.0F, 452.0F, 230.0F, 263.0F, 309.0F, -9.0F, -15.0F, 32.0F, -10.0F, 0.0F, 0.0F, 0.0F},
         {50.0F, 451.0F, 222.0F, 252.0F, 304.0F, -5.0F, -6.0F, 34.0F, -3.0F, 0.0F, 0.0F, 0.0F},
         {58.0F, 438.0F, 198.0F, 237.0F, 301.0F, 4.0F, 8.0F, 34.0F, 8.0F, 0.0F, 0.0F, 0.0F},
         {67.0F, 424.0F, 184.0F, 233.0F, 296.0F, 6.0F, 26.0F, 36.0F, 22.0F, 0.0F, 0.0F, 0.0F},
         {73.0F, 415.0F, 185.0F, 236.0F, 293.0F, 6.0F, 61.0F, 36.0F, 33.0F, 0.0F, 0.0F, 0.0F},
         {79.0F, 413.0F, 189.0F, 239.0F, 292.0F, 3.0F, 125.0F, 37.0F, 48.0F, 0.0F, 0.0F, 0.0F},
         {85.0F, 418.0F, 194.0F, 244.0F, 294.0F, 0.0F, 163.0F, 36.0F, 55.0F, 0.0F, 0.0F, 0.0F},
         {95.0F, 426.0F, 191.0F, 243.0F, 297.0F, -1.0F, 179.0F, 34.0F, 58.0F, 0.0F, 0.0F, 0.0F},
         {101.0F, 436.0F, 198.0F, 255.0F, 302.0F, -6.0F, 154.0F, 31.0F, 49.0F, 0.0F, 0.0F, 0.0F},
         {106.0F, 447.0F, 218.0F, 275.0F, 312.0F, -11.0F, 76.0F, 30.0F, 31.0F, 0.0F, 0.0F, 0.0F},
         {110.0F, 450.0F, 220.0F, 301.0F, 317.0F, -7.0F, 21.0F, 32.0F, 19.0F, 0.0F, 9.0F, 0.0F},
         {113.0F, 422.0F, 217.0F, 321.0F, 294.0F, -4.0F, 7.0F, 37.0F, 10.0F, 13.0F, 65.0F, 0.0F},
         {116.0F, 394.0F, 205.0F, 329.0F, 275.0F, 1.0F, -8.0F, 43.0F, -3.0F, 65.0F, 143.0F, 0.0F},
         {119.0F, 379.0F, 189.0F, 330.0F, 274.0F, 5.0F, -15.0F, 41.0F, -10.0F, 153.0F, 176.0F, 0.2F},
         {121.0F, 379.0F, 178.0F, 327.0F, 283.0F, 7.0F, -16.0F, 38.0F, -13.0F, 180.0F, 180.0F, 0.5F},
         {123.0F, 387.0F, 181.0F, 319.0F, 277.0F, 4.0F, -6.0F, 34.0F, -5.0F, 180.0F, 180.0F, 0.9F},
         {125.0F, 398.0F, 187.0F, 317.0F, 243.0F, 3.0F, 4.0F, 31.0F, 7.0F, 180.0F, 180.0F, 1.0F},
         {127.0F, 415.0F, 187.0F, 308.0F, 184.0F, 4.0F, 12.0F, 29.0F, 18.0F, 180.0F, 180.0F, 1.0F},
         {129.0F, 434.0F, 182.0F, 310.0F, 120.0F, 7.0F, 17.0F, 26.0F, 23.0F, 180.0F, 180.0F, 1.0F},
         {131.0F, 443.0F, 176.0F, 327.0F, 67.0F, 9.0F, 15.0F, 21.0F, 18.0F, 163.0F, 171.0F, 1.0F},
         {133.0F, 438.0F, 179.0F, 340.0F, 21.0F, 0.0F, 4.0F, 20.0F, 7.0F, 119.0F, 146.0F, 0.92F},
         {135.0F, 419.0F, 184.0F, 346.0F, -19.0F, -5.0F, -9.0F, 25.0F, -4.0F, 66.0F, 118.0F, 0.7F},
         {137.0F, 398.0F, 186.0F, 332.0F, -52.0F, -6.0F, -19.0F, 33.0F, -12.0F, 21.0F, 93.0F, 0.31F},
         {139.0F, 388.0F, 192.0F, 321.0F, -71.0F, -9.0F, -21.0F, 42.0F, -14.0F, 3.0F, 52.0F, 0.05F},
         {141.0F, 393.0F, 202.0F, 305.0F, -75.0F, -7.0F, -13.0F, 44.0F, -6.0F, 0.0F, 13.0F, 0.0F},
         {142.0F, 398.0F, 205.0F, 297.0F, -73.0F, -6.0F, -9.0F, 42.0F, -3.0F, 0.0F, 0.0F, 0.0F},
         {145.0F, 423.0F, 205.0F, 282.0F, -52.0F, 1.0F, 7.0F, 34.0F, 10.0F, 0.0F, 0.0F, 0.0F},
         {149.0F, 459.0F, 218.0F, 272.0F, -24.0F, 3.0F, 19.0F, 24.0F, 21.0F, 0.0F, 0.0F, 0.0F},
         {153.0F, 485.0F, 246.0F, 281.0F, -18.0F, -4.0F, 14.0F, 22.0F, 16.0F, 0.0F, 0.0F, 0.0F},
         {159.0F, 504.0F, 279.0F, 293.0F, -31.0F, -11.0F, 7.0F, 28.0F, 10.0F, 0.0F, 0.0F, 0.0F},
         {162.0F, 501.0F, 274.0F, 292.0F, -29.0F, -10.0F, 9.0F, 26.0F, 12.0F, 0.0F, 0.0F, 0.0F}
      }
   );
   private static final Keyframes SLASH = new Keyframes(
      new float[][]{
         {0.0F, 510.0F, 296.0F, 399.0F, -20.0F, -17.0F, 14.0F, 31.0F, 12.0F},
         {12.0F, 525.0F, 287.0F, 383.0F, -4.0F, -12.0F, 8.0F, 38.0F, 6.0F},
         {25.0F, 483.0F, 253.0F, 399.0F, -12.0F, -9.0F, 21.0F, 44.0F, 12.0F},
         {35.0F, 409.0F, 227.0F, 389.0F, -39.0F, -11.0F, 41.0F, 53.0F, 24.0F},
         {47.0F, 323.0F, 223.0F, 399.0F, -72.0F, -23.0F, 64.0F, 61.0F, 44.0F},
         {56.0F, 289.0F, 247.0F, 427.0F, -96.0F, -39.0F, 78.0F, 67.0F, 61.0F},
         {66.0F, 312.0F, 259.0F, 450.0F, -99.0F, -51.0F, 71.0F, 67.0F, 56.0F},
         {79.0F, 424.0F, 267.0F, 429.0F, -64.0F, -45.0F, 47.0F, 55.0F, 35.0F},
         {92.0F, 503.0F, 294.0F, 394.0F, -24.0F, -20.0F, 17.0F, 34.0F, 15.0F},
         {100.0F, 510.0F, 296.0F, 399.0F, -20.0F, -17.0F, 14.0F, 31.0F, 12.0F}
      }
   );
   private static final Keyframes SWIPE = new Keyframes(
      new float[][]{
         {0.0F, 501.0F, 274.0F, 292.0F, -29.0F, -10.0F, 9.0F, 26.0F, 12.0F},
         {13.0F, 521.0F, 254.0F, 289.0F, -12.0F, -4.0F, 18.0F, 28.0F, 17.0F},
         {26.0F, 483.0F, 211.0F, 300.0F, -24.0F, -10.0F, 33.0F, 36.0F, 26.0F},
         {44.0F, 389.0F, 191.0F, 351.0F, -69.0F, -23.0F, 54.0F, 51.0F, 33.0F},
         {55.0F, 340.0F, 212.0F, 375.0F, -101.0F, -31.0F, 68.0F, 60.0F, 45.0F},
         {67.0F, 370.0F, 231.0F, 359.0F, -110.0F, -25.0F, 55.0F, 55.0F, 37.0F},
         {85.0F, 473.0F, 275.0F, 306.0F, -56.0F, -14.0F, 22.0F, 36.0F, 20.0F},
         {100.0F, 501.0F, 274.0F, 292.0F, -29.0F, -10.0F, 9.0F, 26.0F, 12.0F}
      }
   );

   static float duration(int weapon) {
      return switch (weapon) {
         case 1 -> KATANA.duration();
         case 2 -> BUTTERFLY.duration();
         default -> KarambitView.INSPECT.duration();
      };
   }

   private BladeView() {
   }

   static void place(MatrixStack matrices, int side, float x, float y, float z) {
      Window window = MinecraftClient.getInstance().getWindow();
      float aspect = (float)window.getFramebufferWidth() / Math.max(1, window.getFramebufferHeight());
      float inset = Math.min(1.0F, aspect / 1.74F);
      float depth = z / Math.max(0.7F, inset);
      matrices.push();
      matrices.scale(0.003125F, -0.003125F, -0.003125F);
      matrices.translate(side * (x - 320.0F) * inset * depth / FOCAL, (y - 180.0F) * depth / FOCAL, depth);
   }

   public static void render(
      ClientPlayerEntity player,
      MatrixStack matrices,
      OrderedRenderCommandQueue queue,
      int light,
      ItemStack stack,
      float age,
      float frame,
      float swing,
      float equip
   ) {
      InspectAnimations.playSounds(frame);
      if (GeekedConfig.inspectWeapon == 0) {
         KarambitView.render(player, matrices, queue, light, stack, age, frame, swing, equip);
      } else {
         boolean katana = GeekedConfig.inspectWeapon == 1;
         boolean inspecting = Float.isFinite(frame);
         Keyframes track = inspecting ? (katana ? KATANA : BUTTERFLY) : (katana ? SLASH : SWIPE);
         float t = inspecting ? Math.clamp(frame, 0.0F, track.duration()) : Math.clamp(swing, 0.0F, 1.0F) * track.duration();
         int i = track.segment(t);
         float x = track.sample(i, t, 1);
         float y = track.sample(i, t, 2);
         float z = track.sample(i, t, 3);
         float angle = track.sample(i, t, 4);
         float pitch = track.sample(i, t, 5);
         float bank = track.sample(i, t, 6);
         float slope = track.sample(i, t, 7);
         float twist = track.sample(i, t, 8);
         float rest = inspecting ? track.rest(t, katana ? 12.0F : 14.0F, katana ? 14.0F : 16.0F) : track.rest(t, 34.0F, 32.0F);
         float pivot = !katana && inspecting ? track.sample(i, t, 11) : 0.0F;
         if (GeekedConfig.karambitPose == 1) {
            x -= 42.0F * rest;
            angle += (katana ? 16 : 24) * rest;
            pitch -= 7.0F * rest;
         } else if (GeekedConfig.karambitPose == 2) {
            x -= 55.0F * rest;
            y -= 42.0F * rest;
            if (katana) {
               y += 116.0F * rest * (1.0F - rest);
            }

            z -= (katana ? 64 : 48) * rest;
            angle -= (katana ? 34 : 24) * rest;
            pitch += 8.0F * rest;
            slope += 9.0F * rest;
         }

         float breath = (float)Math.sin(age * 0.092F) * rest;
         y += 2.3F * breath;
         angle += 1.15F * breath;
         bank += 2.5F * (float)Math.sin(age * 0.067F) * rest;
         if (!inspecting) {
            y += 32.0F * equip;
         }

         int side = player.getMainArm() == Arm.RIGHT ? 1 : -1;
         place(matrices, side, x, y, z);
         if (!player.isInvisible()) {
            matrices.push();
            matrices.translate(
               side * (24.0F * pivot - 24.0F * (float)Math.sin(slope * (float) (Math.PI / 180.0))),
               -24.0F * (float)Math.cos(slope * (float) (Math.PI / 180.0)),
               1.0F + 46.0F * pivot
            );
            KarambitView.arm(player, matrices, queue, light, side, side * slope, twist);
            matrices.pop();
         }

         if (side < 0) {
            matrices.scale(-1.0F, 1.0F, 1.0F);
         }

         float spin = angle * (float) (Math.PI / 180.0);
         float roll = bank * (float) (Math.PI / 180.0);
         matrices.multiply(new Quaternionf().rotateZ(spin).rotateX(pitch * (float) (Math.PI / 180.0)).rotateY(roll));
         float reach = Math.clamp((-pitch - 20.0F) / 35.0F, 0.0F, 1.0F);
         matrices.translate(0.0F, katana ? -42.0F - 15.0F * reach : -35.0F - 8.0F * reach, 0.0F);
         BladeFinish finish = BladeFinish.of(stack);
         boolean glint = stack.hasGlint();
         if (katana) {
            BladeModels.KATANA.submit(matrices, queue, finish, spin, roll, age, glint);
         } else {
            float blade = inspecting ? track.sample(i, t, 9) * (float) (Math.PI / 180.0) : 0.0F;
            float handle = inspecting ? track.sample(i, t, 10) * (float) (Math.PI / 180.0) : 0.0F;
            matrices.translate(-8.0F * (handle / (float) Math.PI + pivot), 0.0F, 0.0F);
            BladeModels.butterfly(matrices, blade, handle, (mesh, rotation) -> mesh.submit(matrices, queue, finish, spin + rotation, roll, age, glint));
         }

         matrices.pop();
      }
   }
}
