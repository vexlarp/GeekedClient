package org.geek.geeked.client.inspect;

/** An extruded, two-sided karambit. All vertices are relative to the centre of the retention ring. */
final class KarambitMesh extends BladeMesh {
   private static float cubic(float a, float b, float c, float d, float t) {
      float u = 1-t;
      return u*u*u*a + 3*u*t*(u*b+t*c) + t*t*t*d;
   }

   // Inner bevel, hollow grind, satin flat, and the thick spine. Both rails meet at the point.
   private static Point[] bladeSection(float t, int side) {
      float x0 = cubic(-12, -16, -39, -74, t), y0 = cubic(106, 143, 166, 172, t);
      float x1 = cubic(15, 5, -31, -74, t), y1 = cubic(106, 163, 187, 172, t);
      float[] width = {0, .055F, .34F, .76F, .81F, .95F, 1};
      float[] depth = {0, .46F, 2.45F, 2.85F, 2.98F, 2.98F, 2.1F};
      var row = new Point[width.length];
      for (int j=0; j<row.length; j++) {
         row[j] = new Point(x0+(x1-x0)*width[j], y0+(y1-y0)*width[j], side*depth[j]*(1-t*t));
      }
      return row;
   }

   private void blade() {
      int[] color = {EDGE, BEVEL, FACE, RECESS, SPINE, RIM};
      float[] gloss = {.7F, .71F, .53F, .26F, .34F, .77F};
      for (int i=0; i<36; i++) {
         float t = i/36F, next = (i+1)/36F;
         Point[] a = bladeSection(t, -1), b = bladeSection(next, -1);
         Point[] c = bladeSection(t, 1), d = bladeSection(next, 1);
         for (int k=0; k<color.length; k++) {
            float dir = 1.08F - 1.55F*t + .34F*k;
            quad(a[k], a[k+1], b[k+1], b[k], color[k], gloss[k], dir);
            quad(c[k], d[k], d[k+1], c[k+1], color[k], gloss[k], dir);
         }
         quad(a[6], b[6], d[6], c[6], SPINE, .42F, t);
      }
   }

   private void ring() {
      band(0,0,10,-4,10,4,0x263346,.48F,48);
      band(0,0,16,-4,16,4,RECESS,.64F,48);
      for (int side : new int[]{-1,1}) {
         band(0,0,10,4*side,11,5*side,EDGE,.75F,48);
         band(0,0,11,5*side,14.6F,5*side,FACE,.42F,48);
         band(0,0,14.6F,5*side,16,4*side,RIM,.72F,48);
      }
   }

   private static Point[] gripSection(float y, float l, float r, int sign) {
      return new Point[]{
         new Point(l, y, sign*3.2F), new Point(l+2.6F, y, sign*6.2F),
         new Point(l+4.3F, y, sign*6.7F), new Point(r-5, y, sign*6.7F),
         new Point(r-2.6F, y, sign*6.2F), new Point(r, y, sign*3.2F)
      };
   }

   private void grip() {
      // The repeated scallops are cut into the inner silhouette of the grip.
      float[][] profile = {
         {11,-10,11},{15,-9,14},{20,-6,16},{25,-4,17},{31,-4,17.6F},{36,-6,18},{39,-10,18},
         {43,-5,18},{48,-3,17.8F},{53,-3.5F,17.5F},{58,-6,17},{61,-11,16.5F},
         {65,-7,16},{70,-6,15},{75,-7,14},{80,-10,13},{83,-15,12},
         {86,-19,11},{89,-24,11},{92,-23,10},{97,-17,10},{102,-14,12},{107,-14,16},{111,-12,15}
      };
      int[] color = {0x303743,0x171b26,0x10131c,RECESS,0x343e4a};
      float[] shine = {.23F,.06F,.025F,.09F,.3F};
      Point[] lastA = null, lastB = null;
      for (float[] p : profile) {
         Point[] a = gripSection(p[0],p[1],p[2],-1), b = gripSection(p[0],p[1],p[2],1);
         for (int k=0; k<5; k++) {
            if (lastA != null) {
               float dir = p[0]*.032F+.31F*k;
               quad(lastA[k],lastA[k+1],a[k+1],a[k],color[k],shine[k],dir);
               quad(lastB[k],b[k],b[k+1],lastB[k+1],color[k],shine[k],dir);
            }
            if (lastA == null || p[0] == 111) quad(a[k],a[k+1],b[k+1],b[k],0x293342,.22F,0);
         }
         if (lastA != null) {
            quad(lastA[0],a[0],b[0],lastB[0],0x1f2734,.08F,p[0]/12);
            quad(lastA[5],lastB[5],b[5],a[5],0x212836,.08F,p[0]/12);
         }
         lastA=a;
         lastB=b;
      }
      for (int side : new int[]{-1,1}) {
         float z = side*6.82F;
         // Diagonal grip milling and recessed steel screws on both scales.
         for (int i=0; i<12; i++) {
            float y=35+3.75F*i, x=3.9F-.007F*(y-42)*(y-42);
            quad(new Point(x,y,z),new Point(x+7,y-3,z),new Point(x+7,y-1.6F,z),new Point(x,y+1.4F,z),0x212735,.06F,i*.14F);
         }
         for (float[] p : new float[][]{{6,23},{-4,94}}) {
            band(p[0],p[1],0,z,3.55F,z,0x070b12,.01F,20);
            band(p[0],p[1],2.65F,z,2.1F,z+side*.4F,RIM,.7F,20);
            band(p[0],p[1],2.1F,z+side*.4F,0,z+side*.4F,RECESS,.41F,20);
            band(p[0],p[1],1.3F,z+side*.5F,0,z+side*.5F,0x101420,0,6);
         }
      }
   }

   KarambitMesh() {
      blade();
      grip();
      ring();
   }

}
