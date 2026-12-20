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

//    float directionR = originalColor.r < 0.5 ? -12.0 : 12.0;
//    float directionG = originalColor.g < 0.5 ? -12.0 : 12.0;
//    float directionB = originalColor.b < 0.5 ? -12.0 : 12.0;
//
//    float newR = previousColor.r + directionR * (1f / 255f);
//    float newG = previousColor.g + directionG * (1f / 255f);
//    float newB = previousColor.b + directionB * (1f / 255f);
//
//    gl_FragColor = vec4(newR, newG, newB, 1.0f);
    gl_FragColor = vec4(originalColor.r, originalColor.r, originalColor.b, originalColor.a);
}