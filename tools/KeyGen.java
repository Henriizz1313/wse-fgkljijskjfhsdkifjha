import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * Erzeugt Aktivierungs-Keys für die Henriizz Mod. Jeder Key gilt nur für EINEN Minecraft-Namen.
 *
 * Aufruf (im Ordner HenrysMod):
 *   java tools/KeyGen.java Spielername [weitere Namen ...]
 *
 * Beim ersten Aufruf wird das Schlüsselpaar in keys/ angelegt. keys/private.key NIE weitergeben und nie ins Repo stellen
 * (keys/ steht in .gitignore). Wer die Datei hat, kann selbst Keys erzeugen. Mach dir eine Sicherungskopie davon.
 * Alle erzeugten Keys werden in keys/keys.txt mitgeschrieben.
 */
public class KeyGen {
	public static void main(String[] args) throws Exception {
		Path dir = Paths.get("keys");
		Files.createDirectories(dir);
		Path priv = dir.resolve("private.key"), pub = dir.resolve("public.txt");
		PrivateKey pk;
		if (!Files.exists(priv)) {
			KeyPair kp = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
			Files.writeString(priv, Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded()));
			Files.writeString(pub, Base64.getEncoder().encodeToString(kp.getPublic().getEncoded()));
			System.out.println("Neues Schlüsselpaar angelegt. Öffentlicher Schlüssel (gehört in License.java):");
			System.out.println(Files.readString(pub));
			pk = kp.getPrivate();
		} else {
			byte[] der = Base64.getDecoder().decode(Files.readString(priv).trim());
			pk = KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(der));
		}
		if (args.length == 0) {
			System.out.println("Aufruf: java tools/KeyGen.java Spielername [weitere Namen ...]");
			return;
		}
		SecureRandom rnd = new SecureRandom();
		StringBuilder log = new StringBuilder();
		String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
		for (String name : args) {
			byte[] serial = new byte[4];
			rnd.nextBytes(serial);
			String key = make(pk, name, serial);
			System.out.println(name + "  " + key);
			log.append(now).append("  ").append(name).append("  ").append(key).append(System.lineSeparator());
		}
		Files.writeString(dir.resolve("keys.txt"), log.toString(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
	}

	/** Key = "HZ-" + Base64url(4 Byte Seriennummer + 64 Byte Unterschrift über "HZ1:<name klein>:<seriennummer>"). */
	static String make(PrivateKey pk, String name, byte[] serial) throws Exception {
		Signature s = Signature.getInstance("Ed25519");
		s.initSign(pk);
		s.update(message(name, serial));
		byte[] sig = s.sign();
		byte[] all = new byte[serial.length + sig.length];
		System.arraycopy(serial, 0, all, 0, serial.length);
		System.arraycopy(sig, 0, all, serial.length, sig.length);
		return "HZ-" + Base64.getUrlEncoder().withoutPadding().encodeToString(all);
	}

	static byte[] message(String name, byte[] serial) {
		return ("HZ1:" + name.trim().toLowerCase() + ":" + Base64.getUrlEncoder().withoutPadding().encodeToString(serial)).getBytes(StandardCharsets.UTF_8);
	}
}
