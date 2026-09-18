#version 150

in vec4 Position;

uniform mat4 ProjMat;
uniform vec2 OutSize;

out vec2 texCoord;

void main() {
    // Post-process quads are submitted in pixel space (0..OutSize), not normalized device
    // coordinates - mirrors vanilla's own shaders/program/blit.vsh and sobel.vsh exactly, since
    // PostPass.process() feeds the fullscreen quad and ProjMat the same way for every pass.
    vec4 outPos = ProjMat * vec4(Position.xy, 0.0, 1.0);
    gl_Position = vec4(outPos.xy, 0.2, 1.0);
    texCoord = Position.xy / OutSize;
}
