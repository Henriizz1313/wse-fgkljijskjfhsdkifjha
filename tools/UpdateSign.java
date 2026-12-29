import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.*;

/**
 * Unterschreibt ein Update, damit die Mod es annimmt.
 * java tools/UpdateSign.java key                      legt keys/update.key an (nur einmal, nie ins Repo!)
 * java tools/UpdateSign.java sign Version Datei URL   schreibt update.json
 */
public class UpdateSign {
	public static void main(String[] a) throws Exception {
		Path key = Path.of("keys", "update.key");
		if (a[0].equals("key")) {
			if (Files.exists(key)) throw new IllegalStateException("keys/update.key gibt es schon");
			KeyPair p = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
			Files.writeString(key, Base64.getEncoder().encodeToString(p.getPrivate().getEncoded()));
			System.out.println(Base64.getEncoder().encodeToString(p.getPublic().getEncoded()));
			return;
		}
		String version = a[1], url = a[3];
		MessageDigest md = MessageDigest.getInstance("SHA-256");
		try (var in = Files.newInputStream(Path.of(a[2]))) {
			byte[] b = new byte[1 << 16];
			for (int n; (n = in.read(b)) > 0; ) md.update(b, 0, n);
		}
		String sha = HexFormat.of().formatHex(md.digest());
		long size = Files.size(Path.of(a[2]));
		Signature s = Signature.getInstance("Ed25519");
		s.initSign(KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(Files.readString(key).strip()))));
		s.update(("henriizz-mod-update\n" + version + "\n" + size + "\n" + sha + "\n" + url).getBytes(StandardCharsets.UTF_8));
		Files.writeString(Path.of("update.json"), "{\n\t\"version\": \"" + version + "\",\n\t\"size\": " + size + ",\n\t\"sha256\": \"" + sha + "\",\n\t\"url\": \"" + url + "\",\n\t\"sig\": \"" + Base64.getEncoder().encodeToString(s.sign()) + "\"\n}\n");
	}
}
