package de.clutch;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/** Einstieg der Mod: meldet Waffen, Figuren, Töne, Nachrichten und Befehle an. */
public class Clutch implements ModInitializer {
	public static final ResourceKey<Level> STADT = ResourceKey.create(Registries.DIMENSION, id("stadt"));
	public static final ResourceKey<DamageType> SCHUSS = ResourceKey.create(Registries.DAMAGE_TYPE, id("schuss"));

	/** Patronen im Magazin und in Reserve, gespeichert am Gegenstand. */
	public static final DataComponentType<Integer> MAGAZIN = zahl("magazin"), RESERVE = zahl("reserve");

	public static final SoundEvent TON_GEWEHR = ton("gewehr"), TON_LEISE = ton("leise"), TON_SCHROT = ton("schrot"), TON_PISTOLE = ton("pistole"),
		TON_LEER = ton("leer"), TON_LADEN = ton("laden"), TON_ALARM = ton("alarm");

	// Werte aus der Tabelle EINSATZ des Browserspiels: Schaden dort auf 100 Leben, hier auf 20. Takte: 20 je Sekunde.
	public static final Waffe RAPTOR = waffe("raptor", new Waffe.Werte(9.6f, 1, 2, 30, 90, 48, 0.022f, 0.2f, 1.1f, true, 60, TON_GEWEHR));
	public static final Waffe PHANTOM = waffe("phantom", new Waffe.Werte(7.2f, 1, 2, 30, 90, 44, 0.02f, 0.25f, 0.6f, true, 10, TON_LEISE));
	public static final Waffe BREACHER = waffe("breacher", new Waffe.Werte(3.2f, 8, 18, 6, 18, 60, 0.05f, 0.7f, 4f, false, 65, TON_SCHROT));
	public static final Waffe WHISPER = waffe("whisper", new Waffe.Werte(7.2f, 1, 4, 12, 36, 36, 0.018f, 0.25f, 1.2f, false, 10, TON_LEISE));
	public static final Waffe STRIKER = waffe("striker", new Waffe.Werte(6.4f, 1, 3, 17, 51, 34, 0.02f, 0.28f, 1.4f, false, 45, TON_PISTOLE));
	/** Auswahl im Einsatzmenü, die Whisper .45 ist immer dabei. */
	public static final List<Waffe> AUSWAHL = List.of(RAPTOR, PHANTOM, BREACHER);

	public static final EntityType<Taeter> TAETER = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("taeter"),
		EntityType.Builder.of(Taeter::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10).build("taeter"));
	public static final EntityType<Geisel> GEISEL = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("geisel"),
		EntityType.Builder.of(Geisel::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10).build("geisel"));

	public static ResourceLocation id(String s) { return ResourceLocation.fromNamespaceAndPath("clutch", s); }
	private static SoundEvent ton(String s) { return Registry.register(BuiltInRegistries.SOUND_EVENT, id(s), SoundEvent.createVariableRangeEvent(id(s))); }
	private static Waffe waffe(String s, Waffe.Werte w) { return Registry.register(BuiltInRegistries.ITEM, id(s), new Waffe(w, new Item.Properties().stacksTo(1).component(MAGAZIN, w.magazin()).component(RESERVE, w.reserve()))); }
	private static DataComponentType<Integer> zahl(String s) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id(s), DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
	}

	@Override
	public void onInitialize() {
		FabricDefaultAttributeRegistry.register(TAETER, Taeter.werte());
		FabricDefaultAttributeRegistry.register(GEISEL, Geisel.werte());
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("clutch"), FabricItemGroup.builder().title(Component.translatable("itemGroup.clutch"))
			.icon(() -> new ItemStack(RAPTOR)).displayItems((p, aus) -> { for (Waffe w : List.of(RAPTOR, PHANTOM, BREACHER, WHISPER, STRIKER)) aus.accept(w); }).build());

		PayloadTypeRegistry.playC2S().register(Netz.Schuss.TYP, Netz.Schuss.CODEC);
		PayloadTypeRegistry.playC2S().register(Netz.Aktion.TYP, Netz.Aktion.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Stand.TYP, Netz.Stand.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Zeichen.TYP, Netz.Zeichen.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Netz.Schuss.TYP, (n, k) -> Schuetze.schuss(k.player(), n));
		ServerPlayNetworking.registerGlobalReceiver(Netz.Aktion.TYP, (n, k) -> {
			ServerPlayer p = k.player();
			switch (n.art()) {
				case Netz.LADEN -> Schuetze.laden(p);
				case Netz.RUFEN -> Mission.rufen(p);
				case Netz.START -> Mission.starten(p, n.a(), n.b());
				case Netz.ABBRUCH -> Mission.abbrechen(p);
				default -> { }
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(s -> { Schuetze.takt(s); Mission.takt(); });
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> { Mission.vergessen(); Schuetze.leeren(); });
		ServerPlayConnectionEvents.JOIN.register((h, aus, s) -> {
			Sicherung.zurueck(h.player);
			h.player.sendSystemMessage(Component.translatable("clutch.willkommen"));
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> Mission.verlassen(h.player));
		ServerLivingEntityEvents.ALLOW_DEATH.register((e, quelle, menge) -> !(e instanceof ServerPlayer p && Mission.umgefallen(p)));
		ServerLivingEntityEvents.AFTER_DEATH.register((e, quelle) -> Mission.gestorben(e));
		// In der Kulisse und mit Waffe in der Hand öffnen sich keine Fässer, Öfen oder Betten.
		UseBlockCallback.EVENT.register((p, welt, hand, treffer) ->
			!p.isCreative() && (welt.dimension() == STADT || p.getMainHandItem().getItem() instanceof Waffe) ? InteractionResult.FAIL : InteractionResult.PASS);

		CommandRegistrationCallback.EVENT.register((d, zugriff, umgebung) -> d.register(Commands.literal("clutch")
			.executes(k -> { ServerPlayNetworking.send(k.getSource().getPlayerOrException(), new Netz.Zeichen(Netz.MENUE)); return 1; })
			.then(Commands.literal("start").executes(k -> { Mission.starten(k.getSource().getPlayerOrException(), 0, 0); return 1; })
				.then(Commands.argument("waffe", IntegerArgumentType.integer(1, 3)).then(Commands.argument("eingang", IntegerArgumentType.integer(1, 3))
					.executes(k -> { Mission.starten(k.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(k, "waffe") - 1, IntegerArgumentType.getInteger(k, "eingang") - 1); return 1; }))))
			.then(Commands.literal("abbruch").executes(k -> { Mission.abbrechen(k.getSource().getPlayerOrException()); return 1; }))
			.then(Commands.literal("neubau").requires(q -> q.hasPermission(2)).executes(k -> { Karte.bauen(k.getSource().getServer(), true); k.getSource().sendSuccess(() -> Component.translatable("clutch.neubau"), false); return 1; }))));
	}
}
