#ifdef GL_ES
precision mediump float;
#endif

uniform vec2 resolution;
uniform sampler2D original;
uniform sampler2D previous;

void main() {
    vec2 uv = gl_FragCoord.xy / resolution;
    vec4 originalColor = texture2D(original, uv);
    vec4 previousColor = texture2D(previous, uv);

    float direction;

    if (originalColor.r < 0.5) {
        direction = -1.0;
    } else {
        direction = 1.0;
    }

    float newColor = previousColor.r + direction * (1f / 255f);

    gl_FragColor = vec4(newColor, newColor, newColor, 1.0f);
}