#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;

uniform sampler2D Sampler2;

out vec3 place;
out vec3 facing;
out vec3 toEye;
out vec2 uv;
out vec3 room;
flat out vec4 tint;
flat out float menu;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;

// The mesh never changes, so everything about the whole piece comes with the transforms: TextureMat is where it is,
// ColorModulator its dye and ModelOffset its light.
void main() {
    vec3 world = (TextureMat * vec4(Position, 1.)).xyz;
    gl_Position = ProjMat * ModelViewMat * vec4(world, 1.);
    sphericalVertexDistance = fog_spherical_distance(world);
    cylindricalVertexDistance = fog_cylindrical_distance(world);

    // Unfold the packed normal.
    vec2 e = vec2(UV1) / 32767.;
    vec3 n = vec3(e, 1. - abs(e.x) - abs(e.y));
    if (n.z < 0.) n.xy = (1. - abs(n.yx)) * vec2(n.x < 0. ? -1. : 1., n.y < 0. ? -1. : 1.);
    // The matrix of cofactors keeps normals square to a stretched or mirrored blade.
    mat3 m = mat3(TextureMat);
    vec3 crossed = cross(m[1], m[2]);
    facing = normalize(mat3(crossed, cross(m[2], m[0]), cross(m[0], m[1])) * n * sign(dot(m[0], crossed)));

    // Menus use a flat projection, so the eye is infinitely far away and the room is always lit.
    mat3 turn = transpose(mat3(ModelViewMat));
    menu = abs(ProjMat[2][3]) < .5 ? 1. : 0.;
    toEye = menu > .5 ? normalize(turn * vec3(0., 0., 1.)) : -(turn * ModelViewMat[3].xyz) - world;
    room = menu > .5 ? vec3(1.) : texelFetch(Sampler2, ivec2(ModelOffset.xy) / 16, 0).rgb;
    place = world;
    uv = UV0;
    tint = vec4(mix(vec3(1.), ColorModulator.rgb, Color.a), ColorModulator.a);
}
