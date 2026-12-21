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

    gl_FragColor = vec4(originalColor.r, originalColor.g, originalColor.b, originalColor.r);
}