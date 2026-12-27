package de.clutch;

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
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.dimension.DimensionType;

import java.util.List;

/** Einstieg der Mod: meldet Waffen, Figuren, Töne, Nachrichten und Befehle an. */
public class Clutch implements ModInitializer {
	public static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("clutch");
	public static final ResourceKey<DimensionType> WELTART = ResourceKey.create(Registries.DIMENSION_TYPE, id("welt"));
	public static final ResourceKey<Biome> BIOM = ResourceKey.create(Registries.BIOME, id("stadt"));
	/** Zahl der Skins für den Spieler (0 = eigener) und der Lackierungen (0 = ohne). */
	public static final int SKINS = 10, LACKE = 7;
	public static final ResourceKey<DamageType> SCHUSS = ResourceKey.create(Registries.DAMAGE_TYPE, id("schuss"));

	/** Patronen im Magazin und in Reserve, gespeichert am Gegenstand. */
	public static final DataComponentType<Integer> MAGAZIN = zahl("magazin"), RESERVE = zahl("reserve"), LACK = zahl("lack"), LAEDT = zahl("laedt"), AUFSATZ = zahl("aufsatz");

	public static final SoundEvent TON_GEWEHR = ton("gewehr"), TON_LEISE = ton("leise"), TON_SCHROT = ton("schrot"), TON_PISTOLE = ton("pistole"),
		TON_LEER = ton("leer"), TON_LADEN = ton("laden"), TON_ALARM = ton("alarm"),
		TON_MAGRAUS = ton("magraus"), TON_MAGREIN = ton("magrein"), TON_VERSCHLUSS = ton("verschluss"), TON_STIFT = ton("stift"), TON_AUFPRALL = ton("aufprall"), TON_BLITZ = ton("blitz"), TON_RAUCH = ton("rauch"), TON_SPLITTER = ton("splitter"), TON_MESSER = ton("messer"), TON_KLAPPE = ton("klappe"), TON_MOTOR = ton("motor"), TON_BLECH = ton("blech"), TON_HUPE = ton("hupe"), TON_SIRENE = ton("sirene"), TON_CLUB = ton("club"), TON_WALZE = ton("walze"), TON_BAHN = ton("bahn"), TON_ANRUF = ton("anruf"), TON_JINGLE = ton("jingle"), TON_SCHNITT = ton("schnitt"), TON_ROTOR = ton("rotor"), TON_KNALL = ton("knall");

	// Werte aus der Tabelle EINSATZ des Browserspiels: Schaden dort auf 100 Leben, hier auf 20. Takte: 20 je Sekunde.
	public static final Waffe RAPTOR = waffe("raptor", new Waffe.Werte(9.6f, 1, 2, 30, 90, 48, 0.022f, 0.2f, 1.1f, true, 60, TON_GEWEHR));
	public static final Waffe PHANTOM = waffe("phantom", new Waffe.Werte(7.2f, 1, 2, 30, 90, 44, 0.02f, 0.25f, 0.6f, true, 10, TON_LEISE));
	public static final Waffe BREACHER = waffe("breacher", new Waffe.Werte(3.2f, 8, 18, 6, 18, 60, 0.05f, 0.7f, 4f, false, 65, TON_SCHROT));
	public static final Waffe WHISPER = waffe("whisper", new Waffe.Werte(7.2f, 1, 4, 12, 36, 36, 0.018f, 0.25f, 1.2f, false, 10, TON_LEISE));
	public static final Waffe STRIKER = waffe("striker", new Waffe.Werte(6.4f, 1, 3, 17, 51, 34, 0.02f, 0.28f, 1.4f, false, 45, TON_PISTOLE));
	public static final Waffe REAPER = waffe("reaper", new Waffe.Werte(10.4f, 1, 2, 30, 90, 50, 0.026f, 0.22f, 1.6f, true, 60, TON_GEWEHR));
	public static final Waffe LONGBOW = waffe("longbow", new Waffe.Werte(26f, 1, 26, 5, 15, 56, 0.07f, 0.02f, 4.5f, false, 75, TON_SCHROT));
	public static final Waffe TITAN = waffe("titan", new Waffe.Werte(40f, 1, 30, 10, 30, 72, 0.08f, 0.01f, 6f, false, 90, TON_SCHROT));
	public static final Waffe GOLIATH = waffe("goliath", new Waffe.Werte(12.6f, 1, 6, 7, 35, 44, 0.014f, 0.35f, 3.4f, false, 65, TON_PISTOLE));
	public static final List<Granate> GRANATEN = List.of(granate("blitz", Granate.BLITZ, 3), granate("rauch", Granate.RAUCH, 3), granate("splitter", Granate.SPLITTER, 2));
	public static final Messer MESSER = Registry.register(BuiltInRegistries.ITEM, id("messer"), new Messer(new Item.Properties().stacksTo(1)));
	/** Hauptwaffen und Zweitwaffen, zwischen denen man in der Waffenkammer wählt. */
	public static final List<Waffe> AUSWAHL = List.of(RAPTOR, PHANTOM, BREACHER, REAPER, LONGBOW, TITAN), ZWEIT = List.of(WHISPER, STRIKER, GOLIATH);

	public static final EntityType<Taeter> TAETER = figur("taeter", Taeter::new);
	public static final EntityType<Bahn> BAHN = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("bahn"), EntityType.Builder.<Bahn>of(Bahn::new, MobCategory.MISC).sized(3f, 2.4f).noSave().clientTrackingRange(11).updateInterval(1).build("bahn"));
	public static final EntityType<Hochbahn> HOCHBAHN = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("hochbahn"), EntityType.Builder.<Hochbahn>of(Hochbahn::new, MobCategory.MISC).sized(0.4f, 0.1f).noSave().clientTrackingRange(10).build("hochbahn"));
	public static final EntityType<Drohne> DROHNE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("drohne"), EntityType.Builder.<Drohne>of(Drohne::new, MobCategory.MISC).sized(0.6f, 0.3f).noSave().clientTrackingRange(8).updateInterval(1).build("drohne"));
	public static final EntityType<Filmteam> FILMTEAM = figur("filmteam", Filmteam::new);
	public static final EntityType<Kollege> KOLLEGE = figur("kollege", Kollege::new);
	public static final EntityType<Geisel> GEISEL = figur("geisel", Geisel::new);
	public static final EntityType<Passant> PASSANT = figur("passant", Passant::new);
	public static final EntityType<Puppe> PUPPE = figur("puppe", Puppe::new);
	public static final EntityType<Scheibe> SCHEIBE = figur("scheibe", Scheibe::new);
	public static final EntityType<Ding> DING = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("ding"), EntityType.Builder.of(Ding::new, MobCategory.MISC).sized(0.8f, 0.6f).noSave().clientTrackingRange(8).build("ding"));

	public static final EntityType<Fahrzeug> FAHRZEUG = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("fahrzeug"), EntityType.Builder.of(Fahrzeug::new, MobCategory.MISC).sized(2.3f, 1.6f).noSave().clientTrackingRange(10).updateInterval(2).build("fahrzeug"));
	public static final EntityType<Hubschrauber> HUBSCHRAUBER = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("hubschrauber"), EntityType.Builder.<Hubschrauber>of(Hubschrauber::new, MobCategory.MISC).sized(2.8f, 2.5f).noSave().clientTrackingRange(16).updateInterval(1).build("hubschrauber"));
	public static final EntityType<Wurf> WURF = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("wurf"), EntityType.Builder.of(Wurf::new, MobCategory.MISC).sized(0.2f, 0.2f).noSave().clientTrackingRange(8).updateInterval(2).build("wurf"));

	private static <T extends Figur> EntityType<T> figur(String n, EntityType.EntityFactory<T> f) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, id(n), EntityType.Builder.of(f, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).noSave().clientTrackingRange(10).build(n));
	}
	public static ResourceLocation id(String s) { return ResourceLocation.fromNamespaceAndPath("clutch", s); }
	private static SoundEvent ton(String s) { return Registry.register(BuiltInRegistries.SOUND_EVENT, id(s), SoundEvent.createVariableRangeEvent(id(s))); }
	private static Waffe waffe(String s, Waffe.Werte w) { return Registry.register(BuiltInRegistries.ITEM, id(s), new Waffe(w, new Item.Properties().stacksTo(1).component(MAGAZIN, w.magazin()).component(RESERVE, w.reserve()))); }
	private static Granate granate(String s, int art, int vorrat) { return Registry.register(BuiltInRegistries.ITEM, id(s), new Granate(art, vorrat, new Item.Properties().stacksTo(16))); }
	private static DataComponentType<Integer> zahl(String s) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id(s), DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
	}

	@Override
	public void onInitialize() {
		Bloecke.anmelden();
		FabricDefaultAttributeRegistry.register(TAETER, Figur.werte(20, 0.28)); FabricDefaultAttributeRegistry.register(GEISEL, Figur.werte(20, 0.32)); FabricDefaultAttributeRegistry.register(KOLLEGE, Figur.werte(20, 0.34)); FabricDefaultAttributeRegistry.register(FILMTEAM, Figur.werte(20, 0.34));
		FabricDefaultAttributeRegistry.register(PASSANT, Figur.werte(20, 0.27)); FabricDefaultAttributeRegistry.register(PUPPE, Figur.werte(20, 0)); FabricDefaultAttributeRegistry.register(SCHEIBE, Figur.werte(20, 0));
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("stadt"), StadtGenerator.CODEC);
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("clutch"), FabricItemGroup.builder().title(Component.translatable("itemGroup.clutch"))
			.icon(() -> new ItemStack(RAPTOR)).displayItems((p, aus) -> { AUSWAHL.forEach(aus::accept); ZWEIT.forEach(aus::accept); GRANATEN.forEach(aus::accept); aus.accept(MESSER); }).build());

		PayloadTypeRegistry.playC2S().register(Netz.Schuss.TYP, Netz.Schuss.CODEC);
		PayloadTypeRegistry.playC2S().register(Netz.Aktion.TYP, Netz.Aktion.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Stand.TYP, Netz.Stand.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Ende.TYP, Netz.Ende.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Profil.TYP, Netz.Profil.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Haut.TYP, Netz.Haut.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Zeichen.TYP, Netz.Zeichen.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Lage.TYP, Netz.Lage.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Funk.TYP, Netz.Funk.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Gespraech.TYP, Netz.Gespraech.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Editor.TYP, Netz.Editor.CODEC); PayloadTypeRegistry.playC2S().register(Netz.Editor.TYP, Netz.Editor.CODEC); ServerPlayNetworking.registerGlobalReceiver(Netz.Editor.TYP, (n, k) -> Editor.befehl(k.player(), n.was(), n.text()));
		PayloadTypeRegistry.playS2C().register(Netz.Spiel.TYP, Netz.Spiel.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Film.TYP, Netz.Film.CODEC); PayloadTypeRegistry.playS2C().register(Netz.Anruf.TYP, Netz.Anruf.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Punkt.TYP, Netz.Punkt.CODEC);
		PayloadTypeRegistry.playS2C().register(Netz.Pruefung.TYP, Netz.Pruefung.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Netz.Schuss.TYP, (n, k) -> Schuetze.schuss(k.player(), n));
		ServerPlayNetworking.registerGlobalReceiver(Netz.Aktion.TYP, (n, k) -> aktion(k.player(), n));

		ServerTickEvents.END_SERVER_TICK.register(s -> { Schuetze.takt(s); Mission.takt(); Regie.takt(s); Leben.takt(s); if (Stadt.ist(s.overworld())) { Hubschrauber.takt(s.overworld()); Knall.takt(s.overworld()); } Editor.takt(); Testmodus.takt(s); });
		ServerLifecycleEvents.SERVER_STARTED.register(Testmodus::pruefen);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> { if (Stadt.ist(s.overworld())) Knall.aufraeumen(s.overworld()); Hubschrauber.leeren(); Mission.vergessen(); Regie.leeren(); Leitstelle.leeren(); Schuetze.leeren(); Wurf.leeren(); Leben.leeren(); Testmodus.leeren(); });
		ServerPlayConnectionEvents.JOIN.register((h, aus, s) -> {
			if (Stadt.ist(s.overworld())) { Leben.willkommen(h.player); Sicherung.melden(h.player); Testmodus.melden(h.player); if (Mission.fern()) Mission.dazu(h.player); } else h.player.sendSystemMessage(Component.translatable("clutch.willkommen"));
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { Casino.verlassen(h.player); Editor.verlassen(h.player); Mission.verlassen(h.player); Rede.vergessen(h.player); Leitstelle.vergessen(h.player); });
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, quelle, menge) -> !(e instanceof ServerPlayer && Testmodus.an(Testmodus.UNVERWUNDBAR)));
		ServerLivingEntityEvents.ALLOW_DEATH.register((e, quelle, menge) -> !(e instanceof ServerPlayer p && Mission.umgefallen(p)));
		ServerLivingEntityEvents.AFTER_DEATH.register((e, quelle) -> Mission.gestorben(e));
		// In der Stadt öffnen sich keine Fässer, Öfen, Türen aus Eisen oder Betten; Holztüren gehen auf.
		UseBlockCallback.EVENT.register((p, welt, hand, treffer) ->
			!p.isCreative() && (Stadt.ist(welt) ? !(welt.getBlockState(treffer.getBlockPos()).getBlock() instanceof DoorBlock) : p.getMainHandItem().getItem() instanceof Waffe) ? InteractionResult.FAIL : InteractionResult.PASS);

		// Der Editor merkt sich, wo gebaut wird.
		UseBlockCallback.EVENT.register((p, welt, hand, t) -> { if (!welt.isClientSide) { Editor.gebaut(p, t.getBlockPos()); Editor.gebaut(p, t.getBlockPos().relative(t.getDirection())); } return InteractionResult.PASS; });
		net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((p, welt, hand, o, d) -> { if (!welt.isClientSide) Editor.gebaut(p, o); return InteractionResult.PASS; });
		CommandRegistrationCallback.EVENT.register((d, zugriff, umgebung) -> d.register(Commands.literal("clutch")
			.executes(k -> { ServerPlayNetworking.send(k.getSource().getPlayerOrException(), new Netz.Zeichen(Netz.MENUE)); return 1; })
			.then(Commands.literal("zentrale").executes(k -> { aktion(k.getSource().getPlayerOrException(), new Netz.Aktion(Netz.HEIM, 0, 0)); return 1; }))
			.then(Commands.literal("abbruch").executes(k -> { Mission.abbrechen(k.getSource().getPlayerOrException()); return 1; }))));
	}

	private static void aktion(ServerPlayer p, Netz.Aktion n) {
		switch (n.art()) {
			case Netz.LADEN -> { Schuetze.laden(p); return; }
			case Netz.MESSER -> { Messer.stechen(p); return; }
			case Netz.WURF -> { Wurf.werfen(p); return; }
			case Netz.RUFEN -> { Mission.rufen(p); return; }
			case Netz.START -> { if (n.a() >= 0) Anfahrt.mission(p, n.a(), n.b()); else if (Netz.zuletzt != null) Auftrag.starten(p, Netz.zuletzt); return; }
			case Netz.AUSSTEIGEN -> { if (p.getVehicle() instanceof Bahn) Bahn.tun(p, Bahn.AUSSTEIGEN); else if (p.getVehicle() instanceof Hochbahn) Hochbahn.tun(p); else p.stopRiding(); return; }
			case Netz.BAHN -> { if (Stadt.ist(p.level())) if (n.a() == 3) Hochbahn.tun(p); else Bahn.tun(p, n.a()); return; }
			case Netz.ANRUF -> { if (n.a() == 2) Mission.luft(p); else if (n.a() == 3) Anfahrt.ueberspringen(p); else if (n.a() > 3) Ankunft.antwort(p, n.a()); else if (Stadt.ist(p.level())) Leitstelle.antwort(p, n.a()); return; }
			case Netz.HUPE -> { if (p.getVehicle() instanceof Hubschrauber h) { h.licht(); return; } if (p.getVehicle() instanceof Fahrzeug f) { f.level().playSound(null, f.blockPosition(), f.art() == Fahrzeug.POLIZEI || f.art() == Fahrzeug.EINSATZ ? TON_SIRENE : TON_HUPE, net.minecraft.sounds.SoundSource.PLAYERS, 1.5f, f.motorrad() ? 1.3f : 1); Leben.schreck(f.position(), 7); } return; }
			case Netz.AUTO -> { if (Stadt.ist(p.level())) Verkehr.kaufen(p, n.a(), n.b()); return; }
			case Netz.ANTWORT -> { Rede.antwort(p, n.a(), n.b()); return; }
			case Netz.LAMPE -> { net.minecraft.world.item.ItemStack s = p.getMainHandItem(); if (s.getItem() instanceof Waffe && Waffe.vorn(s) > 0) { s.set(AUFSATZ, Waffe.aufsatz(s) ^ 64); p.level().playSound(null, p.blockPosition(), TON_LEER, net.minecraft.sounds.SoundSource.PLAYERS, 0.4f, 1.7f); } return; }
			case Netz.TUER -> { Auftrag.tuer(p, new net.minecraft.core.BlockPos(n.a() >> 12 & 4095, n.b(), n.a() & 4095)); return; }
			case Netz.MODUS -> { if (Stadt.ist(p.level())) Modi.starten(p, n.a(), n.b()); return; }
			case Netz.KAUFEN -> { if (Stadt.ist(p.level())) Wohnung.tun(p, n.a(), n.b()); return; }
			case Netz.SPIELEN -> { if (Stadt.ist(p.level())) Casino.tun(p, n.a(), n.b()); return; }
			case Netz.TEST -> { Testmodus.befehl(p, n.a(), n.b()); return; }
			case Netz.ABBRUCH -> { Mission.abbrechen(p); return; }
			default -> { }
		}
		if (!Stadt.ist(p.level()) || Mission.im(p) || Editor.im(p)) return;
		Sicherung.Profil f = Sicherung.profil(p);
		switch (n.art()) {
			case Netz.WAFFE -> { f.waffe = Sicherung.grenze(n.a(), AUSWAHL.size()); Leben.ausruesten(p, 0); }
			case Netz.ZWEIT -> { f.zweit = Sicherung.grenze(n.a(), ZWEIT.size()); Leben.ausruesten(p, 1); }
			case Netz.LACK -> { f.lack[Sicherung.grenze(n.a(), f.lack.length)] = Sicherung.grenze(n.b(), LACKE); Leben.ausruesten(p, p.getInventory().selected); }
			case Netz.AUFSATZ -> { if (!Waffe.anbauen(p, f, n.a(), n.b() >> 4, n.b() & 15)) return; Leben.ausruesten(p, n.a() < AUSWAHL.size() ? 0 : 1); }
			case Netz.SEITE -> f.mehr[Netz.SEITE_NR] = Sicherung.grenze(n.a(), 2);
			case Netz.SKIN -> f.skin = Sicherung.grenze(n.a(), SKINS);
			case Netz.UHR -> { Sicherung.von(p.server).uhr = Sicherung.grenze(n.a(), 3); Leben.uhr(p.serverLevel(), n.a()); }
			case Netz.HEIM -> Leben.heim(p);
			default -> { return; }
		}
		Sicherung.melden(p);
	}
}
