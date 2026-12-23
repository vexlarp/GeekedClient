package org.geek.geeked.client.inspect;

record Keyframes(float[][] keys) {
   float duration() {
      return this.keys[this.keys.length - 1][0];
   }

   int segment(float t) {
      int i = 0;

      while (i < this.keys.length - 2 && t > this.keys[i + 1][0]) {
         i++;
      }

      return i;
   }

   private float tangent(int i, int col) {
      if (i > 0 && i < this.keys.length - 1) {
         float[] a = this.keys[i - 1];
         float[] b = this.keys[i];
         float[] c = this.keys[i + 1];
         float l = (b[col] - a[col]) / (b[0] - a[0]);
         float r = (c[col] - b[col]) / (c[0] - b[0]);
         return l * r <= 0.0F ? 0.0F : 2.0F * l * r / (l + r);
      } else {
         return 0.0F;
      }
   }

   float sample(int i, float t, int col) {
      float[] a = this.keys[i];
      float[] b = this.keys[i + 1];
      float span = b[0] - a[0];
      float u = (t - a[0]) / span;
      return a[col]
         + (b[col] - a[col]) * u * u * (3.0F - 2.0F * u)
         + span * u * (1.0F - u) * ((1.0F - u) * this.tangent(i, col) - u * this.tangent(i + 1, col));
   }

   float rest(float t, float leave, float settle) {
      return 1.0F - ease(t / leave) * ease((this.duration() - t) / settle);
   }

   static float ease(float x) {
      x = Math.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }
}
