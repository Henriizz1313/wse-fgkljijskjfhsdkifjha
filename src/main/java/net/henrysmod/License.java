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
 * Ein gültiger Key wird in der Config gespeichert und muss nicht erneut eingegeben werden.
 */
public final class License {
	private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEAgggJfR2GnSPcBH8ZpWHdkzJ0ShqIXU/cnpNu01eT85g=";
	private static String cacheFor;
	private static boolean cacheOk;

	private License() {
	}

	public static String accountName() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc == null || mc.getSession() == null ? "" : mc.getSession().getUsername();
	}

	/** Ist die Mod für den aktuellen Account aktiviert? */
	public static boolean ok() {
		String key = Config.get().licenseKey;
		String name = accountName();
		String k = name + "|" + key;
		if (!k.equals(cacheFor)) {
			cacheFor = k;
			cacheOk = verify(name, key);
		}
		return cacheOk;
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
		if (!verify(accountName(), key)) return false;
		Config.get().licenseKey = key.trim();
		Config.save();
		cacheFor = null;
		return true;
	}
}
