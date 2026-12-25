#version 330
#moj_import <minecraft:fog.glsl>

flat in vec3 light;
flat in vec4 overlay;
in vec3 colour;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

void main() {
    // The same steps as any other entity.
    vec3 shown = mix(overlay.rgb, colour, overlay.a) * light;
    fragColor = apply_fog(vec4(shown, 1.), sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
