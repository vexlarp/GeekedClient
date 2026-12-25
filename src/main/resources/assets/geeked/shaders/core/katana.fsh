#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

uniform sampler2D Sampler0; // colour, contact shadow
uniform sampler2D Sampler1; // normal xy, roughness, metalness
uniform sampler2D Sampler3; // vanilla enchantment glint

in vec3 place;
in vec3 facing;
in vec3 toEye;
in vec2 uv;
in vec3 room;
flat in vec4 tint;
flat in float menu;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

const vec3 SUN = normalize(vec3(.42, .78, -.46));

float hash(vec3 p) {
    p = fract(p * vec3(.1031, .1030, .0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3. - 2. * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1)), f.x), f.y), f.z);
}

// What polished metal sees: dark ground, a bright horizon, broken cloud and a broad sun. Rougher metal sees it blurred.
vec3 surroundings(vec3 d, float rough) {
    float soft = mix(.05, .75, rough);
    vec3 sky = mix(vec3(.98, .95, .90), vec3(.24, .34, .52), smoothstep(-.05, .8, d.y));
    float cloud = noise(d * vec3(2.6, 4.2, 2.6) + 7.);
    sky *= mix(1., .55 + .95 * cloud, 1. - .75 * rough);
    vec3 ground = mix(vec3(.17, .145, .12), vec3(.05, .047, .045), smoothstep(0., -.7, d.y));
    vec3 c = mix(ground, sky, smoothstep(-soft, soft, d.y + .06 * (cloud - .5)));
    float glow = smoothstep(cos(.34 + soft * .9), cos(.34 - min(.3, soft * .6)), dot(d, SUN));
    return c + vec3(1.9, 1.7, 1.45) * glow * mix(1., .25, rough);
}

float highlight(vec3 n, vec3 v, vec3 l, float rough) {
    vec3 h = normalize(v + l);
    float a = rough * rough, nh = max(dot(n, h), 0.), nl = max(dot(n, l), 0.), nv = max(dot(n, v), .02);
    float d = nh * nh * (a * a - 1.) + 1.;
    float k = (rough + 1.) * (rough + 1.) / 8.;
    return a * a / (3.14159 * d * d) * nl / (4. * (nl * (1. - k) + k) * (nv * (1. - k) + k));
}

void main() {
    vec4 base = texture(Sampler0, uv);
    if (base.a < .16) discard; // the guard's piercings
    vec4 surface = texture(Sampler1, uv);
    vec3 v = normalize(toEye), n = normalize(facing);

    // Rebuild the texture's own axes from how it lies on the screen.
    vec3 px = dFdx(place), py = dFdy(place);
    vec2 ux = dFdx(uv), uy = dFdy(uv);
    vec3 a = cross(py, n), b = cross(n, px);
    float hand = dot(px, a) < 0. ? -1. : 1.;
    vec3 t = (a * ux.x + b * uy.x) * hand, s = (a * ux.y + b * uy.y) * hand;
    vec2 bump = (surface.xy * 255. - 128.) / 127.;
    float lt = dot(t, t), ls = dot(s, s);
    if (lt > 0. && ls > 0.) {
        n = normalize(t * inversesqrt(lt) * bump.x - s * inversesqrt(ls) * bump.y
                      + n * sqrt(max(.04, 1. - dot(bump, bump))));
    }
    // Menus run downwards. Turn them the right way up before looking at the sky.
    vec3 flip = menu > .5 ? vec3(1., -1., -1.) : vec3(1.);
    n *= flip;
    v *= flip;
    float nv = clamp(dot(n, v), 0., 1.);

    vec3 albedo = pow(base.rgb, vec3(2.2)) * pow(tint.rgb, vec3(2.2));
    float metal = surface.a, shade = clamp((base.a - .25) / .75, 0., 1.);
    // Detail lost to distance turns into roughness instead of sparkle.
    float spread = length(fwidth(n));
    float rough = clamp(sqrt(surface.b * surface.b + min(.18, spread * spread * .5)), .12, 1.);

    vec3 f0 = mix(vec3(.04), albedo, metal);
    vec3 fresnel = f0 + (max(vec3(1. - rough), f0) - f0) * pow(1. - nv, 5.);
    vec3 r = reflect(-v, n);
    // A small lamp behind the viewer keeps the shape readable whichever way they turn.
    vec3 lamp = normalize(v + vec3(0., .75, 0.));
    vec3 light = surroundings(r, rough) * fresnel * mix(1., shade, .8);
    light += fresnel * (highlight(n, v, SUN, max(rough, .3)) * vec3(.72, .67, .58) + highlight(n, v, lamp, max(rough, .42)) * .30) * shade;
    vec3 diffuse = mix(vec3(.15, .135, .12), vec3(.40, .43, .48), n.y * .5 + .5) * shade
                 + vec3(.70, .65, .57) * max(dot(n, SUN), 0.) * mix(.5, 1., shade) + .20 * max(dot(n, lamp), 0.);
    light += albedo * (1. - metal) * diffuse;

    // Filmic shoulder, back to display colour, then the brightness of the place it is in.
    light *= .82;
    light = clamp(light * (2.51 * light + .03) / (light * (2.43 * light + .59) + .14), 0., 1.);
    vec3 colour = pow(light, vec3(1. / 2.2)) * room;

    if (tint.a < .5) {
        // The vanilla glint, laid along the sword at the same slant and pace.
        vec2 g = mat2(.985, .174, -.174, .985) * (uv * vec2(5., 2.2)) + vec2(-GameTime * 44., GameTime * 160.);
        vec3 glint = texture(Sampler3, g).rgb;
        // Gentle enough that the metal underneath still shows which sword this is.
        colour += glint * glint * .7 * mix(.35, 1., menu > .5 ? 1. : GlintAlpha) + vec3(.012, .004, .020);
    }
    vec4 result = vec4(min(colour, 1.), 1.);
    fragColor = menu > .5 ? result : apply_fog(result, sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
