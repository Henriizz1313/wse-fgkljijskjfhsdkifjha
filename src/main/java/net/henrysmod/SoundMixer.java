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

/** Ersetzt/ergänzt Spielsounds: berechnete Sounds aus {@link Synth} oder eigene Dateien (mp3/wav) des Spielers. */
public final class SoundMixer {
	public static final String[] EVENTS = {"mace", "hit", "totem", "kill", "click", "mcclick", "crystal", "place"};
	public static final String[] EVENT_NAMES = {"Mace-Hit", "Normaler Schlag", "Totem Pop", "Kill", "Klick im Mod-Menü", "Minecraft-Klick", "Explosion (Crystal)", "Block platzieren"};

	/** synth = Kennung in {@link Synth} (null = Mischung aus Minecraft-Sounds), cat = Index in CATS. */
	public record Preset(String name, String synth, int cat) {}

	public static final String[] CATS = {"Wucht", "Klingen", "Magie", "Gaming", "Klicks", "Musik", "Lustig"};
	private static final String ORIGINAL = "Original Klick";
	public static final Preset[] PRESETS = {
		new Preset("Bass Drop", "bassdrop", 0), new Preset("Faustschlag", "punch", 0), new Preset("Erdbeben", "quake", 0),
		new Preset("Kanone", "cannon", 0), new Preset("Donnerschlag", "thunder", 0), new Preset("K.O.", "ko", 0),
		new Preset("Katana", "katana", 1), new Preset("Schwertklirren", "clash", 1), new Preset("Amboss", "anvil", 1), new Preset("Dolch", "dagger", 1),
		new Preset("Kristall", "crystal", 2), new Preset("Glocke", "bell", 2), new Preset("Zauber", "magic", 2),
		new Preset("Portal", "portal", 2), new Preset("Eisbruch", "ice", 2), new Preset("Engel", "angel", 2),
		new Preset("Headshot", "headshot", 3), new Preset("Münze", "coin", 3), new Preset("Power-Up", "powerup", 3),
		new Preset("Laser", "laser", 3), new Preset("8-Bit-Treffer", "bithit", 3), new Preset("Combo", "combo", 3),
		new Preset(ORIGINAL, null, 4), new Preset("Soft-Klick", "softclick", 4), new Preset("Tastatur", "key", 4),
		new Preset("Blubb", "bubble", 4), new Preset("Holz", "wood", 4), new Preset("Glas-Tick", "glasstick", 4),
		new Preset("Meteor", "meteor", 0),
		new Preset("Schockwelle", "shock", 0),
		new Preset("Hammer", "hammer", 0),
		new Preset("Rammbock", "ram", 0),
		new Preset("Steinschlag", "rocks", 0),
		new Preset("Paukenschlag", "timpani", 0),
		new Preset("Klinge ziehen", "draw", 1),
		new Preset("Säbel", "sabre", 1),
		new Preset("Doppelhieb", "double", 1),
		new Preset("Axthieb", "axe", 1),
		new Preset("Pfeiltreffer", "arrow", 1),
		new Preset("Sense", "scythe", 1),
		new Preset("Schildblock", "block", 1),
		new Preset("Feenstaub", "fairy", 2),
		new Preset("Feuerball", "fireball", 2),
		new Preset("Blitzzauber", "zap", 2),
		new Preset("Heilung", "heal", 2),
		new Preset("Geisterhauch", "ghost", 2),
		new Preset("Zeitstopp", "timestop", 2),
		new Preset("Sternenregen", "stars", 2),
		new Preset("Level geschafft", "level", 3),
		new Preset("Game Over", "gameover", 3),
		new Preset("Sprung", "jump", 3),
		new Preset("Pixel-Explosion", "pixelboom", 3),
		new Preset("Triple Kill", "triple", 3),
		new Preset("Bonus", "bonus", 3),
		new Preset("Alarm", "alarm", 3),
		new Preset("Plasmagewehr", "plasma", 3),
		new Preset("Wassertropfen", "drop", 4),
		new Preset("Schalter", "switch", 4),
		new Preset("Schreibmaschine", "typewriter", 4),
		new Preset("Kugelschreiber", "pen", 4),
		new Preset("Plopp", "pop", 4),
		new Preset("Murmel", "marble", 4),
		new Preset("Uhrticken", "tick", 4),
		new Preset("Spielkarte", "card", 4),
		new Preset("Harfe", "harp", 5),
		new Preset("Klavier", "piano", 5),
		new Preset("Spieluhr", "musicbox", 5),
		new Preset("Marimba", "marimba", 5),
		new Preset("808-Bass", "bass808", 5),
		new Preset("Beat", "beat", 5),
		new Preset("Gong", "gong", 5),
		new Preset("Trommelwirbel", "roll", 5),
		new Preset("Fanfare", "fanfare", 5),
		new Preset("Schlittenglocken", "sleigh", 5),
		new Preset("Boing", "boing", 6),
		new Preset("Quietscheente", "duck", 6),
		new Preset("Hupe", "horn", 6),
		new Preset("Pups", "fart", 6),
		new Preset("Trauriges Wah-Wah", "sad", 6),
		new Preset("Kuckuck", "cuckoo", 6),
		new Preset("Flutsch", "slip", 6),
		new Preset("Zeichentrick-Bonk", "bonk", 6),
	};

	/** Auswahl aus älteren Versionen auf die neuen Sounds umstellen. */
	public static String renamed(String key) {
		if (key == null || !key.startsWith("p:")) return key;
		return "p:" + switch (key.substring(2)) {
			case "Clean Hit" -> "Headshot";
			case "Cremiger Klick" -> "Soft-Klick";
			case "Metallrohr" -> "Amboss";
			case "Bonk" -> "Faustschlag";
			case "Glas" -> "Kristall";
			case "Pling" -> "Glas-Tick";
			case "Ding" -> "Münze";
			case "Donner" -> "Donnerschlag";
			case "Explosion" -> "Kanone";
			case "Knall" -> "Bass Drop";
			default -> key.substring(2);
		};
	}

	/** Vanilla-Sounds, die stumm geschaltet werden, wenn für das Ereignis ein eigener Sound gewählt ist. */
	private static final Set<String> MACE_IDS = Set.of("item.mace.smash_air", "item.mace.smash_ground", "item.mace.smash_ground_heavy");
	private static final Set<String> HIT_IDS = Set.of("entity.player.attack.strong", "entity.player.attack.weak",
		"entity.player.attack.crit", "entity.player.attack.knockback", "entity.player.attack.sweep", "entity.player.attack.nodamage");
	private static final Set<String> TOTEM_IDS = Set.of("item.totem.use");

	/** Der Sound, den Minecraft nur bei einem echten Mace-Schlag spielt. */
	public static boolean smash(Identifier id) {
		return MACE_IDS.contains(id.getPath());
	}

	public static boolean busy;
	private static final java.util.Set<Object> SEEN =
		java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));

	/** Für Sounds ohne eigenen Auslöser (Explosion, Block setzen): beim Start des Vanilla-Sounds den eigenen abspielen. */
	public static void onGenericMuted(Object inst, Identifier id) {
		String p = id.getPath();
		String ev = p.equals("ui.button.click") ? "mcclick" : p.equals("entity.generic.explode") ? "crystal" : (p.startsWith("block.") && p.endsWith(".place") ? "place" : null);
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
		return null;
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
		playKey(k, volume(event), pitch(event));
		return true;
	}

	public static float volume(String event) {
		return Math.max(0f, Math.min(1f, Config.get().soundVol.getOrDefault(event, event.equals("mcclick") && !custom(event) ? 1f : 0.8f)));
	}

	public static float pitch(String event) {
		return Math.max(0.5f, Math.min(2f, Config.get().soundPitch.getOrDefault(event, 1f)));
	}

	public static void playKey(String key, float vol, float pitch) {
		if (key == null || key.isEmpty()) return;
		if (key.startsWith("p:")) {
			Preset p = find(key.substring(2));
			if (p != null) playPreset(p, vol, pitch);
		} else if (key.startsWith("f:")) playFile(key.substring(2), vol);
	}

	public static void playPreset(Preset p, float vol, float pitch) {
		if (p.synth() != null) play(new SynthSound(p.synth(), vol, pitch));
		else {
			playVanilla("ui.button.click", Math.min(2f, 1.6f * pitch), 0.7f * vol / 0.8f);
			playVanilla("block.amethyst_block.chime", Math.min(2f, 1.9f * pitch), 0.45f * vol / 0.8f);
		}
	}

	public static void playVanilla(String id, float pitch, float vol) {
		SoundEvent e = Registries.SOUND_EVENT.get(Identifier.ofVanilla(id));
		if (e == null) return;
		play(PositionedSoundInstance.ui(e, pitch, vol));
	}

	static void play(net.minecraft.client.sound.SoundInstance inst) {
		busy = true;
		try {
			MINE.add(inst);
			MinecraftClient.getInstance().getSoundManager().play(inst);
		} finally {
			busy = false;
		}
	}

	public static void playFile(String name, float vol) {
		Path p = dir().resolve(name);
		Thread t = new Thread(() -> {
			try (InputStream raw = Files.newInputStream(p); InputStream in = new BufferedInputStream(raw)) {
				if (name.toLowerCase().endsWith(".wav")) {
					javax.sound.sampled.AudioInputStream ais = javax.sound.sampled.AudioSystem.getAudioInputStream(in);
					javax.sound.sampled.Clip clip = javax.sound.sampled.AudioSystem.getClip();
					clip.open(ais);
					if (clip.isControlSupported(javax.sound.sampled.FloatControl.Type.MASTER_GAIN)) {
						var gain = (javax.sound.sampled.FloatControl) clip.getControl(javax.sound.sampled.FloatControl.Type.MASTER_GAIN);
						gain.setValue(Math.max(gain.getMinimum(), (float) (20 * Math.log10(Math.max(0.001, vol)))));
					}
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
		playPreset(find(ORIGINAL), 0.8f, 1f);
	}

	/** Normaler Minecraft-Klick (Knöpfe, Optionen), bei dem nur Lautstärke und Tonhöhe eingestellt sind. */
	public static boolean plainClick(Identifier id) {
		return id != null && !busy && id.getPath().equals("ui.button.click") && Config.on("sound") && !custom("mcclick");
	}

	/** Wird vom Mixin gefragt: soll dieser Vanilla-Sound stumm sein? */
	public static boolean muted(Identifier id) {
		if (id == null || busy) return false;
		String p = id.getPath();
		if (!Config.on("sound")) return false;
		if (p.equals("ui.button.click")) return custom("mcclick");
		if (p.equals("entity.generic.explode")) return custom("crystal");
		if (p.startsWith("block.") && p.endsWith(".place")) return custom("place");
		if (MACE_IDS.contains(p)) return custom("mace");
		if (HIT_IDS.contains(p)) return custom("hit");
		if (TOTEM_IDS.contains(p)) return custom("totem");
		return false;
	}
}
