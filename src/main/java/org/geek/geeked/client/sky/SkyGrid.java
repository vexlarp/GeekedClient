package org.geek.geeked.client.sky;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Identical cube and diagonal to the original sky. Adjacent triangles share samples. */
final class SkyGrid {
    static final int FULL = 22, STREAM = 16;
    final ByteBuffer points, indices;
    final int count;

    SkyGrid(int grid) {
        int side = grid + 1;
        int petals=grid==STREAM ? 210 : 360;
        count = 36 * grid * grid + petals * 6;
        points = ByteBuffer.allocateDirect((6 * side * side + petals*4)*12).order(ByteOrder.nativeOrder());
        indices = ByteBuffer.allocateDirect(count * 2).order(ByteOrder.nativeOrder());
        for (int face = 0; face < 6; face++) {
            for (int x = 0; x <= grid; x++) {
                for (int y = 0; y <= grid; y++) {
                    // Symmetric integer coordinates keep opposite cube edges coincident.
                    float u = (2 * x - grid) * 50f / grid;
                    float v = (2 * y - grid) * 50f / grid;
                    switch (face) {
                        case 0 -> point(50, v, u);
                        case 1 -> point(-50, v, -u);
                        case 2 -> point(u, 50, v);
                        case 3 -> point(u, -50, -v);
                        case 4 -> point(u, v, 50);
                        case 5 -> point(-u, v, -50);
                    }
                    if (x == grid || y == grid) continue;
                    int i = (face * side + x) * side + y;
                    tri(i, i + side, i + side + 1);
                    tri(i, i + side + 1, i + 1);
                }
            }
        }
        // The extra quads are wind-driven petals in the same indexed draw.
        for(int p=0; p<petals; p++) {
            int k=6*side*side+p*4;
            point(100+p,-1,-1); point(100+p,1,-1);
            point(100+p,1,1); point(100+p,-1,1);
            tri(k,k+1,k+2);tri(k,k+2,k+3);
        }
        points.flip();
        indices.flip();
    }

    private void point(float x, float y, float z) {
        points.putFloat(x).putFloat(y).putFloat(z);
    }

    private void tri(int a, int b, int c) {
        indices.putShort((short)a).putShort((short)b).putShort((short)c);
    }
}
