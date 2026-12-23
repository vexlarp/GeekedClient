package org.geek.geeked.client.clean;

public final class Huds {
   public record Def(String id, String name) {
   }

   public static final Def[] PVP = {
      new Def("keys", "Keystrokes"),
      new Def("mouse", "Mouse Buttons"),
      new Def("cps", "CPS"),
      new Def("armor", "Armor"),
      new Def("combo", "Combo"),
      new Def("reach", "Reach"),
      new Def("target", "Target Bar"),
      new Def("marker", "Hit Marker"),
      new Def("edge", "Damage Edge")
   };

   public static final Def[] INFO = {
      new Def("fps", "FPS"),
      new Def("ping", "Ping"),
      new Def("coords", "Coordinates"),
      new Def("speed", "Speed")
   };

   private Huds() {
   }
}
