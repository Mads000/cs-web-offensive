package de.clutch.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import de.clutch.Clutch;
import de.clutch.Stadt;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.zip.GZIPInputStream;

/**
 * Eigener Shader der Stadt. Die Stadt ist fest gebaut, darum liegt sie als Raster auf der Grafikkarte: Sonnenschatten werden je Bildpunkt
 * durch das Raster verfolgt, Lampen leuchten farbig aus einem vorberechneten Lichtraum. Braucht nur Bild und Tiefe von Minecraft.
 */
public final class Licht {
	/** 0 aus, 1 mittel, 2 hoch. */
	static int stufe = FabricLoader.getInstance().isModLoaded("iris") ? 0 : 2;
	private static final int SX = Stadt.SX, SY = Stadt.SY, SZ = Stadt.SZ, HX = SX / 2, HY = SY / 2, HZ = SZ / 2;

	private record Daten(ByteBuffer saeulen, ByteBuffer raum, byte[] hoehe) { }
	private static CompletableFuture<Daten> laedt; private static Daten daten; private static boolean kaputt;
	private static int texSaeulen, texRaum, texSchatten, vao; private static float schattenWinkel = 99;
	private static int welt, hell, weich, ende; private static final Map<Integer, Map<String, Integer>> orte = new HashMap<>();
	private static int[] fbo = new int[4], tex = new int[4]; private static int breite, hoehe;
	private static float tag = 1; private static boolean gerechnet;

	static boolean aktiv() { Minecraft mc = Minecraft.getInstance(); return stufe > 0 && !kaputt && Stadt.ist(mc.level); }

	// ── Daten der Stadt ──
	/** Schon beim Betreten im Hintergrund vorbereiten. */
	static void vorladen() { if (laedt == null) laedt = CompletableFuture.supplyAsync(Licht::rechnen); }
	private static Daten rechnen() {
		BlockState[] pal = Stadt.palette(); boolean[] dicht = new boolean[pal.length];
		for (int i = 0; i < pal.length; i++) dicht[i] = pal[i].isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || pal[i].getBlock() instanceof LeavesBlock || pal[i].getBlock() instanceof StairBlock || pal[i].getBlock() instanceof SlabBlock;
		ByteBuffer b = MemoryUtil.memCalloc(SX * SZ * 16); byte[] h = new byte[SX * SZ];
		for (int cz = 0; cz <= SZ >> 4; cz++) for (int cx = 0; cx <= SX >> 4; cx++) {
			short[] d = Stadt.chunk(cx, cz); if (d == null) continue;
			for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
				int wx = cx * 16 + x, wz = cz * 16 + z; if (wx >= SX || wz >= SZ) continue;
				for (int y = 0; y < SY; y++) if (dicht[d[y << 8 | z << 4 | x] & 0xFFFF]) { int o = (wz * SX + wx) * 16 + (y >> 5) * 4; b.putInt(o, b.getInt(o) | 1 << (y & 31)); h[wz * SX + wx] = (byte) (y + 1); }
			}
		}
		ByteBuffer r = MemoryUtil.memAlloc(HX * HY * HZ * 4); int n = HX * HY * HZ;
		try (InputStream e = new GZIPInputStream(Stadt.datei("licht.bin.gz"), 1 << 16)) { for (int k = 0; k < 4; k++) { byte[] a = e.readNBytes(n); for (int i = 0; i < n; i++) r.put(i * 4 + k, (byte) (a[i] * 8)); } }
		catch (IOException e) { throw new IllegalStateException(e); }
		return new Daten(b, r, h);
	}

	// ── Bildschritte ──
	/** Nach der Welt, vor der Hand: Schatten, Sonnenstrahlen, Lampenfarben, Dunst. */
	static void welt(WorldRenderContext k) {
		gerechnet = false; if (!aktiv()) return;
		vorladen(); if (!laedt.isDone()) return;
		Merker m = new Merker();
		try {
			if (daten == null) { daten = laedt.join(); aufbauen(); }
			RenderTarget z = Minecraft.getInstance().getMainRenderTarget(); groesse(z.width, z.height);
			float t = k.tickCounter().getGameTimeDeltaPartialTick(false), w = k.world().getSunAngle(t); Vec3 c = k.camera().getPosition();
			float hoch = (float) Math.cos(w), azi = (float) Math.toRadians(DREHUNG), sx = -(float) Math.sin(w); tag = Math.clamp((hoch + 0.05f) / 0.2f, 0, 1);
			float s = hoch < -0.02f ? -1 : 1, lx = sx * (float) Math.cos(azi) * s, lz = sx * (float) Math.sin(azi) * s, ly = Math.max(0.12f, hoch * s), l = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
			lx /= l; ly /= l; lz /= l; schatten(w, lx, ly, lz);
			Matrix4f inv = new Matrix4f(k.projectionMatrix()).mul(k.positionMatrix()).invert();
			GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, z.frameBufferId); GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fbo[0]);
			nutzen(welt); bild(0, "bild", z.getColorTextureId()); bild(1, "tiefe", z.getDepthTextureId()); bild(2, "saeulen", texSaeulen); raum(3, "raum", texRaum); bild(4, "schatten", texSchatten);
			try (var st = org.lwjgl.system.MemoryStack.stackPush()) { GL20.glUniformMatrix4fv(ort("inv"), false, inv.get(st.mallocFloat(16))); }
			GL20.glUniform3f(ort("kamera"), (float) c.x, (float) (c.y - Stadt.UNTEN), (float) c.z); GL20.glUniform3f(ort("sonne"), lx, ly, lz); GL20.glUniform1f(ort("tag"), tag);
			GL20.glUniform1f(ort("abend"), Math.clamp(1 - (hoch - 0.05f) / 0.5f, 0, 1) * tag); GL20.glUniform1f(ort("zeit"), (k.world().getGameTime() % 24000 + t) / 20f); GL20.glUniform1i(ort("stufe"), stufe); lampen(k, c, t); GL20.glUniform2f(ort("pixel"), 1f / breite, 1f / hoehe);
			ziel(0, breite, hoehe); malen(); zurueckkopieren(z, 0); gerechnet = true;
		} catch (Throwable e) { kaputt = true; Clutch.LOG.error("Lichteffekte laufen hier nicht und sind jetzt aus", e); }
		finally { m.zurueck(); }
	}
	/** Taschenlampen an Waffen: bis zu vier Lichtkegel, die eigene zuerst. */
	private static void lampen(WorldRenderContext k, Vec3 c, float t) {
		int n = 0; var ich = Minecraft.getInstance().player; java.util.List<net.minecraft.world.entity.LivingEntity> l = new java.util.ArrayList<>(); if (ich != null) l.add(ich); for (var e : k.world().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(40), e -> e != ich && e.isAlive())) l.add(e);
		for (var e : l) {
			var s = e.getMainHandItem(); if (n == 4 || !(s.getItem() instanceof de.clutch.Waffe) || !de.clutch.Waffe.lampe(s)) continue; boolean selbst = e == ich && Minecraft.getInstance().options.getCameraType().isFirstPerson();
			Vec3 r = e.getViewVector(t), o = e.getEyePosition(t).add(selbst ? new Vec3(0, -0.12, 0) : r.scale(0.9).add(0, -0.3, 0)).subtract(c); GL20.glUniform3f(ort("lampe[" + n + "]"), (float) o.x, (float) o.y, (float) o.z); GL20.glUniform3f(ort("strahlt[" + n + "]"), (float) r.x, (float) r.y, (float) r.z); n++;
		}
		for (var h : k.world().getEntitiesOfClass(de.clutch.Hubschrauber.class, ich.getBoundingBox().inflate(110), de.clutch.Hubschrauber::leuchtet)) {
			if (n == 4) break; Vec3 o = h.getPosition(t).add(0, 0.3, 0), r = h.lichtAlt.lerp(h.licht, t).subtract(o).normalize(); o = o.subtract(c); GL20.glUniform3f(ort("lampe[" + n + "]"), (float) o.x, (float) o.y, (float) o.z); GL20.glUniform3f(ort("strahlt[" + n + "]"), (float) r.x, (float) r.y, (float) r.z); n++;
		}
		GL20.glUniform1i(ort("lampen"), n);
	}
	/** Nach der Hand: Leuchten und Farbstimmung über das ganze Bild. */
	public static void bild() {
		if (!gerechnet) return; gerechnet = false;
		Merker m = new Merker();
		try {
			RenderTarget z = Minecraft.getInstance().getMainRenderTarget(); int b = breite / 4, h = hoehe / 4;
			nutzen(hell); bild(0, "bild", z.getColorTextureId()); GL20.glUniform2f(ort("pixel"), 1f / breite, 1f / hoehe); ziel(1, b, h); malen();
			nutzen(weich); for (int i = 0; i < 4; i++) { bild(0, "bild", tex[1 + i % 2]); float r = 1 + i / 2 * 2.2f; GL20.glUniform2f(ort("schritt"), i % 2 == 0 ? r / b : 0, i % 2 == 0 ? 0 : r / h); ziel(2 - i % 2, b, h); malen(); }
			nutzen(ende); bild(0, "bild", z.getColorTextureId()); bild(1, "schein", tex[1]); GL20.glUniform1f(ort("tag"), tag); ziel(0, breite, hoehe); malen(); zurueckkopieren(z, 0);
		} catch (Throwable e) { kaputt = true; Clutch.LOG.error("Lichteffekte laufen hier nicht und sind jetzt aus", e); }
		finally { m.zurueck(); }
	}
	/** So weit ist die Sonnenbahn gegen Osten und Westen gedreht, damit Schatten schräg über die Straßen fallen. */
	public static final float DREHUNG = 28;

	/** Höhe, unter der ein Punkt im Schatten liegt, für das ganze Stadtraster: läuft einmal je Sonnenstand gegen die Sonne. */
	private static void schatten(float w, float lx, float ly, float lz) {
		if (Math.abs(w - schattenWinkel) < 0.01f) return;
		schattenWinkel = w; float[] h = new float[HX * HZ]; byte[] roh = daten.hoehe;
		for (int z = 0; z < HZ; z++) for (int x = 0; x < HX; x++) { int o = z * 2 * SX + x * 2; h[z * HX + x] = Math.max(Math.max(roh[o], roh[o + 1]), Math.max(roh[o + SX], roh[o + SX + 1])); }
		float g = Math.max(Math.abs(lx), Math.abs(lz)); if (g > 1e-3) {
			float dx = lx / g, dz = lz / g, fall = ly / g * 2; int x0 = dx > 0 ? HX - 1 : 0, z0 = dz > 0 ? HZ - 1 : 0; boolean quer = Math.abs(dx) > Math.abs(dz);
			for (int a = 0; a < (quer ? HX : HZ); a++) for (int b = 0; b < (quer ? HZ : HX); b++) {
				int x = quer ? (dx > 0 ? x0 - a : a) : b, z = quer ? b : (dz > 0 ? z0 - a : a); float vx = x + dx, vz = z + dz; int ix = (int) Math.floor(vx), iz = (int) Math.floor(vz); float fx = vx - ix, fz = vz - iz;
				float v = holen(h, ix, iz) * (1 - fx) * (1 - fz) + holen(h, ix + 1, iz) * fx * (1 - fz) + holen(h, ix, iz + 1) * (1 - fx) * fz + holen(h, ix + 1, iz + 1) * fx * fz;
				h[z * HX + x] = Math.max(h[z * HX + x], v - fall);
			}
		}
		FloatBuffer f = MemoryUtil.memAllocFloat(h.length); f.put(h).flip(); GL11.glBindTexture(GL11.GL_TEXTURE_2D, texSchatten); packen(); GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, HX, HZ, GL11.GL_RED, GL11.GL_FLOAT, f); MemoryUtil.memFree(f);
	}
	private static float holen(float[] h, int x, int z) { return x < 0 || z < 0 || x >= HX || z >= HZ ? 0 : h[z * HX + x]; }

	// ── OpenGL ──
	private static void packen() { GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0); GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0); GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0); GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4); }
	private static void aufbauen() throws IOException {
		welt = programm("welt"); hell = programm("hell"); weich = programm("weich"); ende = programm("ende"); vao = GL30.glGenVertexArrays(); packen();
		texSaeulen = GL11.glGenTextures(); GL11.glBindTexture(GL11.GL_TEXTURE_2D, texSaeulen); filter(GL11.GL_TEXTURE_2D, GL11.GL_NEAREST);
		IntBuffer i = daten.saeulen.asIntBuffer(); GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32UI, SX, SZ, 0, GL30.GL_RGBA_INTEGER, GL11.GL_UNSIGNED_INT, i);
		texRaum = GL11.glGenTextures(); GL11.glBindTexture(GL12.GL_TEXTURE_3D, texRaum); filter(GL12.GL_TEXTURE_3D, GL11.GL_LINEAR); GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL12.GL_TEXTURE_WRAP_R, GL12.GL_CLAMP_TO_EDGE);
		GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL11.GL_RGBA8, HX, HZ, HY, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, daten.raum); GL11.glBindTexture(GL12.GL_TEXTURE_3D, 0);
		texSchatten = GL11.glGenTextures(); GL11.glBindTexture(GL11.GL_TEXTURE_2D, texSchatten); filter(GL11.GL_TEXTURE_2D, GL11.GL_LINEAR); GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R16F, HX, HZ, 0, GL11.GL_RED, GL11.GL_FLOAT, (FloatBuffer) null);
		MemoryUtil.memFree(daten.saeulen); MemoryUtil.memFree(daten.raum); daten = new Daten(null, null, daten.hoehe); fehler("Aufbau");
	}
	private static void filter(int art, int f) { GL11.glTexParameteri(art, GL11.GL_TEXTURE_MIN_FILTER, f); GL11.glTexParameteri(art, GL11.GL_TEXTURE_MAG_FILTER, f); GL11.glTexParameteri(art, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE); GL11.glTexParameteri(art, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE); GL11.glTexParameteri(art, GL12.GL_TEXTURE_MAX_LEVEL, 0); }
	private static void groesse(int b, int h) {
		if (b == breite && h == hoehe) return;
		breite = b; hoehe = h; packen(); GL30.glDeleteFramebuffers(fbo); GL11.glDeleteTextures(tex); GL30.glGenFramebuffers(fbo); GL11.glGenTextures(tex);
		for (int i = 0; i < 3; i++) {
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex[i]); filter(GL11.GL_TEXTURE_2D, GL11.GL_LINEAR); int t = i == 0 ? 1 : 4;
			GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, i == 0 ? GL11.GL_RGBA8 : GL30.GL_RGBA16F, b / t, h / t, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
			GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo[i]); GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex[i], 0);
			if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("Bildspeicher " + i);
		}
	}
	private static int programm(String n) throws IOException {
		int p = GL20.glCreateProgram(); GL20.glAttachShader(p, teil(GL20.GL_VERTEX_SHADER, "#version 150\nout vec2 uv; void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); uv = p; gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); }"));
		try (InputStream e = Licht.class.getResourceAsStream("/licht/" + n + ".glsl")) { GL20.glAttachShader(p, teil(GL20.GL_FRAGMENT_SHADER, new String(e.readAllBytes(), StandardCharsets.UTF_8))); }
		GL20.glLinkProgram(p); if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0) throw new IllegalStateException(n + ": " + GL20.glGetProgramInfoLog(p)); return p;
	}
	private static int teil(int art, String q) { int s = GL20.glCreateShader(art); GL20.glShaderSource(s, q); GL20.glCompileShader(s); if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == 0) throw new IllegalStateException(GL20.glGetShaderInfoLog(s)); return s; }
	private static int jetzt;
	private static void nutzen(int p) { jetzt = p; GL20.glUseProgram(p); }
	private static int ort(String n) { return orte.computeIfAbsent(jetzt, k -> new HashMap<>()).computeIfAbsent(n, k -> GL20.glGetUniformLocation(jetzt, k)); }
	private static void bild(int e, String n, int t) { GL13.glActiveTexture(GL13.GL_TEXTURE0 + e); GL33.glBindSampler(e, 0); GL11.glBindTexture(GL11.GL_TEXTURE_2D, t); GL20.glUniform1i(ort(n), e); }
	private static void raum(int e, String n, int t) { GL13.glActiveTexture(GL13.GL_TEXTURE0 + e); GL33.glBindSampler(e, 0); GL11.glBindTexture(GL12.GL_TEXTURE_3D, t); GL20.glUniform1i(ort(n), e); }
	private static void ziel(int i, int b, int h) { GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo[i]); GL11.glViewport(0, 0, b, h); }
	private static void malen() { GL11.glDisable(GL11.GL_DEPTH_TEST); GL11.glDisable(GL11.GL_BLEND); GL11.glDisable(GL11.GL_CULL_FACE); GL11.glDisable(GL11.GL_SCISSOR_TEST); GL11.glDepthMask(false); GL11.glColorMask(true, true, true, true); GL30.glBindVertexArray(vao); GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3); }
	private static void zurueckkopieren(RenderTarget z, int von) {
		GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo[von]); GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, z.frameBufferId);
		GL30.glBlitFramebuffer(0, 0, breite, hoehe, 0, 0, breite, hoehe, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
	}
	private static void fehler(String wo) { int e = GL11.glGetError(); if (e != 0) Clutch.LOG.warn("OpenGL-Fehler {} bei {}", e, wo); }

	/** Merkt sich den Zustand von OpenGL und stellt ihn exakt wieder her, damit Minecrafts eigene Buchführung stimmt. */
	private static final class Merker {
		private final int programm = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM), va = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING), lese = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING), male = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), einheit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
		private final int[] sicht = new int[4], t2 = new int[5], proben = new int[5]; private int t3;
		private final boolean tiefe = GL11.glIsEnabled(GL11.GL_DEPTH_TEST), misch = GL11.glIsEnabled(GL11.GL_BLEND), rueck = GL11.glIsEnabled(GL11.GL_CULL_FACE), schere = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), maske = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
		Merker() {
			GL11.glGetIntegerv(GL11.GL_VIEWPORT, sicht);
			for (int i = 0; i < 5; i++) { GL13.glActiveTexture(GL13.GL_TEXTURE0 + i); t2[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D); proben[i] = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING); if (i == 3) t3 = GL11.glGetInteger(GL12.GL_TEXTURE_BINDING_3D); }
		}
		void zurueck() {
			for (int i = 0; i < 5; i++) { GL13.glActiveTexture(GL13.GL_TEXTURE0 + i); if (i == 3) GL11.glBindTexture(GL12.GL_TEXTURE_3D, t3); GL11.glBindTexture(GL11.GL_TEXTURE_2D, t2[i]); GL33.glBindSampler(i, proben[i]); }
			GL13.glActiveTexture(einheit); GL20.glUseProgram(programm); GL30.glBindVertexArray(va); GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, lese); GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, male); GL11.glViewport(sicht[0], sicht[1], sicht[2], sicht[3]);
			an(GL11.GL_DEPTH_TEST, tiefe); an(GL11.GL_BLEND, misch); an(GL11.GL_CULL_FACE, rueck); an(GL11.GL_SCISSOR_TEST, schere); GL11.glDepthMask(maske);
		}
		private static void an(int was, boolean ja) { if (ja) GL11.glEnable(was); else GL11.glDisable(was); }
	}
	private Licht() { }
}
