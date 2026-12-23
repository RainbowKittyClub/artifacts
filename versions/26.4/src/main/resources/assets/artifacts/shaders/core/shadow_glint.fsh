#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>

uniform sampler2D Sampler0;
uniform sampler2D GlintSampler;

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
#ifdef ARTIFACTS_ARMOR
layout(location = 6) in vec2 texCoord0;
layout(location = 7) in vec2 texCoordGlint;
#else
layout(location = 5) in vec2 texCoord0;
layout(location = 6) in vec2 texCoordGlint;
#endif

layout(location = 0) out vec4 fragColor;

void main() {
    if (texture(Sampler0, texCoord0).a < ALPHA_CUTOUT) {
        discard;
    }
    float fade = 1.0 - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    fragColor = vec4(texture(GlintSampler, texCoordGlint).rgb * GlintAlpha * fade, 1.0);
}
