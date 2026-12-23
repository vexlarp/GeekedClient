#version 330

uniform sampler2D Sampler0;
in vec4 ink;
in vec2 uv;
out vec4 fragColor;

void main() {
    ivec2 size = textureSize(Sampler0, 0);
    vec2 p = uv * vec2(size);
    // Narrow the filter at readable sizes so an antialiased edge isn't
    // blurred across another full pixel. Tiny text needs the entire footprint.
    vec2 footprint = fwidth(p);
    float small = smoothstep(2.0, 4.0, max(footprint.x, footprint.y));
    vec2 span = clamp(footprint * mix(0.70, 1.0, small), vec2(0.45), vec2(4.0));
    vec2 lo = p - 0.5 * span;
    vec2 hi = p + 0.5 * span;
    ivec2 begin = max(ivec2(floor(lo)), ivec2(0));
    ivec2 end = min(ivec2(ceil(hi)), size);
    float coverage = 0.0;
    for (int j = begin.y; j < end.y; j++) {
        float y = min(hi.y, float(j+1)) - max(lo.y, float(j));
        for (int i = begin.x; i < end.x; i++) {
            float x = min(hi.x, float(i+1)) - max(lo.x, float(i));
            coverage += x * y * texelFetch(Sampler0, ivec2(i,j), 0).r;
        }
    }
    coverage = clamp(coverage / (span.x * span.y), 0.0, 1.0);
    // Steepen the transition through the edge without clipping thin curves.
    coverage = mix(coverage, smoothstep(0.06, 0.90, coverage), mix(0.73, 0.40, small));
    // Multiplying RGB by the glyph mask as well would darken thin strokes twice.
    fragColor = vec4(ink.rgb, ink.a * coverage);
}
