package de.clutch;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class Waffe extends Item {
	/** takt/laden in Spieltakten, ziel = Streuungsfaktor beim Zielen, laut = Hörweite in Blöcken. */
	public record Werte(float schaden, int kugeln, int takt, int magazin, int reserve, int laden, float streuung, float ziel, float rueckstoss, boolean dauerfeuer, int laut, SoundEvent ton) { }
	public final Werte w;

	public Waffe(Werte w, Properties p) { super(p); this.w = w; }

	/** Die Breacher wird Patrone für Patrone geladen, alle anderen tauschen das Magazin. */
	public boolean einzeln() { return this == Clutch.BREACHER; }
	public int ladezeit(int fehlt) { return einzeln() ? 14 + 9 * fehlt : w.laden; }
	public static int fehlt(ItemStack s) { return s.getItem() instanceof Waffe w ? Math.min(w.w.magazin - magazin(s), reserve(s)) : 0; }

	public static int magazin(ItemStack s) { return s.getOrDefault(Clutch.MAGAZIN, 0); }
	public static int reserve(ItemStack s) { return s.getOrDefault(Clutch.RESERVE, 0); }

	@Override public boolean canAttackBlock(BlockState z, Level welt, BlockPos pos, Player p) { return false; }
	/** Sonst hebt sich die Waffe bei jedem Schuss neu an, weil sich die Patronenzahl ändert. */
	@Override public boolean allowComponentsUpdateAnimation(Player p, InteractionHand hand, ItemStack alt, ItemStack neu) { return false; }
	@Override public void appendHoverText(ItemStack s, TooltipContext k, List<Component> t, TooltipFlag f) {
		t.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
		t.add(Component.literal(magazin(s) + " / " + reserve(s)).withStyle(ChatFormatting.GOLD));
	}

	// ── Aufsätze: zwei Bit Visier, zwei Bit vorn, zwei Bit Mündung, Bit 6 = Lampe oder Laser eingeschaltet ──
	/** Je Platz die Preise der Teile; 0 = von Anfang an da. Platz 0 Visier (Punkt, Holo, 4x), 1 vorn (Lampe, Laser), 2 Mündung (Dämpfer, Bremse). */
	public static final int[][] PREISE = { { 0, 150, 300 }, { 0, 200 }, { 250, 150 } };
	/** Nummer eines Teils in der Merkliste der gekauften Teile. */
	public static int bit(int platz, int teil) { return 1 << platz * 4 + teil - 1; }
	static final int FREI = bit(0, 1) | bit(1, 1);
	/** Passt das Teil an diese Waffe? Scharfschützengewehre haben ihr Fernrohr, Phantom und Whisper ihren Dämpfer schon. */
	public boolean passt(int platz, int teil) {
		if (teil == 0) return true; boolean pistole = Clutch.ZWEIT.contains(this), weit = this == Clutch.LONGBOW || this == Clutch.TITAN;
		return switch (platz) { case 0 -> !weit && (!pistole || teil == 1); case 1 -> true; default -> this != Clutch.PHANTOM && this != Clutch.WHISPER && this != Clutch.BREACHER; };
	}
	static boolean anbauen(net.minecraft.server.level.ServerPlayer p, Sicherung.Profil f, int nr, int platz, int teil) {
		if (nr < 0 || nr >= f.aufsatz.length || platz < 0 || platz > 2 || teil < 0 || teil > PREISE[platz].length) return false;
		Waffe w = nr < Clutch.AUSWAHL.size() ? Clutch.AUSWAHL.get(nr) : Clutch.ZWEIT.get(nr - Clutch.AUSWAHL.size()); if (!w.passt(platz, teil)) return false;
		if (teil > 0 && (f.mehr[Netz.TEILE] & bit(platz, teil)) == 0) { int preis = PREISE[platz][teil - 1]; if (f.geld < preis) { Mission.sagen(p, "clutch.teil.arm", net.minecraft.ChatFormatting.RED); return false; } f.geld -= preis; f.mehr[Netz.TEILE] |= bit(platz, teil); }
		f.aufsatz[nr] = f.aufsatz[nr] & ~(3 << platz * 2) | teil << platz * 2; return true;
	}
	public static int aufsatz(ItemStack s) { return s.getOrDefault(Clutch.AUFSATZ, 0); }
	public static int visier(ItemStack s) { return aufsatz(s) & 3; }
	public static int vorn(ItemStack s) { return aufsatz(s) >> 2 & 3; }
	public static int muendung(ItemStack s) { return aufsatz(s) >> 4 & 3; }
	public static boolean lampe(ItemStack s) { return vorn(s) == 1 && (aufsatz(s) & 64) != 0; }
	public static boolean laser(ItemStack s) { return vorn(s) == 2 && (aufsatz(s) & 64) == 0; }
	public static boolean gedaempft(ItemStack s) { return muendung(s) == 1; }
	public static int laut(ItemStack s) { int l = ((Waffe) s.getItem()).w.laut(); return gedaempft(s) ? Math.min(l, 12) : l; }
	/** Faktor auf den Rückstoß. */
	public static float ruhe(ItemStack s) { return muendung(s) == 2 ? 0.62f : 1; }
}
