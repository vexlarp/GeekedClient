#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

// No lookup here may need its neighbours (hence textureLod): otherwise some drivers run every sky for each pixel.
// Reads the painted sky and adds what has to stay sharp or move.
// ColorModulator: style, light mode, unused, visibility. ModelOffset: the horizon colour, shared with the fog.
uniform sampler2D Sampler0;
in vec3 ray;
out vec4 fragColor;
const float TAU = 6.28318530718;

float hash(vec2 p) {
    vec3 a = fract(p.xyx * vec3(.1031, .1030, .0973));
    a += dot(a, a.yzx + 33.33);
    return fract((a.x + a.y) * a.z);
}
float sq(float x) { return x * x; }

vec3 stars(vec3 d, float a, float many) {
    vec3 v = abs(d);
    vec2 uv = v.y > max(v.x, v.z) ? d.xz / v.y : (v.x > v.z ? d.yz / v.x + 7. : d.xy / v.z + 19.);
    vec3 col = vec3(0);
    vec2 p = uv * 120.;
    float k = hash(floor(p));
    if (k > 1. - .10 * many) {
        float b = fract(k * 431.);
        vec2 q = fract(p) - .5 + (vec2(fract(k * 91.), fract(k * 57.)) - .5) * .5;
        float core = 1. - smoothstep(0., .008 + .034 * b * b, dot(q, q));
        col = mix(vec3(.55, .72, 1.), vec3(1., .80, .68), fract(k * 172.)) * core * (.40 + .28 * sin(a * 40. + k * 407.));
    }
    p = uv * 21.;
    k = hash(floor(p) + 3.);
    if (k > 1. - .040 * many) {
        vec2 q = abs(fract(p) - .5);
        float r = length(q), fade = sq(max(0., 1. - r * 2.3));
        float light = fade / (1. + sq(r * 34.)) + .55 * fade * sq(fade) / (1. + sq(min(q.x, q.y) * 120.));
        col += mix(vec3(.72, .83, 1.), vec3(1., .78, .70), fract(k * 421.)) * light * (.85 + .30 * sin(a * 30. + k * 182.));
    }
    return col;
}

vec4 painted(vec3 d) {
    vec4 c = textureLod(Sampler0, d.xz / (1. + d.y) / 2.08 + .5, 0.);
    return vec4(c.rgb * c.rgb, c.a);
}

// Curtains hang between two heights. Each step looks through one more slice of them.
vec3 aurora(vec3 d, float a, bool light) {
    vec3 col = mix(vec3(.010, .034, .060), vec3(.003, .007, .026), smoothstep(0., .75, d.y));
    col += vec3(.010, .060, .055) * exp(-d.y * 6.);
    float seen = smoothstep(.03, .24, d.y);
    if (seen <= 0.) return col;
    int steps = light ? 9 : 15;
    float jitter = hash(gl_FragCoord.xy), reach = 1. / float(steps);
    vec2 drift = vec2(sin(a) * .035, cos(a) * .035), slope = d.xz / (d.y + .10);
    vec2 sway = (textureLod(Sampler0, slope * .03 + vec2(GameTime, 0.), 0.).bb - .5) * vec2(.022, .016);
    vec3 glow = vec3(0);
    for (int i = 0; i < steps; i++) {
        float h = (float(i) + jitter) * reach;
        vec2 at = slope * (.085 + .050 * h) + drift + sway * sin(a * 6. + h * 2.);
        vec4 s = textureLod(Sampler0, at, 0.);
        float fold = s.r * s.b + .50 * s.g * (1. - s.b);
        vec3 tint = mix(vec3(.10, 1., .48), vec3(.08, .58, .86), smoothstep(.10, .48, h));
        tint = mix(tint, vec3(.60, .20, .92), smoothstep(.42, .95, h));
        glow += tint * fold * exp(-h * 2.3) * smoothstep(0., .06, h) * (.40 + 1.15 * s.a);
    }
    glow *= reach * 5.6;
    // Overlapping folds level off instead of burning out.
    return col + glow / (1. + .75 * max(glow.r, max(glow.g, glow.b))) * seen;
}

void main() {
    int style = int(ColorModulator.r + .5);
    bool light = ColorModulator.g > .5;
    vec3 horizon = ModelOffset, d = normalize(ray);
    // The size of one pixel, for smooth edges on the sun and moon.
    float pixel = length(fwidth(d)) * .6;
    if (d.y < -.01) {
        fragColor = vec4(horizon, 1.);
        return;
    }
    d.y = max(d.y, 0.);
    float a = GameTime * TAU;
    // Space drifts round once a day. The low sun and the eclipse stay where they are.
    float turn = style == 1 || style == 3 ? a : 0.;
    vec3 r = vec3(cos(turn) * d.x - sin(turn) * d.z, d.y, sin(turn) * d.x + cos(turn) * d.z);
    vec3 col;
    if (style == 2) {
        col = aurora(d, a, light);
        col += stars(r, a, .9) * smoothstep(.02, .3, d.y) * (1. - clamp(dot(col, vec3(.6)), 0., .85));
    } else {
        vec4 sky = painted(r);
        col = sky.rgb;
        if (style != 5 || sky.a > .02) col += stars(r, a, style == 3 ? 1.5 : style == 5 ? .6 : 1.) * sky.a;
        if (style == 4) {
            const vec3 axis = normalize(vec3(.0, .60, -.80));
            const vec3 right = normalize(cross(axis, vec3(0, 1, 0)));
            float front = dot(d, axis);
            if (front > .9) {
                vec2 s = vec2(dot(d, right), dot(d, cross(right, axis))) / front / .105;
                float edge = length(s), aa = pixel / .105;
                col = mix(vec3(.004, .005, .012), col, smoothstep(1. - aa, 1. + aa, edge));
                // The last bead of sunlight on the rim.
                float bead = length(s - vec2(.643, .766));
                col += vec3(1., .95, .88) * (.055 / (.02 + bead * bead * 3.2)) * smoothstep(1.9, .2, bead);
            }
        } else if (style == 5) {
            float off = length(d - normalize(vec3(.0, .115, -1.)));
            float aa = pixel;
            col = mix(col, vec3(1., .88, .62), .92 * (1. - smoothstep(.058 - aa, .058 + aa, off)));
            col += vec3(1., .52, .22) * .16 / (1. + sq(off * 15.));
        }
    }
    col = mix(horizon, col, smoothstep(-.01, style == 5 ? .03 : .11, d.y) * (.40 + .60 * ColorModulator.a));
    fragColor = vec4(col + (hash(gl_FragCoord.xy + 5.) - .5) / 255., 1.);
}
