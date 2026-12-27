#version 150
// Licht der Stadt: Sonnenschatten durch das Blockraster, Sonnenstrahlen im Dunst, farbiges Lampenlicht.
in vec2 uv; out vec4 farbe;
uniform sampler2D bild, tiefe, schatten; uniform usampler2D saeulen; uniform sampler3D raum;
uniform mat4 inv; uniform vec3 kamera, sonne; uniform float tag, abend, zeit; uniform int stufe, lampen; uniform vec3 lampe[4], strahlt[4]; uniform vec2 pixel;
const vec3 G = vec3(856.0, 100.0, 856.0);

vec3 ort(vec2 p, float t) { vec4 v = inv * vec4(vec3(p, t) * 2.0 - 1.0, 1.0); return v.xyz / v.w; }
float rausch(vec2 p) { return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))); }

// Bits y0..y1 einer Säule prüfen
bool getroffen(uvec4 s, int y0, int y1) {
	y0 = clamp(y0, 0, 127); y1 = clamp(y1, 0, 127);
	for (int w = y0 >> 5; w <= (y1 >> 5); w++) {
		int a = max(y0 - w * 32, 0), b = min(y1 - w * 32, 31); uint m = (0xFFFFFFFFu >> uint(31 - (b - a))) << uint(a);
		if ((s[w] & m) != 0u) return true;
	}
	return false;
}
// Von p Richtung Sonne durch die Säulen laufen; 1 = frei
float frei(vec3 p, vec3 d, int weit) {
	if (p.x < 0.0 || p.z < 0.0 || p.x >= G.x || p.z >= G.z) return 1.0;
	ivec2 z = ivec2(floor(p.xz)), start = z; vec2 st = sign(d.xz), dt = abs(1.0 / max(abs(d.xz), 1e-5)), tm = (vec2(z) + max(st, 0.0) - p.xz) / vec2(abs(d.x) < 1e-5 ? 1e-5 : d.x, abs(d.z) < 1e-5 ? 1e-5 : d.z);
	float t = 0.0; int eigen = int(floor(p.y));
	for (int i = 0; i < weit; i++) {
		float n = min(tm.x, tm.y), ya = p.y + d.y * t, yb = p.y + d.y * n;
		if (ya > G.y) return 1.0;
		int a = int(floor(ya)), b = int(floor(yb)); if (z == start) a = max(a, eigen + 1);
		if (a <= b && getroffen(texelFetch(saeulen, z, 0), a, b)) return 0.0;
		if (tm.x < tm.y) { t = tm.x; tm.x += dt.x; z.x += int(st.x); } else { t = tm.y; tm.y += dt.y; z.y += int(st.y); }
		if (z.x < 0 || z.y < 0 || z.x >= int(G.x) || z.y >= int(G.z)) return 1.0;
		if ((i & 7) == 7 && p.y + d.y * t > texture(schatten, (p.xz + d.xz * t) / G.xz).r + 2.0) return 1.0;
	}
	return 1.0;
}

void main() {
	vec3 c = texture(bild, uv).rgb; float t = texture(tiefe, uv).r; vec3 v = ort(uv, t); float l = length(v); vec3 r = v / l; bool himmel = t >= 0.99999;
	vec3 warm = mix(vec3(1.0, 0.93, 0.80), vec3(1.0, 0.62, 0.34), abend), mond = vec3(0.42, 0.56, 0.95); vec3 strahl = mix(mond, warm, tag);
	if (himmel) l = 260.0;
	else {
		vec3 dx1 = ort(uv + vec2(pixel.x, 0), texture(tiefe, uv + vec2(pixel.x, 0)).r) - v, dx0 = v - ort(uv - vec2(pixel.x, 0), texture(tiefe, uv - vec2(pixel.x, 0)).r);
		vec3 dy1 = ort(uv + vec2(0, pixel.y), texture(tiefe, uv + vec2(0, pixel.y)).r) - v, dy0 = v - ort(uv - vec2(0, pixel.y), texture(tiefe, uv - vec2(0, pixel.y)).r);
		vec3 n = normalize(cross(dot(dx0, dx0) < dot(dx1, dx1) ? dx0 : dx1, dot(dy0, dy0) < dot(dy1, dy1) ? dy0 : dy1)); if (dot(n, r) > 0.0) n = -n;
		vec3 p = kamera + v + n * (0.03 + l * 0.0008); vec4 L = texture(raum, (p + n * 0.75).xzy / G.xzy);
		float himmelslicht = smoothstep(0.04, 0.75, L.a), nl = dot(n, sonne), s = 0.0;
		if (nl > 0.02 && L.a > 0.02) {
			if (stufe > 1) {                                                    // weicher Rand: zwei leicht gekippte Strahlen
				float a = rausch(gl_FragCoord.xy) * 6.283; vec3 q = normalize(cross(sonne, vec3(0, 1, 0))), w = cross(q, sonne); vec3 k = (q * cos(a) + w * sin(a)) * 0.012;
				s = 0.5 * (frei(p, normalize(sonne + k), 220) + frei(p, normalize(sonne - k), 220));
			} else s = frei(p, sonne, 120);
			s *= smoothstep(0.02, 0.35, nl) * (0.75 + 0.25 * nl);
		}
		vec3 schattig = mix(vec3(0.62, 0.72, 1.0), vec3(0.60, 0.66, 0.86), tag) * mix(0.95, 0.94, tag), hell = mix(vec3(1.0) + mond * 0.75, warm * 1.52, tag);
		vec3 aussen = mix(schattig, hell, s) * (0.92 + 0.08 * clamp(n.y, -1.0, 1.0));
		vec3 lampe = pow(L.rgb, vec3(1.2)) * 2.4; lampe /= 1.0 + 1.1 * max(lampe.r, max(lampe.g, lampe.b)); float dunkel = 1.0 - himmelslicht * tag * (0.35 + 0.5 * s);
		float mitte = max(max(L.r, L.g), L.b); vec3 ton = mitte > 0.02 ? mix(vec3(1.0), L.rgb / mitte, 0.55 * smoothstep(0.02, 0.4, mitte)) : vec3(1.0);
		c *= mix(vec3(0.94, 0.95, 1.0) * ton, aussen * mix(ton, vec3(1.0), tag), himmelslicht); c += c * lampe * dunkel * 1.7;
		for (int i = 0; i < lampen; i++) { vec3 z = v - lampe[i]; float w = length(z); z /= w; float k = dot(z, strahlt[i]); if (k > 0.8) { float e = smoothstep(0.86, 0.93, k) * 0.45 + smoothstep(0.93, 0.985, k) * 0.9 + smoothstep(0.985, 0.999, k) * 0.5; vec3 zu = (c + 0.012) * vec3(1.0, 0.96, 0.86) * e * (0.35 + 0.65 * max(-dot(n, z), 0.0)) * 16.0 / (1.0 + 0.008 * w * w + 0.05 * w) * mix(1.0, 0.2, himmelslicht * tag); c += zu / (1.0 + 1.6 * max(zu.r, max(zu.g, zu.b))) * (1.0 - 0.9 * smoothstep(0.08, 0.7, max(c.r, max(c.g, c.b)))); } }
	}
	// Dunst mit Sonnenstrahlen
	int m = stufe > 1 ? 20 : 10; float weit = min(l, 130.0), ds = weit / float(m), j = rausch(gl_FragCoord.xy + fract(zeit) * 7.0), summe = 0.0; vec3 glimmen = vec3(0);
	for (int i = 0; i < m; i++) {
		vec3 p = kamera + r * ((float(i) + j) * ds); vec2 u = p.xz / G.xz; float dichte = exp(-max(p.y - 5.0, 0.0) * 0.035); vec4 L = texture(raum, p.xzy / G.xzy);
		summe += smoothstep(-0.5, 1.5, p.y - texture(schatten, u).r) * dichte; glimmen += L.rgb * L.rgb * dichte;
	}
	float vor = max(dot(r, sonne), 0.0), phase = 0.22 + 0.55 * pow(vor, 4.0) + 1.3 * pow(vor, 24.0);
	c += strahl * summe * ds * phase * mix(0.0011, 0.0026 + 0.0022 * abend, tag); c += glimmen * ds * mix(0.0075, 0.0014, tag);
	if (!himmel) { vec3 fern = mix(vec3(0.045, 0.06, 0.12), mix(vec3(0.62, 0.74, 0.88), vec3(0.93, 0.66, 0.48), abend), tag); c = mix(c, fern + strahl * pow(vor, 6.0) * 0.2 * tag, (1.0 - exp(-max(l - 40.0, 0.0) * 0.0022)) * 0.8); }
	else c += strahl * (pow(vor, 220.0) * 0.6 + pow(vor, 12.0) * 0.16) * mix(0.25, 1.0, tag);
	farbe = vec4(c, 1.0);
}
