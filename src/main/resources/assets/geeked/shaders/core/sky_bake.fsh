#version 330
#moj_import <minecraft:dynamictransforms.glsl>

// Paints one sky into a texture, once. Everything costly lives here, so a frame only has to read it back.
// The texture is a view straight up, with the horizon as its rim. Colours are stored as square roots.
in vec2 texCoord;
out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * vec3(.1031, .1030, .0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}
float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * f * (f * (f * 6. - 15.) + 10.);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + 1.), f.x), f.y), f.z);
}
const mat3 TURN = mat3(0., .8, .6, -.8, .36, -.48, -.6, -.48, .64);
float fbm(vec3 p, int octaves) {
    float v = 0., a = .5, sum = 0.;
    for (int i = 0; i < octaves; i++) {
        v += a * noise(p);
        sum += a;
        p = TURN * p * 2.03 + 7.1;
        a *= .5;
    }
    return v / sum;
}
// Bright creases instead of round blobs: filaments and dust.
float ridge(vec3 p, int octaves) {
    float v = 0., a = .5, sum = 0.;
    for (int i = 0; i < octaves; i++) {
        float n = 1. - abs(2. * noise(p) - 1.);
        v += a * n * n;
        sum += a;
        p = TURN * p * 2.07 + 3.7;
        a *= .5;
    }
    return v / sum;
}
// Noise that repeats every 'size' cells, for a texture that has to tile.
float cell(vec2 p, float size) { return hash(vec3(mod(p, size), size)); }
float tiled(vec2 p, float size) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3. - 2. * f);
    return mix(mix(cell(i, size), cell(i + vec2(1, 0), size), f.x), mix(cell(i + vec2(0, 1), size), cell(i + 1., size), f.x), f.y);
}
float tiles(vec2 uv, float size) {
    float v = 0., a = .5;
    for (int i = 0; i < 5; i++) {
        v += a * tiled(uv * size, size);
        size *= 2.;
        a *= .5;
    }
    return v / .96875;
}

vec4 nebula(vec3 d) {
    vec3 p = d * 1.75 + vec3(4.3, 1.7, 8.2);
    vec3 warp = vec3(fbm(p + 1.3, 5), fbm(p + 5.7, 5), fbm(p + 9.1, 5)) - .5;
    vec3 q = p + warp * 1.7;
    float gas = fbm(q, 8);
    float lit = fbm(q + vec3(.10, .16, -.06), 7);
    float threads = ridge(q * 1.9 + warp * 1.4, 7);
    float hue = fbm(p * .85 + 21., 4);
    // One broad diagonal river keeps the cloud from filling the whole sky evenly.
    float lane = dot(d, normalize(vec3(.62, -.42, .46))) + (hue - .5) * .55;
    float river = exp(-lane * lane * 4.2);
    float body = smoothstep(.36, .82, gas + .23 * river - .05);
    float relief = clamp(.5 + (gas - lit) * 5.5, 0., 1.);

    vec3 col = mix(vec3(.006, .008, .030), vec3(.020, .012, .055), hue);
    vec3 cool = vec3(.05, .20, .55), warm = vec3(.52, .07, .36), violet = vec3(.22, .07, .50);
    vec3 cloud = mix(mix(cool, violet, smoothstep(.34, .52, hue)), warm, smoothstep(.47, .66, hue));
    col += cloud * body * (.30 + 1.05 * relief);
    col += vec3(.10, .42, .62) * pow(threads, 3.2) * body * smoothstep(.62, .38, hue) * 1.15;
    col += vec3(.95, .30, .42) * pow(threads, 3.6) * body * smoothstep(.44, .64, hue) * 1.05;
    float core = smoothstep(.55, .95, gas + .30 * river) * relief;
    col += vec3(1.0, .66, .52) * core * core * .75;
    float dust = smoothstep(.44, .76, ridge(q * 1.15 + 11., 6)) * river;
    col *= 1. - .74 * dust;
    return vec4(col, 1. - .55 * body * (1. - relief) - .4 * dust);
}

vec4 galaxy(vec3 d) {
    vec3 axis = normalize(vec3(.28, .80, -.62));
    vec3 right = normalize(cross(axis, vec3(0, 1, 0))), up = cross(right, axis);
    float haze = fbm(d * 2.1 + 3., 6);
    vec3 col = mix(vec3(.004, .007, .024), vec3(.014, .020, .058), haze);
    col += vec3(.05, .03, .10) * smoothstep(.45, .8, fbm(d * 1.3 + 17., 6));
    float front = dot(d, axis), see = 1.;
    if (front > .05) {
        vec2 s = vec2(dot(d, right), dot(d, up)) / front;
        s = mat2(.88, .475, -.475, .88) * s;
        s.y *= 1.85;
        float r = length(s) + 1e-4, a = atan(s.y, s.x);
        vec3 at = vec3(s * 4.6, 2.);
        float rough = fbm(at * 2.2, 6) - .5;
        // Two logarithmic arms with a fainter pair between them.
        float wind = a * 2. - log(r) * 5.2 + rough * 2.3;
        float arm = pow(.5 + .5 * cos(wind), 2.4) + .26 * pow(.5 + .5 * cos(wind + 3.1), 3.);
        float disc = exp(-r * 2.7) * smoothstep(1.55, .5, r);
        float grain = fbm(at * 7., 5);
        float lanes = smoothstep(.40, .74, ridge(vec3(s * 6.5, 5.) + rough, 6)) * smoothstep(.05, .22, r);
        vec3 stars = mix(vec3(1.05, .74, .50), vec3(.36, .52, 1.05), smoothstep(.05, .60, r));
        col += stars * disc * (.20 + 2.1 * arm * (.35 + grain)) * (1. - .70 * lanes);
        float knots = smoothstep(.66, .84, fbm(at * 5.5 + 9., 4)) * arm;
        col += vec3(1.0, .22, .42) * knots * disc * 2.6;
        float bulge = r * r * 1.15;
        col += vec3(1.0, .80, .58) * (.95 * exp(-bulge * 46.) + .30 * exp(-r * 7.));
        col += vec3(.10, .14, .34) * exp(-r * 2.1) * .55;
        see = 1. - .8 * exp(-r * r * 9.);
    }
    return vec4(col, see);
}

vec4 eclipse(vec3 d) {
    vec3 axis = normalize(vec3(.0, .60, -.80));
    vec3 right = normalize(cross(axis, vec3(0, 1, 0))), up = cross(right, axis);
    float haze = fbm(d * vec3(2.2, 5., 2.2) + 6., 6);
    vec3 col = mix(vec3(.007, .013, .034), vec3(.020, .034, .074), haze);
    // During totality every horizon glows like a sunset.
    float low = exp(-max(d.y, 0.) * 7.5);
    col += mix(vec3(.10, .06, .16), vec3(.62, .25, .11), low) * low * (.45 + .4 * haze);
    float front = dot(d, axis);
    if (front > .2) {
        vec2 s = vec2(dot(d, right), dot(d, up)) / front;
        float r = length(s) / .105, away = max(r - 1., 0.);
        vec2 e = s / (length(s) + 1e-5);
        // Streamers are noise pulled outwards, longest along the equator.
        float fine = ridge(vec3(e * 9., away * .35), 5), broad = fbm(vec3(e * 2.6, away * .22 + 4.), 5);
        float reach = mix(.62, 1.5, smoothstep(.2, 1., abs(e.x))) * (.45 + 1.15 * broad);
        float crown = exp(-away / (.62 * reach)) * (.42 + .95 * fine);
        float veil = exp(-away / (2.1 * reach)) * (.25 + .75 * fine * broad);
        col += (vec3(.93, .95, 1.) * crown * .95 + vec3(.30, .42, .72) * veil * .42) * smoothstep(7.5, 2.5, r);
        col += vec3(1., .96, .92) * exp(-away * 13.);
    }
    return vec4(col, 1. - low);
}

vec4 sunset(vec3 d) {
    vec3 sun = normalize(vec3(.0, .115, -1.));
    float h = max(d.y, 0.), near = max(dot(d, sun), 0.);
    float side = .5 + .5 * dot(normalize(d.xz + 1e-5), sun.xz);
    vec3 col = mix(vec3(.050, .060, .205), vec3(.27, .10, .32), exp(-h * 2.3));
    col = mix(col, mix(vec3(.42, .15, .32), vec3(.98, .34, .19), side), exp(-h * 5.2));
    col = mix(col, mix(vec3(.52, .25, .33), vec3(1.0, .62, .28), side), exp(-h * 14.) * .85);
    col += vec3(1.0, .46, .20) * (pow(near, 14.) * .30 + pow(near, 90.) * .35);
    // Two sheets of cloud on flat planes, lit from below by the low sun.
    float cover = 0.;
    for (int i = 0; i < 2; i++) {
        float high = i == 0 ? 1. : .52;
        vec2 at = d.xz / (h + .16) * high;
        vec3 p = vec3(at.x * .85, at.y * 1.9, float(i) * 9. + 2.);
        p += (vec3(fbm(p * .8, 4), fbm(p * .8 + 5., 4), 0.) - .5) * 1.5;
        float n = fbm(p, 7), m = fbm(p + vec3(.0, -.22, 0.), 6);
        float c = smoothstep(.53, .80, n) * smoothstep(.015, .14, h) * (i == 0 ? .72 : .90);
        float edge = clamp(.45 + (n - m) * 4.5, 0., 1.);
        vec3 shade = mix(vec3(.24, .10, .27), vec3(.42, .15, .28), side);
        vec3 glow = mix(vec3(.84, .36, .46), vec3(1.0, .64, .42), side);
        col = mix(col, mix(shade, glow, edge * (.55 + .45 * exp(-h * 1.7))), c);
        cover = max(cover, c);
    }
    return vec4(col, smoothstep(.34, .85, h) * (1. - cover) * .75);
}

// Not a picture: the pattern the aurora's curtains are cut from, and it repeats.
vec4 curtains(vec2 uv) {
    vec2 warp = vec2(tiles(uv, 4.), tiles(uv + .37, 4.)) - .5;
    vec2 at = uv + warp * .24, to = uv.yx + warp.yx * .20 + .5;
    // Smooth fields give one clean line each; the warp above supplies the folds.
    float line = 1. - abs(2. * mix(tiled(at * 6., 6.), tiled(at * 12., 12.), .22) - 1.);
    float second = 1. - abs(2. * mix(tiled(to * 7., 7.), tiled(to * 14., 14.), .22) - 1.);
    float patches = smoothstep(.34, .62, tiles(uv + .71, 4.));
    float rays = smoothstep(.34, .66, tiles(uv + warp * .1 + .13, 56.));
    return vec4(pow(line, 13.), pow(second, 16.), patches, rays);
}

void main() {
    int style = int(ColorModulator.r + .5);
    if (style == 2) {
        fragColor = curtains(texCoord);
        return;
    }
    vec2 p = (texCoord * 2. - 1.) * 1.04;
    float k = dot(p, p);
    vec3 d = vec3(2. * p.x, 1. - k, 2. * p.y) / (1. + k);
    vec4 sky = style == 1 ? nebula(d) : style == 3 ? galaxy(d) : style == 4 ? eclipse(d) : sunset(d);
    vec3 grain = vec3(hash(vec3(gl_FragCoord.xy, 1.)), hash(vec3(gl_FragCoord.xy, 2.)), hash(vec3(gl_FragCoord.xy, 3.))) - .5;
    fragColor = vec4(sqrt(clamp(sky.rgb, 0., 1.)) + grain / 255., clamp(sky.a, 0., 1.));
}
