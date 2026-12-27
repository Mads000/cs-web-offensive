package de.clutch;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Wurfgranate in der Hand; geworfen wird daraus ein {@link Wurf}. */
public class Granate extends Item {
	public static final int BLITZ = 0, RAUCH = 1, SPLITTER = 2;
	/** Takte vom Klick bis zum Loslassen. */
	public static final int AUSHOLEN = 11, DAUER = 22;
	public final int art, vorrat;
	public Granate(int art, int vorrat, Properties p) { super(p); this.art = art; this.vorrat = vorrat; }
	@Override public boolean canAttackBlock(BlockState z, Level welt, BlockPos pos, Player p) { return false; }
	@Override public boolean allowComponentsUpdateAnimation(Player p, InteractionHand hand, ItemStack alt, ItemStack neu) { return false; }
	@Override public void appendHoverText(ItemStack s, TooltipContext k, List<Component> t, TooltipFlag f) { t.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY)); }
}
