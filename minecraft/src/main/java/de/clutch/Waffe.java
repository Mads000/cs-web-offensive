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
}
