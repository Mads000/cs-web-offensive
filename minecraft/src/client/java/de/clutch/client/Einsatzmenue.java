package de.clutch.client;

import de.clutch.Clutch;
import de.clutch.Karte;
import de.clutch.Netz;
import de.clutch.Waffe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.stream.IntStream;

/** Missionsauswahl (Taste K): Einstieg und Waffe wählen, dann los. */
class Einsatzmenue extends Screen {
	private static int waffe, eingang;
	private static final int B = 300, H = 208;
	Einsatzmenue() { super(Component.translatable("clutch.folge")); }

	@Override protected void init() {
		int x = (width - B) / 2 + 14, y = (height - H) / 2, b = B - 28;
		if (ClutchClient.stand.phase() != 0) {
			addRenderableWidget(Button.builder(Component.translatable("clutch.menue.abbruch"), k -> { ClutchClient.senden(Netz.ABBRUCH, 0, 0); onClose(); }).bounds(x, y + H - 32, b, 20).build()); return;
		}
		addRenderableWidget(CycleButton.<Integer>builder(i -> Component.literal(Karte.PLAN.eingaenge().get(i).name())).withValues(IntStream.range(0, Karte.PLAN.eingaenge().size()).boxed().toList())
			.withInitialValue(eingang).create(x, y + 104, b, 20, Component.translatable("clutch.menue.eingang"), (k, i) -> eingang = i));
		addRenderableWidget(CycleButton.<Integer>builder(i -> Clutch.AUSWAHL.get(i).getDescription()).withValues(IntStream.range(0, Clutch.AUSWAHL.size()).boxed().toList())
			.withInitialValue(waffe).create(x, y + 140, b, 20, Component.translatable("clutch.menue.waffe"), (k, i) -> waffe = i));
		addRenderableWidget(Button.builder(Component.translatable("clutch.menue.start"), k -> { ClutchClient.senden(Netz.START, waffe, eingang); onClose(); }).bounds(x, y + H - 28, b, 20).build());
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		super.renderBackground(g, mx, my, t);
		int x = (width - B) / 2, y = (height - H) / 2;
		g.fill(x, y, x + B, y + H, 0xE0151A20); g.fill(x, y, x + B, y + 3, 0xFFD9623A);
	}
	@Override public void render(GuiGraphics g, int mx, int my, float t) {
		super.render(g, mx, my, t);
		int x = (width - B) / 2 + 14, y = (height - H) / 2;
		g.drawString(font, title, x, y + 12, 0xFFFFC94A); g.drawString(font, Component.translatable("clutch.ort"), x, y + 24, 0xFF9AA6B2);
		g.drawWordWrap(font, Component.translatable("clutch.lage"), x, y + 40, B - 28, 0xFFE4E8EC);
		if (ClutchClient.stand.phase() != 0) return;
		g.drawString(font, Karte.PLAN.eingaenge().get(eingang).info(), x + 2, y + 127, 0xFF9AA6B2);
		Waffe w = Clutch.AUSWAHL.get(waffe); g.drawString(font, Component.translatable(w.getDescriptionId() + ".info"), x + 2, y + 163, 0xFF9AA6B2);
	}
	@Override public boolean isPauseScreen() { return false; }
}
