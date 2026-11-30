#version 150

// One bilinear read, scaled: folds a smaller bloom level into the next bigger one, and adds the
// final level onto the scene (both with blend ONE, ONE). One texture read per pixel at full size.

uniform sampler2D DiffuseSampler;
uniform float Intensity;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    fragColor = vec4(texture(DiffuseSampler, texCoord).rgb * Intensity, 1.0);
}
