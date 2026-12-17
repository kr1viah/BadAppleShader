#version 430 core

layout(std430, binding = 0) buffer ResultBuffer {
    uint anyTrue; // Initialize to 0 on the CPU
};

#ifdef GL_ES
precision highp float;
#endif

uniform vec2 resolution;
uniform sampler2D original;
uniform sampler2D previous;
uniform int phase;
uniform int prevPhase;

void main() {
    vec2 uv = gl_FragCoord.xy / resolution;
    vec4 originalColor = texture2D(original, uv);
    vec4 previousColor = texture2D(previous, uv);

    vec3 color = previousColor.rgb;

    float direction = originalColor[phase] < 0.5 ? -1.0 : 1.0;

    if (prevPhase != phase) {
        color[phase] = 0.5;
    }

    color[phase] = clamp(color[phase] + direction / 255.0, 0.0, 1.0);

    if (color[phase] == 1.0 || color[phase] == 0.0) {
        atomicOr(anyTrue, 1u);
    }

    gl_FragColor = vec4(color, 1.0);
}