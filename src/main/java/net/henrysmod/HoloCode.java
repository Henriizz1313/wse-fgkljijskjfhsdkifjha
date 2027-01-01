package net.henrysmod;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kurze Nachrichten für „Zusammen gucken“, die in ein /msg passen: Kleinbuchstaben und Ziffern, jedes Mal anders und mit Prüfsumme.
 * Jede Einladung hat ein eigenes Geheimnis; nur wer es kennt, kann Nachrichten für dieses gemeinsame Gucken schreiben.
 */
final class HoloCode {
	static final int STATE = 1, JOIN = 2, NO = 3, LEAVE = 4, END = 5, ROOM = 6;
	static final Pattern TOKEN = Pattern.compile("hztv([01]):([a-z2-7]{8,90})");
	private static final String ABC = "abcdefghijklmnopqrstuvwxyz234567";

	/** Alles, was ein Zuschauer erfährt. */
	record Data(int type, String v, double sec, boolean paused, double rate, boolean on, boolean fixed, double x, double y, double z, float size, int dim, boolean ad) {
		Data(int type, String v, double sec, boolean paused, double rate, boolean on, boolean fixed, double x, double y, double z, float size, int dim) {
			this(type, v, sec, paused, rate, on, fixed, x, y, z, size, dim, false);
		}

		static Data of(int type) {
			return new Data(type, "", 0, true, 1, false, false, 0, 0, 0, 1.7f, 0);
		}
	}

	private HoloCode() {
	}

	static int dim(String id) {
		return id.hashCode() & 0xFF;
	}

	private static byte[] hash(byte[] secret, int nonce, String use, byte[] data) {
		try {
			MessageDigest d = MessageDigest.getInstance("SHA-256");
			d.update(secret);
			d.update((byte) nonce);
			d.update(use.getBytes(StandardCharsets.US_ASCII));
			d.update(data);
			return d.digest();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	private static String text(byte[] b) {
		StringBuilder s = new StringBuilder();
		int acc = 0, n = 0;
		for (byte x : b) {
			acc = acc << 8 | x & 255;
			n += 8;
			while (n >= 5) s.append(ABC.charAt(acc >> (n -= 5) & 31));
			acc &= (1 << n) - 1;
		}
		if (n > 0) s.append(ABC.charAt(acc << 5 - n & 31));
		return s.toString();
	}

	private static byte[] bytes(String s) {
		byte[] b = new byte[s.length() * 5 / 8];
		int acc = 0, n = 0, i = 0;
		for (char c : s.toCharArray()) {
			acc = acc << 5 | ABC.indexOf(c);
			n += 5;
			if (n >= 8) b[i++] = (byte) (acc >> (n -= 8));
			acc &= (1 << n) - 1;
		}
		return b;
	}

	static String invite(byte[] secret) {
		byte[] sum = hash(secret, 0, "e", new byte[0]);
		return "hztv0:" + text(ByteBuffer.allocate(8).put(secret).put(sum, 0, 2).array());
	}

	/** Geheimnis aus einer Einladung oder null. */
	static byte[] secret(String body) {
		byte[] b = bytes(body);
		if (b.length != 8) return null;
		byte[] s = Arrays.copyOf(b, 6), sum = hash(s, 0, "e", new byte[0]);
		return sum[0] == b[6] && sum[1] == b[7] ? s : null;
	}

	static String write(byte[] secret, int nonce, Data d) {
		ByteBuffer o = ByteBuffer.allocate(40);
		o.put((byte) (d.type | (d.paused ? 8 : 0) | (d.on ? 16 : 0) | (d.fixed ? 32 : 0) | (d.v.isEmpty() ? 0 : 64) | (d.ad ? 128 : 0)));
		if (d.type == ROOM) o.put(Base64.getUrlDecoder().decode(d.v)).put((byte) d.dim);
		if (d.type == STATE) {
			int t = (int) Math.max(0, Math.min(0xFFFFFF, Math.round(d.sec * 10)));
			if (!d.v.isEmpty()) {
				o.put(Base64.getUrlDecoder().decode(d.v));
				o.put((byte) (t >> 16)).putShort((short) t).put((byte) Math.max(5, Math.min(80, Math.round(d.rate * 20))));
			}
			o.put((byte) Math.max(8, Math.min(160, Math.round(d.size * 20)))).put((byte) d.dim);
			if (d.fixed) o.putInt((int) Math.round(d.x * 10)).putShort((short) Math.round(d.y * 10)).putInt((int) Math.round(d.z * 10));
		}
		byte[] plain = Arrays.copyOf(o.array(), o.position()), key = hash(secret, nonce, "k", new byte[0]), sum = hash(secret, nonce, "m", plain);
		ByteBuffer r = ByteBuffer.allocate(plain.length + 4).put((byte) nonce);
		for (int i = 0; i < plain.length; i++) r.put((byte) (plain[i] ^ key[i]));
		return "hztv1:" + text(r.put(sum, 0, 3).array());
	}

	/** Nachricht lesen; null, wenn sie nicht zu diesem Geheimnis gehört. */
	static Data read(byte[] secret, String body) {
		try {
			byte[] b = bytes(body);
			int n = b.length - 4;
			if (n < 1 || n > 32) return null;
			byte[] key = hash(secret, b[0], "k", new byte[0]), p = new byte[n];
			for (int i = 0; i < n; i++) p[i] = (byte) (b[i + 1] ^ key[i]);
			if (!Arrays.equals(Arrays.copyOf(hash(secret, b[0], "m", p), 3), Arrays.copyOfRange(b, n + 1, n + 4))) return null;
			ByteBuffer o = ByteBuffer.wrap(p);
			int f = o.get(), type = f & 7;
			if (type == ROOM) {
				byte[] seed = new byte[16];
				o.get(seed);
				return new Data(ROOM, Base64.getUrlEncoder().withoutPadding().encodeToString(seed), 0, false, 1, true, false, 0, 0, 0, 1.7f, o.get() & 255);
			}
			if (type != STATE) return new Data(type, "", 0, true, 1, false, false, 0, 0, 0, 1.7f, 0, (f & 128) != 0);
			String v = "";
			double sec = 0, rate = 1;
			if ((f & 64) != 0) {
				byte[] id = new byte[8];
				o.get(id);
				v = Base64.getUrlEncoder().withoutPadding().encodeToString(id);
				sec = ((o.get() & 255) << 16 | o.getShort() & 0xFFFF) / 10.0;
				rate = Math.max(0.25, Math.min(4, (o.get() & 255) / 20.0));
			}
			float size = Math.max(0.4f, Math.min(8, (o.get() & 255) / 20f));
			int dim = o.get() & 255;
			boolean fixed = (f & 32) != 0;
			double x = 0, y = 0, z = 0;
			if (fixed) {
				x = o.getInt() / 10.0;
				y = o.getShort() / 10.0;
				z = o.getInt() / 10.0;
			}
			return new Data(type, v, sec, (f & 8) != 0, rate, (f & 16) != 0, fixed, x, y, z, size, dim, (f & 128) != 0);
		} catch (Exception e) {
			return null;
		}
	}

	static Matcher find(String line) {
		Matcher m = TOKEN.matcher(line);
		return m.find() ? m : null;
	}
}
