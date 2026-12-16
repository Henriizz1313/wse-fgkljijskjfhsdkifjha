package net.henrysmod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Ersetzt/ergänzt Spielsounds. Presets bestehen nur aus Minecraft-eigenen Sounds, eigene Dateien (mp3/wav) kommen vom Spieler. */
public final class SoundMixer {
	public static final String[] EVENTS = {"mace", "hit", "totem", "kill", "click", "crystal", "place"};
	public static final String[] EVENT_NAMES = {"Mace-Hit", "Normaler Schlag", "Totem Pop", "Kill", "Menü-Klick", "Explosion (Crystal)", "Block platzieren"};

	public record Layer(String id, float pitch, float vol) {}

	public record Preset(String name, Layer... layers) {}

	public static final Preset[] PRESETS = {
		new Preset("Original Klick", new Layer("ui.button.click", 1.6f, 0.7f), new Layer("block.amethyst_block.chime", 1.9f, 0.45f)),
		new Preset("Clean Hit", new Layer("block.amethyst_block.chime", 2.0f, 0.7f), new Layer("entity.player.attack.weak", 1.5f, 0.5f)),
		new Preset("Cremiger Klick", new Layer("block.amethyst_block.chime", 1.35f, 0.45f), new Layer("block.note_block.bell", 1.2f, 0.25f), new Layer("ui.button.click", 0.85f, 0.35f)),
		new Preset("Metallrohr", new Layer("block.anvil.land", 1.8f, 0.6f), new Layer("block.iron_trapdoor.close", 0.6f, 0.8f)),
		new Preset("Bonk", new Layer("entity.zombie.attack_iron_door", 1.3f, 0.7f)),
		new Preset("Glas", new Layer("block.glass.break", 1.6f, 0.7f)),
		new Preset("Pling", new Layer("block.note_block.pling", 1.9f, 0.8f)),
		new Preset("Ding", new Layer("entity.experience_orb.pickup", 1.2f, 0.8f)),
		new Preset("Donner", new Layer("entity.lightning_bolt.thunder", 1.7f, 0.5f)),
		new Preset("Explosion", new Layer("entity.generic.explode", 1.9f, 0.5f)),
		new Preset("Knall", new Layer("entity.firework_rocket.blast", 1.4f, 0.8f)),
	};

	/** Vanilla-Sounds, die stumm geschaltet werden, wenn für das Ereignis ein eigener Sound gewählt ist. */
	private static final Set<String> MACE_IDS = Set.of("item.mace.smash_air", "item.mace.smash_ground", "item.mace.heavy_smash_ground");
	private static final Set<String> HIT_IDS = Set.of("entity.player.attack.strong", "entity.player.attack.weak",
		"entity.player.attack.crit", "entity.player.attack.knockback", "entity.player.attack.sweep", "entity.player.attack.nodamage");
	private static final Set<String> TOTEM_IDS = Set.of("item.totem.use");

	public static boolean busy;
	public static long muteBoltUntil;
	private static final java.util.Set<Object> SEEN =
		java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));

	/** Für Sounds ohne eigenen Auslöser (Explosion, Block setzen): beim Start des Vanilla-Sounds den eigenen abspielen. */
	public static void onGenericMuted(Object inst, Identifier id) {
		String p = id.getPath();
		String ev = p.equals("entity.generic.explode") ? "crystal" : (p.startsWith("block.") && p.endsWith(".place") ? "place" : null);
		if (ev == null || !SEEN.add(inst)) return;
		MinecraftClient.getInstance().execute(() -> playEvent(ev));
	}
	private static final java.util.Set<Object> MINE =
		java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));

	/** Gehört dieser Sound dem Mixer (darf nie stummgeschaltet werden)? */
	public static boolean isMine(Object o) {
		return MINE.contains(o);
	}

	public static Preset find(String name) {
		for (Preset p : PRESETS) if (p.name().equals(name)) return p;
		return PRESETS[0];
	}

	public static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod").resolve("sounds");
	}

	public static List<String> files() {
		List<String> out = new ArrayList<>();
		try {
			Files.createDirectories(dir());
			try (var st = Files.list(dir())) {
				st.forEach(p -> {
					String n = p.getFileName().toString().toLowerCase();
					if (n.endsWith(".mp3") || n.endsWith(".wav")) out.add(p.getFileName().toString());
				});
			}
		} catch (Exception ignored) {
		}
		out.sort(String::compareToIgnoreCase);
		return out;
	}

	/** Alle wählbaren Einträge: "" (Standard), Presets, eigene Dateien. */
	public static List<String> options() {
		List<String> o = new ArrayList<>();
		o.add("");
		for (Preset p : PRESETS) o.add("p:" + p.name());
		for (String f : files()) o.add("f:" + f);
		return o;
	}

	public static String label(String key) {
		if (key == null || key.isEmpty()) return "Standard";
		return key.startsWith("p:") ? key.substring(2) : "♪ " + key.substring(2);
	}

	public static int importFiles(List<Path> paths) {
		int n = 0;
		try {
			Files.createDirectories(dir());
			for (Path p : paths) {
				String name = p.getFileName().toString().toLowerCase();
				if (name.endsWith(".mp3") || name.endsWith(".wav")) {
					Files.copy(p, dir().resolve(p.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
					n++;
				}
			}
		} catch (Exception ignored) {
		}
		return n;
	}

	public static String selection(String event) {
		String k = Config.get().sounds.get(event);
		return k == null ? "" : k;
	}

	public static boolean custom(String event) {
		return !selection(event).isEmpty();
	}

	/** Spielt den eigenen Sound für ein Ereignis ab (nur wenn einer gewählt ist). Gibt true zurück, wenn etwas gespielt wurde. */
	public static boolean playEvent(String event) {
		if (!Config.on("sound")) return false;
		String k = selection(event);
		if (k.isEmpty()) return false;
		playKey(k);
		return true;
	}

	public static void playKey(String key) {
		if (key == null || key.isEmpty()) return;
		if (key.startsWith("p:")) {
			String n = key.substring(2);
			for (Preset p : PRESETS) if (p.name().equals(n)) playPreset(p);
		} else if (key.startsWith("f:")) {
			playFile(key.substring(2));
		}
	}

	public static void playPreset(Preset p) {
		for (Layer l : p.layers()) playVanilla(l.id(), l.pitch(), l.vol());
	}

	public static void playVanilla(String id, float pitch, float vol) {
		SoundEvent e = Registries.SOUND_EVENT.get(Identifier.ofVanilla(id));
		if (e == null) return;
		busy = true;
		try {
			PositionedSoundInstance inst = PositionedSoundInstance.ui(e, pitch, vol);
			MINE.add(inst);
			MinecraftClient.getInstance().getSoundManager().play(inst);
		} finally {
			busy = false;
		}
	}

	public static boolean mp3Available() {
		try {
			Class.forName("javazoom.jl.player.Player");
			return true;
		} catch (Throwable t) {
			return false;
		}
	}

	public static void playFile(String name) {
		Path p = dir().resolve(name);
		Thread t = new Thread(() -> {
			try (InputStream raw = Files.newInputStream(p); InputStream in = new BufferedInputStream(raw)) {
				if (name.toLowerCase().endsWith(".wav")) {
					javax.sound.sampled.AudioInputStream ais = javax.sound.sampled.AudioSystem.getAudioInputStream(in);
					javax.sound.sampled.Clip clip = javax.sound.sampled.AudioSystem.getClip();
					clip.open(ais);
					clip.start();
					Thread.sleep(clip.getMicrosecondLength() / 1000 + 200);
					clip.close();
				} else {
					new javazoom.jl.player.Player(in).play();
				}
			} catch (Throwable ignored) {
			}
		}, "henrys-sound");
		t.setDaemon(true);
		t.start();
	}

	/** Standard-Menüklick: weich und cremig. */
	public static void menuClick() {
		if (playEvent("click")) return;
		playPreset(find("Original Klick"));
	}

	/** Wird vom Mixin gefragt: soll dieser Vanilla-Sound stumm sein? */
	public static boolean muted(Identifier id) {
		if (id == null || busy) return false;
		String p = id.getPath();
		if (p.startsWith("entity.lightning_bolt.") && net.minecraft.util.Util.getMeasuringTimeMs() < muteBoltUntil) return true;
		if (!Config.on("sound")) return false;
		if (p.equals("entity.generic.explode")) return custom("crystal");
		if (p.startsWith("block.") && p.endsWith(".place")) return custom("place");
		if (MACE_IDS.contains(p)) return custom("mace");
		if (HIT_IDS.contains(p)) return custom("hit");
		if (TOTEM_IDS.contains(p)) return custom("totem");
		return false;
	}
}
