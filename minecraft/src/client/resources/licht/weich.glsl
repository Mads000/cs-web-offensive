#version 150
in vec2 uv; out vec4 farbe; uniform sampler2D bild; uniform vec2 schritt;
void main() {
	vec3 c = texture(bild, uv).rgb * 0.1964;
	c += (texture(bild, uv + schritt * 1.4118).rgb + texture(bild, uv - schritt * 1.4118).rgb) * 0.2969; c += (texture(bild, uv + schritt * 3.2941).rgb + texture(bild, uv - schritt * 3.2941).rgb) * 0.0945; c += (texture(bild, uv + schritt * 5.1765).rgb + texture(bild, uv - schritt * 5.1765).rgb) * 0.0104;
	farbe = vec4(c, 1.0);
}
