#version 150
// Leuchten, Farbstimmung, leicht dunklere Ecken wie bei einer Bodycam
in vec2 uv; out vec4 farbe; uniform sampler2D bild, schein; uniform float tag;
void main() {
	vec3 c = texture(bild, uv).rgb; vec2 m = uv - 0.5; c += texture(schein, uv).rgb * mix(0.62, 0.34, tag);
	c = c * (1.0 + c * 0.12) / (1.0 + c * 0.16); float g = dot(c, vec3(0.299, 0.587, 0.114));
	c = mix(vec3(g), c, 1.16); c = mix(c, smoothstep(vec3(0), vec3(1), c), 0.28); c = mix(c * vec3(0.96, 1.0, 1.05), c * vec3(1.04, 1.0, 0.96), smoothstep(0.15, 0.75, g));
	c *= 1.0 - dot(m, m) * 0.42; farbe = vec4(c, 1.0);
}
