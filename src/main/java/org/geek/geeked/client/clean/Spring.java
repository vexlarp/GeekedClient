package org.geek.geeked.client.clean;

public final class Spring {
   private final float stiffness;
   private final float damping;
   private float value;
   private float velocity;
   private float target;
   private long last = System.nanoTime();

   public Spring(float start, float stiffness, float damping) {
      this.value = start;
      this.target = start;
      this.stiffness = stiffness;
      this.damping = damping;
   }

   public Spring(float start) {
      this(start, 210.0F, 17.0F);
   }

   public Spring to(float t) {
      this.target = t;
      return this;
   }

   public void snap(float v) {
      this.value = v;
      this.target = v;
      this.velocity = 0.0F;
   }

   public float target() {
      return this.target;
   }

   public float get() {
      long now = System.nanoTime();
      float dt = Math.min(0.05F, (now - this.last) / 1.0E9F);
      this.last = now;
      if (CleanConfig.calm) {
         this.value = this.target;
         this.velocity = 0.0F;
         return this.value;
      }
      float h = dt / 2.0F;
      for (int i = 0; i < 2; i++) {
         float accel = this.stiffness * (this.target - this.value) - this.damping * this.velocity;
         this.velocity += accel * h;
         this.value += this.velocity * h;
      }
      if (Math.abs(this.target - this.value) < 0.0005F && Math.abs(this.velocity) < 0.002F) {
         this.value = this.target;
         this.velocity = 0.0F;
      }
      return this.value;
   }
}
