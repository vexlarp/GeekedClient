package org.geek.geeked.client.inspect;

/**
 * Key poses, and the motion between them. Column 0 is the time. The motion is worked out once, finely, so that it can be
 * given weight: see {@link #weighted}.
 */
final class Keyframes {
   private static final int FINE = 8, STEPS = 4;
   private final float[][] keys;
   /** The value of every column, {@code FINE} times per unit of time. */
   final float[][] table;

   Keyframes(float[][] keys) {
      this.keys = keys;
      table = new float[Math.round(duration() * FINE) + 1][];
      for (int n = 0; n < table.length; n++) {
         table[n] = new float[keys[0].length];
         table[n][0] = (float) n / FINE;
         for (int column = 1; column < table[n].length; column++) table[n][column] = between((float) n / FINE, column);
      }
   }

   float duration() {
      return keys[keys.length - 1][0];
   }

   /** When the first key after the start comes. */
   float first() {
      return keys[1][0];
   }

   int columns() {
      return keys[0].length;
   }

   float sample(float t, int column) {
      float at = Math.clamp(t * FINE, 0, table.length - 1.001F);
      int n = (int) at;
      return table[n][column] + (table[n + 1][column] - table[n][column]) * (at - n);
   }

   private float slope(int i, int column) {
      if (i <= 0 || i >= keys.length - 1) return 0;
      float before = keys[i][0] - keys[i - 1][0], after = keys[i + 1][0] - keys[i][0];
      float l = (keys[i][column] - keys[i - 1][column]) / before, r = (keys[i + 1][column] - keys[i][column]) / after;
      if (l * r <= 0) return 0;
      // Weighted by length, so that a steady turn keeps its speed through unevenly spaced keys.
      float a = 2 * after + before, b = after + 2 * before;
      return (a + b) / (a / l + b / r);
   }

   private float between(float t, int column) {
      int i = 0;
      while (i < keys.length - 2 && t > keys[i + 1][0]) i++;
      float[] a = keys[i], b = keys[i + 1];
      float span = b[0] - a[0], u = (t - a[0]) / span;
      return a[column] + (b[column] - a[column]) * u * u * (3 - 2 * u)
         + span * u * (1 - u) * ((1 - u) * slope(i, column) - u * slope(i + 1, column));
   }

   /**
    * Carries the first columns on a damped spring, as an arm carries a weight: it is a little slow to start, runs past
    * where it stops, and settles. {@code rate} is units of time in a second. Each knock is a time, a column, and a speed
    * per second given to it at that moment, such as the jolt of a catch.
    */
   Keyframes weighted(int columns, float rate, float hertz, float damping, float[]... knocks) {
      float turn = (float) (2 * Math.PI) * hertz, seconds = 1 / (rate * FINE * STEPS);
      float drag = 2 * damping / turn, inertia = 1 / (turn * turn), lead = 1.7F * damping / turn;
      for (int column = 1; column <= columns; column++) {
         float value = table[0][column], speed = 0, last = table[0][column], end = table[table.length - 1][column];
         float[] raw = new float[table.length];
         for (int n = 0; n < table.length; n++) raw[n] = table[n][column];
         for (int n = 0; n < table.length - 1; n++) {
            for (float[] knock : knocks) if (knock[1] == column && Math.round(knock[0] * FINE) == n) speed += knock[2];
            for (int k = 1; k <= STEPS; k++) {
               float target = raw[n] + (raw[n + 1] - raw[n]) * k / STEPS;
               value += speed * seconds;
               speed += seconds * (target + lead * (target - last) / seconds - value - drag * speed) / inertia;
               last = target;
            }
            table[n + 1][column] = value;
         }
         settle(column, end);
      }
      return this;
   }

   /** Makes a column finish exactly where its last key says. */
   void settle(int column, float end) {
      float left = end - table[table.length - 1][column];
      int over = Math.min(table.length / 4, 9 * FINE);
      for (int n = 1; n <= over; n++) table[table.length - 1 - over + n][column] += left * ease((float) n / over);
   }

   static float step() {
      return 1F / FINE;
   }

   float rest(float t, float leave, float settle) {
      return 1 - ease(t / leave) * ease((duration() - t) / settle);
   }

   static float ease(float x) {
      x = Math.clamp(x, 0, 1);
      return x * x * (3 - 2 * x);
   }
}
