#version 150

#moj_import <fog.glsl>

// The mod's emissive VFX look, shared by meshes and particles (vfx_particle.fsh is the same body).
// Textures are greyscale value + alpha; the vertex colour is the colour ramp's tint. Output is
// PREMULTIPLIED for blend (ONE, ONE_MINUS_SRC_ALPHA): Opacity 0 is purely additive (a glow),
// Opacity 1 paints over the scene like a solid cel shape; in between keeps a silhouette against
// a bright sky while still glowing. The top value band turns white-hot (HotCore), still faintly
// tinted, so orange fire gets a yellow-white heart and blue fire a blue-white one. Emission
// scales the light (the glow pass draws the same geometry brighter or dimmer).

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform float Opacity;
uniform float HotCore;
uniform float Emission;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 t = texture(Sampler0, texCoord0);
    vec4 c = vertexColor * ColorModulator;
    float a = t.a * c.a;
    if (a < 0.003) {
        discard;
    }
    float v = t.r;
    vec3 rgb = c.rgb * v;
    float hot = smoothstep(0.9, 1.0, v) * HotCore;
    rgb = mix(rgb, mix(c.rgb, vec3(1.0), 0.55), hot);
    float fade = linear_fog_fade(vertexDistance, FogStart, FogEnd);
    fragColor = vec4(rgb * a * Emission * fade, a * Opacity * fade);
}
