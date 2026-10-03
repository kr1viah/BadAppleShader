#ifdef GL_ES
precision mediump float;
#endif

uniform float time;
uniform vec2 resolution;
uniform vec2 mouse;

void main() {
    vec2 uv = gl_FragCoord.xy / resolution;

    float r = sin(time) * 0.5 + 0.5;
    float g = uv.x;
    float b = uv.y;

    gl_FragColor = vec4(r, g, b, 1.0);
}