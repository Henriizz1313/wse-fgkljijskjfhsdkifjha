package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.sound.OggAudioStream;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Soundboard: viele Sounds in Gruppen, jeder auf eine eigene Taste legbar. Nur du hörst sie. */
public final class Soundboard {
	/** key: "s:" Synth, "p:" Sound Mixer, "v:" Minecraft-Sound, "f:" eigene Datei. */
	public record Snd(String key, String name) {}

	public record Board(String name, int color, List<Snd> sounds) {}

	/** Umschalt, Strg und Alt stehen in der Tastennummer ab diesem Bit. */
	private static final int MOD = 12;
	public static final String STOP = "!stop";
	/** Längere Dateien werden nach drei Minuten abgeschnitten. */
	private static final int MAX = Synth.RATE * 180;

	private static Board board(String name, int color, String... s) {
		List<Snd> l = new ArrayList<>();
		for (String x : s) {
			int i = x.indexOf('=');
			l.add(i < 0 ? new Snd("p:" + x, x) : new Snd(x.substring(i + 1), x.substring(0, i)));
		}
		return new Board(name, color, l);
	}

	public static final List<Board> BOARDS = List.of(
		board("Fail", 0xFF4F5E, "Fail-Posaune=s:womp", "Trauriges Wah-Wah", "Falsch-Buzzer=s:buzzer", "Absturz=s:fall", "Ba-dum-tss=s:rimshot", "Grillen=s:crickets", "Buh-Rufe=s:boo", "Enttäuschtes Ooh=s:aww", "Platten-Kratzer=s:scratch", "Metallrohr fällt=s:pipe",
			"Glas zerbricht=s:glass", "Reifen quietschen=s:tires", "Strom aus=s:powerdown", "Fehler=s:error", "Autsch=s:ouch", "Game Over", "Verweigert=s:denied"),
		board("Sieg", 0xFFC83D, "Siegeslied=s:victory", "Tada=s:tada", "Applaus=s:applause", "Jubel=s:cheer", "Tor!=s:goal", "Fanfare", "Kasse=s:cash", "Münzregen=s:coins", "Engelschor=s:choir", "Feuerwerk=s:firework", "Vuvuzela=s:vuvuzela", "Neuer Rekord=s:record",
			"Trommelwirbel", "Harfe", "Level geschafft", "Level aufgestiegen=v:entity.player.levelup", "Große Aufgabe geschafft=v:ui.toast.challenge_complete"),
		board("Kult", 0xFF7A2A, "Airhorn=s:airhorn", "Dreifach-Airhorn=s:airhorn3", "Tiefer Boom=s:boom", "Dun Dun Duuun=s:dundun", "Spannung=s:suspense", "Zensur-Piep=s:censor", "Nö=s:nope", "Zeichentrick-Bonk", "Boing", "Feder=s:spring", "Quietscheente", "Pups", "Hupe",
			"Flutsch", "Hochrutschen=s:slideup", "Runterrutschen=s:slidedown", "Peitsche=s:whip", "Klatsche=s:slap", "Kazoo=s:kazoo", "Kuckuck"),
		board("Stimmen", 0xFF5CC0, "Lachen=s:laugh", "Fieses Lachen=s:evil", "Kichern=s:giggle", "Publikum lacht=s:crowdlaugh", "Hä?=s:huh", "Wow=s:wow", "Yay=s:yay", "Schrei=s:scream", "Schnarchen=s:snore", "Rülpser=s:burp", "Niesen=s:sneeze", "Roboter=s:robot",
			"Dorfbewohner: Hm=v:entity.villager.ambient", "Dorfbewohner: Ja=v:entity.villager.yes", "Dorfbewohner: Nein=v:entity.villager.no", "Dorfbewohner feiert=v:entity.villager.celebrate", "Hexe lacht=v:entity.witch.celebrate", "Spieler rülpst=v:entity.player.burp"),
		board("Alarm", 0xFF2B3A, "Sirene=s:siren", "Martinshorn=s:police", "Polizei (USA)=s:yelp", "Wecker=s:clock", "Digital-Wecker=s:digital", "Rauchmelder=s:smoke", "Rückwärtsgang=s:reverse", "Nebelhorn=s:fog", "Roter Alarm=s:redalert", "Schulglocke=s:schoolbell",
			"Countdown=s:count", "Telefon=s:phone", "Boss-Warnung=s:bosswarn", "Alarm", "Raid-Horn=v:event.raid.horn", "Glocke läuten=v:block.bell.use"),
		board("Bass & Beat", 0x9B5CFF, "Bass Drop", "808-Bass", "Dubstep-Wobble=s:wobble", "Trap-Beat=s:trap", "Techno=s:techno", "Aufbau und Drop=s:riser", "Subwoofer=s:sub", "Trommel-Fill=s:fill", "Beatbox=s:beatbox", "Beat", "E-Gitarre=s:guitar", "Kuhglocke=s:cowbell", "Maracas=s:maraca",
			"Paukenschlag", "Gong", "Marimba"),
		board("Tiere", 0x5CE65A, "Katze=v:entity.cat.ambient", "Katze schnurrt=v:entity.cat.purr", "Katze faucht=v:entity.cat.hiss", "Kuh=v:entity.cow.ambient", "Schwein=v:entity.pig.ambient", "Huhn=v:entity.chicken.ambient", "Schaf=v:entity.sheep.ambient", "Ziege=v:entity.goat.ambient",
			"Schrei-Ziege=v:entity.goat.screaming.ambient", "Pferd=v:entity.horse.ambient", "Esel=v:entity.donkey.ambient", "Wolf=v:entity.wolf.ambient", "Wolfsheulen=s:wolf", "Fuchs schreit=v:entity.fox.screech", "Frosch=v:entity.frog.ambient", "Papagei=v:entity.parrot.ambient",
			"Eisbär=v:entity.polar_bear.warning", "Panda niest=v:entity.panda.sneeze", "Biene=v:entity.bee.loop_aggressive", "Delfin=v:entity.dolphin.ambient", "Kamel=v:entity.camel.ambient", "Fledermaus=v:entity.bat.ambient", "Vögel=s:birds", "Eule=s:owl"),
		board("Monster", 0x3FA34A, "Creeper zischt=v:entity.creeper.primed", "Ghast schreit=v:entity.ghast.scream", "Ghast=v:entity.ghast.ambient", "Enderman schreit=v:entity.enderman.scream", "Enderman=v:entity.enderman.ambient", "Enderdrache=v:entity.ender_dragon.growl", "Wither erscheint=v:entity.wither.spawn",
			"Warden brüllt=v:entity.warden.roar", "Warden-Schallwelle=v:entity.warden.sonic_boom", "Warden-Herz=v:entity.warden.heartbeat", "Zombie=v:entity.zombie.ambient", "Skelett=v:entity.skeleton.ambient", "Spinne=v:entity.spider.ambient", "Hexe=v:entity.witch.ambient", "Phantom=v:entity.phantom.ambient",
			"Lohe=v:entity.blaze.ambient", "Piglin neidisch=v:entity.piglin.jealous", "Verwüster=v:entity.ravager.roar", "Großer Wächter=v:entity.elder_guardian.curse"),
		board("Minecraft", 0x8A6A4A, "Explosion=v:entity.generic.explode", "Donner=v:entity.lightning_bolt.thunder", "Totem=v:item.totem.use", "Amboss fällt=v:block.anvil.land", "Portal=v:block.portal.travel", "Truhe=v:block.chest.open", "Endertruhe=v:block.ender_chest.open", "Glas=v:block.glass.break",
			"Enderperle=v:entity.ender_pearl.throw", "Dreizack-Donner=v:item.trident.thunder", "Mace-Treffer=v:item.mace.smash_ground_heavy", "Schild kaputt=v:item.shield.break", "Leuchtfeuer=v:block.beacon.activate", "Verzaubern=v:block.enchantment_table.use", "XP=v:entity.experience_orb.pickup",
			"Essen=v:entity.generic.eat", "Endportal=v:block.end_portal.spawn", "Ziegenhorn 1=v:item.goat_horn.sound.0", "Ziegenhorn 2=v:item.goat_horn.sound.2", "Ziegenhorn 3=v:item.goat_horn.sound.4", "Ziegenhorn 4=v:item.goat_horn.sound.6"),
		board("Gaming", 0x3DB7FF, "Extra-Leben=s:life", "Münze", "Power-Up", "Headshot", "Triple Kill", "Combo", "K.O.", "Auswahl=s:select", "Pause=s:pause", "Geheimnis gefunden=s:secret", "Wiederbelebt=s:respawn", "Nachladen=s:reload", "Bonus", "Sprung", "8-Bit-Treffer", "Pixel-Explosion", "Laser", "Plasmagewehr"),
		board("Grusel", 0x6A4AA8, "Herzschlag=s:heart", "Tür knarrt=s:creak", "Schock-Geigen=s:stab", "Flüstern=s:whisper", "Ketten=s:chains", "Schritte=s:steps", "Orgel=s:organ", "Geisterhauch", "Spieluhr", "Höhlen-Geräusch=v:ambient.cave", "Seelensand-Tal=v:ambient.soul_sand_valley.mood"),
		board("Natur", 0x2EE6C8, "Regen=s:rain", "Wind=s:wind", "Meer=s:waves", "Lagerfeuer=s:fireplace", "Tropfen=s:drip", "Donnerschlag", "Erdbeben", "Eisbruch", "Blitzzauber", "Meteor"),
		board("Technik", 0x9AA8C0, "UFO=s:ufo", "Modem=s:modem", "Kamera=s:camera", "Benachrichtigung=s:notify", "Nachricht=s:msg", "Computer startet=s:boot", "Drucker=s:printer", "Motor=s:engine", "Rakete=s:rocket", "Hubschrauber=s:heli", "Teleport=s:teleport", "Scanner=s:scan", "Schreibmaschine", "Uhrticken", "Schalter")
	);

	private static final Map<String, String> NAMES = new HashMap<>();
	private static final Map<String, String> FILES = new ConcurrentHashMap<>();
	private static final List<SoundInstance> PLAYING = new ArrayList<>(), TWITCH = new ArrayList<>();
	/** Zuletzt gespielt, für die Anzeige im Menü. */
	public static String last = "";
	public static long lastMs;

	static {
		for (Board b : BOARDS) for (Snd s : b.sounds()) NAMES.put(s.key(), s.name());
	}

	private Soundboard() {
	}

	public static int count() {
		return NAMES.size();
	}

	public static String name(String key) {
		if (key.equals(STOP)) return "Alles stoppen";
		return NAMES.getOrDefault(key, key.startsWith("f:") ? key.substring(2).replaceAll("\\.[^.]+$", "") : key.substring(2));
	}

	/** Kennung im Synth für die Klangkurve, "" wenn es keine gibt (Minecraft-Sounds). */
	public static String synth(String key) {
		if (key.startsWith("s:")) return "sb_" + key.substring(2);
		if (key.startsWith("f:")) return file(key.substring(2));
		SoundMixer.Preset p = key.startsWith("p:") ? SoundMixer.find(key.substring(2)) : null;
		return p == null || p.synth() == null ? "" : p.synth();
	}

	// ------------------------------------------------------------ Abspielen

	/** Regler gehen bis hier (300 %). */
	public static final float LOUD = 3f;
	/** Verstärkung über 100 %; Minecraft selbst kappt dort. */
	private static final Map<Object, Float> BOOST = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

	/** 1 = normale Lautstärke, mehr = verstärkt. */
	public static float volume(String key) {
		return Math.max(0, Math.min(LOUD * LOUD, Config.get().sbVolume * Config.get().sbVol.getOrDefault(key, 1f)));
	}

	/** Verstärkung für einen laufenden Sound, 1 für alles, was nicht vom Soundboard kommt. */
	public static float boost(SoundInstance i) {
		return BOOST.isEmpty() ? 1f : BOOST.getOrDefault(i, 1f);
	}

	public static float pitch(String key) {
		return Math.max(0.5f, Math.min(2f, Config.get().sbPitch.getOrDefault(key, 1f)));
	}

	public static void play(String key) {
		if (Config.get().sbSolo) stop(PLAYING);
		last = key;
		lastMs = Util.getMeasuringTimeMs();
		start(key, volume(key), PLAYING);
	}

	/** Sound von einem Zuschauer: eigene Lautstärke, stoppt nur den vorigen Twitch-Sound. */
	public static void twitch(String key, float loud) {
		stop(TWITCH);
		start(key, loud, TWITCH);
	}

	private static void start(String key, float loud, List<SoundInstance> list) {
		var sm = MinecraftClient.getInstance().getSoundManager();
		list.removeIf(i -> !sm.isPlaying(i));
		float vol = Math.min(1f, loud), pitch = pitch(key);
		if (vol < 0.005f) return;
		SoundInstance inst;
		if (key.startsWith("v:")) {
			Identifier id = Identifier.tryParse(key.substring(2));
			if (id == null || !Registries.SOUND_EVENT.containsId(id)) return;
			inst = PositionedSoundInstance.ui(Registries.SOUND_EVENT.get(id), pitch, vol);
		} else {
			String s = synth(key);
			if (s.isEmpty()) return;
			inst = new SynthSound(s, vol, pitch);
		}
		if (loud > 1f) BOOST.put(inst, loud);
		SoundMixer.play(inst);
		list.add(inst);
	}

	private static void stop(List<SoundInstance> list) {
		var sm = MinecraftClient.getInstance().getSoundManager();
		for (SoundInstance i : list) sm.stop(i);
		list.clear();
	}

	public static void stop() {
		stop(PLAYING);
		stop(TWITCH);
		last = "";
	}

	// ------------------------------------------------------------ Tasten

	private static int mods(int glfw) {
		return ((glfw & GLFW.GLFW_MOD_SHIFT) != 0 ? 1 : 0) | ((glfw & GLFW.GLFW_MOD_CONTROL) != 0 ? 2 : 0) | ((glfw & GLFW.GLFW_MOD_ALT) != 0 ? 4 : 0);
	}

	private static boolean modifier(int code) {
		return code >= GLFW.GLFW_KEY_LEFT_SHIFT && code <= GLFW.GLFW_KEY_RIGHT_SUPER;
	}

	/** Taste mit gehaltenen Zusatztasten als eine Zahl; -1 = geht nicht allein. */
	public static int combo(int code, int glfwMods) {
		if (code <= 0 || modifier(code) || code == GLFW.GLFW_KEY_ESCAPE || code == CreamyKeys.MOUSE || code == CreamyKeys.MOUSE + 1) return -1;
		return code | mods(glfwMods) << MOD;
	}

	public static String label(int combo) {
		int code = combo & (1 << MOD) - 1, m = combo >> MOD;
		String n;
		if (code >= CreamyKeys.MOUSE) n = "Maus " + (code - CreamyKeys.MOUSE + 1);
		else {
			CreamyKeys.Key k = CreamyKeys.key(code);
			n = net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
			if (k != null && code >= 320 && code <= 335) n = "Num " + k.label();
			else if (n.length() == 1) n = n.toUpperCase(Locale.ROOT);
		}
		return ((m & 2) != 0 ? "Strg+" : "") + ((m & 1) != 0 ? "Umschalt+" : "") + ((m & 4) != 0 ? "Alt+" : "") + n;
	}

	public static void bind(String key, int combo) {
		Map<String, Integer> k = Config.get().sbKeys;
		// eine Taste spielt immer nur einen Sound
		k.values().removeIf(v -> v == combo);
		k.put(key, combo);
		Config.save();
	}

	/** Name der Minecraft-Funktion, die schon auf dieser Taste liegt, sonst "". */
	public static String clash(int combo) {
		int code = combo & (1 << MOD) - 1;
		if (combo >> MOD != 0) return "";
		for (var b : MinecraftClient.getInstance().options.allKeys) {
			boolean same = code >= CreamyKeys.MOUSE ? b.matchesMouse(new net.minecraft.client.gui.Click(0, 0, new net.minecraft.client.input.MouseInput(code - CreamyKeys.MOUSE, 0))) : b.matchesKey(new net.minecraft.client.input.KeyInput(code, 0, 0));
			if (same) return net.minecraft.text.Text.translatable(b.getId()).getString();
		}
		return "";
	}

	/** Echter Tastendruck aus dem Spiel. */
	public static void event(int code, int action, int glfwMods) {
		if (action != GLFW.GLFW_PRESS || Config.get().sbKeys.isEmpty() || !Config.on("board")) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		Screen sc = mc.currentScreen;
		if (sc != null && (!Config.get().sbMenus || sc instanceof ChatScreen || sc instanceof net.henrysmod.gui.BaseScreen || sc.getFocused() instanceof TextFieldWidget)) return;
		if (sc == null && GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_F3) == GLFW.GLFW_PRESS) return;
		int m = mods(glfwMods);
		String hit = null;
		for (Map.Entry<String, Integer> e : Config.get().sbKeys.entrySet()) {
			if (e.getValue() == (code | m << MOD)) {
				hit = e.getKey();
				break;
			}
			// ohne Zusatztaste belegt: geht auch beim Schleichen oder Sprinten
			if (e.getValue() == code) hit = e.getKey();
		}
		if (hit == null) return;
		if (hit.equals(STOP)) stop();
		else play(hit);
	}

	// ------------------------------------------------------------ Eigene Dateien

	static boolean audio(String n) {
		n = n.toLowerCase(Locale.ROOT);
		return n.endsWith(".mp3") || n.endsWith(".wav") || n.endsWith(".ogg");
	}

	public static List<Snd> files() {
		List<Snd> out = new ArrayList<>();
		try (var st = Files.list(SoundMixer.dir())) {
			st.map(p -> p.getFileName().toString()).filter(Soundboard::audio).sorted(String::compareToIgnoreCase).forEach(n -> out.add(new Snd("f:" + n, name("f:" + n))));
		} catch (Exception ignored) {
		}
		return out;
	}

	public static int importFiles(List<Path> paths) {
		int n = 0;
		for (Path p : paths) try {
			if (!audio(p.getFileName().toString())) continue;
			Files.createDirectories(SoundMixer.dir());
			Files.copy(p, SoundMixer.dir().resolve(p.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
			n++;
		} catch (Exception ignored) {
		}
		return n;
	}

	/** Kennung einer Datei; ändert sich, wenn die Datei ersetzt wird. */
	private static String file(String name) {
		long t = 0;
		try {
			t = Files.getLastModifiedTime(SoundMixer.dir().resolve(name)).toMillis();
		} catch (Exception ignored) {
		}
		String id = "file_" + Integer.toHexString(name.hashCode()) + "_" + Long.toHexString(t);
		FILES.put(id, name);
		return id;
	}

	/** mp3, wav oder ogg in eine Spur mit 44100 Werten pro Sekunde umrechnen. */
	static short[] decode(String id) {
		String name = FILES.get(id);
		if (name == null) return new short[2205];
		try {
			return read(SoundMixer.dir().resolve(name));
		} catch (Throwable e) {
			org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Sound {} lässt sich nicht lesen", name, e);
			return new short[2205];
		}
	}

	static short[] read(Path p) throws Exception {
		String low = p.getFileName().toString().toLowerCase(Locale.ROOT);
		try (InputStream in = new BufferedInputStream(Files.newInputStream(p))) {
			return low.endsWith(".mp3") ? mp3(in) : low.endsWith(".ogg") ? ogg(in) : wav(in);
		}
	}

	/** Sammelt Werte in beliebiger Abtastrate und Kanalzahl. */
	private static final class Mono {
		float[] v = new float[1 << 16];
		int n, ch;
		float sum;

		void add(float x, int channels) {
			sum += x;
			if (++ch < channels) return;
			if (n == v.length) v = java.util.Arrays.copyOf(v, n * 2);
			v[n++] = sum / channels;
			sum = 0;
			ch = 0;
		}

		short[] done(float rate) {
			int len = (int) Math.min(MAX, (long) (n * (double) Synth.RATE / rate));
			short[] o = new short[Math.max(1, len)];
			double step = rate / Synth.RATE;
			for (int i = 0; i < len; i++) {
				double p = i * step;
				int a = Math.min(n - 1, (int) p), b = Math.min(n - 1, a + 1);
				o[i] = (short) (Math.max(-1, Math.min(1, v[a] + (v[b] - v[a]) * (p - a))) * 32000);
			}
			return o;
		}
	}

	private static short[] mp3(InputStream in) throws Exception {
		var bs = new javazoom.jl.decoder.Bitstream(in);
		var dec = new javazoom.jl.decoder.Decoder();
		Mono m = new Mono();
		int rate = Synth.RATE;
		for (javazoom.jl.decoder.Header h; m.n < MAX * 1.1 && (h = bs.readFrame()) != null; bs.closeFrame()) {
			var out = (javazoom.jl.decoder.SampleBuffer) dec.decodeFrame(h, bs);
			rate = out.getSampleFrequency();
			short[] b = out.getBuffer();
			for (int i = 0; i < out.getBufferLength(); i++) m.add(b[i] / 32768f, out.getChannelCount());
		}
		return m.done(rate);
	}

	private static short[] ogg(InputStream in) throws Exception {
		Mono m = new Mono();
		try (OggAudioStream s = new OggAudioStream(in)) {
			int ch = s.getFormat().getChannels();
			while (m.n < MAX * 1.1 && s.read((float x) -> m.add(x, ch))) ;
			return m.done(s.getFormat().getSampleRate());
		}
	}

	private static short[] wav(InputStream in) throws Exception {
		try (var raw = javax.sound.sampled.AudioSystem.getAudioInputStream(in)) {
			var f = raw.getFormat();
			var want = new javax.sound.sampled.AudioFormat(javax.sound.sampled.AudioFormat.Encoding.PCM_SIGNED, f.getSampleRate(), 16, f.getChannels(), f.getChannels() * 2, f.getSampleRate(), false);
			try (var s = javax.sound.sampled.AudioSystem.getAudioInputStream(want, raw)) {
				Mono m = new Mono();
				byte[] b = new byte[1 << 14];
				for (int n; m.n < MAX * 1.1 && (n = s.readNBytes(b, 0, b.length)) > 1; ) for (int i = 0; i + 1 < n; i += 2) m.add((short) (b[i] & 255 | b[i + 1] << 8) / 32768f, f.getChannels());
				return m.done(f.getSampleRate());
			}
		}
	}
}
