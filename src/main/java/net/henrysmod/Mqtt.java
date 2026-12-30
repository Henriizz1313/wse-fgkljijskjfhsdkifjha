package net.henrysmod;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/** Winziger MQTT-Zugang zu einem öffentlichen Treffpunkt: Themen abonnieren und kurze Nachrichten schicken, mehr nicht. */
final class Mqtt implements WebSocket.Listener {
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
	private final String url;
	private final BiConsumer<String, byte[]> got;
	private final Set<String> topics = ConcurrentHashMap.newKeySet();
	private volatile WebSocket ws;
	private volatile boolean ready, closed = true;
	private CompletableFuture<?> queue = CompletableFuture.completedFuture(null);
	private byte[] rest = new byte[0];
	private long retry, ping, heard;
	private int fails, ids;

	Mqtt(String url, BiConsumer<String, byte[]> got) {
		this.url = url;
		this.got = got;
	}

	boolean ready() {
		return ready;
	}

	private static void text(ByteArrayOutputStream o, String s) {
		byte[] b = s.getBytes(StandardCharsets.UTF_8);
		o.write(b.length >> 8);
		o.write(b.length);
		o.writeBytes(b);
	}

	private synchronized void send(int type, byte[] body) {
		WebSocket s = ws;
		if (s == null) return;
		ByteArrayOutputStream o = new ByteArrayOutputStream();
		o.write(type);
		int n = body.length;
		do {
			o.write(n % 128 | (n >= 128 ? 128 : 0));
			n /= 128;
		} while (n > 0);
		o.writeBytes(body);
		queue = queue.handle((x, e) -> null).thenCompose(x -> s.sendBinary(ByteBuffer.wrap(o.toByteArray()), true));
	}

	/** Regelmäßig aufrufen: verbindet, hält wach und verbindet nach einem Abbruch neu. */
	void tick(long now) {
		if (closed) {
			if (now < retry) return;
			closed = false;
			heard = ping = now;
			rest = new byte[0];
			retry = now + Math.min(120_000, 4000L << Math.min(5, fails++));
			HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(8)).subprotocols("mqtt").buildAsync(URI.create(url), this).whenComplete((s, e) -> {
				if (e != null) {
					closed = true;
					return;
				}
				ws = s;
				queue = CompletableFuture.completedFuture(null);
				ByteArrayOutputStream o = new ByteArrayOutputStream();
				text(o, "MQTT");
				o.writeBytes(new byte[]{4, 2, 0, 60});
				text(o, "hz" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 20));
				send(0x10, o.toByteArray());
			});
			return;
		}
		if (now - ping > 25_000) {
			ping = now;
			if (ready) send(0xC0, new byte[0]);
		}
		if (heard > 0 && now - heard > 70_000) drop();
	}

	private void drop() {
		WebSocket s = ws;
		ws = null;
		ready = false;
		closed = true;
		if (s != null) s.abort();
	}

	void close() {
		drop();
		topics.clear();
		retry = 0;
		fails = 0;
	}

	private void sub(String t) {
		ByteArrayOutputStream o = new ByteArrayOutputStream();
		int id = ++ids % 60000 + 1;
		o.write(id >> 8);
		o.write(id);
		text(o, t);
		o.write(0);
		send(0x82, o.toByteArray());
	}

	void subscribe(String t) {
		if (topics.add(t) && ready) sub(t);
	}

	void unsubscribe(String t) {
		if (!topics.remove(t) || !ready) return;
		ByteArrayOutputStream o = new ByteArrayOutputStream();
		int id = ++ids % 60000 + 1;
		o.write(id >> 8);
		o.write(id);
		text(o, t);
		send(0xA2, o.toByteArray());
	}

	void publish(String t, byte[] data) {
		if (!ready) return;
		ByteArrayOutputStream o = new ByteArrayOutputStream();
		text(o, t);
		o.writeBytes(data);
		send(0x30, o.toByteArray());
	}

	@Override
	public CompletionStage<?> onBinary(WebSocket s, ByteBuffer d, boolean last) {
		heard = net.minecraft.util.Util.getMeasuringTimeMs();
		byte[] all = Arrays.copyOf(rest, rest.length + d.remaining());
		d.get(all, rest.length, d.remaining());
		int at = 0;
		while (all.length - at >= 2) {
			int len = 0, k = 1, shift = 0;
			boolean done = false;
			while (at + k < all.length && k < 5) {
				int b = all[at + k++];
				len |= (b & 127) << shift;
				shift += 7;
				if ((b & 128) == 0) {
					done = true;
					break;
				}
			}
			if (len > 20_000) {
				drop();
				return null;
			}
			if (!done || all.length - at - k < len) break;
			packet(all[at] & 255, Arrays.copyOfRange(all, at + k, at + k + len));
			at += k + len;
		}
		rest = Arrays.copyOfRange(all, at, all.length);
		s.request(1);
		return null;
	}

	private void packet(int type, byte[] b) {
		if (type == 0x20 && b.length >= 2 && b[1] == 0) {
			ready = true;
			fails = 0;
			topics.forEach(this::sub);
		} else if (type >> 4 == 3 && b.length >= 2) {
			int n = (b[0] & 255) << 8 | b[1] & 255;
			if (b.length >= 2 + n) got.accept(new String(b, 2, n, StandardCharsets.UTF_8), Arrays.copyOfRange(b, 2 + n, b.length));
		}
	}

	@Override
	public CompletionStage<?> onClose(WebSocket s, int code, String reason) {
		if (s == ws) drop();
		return null;
	}

	@Override
	public void onError(WebSocket s, Throwable e) {
		if (s == ws) drop();
	}
}
