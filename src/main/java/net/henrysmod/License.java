package net.henrysmod;

import net.minecraft.client.MinecraftClient;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Aktivierung: Ein Key gilt nur für den Minecraft-Namen, für den er erzeugt wurde (tools/KeyGen.java).
 * Hier steckt nur der öffentliche Schlüssel: damit lassen sich Keys prüfen, aber keine neuen erzeugen.
 * Ein gültiger Key wird pro Account gespeichert und muss nicht erneut eingegeben werden.
 */
public final class License {
	private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEAgggJfR2GnSPcBH8ZpWHdkzJ0ShqIXU/cnpNu01eT85g=";
	private static volatile String cacheFor;
	private static boolean cacheOk;

	private License() {
	}

	public static String accountName() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc == null || mc.getSession() == null ? "" : mc.getSession().getUsername();
	}

	/** Ist die Mod für den aktuellen Account aktiviert? */
	public static boolean ok() {
		String name = accountName();
		String key = keyFor(name);
		String k = name + "|" + key + "|" + Blocked.stand(); // neue Sperrliste: neu prüfen
		if (!k.equals(cacheFor)) {
			boolean real = verify(name, key);
			if (real) remember(name, key);
			cacheOk = real && !Blocked.has(name, key);
			cacheFor = k;
		}
		return cacheOk;
	}

	/** Ist das der Account vom Besitzer der Mod, mit gültigem Key? */
	public static boolean owner() {
		return accountName().equalsIgnoreCase("Henriizz") && ok();
	}

	public static boolean blocked(String key) {
		return Blocked.has(accountName(), key);
	}

	/** Wurde der gespeicherte Key von diesem Account deaktiviert? */
	public static boolean blocked() {
		return Blocked.has(accountName(), keyFor(accountName()));
	}

	// ---- Key-Speicher: eine eigene Datei, ein Key pro Account ----
	private static final com.google.gson.Gson GSON = new com.google.gson.GsonBuilder().setPrettyPrinting().create();
	private static java.util.Map<String, String> keys;

	private static java.nio.file.Path file() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("henrysmod-keys.json");
	}

	private static String id(String name) {
		return name.trim().toLowerCase(java.util.Locale.ROOT);
	}

	private static java.util.Map<String, String> read() {
		java.util.Map<String, String> out = new java.util.TreeMap<>();
		try {
			if (java.nio.file.Files.exists(file())) {
				java.util.Map<?, ?> m = GSON.fromJson(java.nio.file.Files.readString(file()), java.util.Map.class);
				if (m != null) m.forEach((k, v) -> out.put(String.valueOf(k), String.valueOf(v)));
			}
		} catch (Exception ignored) {
		}
		return out;
	}

	/** Wurde in diesem Launcher noch nie ein Key eingegeben? */
	public static boolean fresh() {
		return read().isEmpty() && Config.get().licenseKey.isEmpty();
	}

	/** Gespeicherter Key für einen Account (jeder Account behält seinen eigenen Key). */
	public static String keyFor(String name) {
		if (keys == null) keys = read();
		String k = keys.get(id(name));
		return k != null ? k : Config.get().licenseKey;
	}

	/** Key merken. Die Datei wird vorher neu gelesen, damit zwei gleichzeitig laufende Spiele sich nichts überschreiben. */
	private static void remember(String name, String key) {
		if (keys != null && key.equals(keys.get(id(name)))) return;
		java.util.Map<String, String> all = read();
		all.put(id(name), key);
		keys = all;
		try {
			java.nio.file.Files.createDirectories(file().getParent());
			java.nio.file.Files.writeString(file(), GSON.toJson(all));
		} catch (Exception ignored) {
		}
	}

	public static boolean verify(String name, String key) {
		try {
			if (name == null || name.isEmpty() || key == null) return false;
			key = key.trim();
			if (!key.startsWith("HZ-")) return false;
			byte[] all = Base64.getUrlDecoder().decode(key.substring(3));
			if (all.length != 68) return false;
			byte[] serial = new byte[4], sig = new byte[64];
			System.arraycopy(all, 0, serial, 0, 4);
			System.arraycopy(all, 4, sig, 0, 64);
			String msg = "HZ1:" + name.trim().toLowerCase() + ":" + Base64.getUrlEncoder().withoutPadding().encodeToString(serial);
			PublicKey pk = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY)));
			Signature s = Signature.getInstance("Ed25519");
			s.initVerify(pk);
			s.update(msg.getBytes(StandardCharsets.UTF_8));
			return s.verify(sig);
		} catch (Throwable t) {
			return false;
		}
	}

	/** Key prüfen und bei Erfolg dauerhaft speichern. */
	public static boolean activate(String key) {
		if (!verify(accountName(), key) || Blocked.has(accountName(), key)) return false;
		remember(accountName(), key.trim());
		cacheFor = null;
		return true;
	}
}
