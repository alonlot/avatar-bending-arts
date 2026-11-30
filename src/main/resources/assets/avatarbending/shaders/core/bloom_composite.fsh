#version 150

// Adds the blurred levels back onto the scene (blend ONE, ONE). Unused levels have weight 0.

uniform sampler2D Level0;
uniform sampler2D Level1;
uniform sampler2D Level2;
uniform sampler2D Level3;
uniform vec4 Weights;
uniform float Intensity;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 c = texture(Level0, texCoord).rgb * Weights.x
           + texture(Level1, texCoord).rgb * Weights.y
           + texture(Level2, texCoord).rgb * Weights.z
           + texture(Level3, texCoord).rgb * Weights.w;
    fragColor = vec4(c * Intensity, 1.0);
}
