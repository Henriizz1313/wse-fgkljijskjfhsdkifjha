package net.henrysmod;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Schneller Draht zwischen Mod und Anruf-Browser für Bild und Ton, nur auf diesem PC (127.0.0.1) und nur mit dem geheimen Namen.
 * Jede Nachricht beginnt mit 8 Bytes: Art, Zusatz, Breite, Höhe, frei.
 */
final class TelLink implements AutoCloseable {
	interface Pic {
		/** fmt: 0 = I420, 1 = NV12, 2 = RGBA; Daten ab Stelle 8. */
		void got(byte[] d, int fmt, int w, int h);
	}

	private final ServerSocket srv;
	private final String token;
	private final Pic pic;
	private volatile Socket sock;
	private OutputStream out;
	private final Semaphore free = new Semaphore(0);
	/** So viele Bilder pro Sekunde möchte der Anruf gerade haben. */
	volatile int fps = 30;

	TelLink(Pic pic) throws IOException {
		this.pic = pic;
		byte[] r = new byte[16];
		new java.security.SecureRandom().nextBytes(r);
		token = java.util.HexFormat.of().formatHex(r);
		srv = new ServerSocket(0, 2, InetAddress.getByAddress(new byte[]{127, 0, 0, 1}));
		Thread t = new Thread(this::run, "HenriizzMod-Telefon-Draht");
		t.setDaemon(true);
		t.start();
	}

	String url() {
		return "ws://127.0.0.1:" + srv.getLocalPort() + "/" + token;
	}

	boolean open() {
		return out != null;
	}

	private void run() {
		while (!srv.isClosed()) try (Socket s = srv.accept()) {
			s.setTcpNoDelay(true);
			// ein ganzes Bild soll hineinpassen, sonst wartet jedes Stück einzeln
			s.setSendBufferSize(8 << 20);
			s.setReceiveBufferSize(4 << 20);
			s.setSoTimeout(5000);
			DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream(), 1 << 17));
			String first = line(in), key = null;
			for (String l; !(l = line(in)).isEmpty(); ) if (l.toLowerCase(java.util.Locale.ROOT).startsWith("sec-websocket-key:")) key = l.substring(18).strip();
			if (!first.startsWith("GET /" + token + " ") || key == null) continue;
			s.setSoTimeout(0);
			String a = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1").digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII)));
			OutputStream o = s.getOutputStream();
			o.write(("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: " + a + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
			o.flush();
			sock = s;
			synchronized (this) {
				out = o;
			}
			read(in);
		} catch (Exception ignored) {
			// Browser zu oder falscher Besuch
		} finally {
			synchronized (this) {
				out = null;
			}
		}
	}

	private static String line(DataInputStream in) throws IOException {
		StringBuilder b = new StringBuilder();
		for (int c; (c = in.readUnsignedByte()) != '\n'; ) if (c != '\r' && b.append((char) c).length() > 8000) throw new IOException();
		return b.toString();
	}

	private void read(DataInputStream in) throws IOException {
		byte[] buf = new byte[0];
		int at = 0;
		for (; ; ) {
			int a = in.readUnsignedByte(), b = in.readUnsignedByte();
			long n = b & 127;
			if (n == 126) n = in.readUnsignedShort();
			else if (n == 127) n = in.readLong();
			if ((a & 15) == 8 || n < 0 || at + n > 40_000_000 || (b & 128) == 0) return;
			byte[] mask = new byte[4];
			in.readFully(mask);
			if ((a & 15) > 2) {
				in.skipNBytes(n);
				continue;
			}
			int len = (int) n;
			if (at + len > buf.length) buf = java.util.Arrays.copyOf(buf, at + len);
			in.readFully(buf, at, len);
			unmask(buf, at, len, mask);
			at += len;
			if ((a & 128) == 0) continue;
			if (at >= 8) got(buf, at);
			if (at > 100_000) buf = new byte[0];
			at = 0;
		}
	}

	private static void unmask(byte[] d, int at, int n, byte[] m) {
		int k = ByteBuffer.wrap(m).order(ByteOrder.nativeOrder()).getInt();
		long l = k & 0xFFFFFFFFL | (long) k << 32;
		ByteBuffer b = ByteBuffer.wrap(d, at, n).order(ByteOrder.nativeOrder());
		int i = 0;
		for (; i + 8 <= n; i += 8) b.putLong(at + i, b.getLong(at + i) ^ l);
		for (; i < n; i++) d[at + i] ^= m[i & 3];
	}

	private void got(byte[] d, int n) {
		int w = d[2] & 255 | (d[3] & 255) << 8, h = d[4] & 255 | (d[5] & 255) << 8;
		if (d[0] == 1) {
			fps = Math.max(5, Math.min(60, d[1]));
			if (free.availablePermits() < 2) free.release();
		} else if (d[0] == 3 && w > 1 && h > 1) {
			int need = d[1] == 2 ? w * h * 4 : w * h + (w + 1) / 2 * ((h + 1) / 2) * 2;
			if (n >= 8 + need) pic.got(d, d[1], w, h);
		}
	}

	/** Warten, bis der Browser das nächste Bild haben will. */
	boolean ready(int ms) throws InterruptedException {
		return free.tryAcquire(ms, TimeUnit.MILLISECONDS);
	}

	static void head(byte[] d, int type, int w, int h) {
		d[0] = (byte) type;
		d[2] = (byte) w;
		d[3] = (byte) (w >> 8);
		d[4] = (byte) h;
		d[5] = (byte) (h >> 8);
	}

	/** Nächstes empfangenes Bild bestellen, höchstens so breit. */
	void want(int w) {
		byte[] d = new byte[8];
		head(d, 3, w, 0);
		send(d, 8);
	}

	synchronized boolean send(byte[] d, int n) {
		if (out == null) return false;
		try {
			byte[] h = n < 126 ? new byte[]{(byte) 0x82, (byte) n} : n < 65536 ? new byte[]{(byte) 0x82, 126, (byte) (n >> 8), (byte) n}
				: new byte[]{(byte) 0x82, 127, 0, 0, 0, 0, (byte) (n >> 24), (byte) (n >> 16), (byte) (n >> 8), (byte) n};
			out.write(h);
			out.write(d, 0, n);
			out.flush();
			return true;
		} catch (IOException e) {
			out = null;
			return false;
		}
	}

	@Override
	public void close() {
		try {
			srv.close();
			if (sock != null) sock.close();
		} catch (IOException ignored) {
			// ist schon zu
		}
	}
}
