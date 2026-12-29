package net.henrysmod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/** Eine angebotene Version (update.json im Repo). Gültig nur mit Unterschrift; der Schlüssel dazu liegt nicht im Repo. */
record UpdateInfo(String version, long size, String sha256, String url) {
	private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEAHDae+g3G8IF7drJ8AINovurdniHDLsdCgPw14e5ii+Y=";
	private static final String FROM = "https://github.com/Henriizz1313/wse-fgkljijskjfhsdkifjha/releases/download/";
	private static final long MAX = 600L << 20;

	/** Wirft einen Fehler, wenn irgendetwas nicht stimmt. */
	static UpdateInfo read(String json) throws Exception {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		UpdateInfo u = new UpdateInfo(o.get("version").getAsString(), o.get("size").getAsLong(), o.get("sha256").getAsString(), o.get("url").getAsString());
		Signature s = Signature.getInstance("Ed25519");
		s.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY))));
		s.update(("henriizz-mod-update\n" + u.version + "\n" + u.size + "\n" + u.sha256 + "\n" + u.url).getBytes(StandardCharsets.UTF_8));
		if (!s.verify(Base64.getDecoder().decode(o.get("sig").getAsString()))) throw new SecurityException("Unterschrift stimmt nicht");
		if (!u.version.matches("\\d{1,5}(\\.\\d{1,5}){2}") || !u.sha256.matches("[0-9a-f]{64}") || u.size <= 0 || u.size > MAX || !u.url.startsWith(FROM)) throw new IllegalArgumentException("Angaben ungültig");
		return u;
	}

	/** Ist diese Version neuer als die laufende? */
	boolean newerThan(String own) {
		String[] a = version.split("\\."), b = own.split("\\.");
		if (!own.matches("\\d{1,5}(\\.\\d{1,5}){2}")) return false;
		for (int i = 0; i < 3; i++) {
			int d = Integer.parseInt(a[i]) - Integer.parseInt(b[i]);
			if (d != 0) return d > 0;
		}
		return false;
	}
}
