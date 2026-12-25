#version 330
#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color; // tone
in vec2 UV0;   // how far along the wing it bends, and which side it is on

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

flat out vec3 light;
flat out vec4 overlay;
out vec3 colour;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;

vec3 turned(vec3 p, float y, float z) {
    vec2 a = vec2(cos(z), sin(z)), b = vec2(cos(y), sin(y));
    p.xy = vec2(a.x * p.x - a.y * p.y, a.y * p.x + a.x * p.y);
    p.xz = vec2(b.x * p.x + b.y * p.z, b.x * p.z - b.y * p.x);
    return p;
}

// The feathers never change. TextureMat is where the player's back is, and its spare row how the wings are bent.
// ColorModulator is their colour and size, ModelOffset their light and the hurt flash.
void main() {
    vec4 bend = vec4(TextureMat[0][3], TextureMat[1][3], TextureMat[2][3], TextureMat[3][3]);
    vec3 joint = vec3(10., -6., 0.);
    vec3 p = mix(Position, joint + turned(Position - joint, -bend.z, bend.w), UV0.x);
    p = turned(p, -bend.x, bend.y) * ColorModulator.a;
    p.x += 1.48;
    // Keeps the roots clear of the spine.
    if (p.x < 1.35) p.x = .25 + 1.1 / (1. + (1.35 - p.x) / 1.1);
    p.x *= UV0.y;

    vec3 world = mat4x3(TextureMat) * vec4(p, 1.);
    gl_Position = ProjMat * ModelViewMat * vec4(world, 1.);
    sphericalVertexDistance = fog_spherical_distance(world);
    cylindricalVertexDistance = fog_cylindrical_distance(world);

    vec3 crossed = cross(TextureMat[2].xyz, TextureMat[0].xyz);
    vec3 up = -normalize(crossed * sign(dot(TextureMat[1].xyz, crossed)));
    light = minecraft_mix_light(Light0_Direction, Light1_Direction, up, vec4(1.)).rgb
        * texelFetch(Sampler2, ivec2(ModelOffset.xy) / 16, 0).rgb;
    int flash = int(ModelOffset.z);
    overlay = texelFetch(Sampler1, ivec2(flash & 15, flash >> 4), 0);
    colour = mix(vec3(86., 104., 149.), vec3(255., 254., 249.), clamp((Color.r * 255. - 19.) / 219., 0., 1.)) / 255. * ColorModulator.rgb;
}
