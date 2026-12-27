#version 150
in vec2 uv; out vec4 farbe; uniform sampler2D bild; uniform vec2 pixel;
void main() {
	vec3 c = vec3(0); for (int y = 0; y < 2; y++) for (int x = 0; x < 2; x++) c += texture(bild, uv + (vec2(x, y) * 2.0 - 1.0) * pixel).rgb * 0.25;
	float h = max(max(c.r, c.g), c.b); farbe = vec4(c * smoothstep(0.80, 1.0, h), 1.0);
}
