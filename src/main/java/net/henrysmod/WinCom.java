package net.henrysmod;

import com.sun.jna.Callback;
import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Schnelle Aufnahme von Bild (Windows.Graphics.Capture, über die Grafikkarte) und Ton (nur vom ausgesuchten Programm) unter Windows. */
final class WinCom {
	private interface Base extends StdCallLibrary {
		int RoInitialize(int type);
		int WindowsCreateString(WString s, int n, PointerByReference out);
		int WindowsDeleteString(Pointer s);
		int RoGetActivationFactory(Pointer name, Pointer iid, PointerByReference out);
	}

	private interface D3d extends StdCallLibrary {
		int D3D11CreateDevice(Pointer adapter, int driver, Pointer sw, int flags, Pointer levels, int n, int sdk, PointerByReference dev, Pointer level, PointerByReference ctx);
		int CreateDirect3D11DeviceFromDXGIDevice(Pointer dxgi, PointerByReference out);
	}

	private interface Audio extends StdCallLibrary {
		int ActivateAudioInterfaceAsync(WString path, Pointer iid, Pointer params, Pointer handler, PointerByReference op);
	}

	private static Base base;
	private static D3d d3d;

	private WinCom() {
	}

	private static synchronized void load() {
		if (d3d != null) return;
		base = Native.load("combase", Base.class);
		d3d = Native.load("d3d11", D3d.class);
	}

	private static Memory iid(String s) {
		UUID u = UUID.fromString(s);
		Memory m = new Memory(16);
		long hi = u.getMostSignificantBits(), lo = u.getLeastSignificantBits();
		m.setInt(0, (int) (hi >>> 32));
		m.setShort(4, (short) (hi >>> 16));
		m.setShort(6, (short) hi);
		for (int i = 0; i < 8; i++) m.setByte(8 + i, (byte) (lo >>> 56 - 8 * i));
		return m;
	}

	/** Methode Nummer n vom COM-Objekt aufrufen. */
	private static int call(Pointer o, int n, Object... a) {
		Object[] all = new Object[a.length + 1];
		all[0] = o;
		System.arraycopy(a, 0, all, 1, a.length);
		return Function.getFunction(o.getPointer(0).getPointer(n * 8L), Function.ALT_CONVENTION).invokeInt(all);
	}

	private static void ok(int hr, String what) {
		if (hr < 0) throw new IllegalStateException(what + " 0x" + Integer.toHexString(hr));
	}

	private static Pointer as(Pointer o, String iid) {
		PointerByReference r = new PointerByReference();
		return call(o, 0, iid(iid), r) < 0 ? null : r.getValue();
	}

	private static void free(Pointer o) {
		if (o != null) call(o, 2);
	}

	private static Pointer factory(String name, String iid) {
		PointerByReference s = new PointerByReference(), f = new PointerByReference();
		ok(base.WindowsCreateString(new WString(name), name.length(), s), "Name");
		int hr = base.RoGetActivationFactory(s.getValue(), iid(iid), f);
		base.WindowsDeleteString(s.getValue());
		ok(hr, name);
		return f.getValue();
	}

	/** Rohes Bild im Speicher der Aufnahme, gültig bis zum nächsten Aufruf. */
	record Raw(Pointer bgra, int pitch, int w, int h) {}

	/** Laufende Bildaufnahme von einem Fenster oder Monitor. Nur von einem Thread aus benutzen. */
	static final class Picture implements AutoCloseable {
		private Pointer dev, ctx, rt, item, pool, session, stage;
		private int w, h, sw, sh;
		private boolean mapped;

		Picture(long hwnd, long monitor) {
			load();
			base.RoInitialize(1);
			try {
				PointerByReference d = new PointerByReference(), c = new PointerByReference(), r = new PointerByReference();
				ok(d3d.D3D11CreateDevice(null, 1, null, 0x20, null, 0, 7, d, null, c), "Grafikkarte");
				dev = d.getValue();
				ctx = c.getValue();
				Pointer mt = as(ctx, "9B7E4E00-342C-4106-A19F-4F2704F689F0");
				if (mt != null) {
					call(mt, 5, 1);
					free(mt);
				}
				Pointer dx = as(dev, "54ec77fa-1377-44e6-8c32-88fd5f44c84c");
				ok(d3d.CreateDirect3D11DeviceFromDXGIDevice(dx, r), "Gerät");
				free(dx);
				rt = r.getValue();
				Pointer f = factory("Windows.Graphics.Capture.GraphicsCaptureItem", "3628E81B-3CAC-4C60-B7F4-23CE0E0C3356");
				Memory it = iid("79C3F95B-31F7-4EC2-A464-632EF5D30760");
				int hr = hwnd != 0 ? call(f, 3, new Pointer(hwnd), it, r) : call(f, 4, new Pointer(monitor), it, r);
				free(f);
				ok(hr, "Quelle");
				item = r.getValue();
				Memory size = new Memory(8);
				ok(call(item, 7, size), "Größe");
				w = size.getInt(0);
				h = size.getInt(4);
				f = factory("Windows.Graphics.Capture.Direct3D11CaptureFramePool", "589B103F-6BBC-5DF5-A991-02E28B3B66D5");
				hr = call(f, 6, rt, 87, 2, size.getLong(0), r);
				free(f);
				ok(hr, "Bilder");
				pool = r.getValue();
				ok(call(pool, 10, item, r), "Aufnahme");
				session = r.getValue();
				// ohne den gelben Rahmen, wenn Windows das kann
				Pointer s3 = as(session, "F2CDD966-22AE-5EA1-9596-3A289344C3BE");
				if (s3 != null) {
					call(s3, 7, (byte) 0);
					free(s3);
				}
				ok(call(session, 6), "Start");
			} catch (RuntimeException e) {
				close();
				throw e;
			}
		}

		/** Neuestes Bild oder null, wenn sich nichts geändert hat. */
		Raw next() {
			unmap();
			Pointer f = null;
			PointerByReference r = new PointerByReference();
			for (int i = 0; i < 4; i++) {
				if (call(pool, 7, r) < 0 || r.getValue() == null) break;
				close(f);
				f = r.getValue();
				r.setValue(null);
			}
			if (f == null) return null;
			Pointer surf = null, acc = null, tex = null;
			try {
				Memory size = new Memory(8);
				call(f, 8, size);
				int cw = size.getInt(0), ch = size.getInt(4);
				if (cw != w || ch != h) {
					if (cw < 1 || ch < 1) return null;
					w = cw;
					h = ch;
					call(pool, 6, rt, 87, 2, size.getLong(0));
					return null;
				}
				if (call(f, 6, r) < 0) return null;
				surf = r.getValue();
				acc = as(surf, "A9B3D012-3DF2-4EE3-B8D1-8695F457D3C1");
				if (acc == null || call(acc, 3, iid("6f15aaf2-d208-4e89-9ab4-489535d34f9c"), r) < 0) return null;
				tex = r.getValue();
				if (stage == null || sw != w || sh != h) {
					free(stage);
					stage = null;
					Memory t = new Memory(44);
					call(tex, 10, t);
					t.setInt(28, 3);
					t.setInt(32, 0);
					t.setInt(36, 0x20000);
					t.setInt(40, 0);
					ok(call(dev, 5, t, null, r), "Zwischenbild");
					stage = r.getValue();
					sw = w;
					sh = h;
				}
				call2(ctx, 47, stage, tex);
			} finally {
				free(tex);
				free(acc);
				free(surf);
				close(f);
			}
			Memory m = new Memory(16);
			if (call(ctx, 14, stage, 0, 1, 0, m) < 0) return null;
			mapped = true;
			return new Raw(m.getPointer(0), m.getInt(8), w, h);
		}

		private void unmap() {
			if (mapped) call2(ctx, 15, stage, 0);
			mapped = false;
		}

		private static void call2(Pointer o, int n, Object... a) {
			Object[] all = new Object[a.length + 1];
			all[0] = o;
			System.arraycopy(a, 0, all, 1, a.length);
			Function.getFunction(o.getPointer(0).getPointer(n * 8L), Function.ALT_CONVENTION).invokeVoid(all);
		}

		private static void close(Pointer o) {
			if (o == null) return;
			Pointer c = as(o, "30D5A829-7FA4-4026-83BB-D75BAE4EA99E");
			if (c != null) {
				call(c, 6);
				free(c);
			}
			free(o);
		}

		@Override
		public void close() {
			if (stage != null) unmap();
			close(session);
			close(pool);
			free(item);
			free(stage);
			free(rt);
			free(ctx);
			free(dev);
			session = pool = item = stage = rt = ctx = dev = null;
		}
	}

	// ------------------------------------------------------------ Ton

	public interface Qi extends StdCallLibrary.StdCallCallback {
		int call(Pointer self, Pointer iid, Pointer out);
	}

	public interface Count extends StdCallLibrary.StdCallCallback {
		int call(Pointer self);
	}

	public interface Done extends StdCallLibrary.StdCallCallback {
		int call(Pointer self, Pointer op);
	}

	/** Ton nur von einem Programm (samt Kindern) oder vom ganzen PC ohne ein Programm. 48 kHz, 16 Bit, zwei Kanäle. */
	static final class Sound implements AutoCloseable {
		private final List<Object> keep = new ArrayList<>();
		private Pointer client, cap;

		Sound(int pid, boolean without) throws InterruptedException {
			load();
			base.RoInitialize(1);
			Audio au = Native.load("Mmdevapi", Audio.class);
			Memory p = new Memory(12), v = new Memory(24);
			p.setInt(0, 1);
			p.setInt(4, pid);
			p.setInt(8, without ? 1 : 0);
			v.clear();
			v.setShort(0, (short) 65);
			v.setInt(8, 12);
			v.setPointer(16, p);
			CountDownLatch done = new CountDownLatch(1);
			byte[][] known = {iid("00000000-0000-0000-C000-000000000046").getByteArray(0, 16), iid("94ea2b94-e9cc-49e0-c0ff-ee64ca8f5b90").getByteArray(0, 16), iid("41D949AB-9862-444A-80F6-C261334DA5EB").getByteArray(0, 16)};
			Qi qi = (self, i, out) -> {
				byte[] b = i.getByteArray(0, 16);
				for (byte[] k : known) if (Arrays.equals(k, b)) {
					out.setPointer(0, self);
					return 0;
				}
				out.setPointer(0, null);
				return 0x80004002;
			};
			Count add = self -> 2, rel = self -> 1;
			Done fin = (self, op) -> {
				done.countDown();
				return 0;
			};
			Memory vt = new Memory(32), obj = new Memory(8);
			Callback[] cb = {qi, add, rel, fin};
			for (int i = 0; i < 4; i++) vt.setPointer(i * 8L, com.sun.jna.CallbackReference.getFunctionPointer(cb[i]));
			obj.setPointer(0, vt);
			keep.addAll(List.of(p, v, qi, add, rel, fin, vt, obj));
			// Windows darf das Objekt auch nach einem Abbruch noch kurz benutzen
			HOLD.add(keep);
			while (HOLD.size() > 6) HOLD.remove(0);
			PointerByReference op = new PointerByReference(), r = new PointerByReference();
			ok(au.ActivateAudioInterfaceAsync(new WString("VAD\\Process_Loopback"), iid("1CB9AD4C-DBFA-4c32-B178-C2F568A703B2"), v, obj, op), "Ton");
			try {
				if (!done.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Ton antwortet nicht");
				Memory hr = new Memory(4);
				ok(call(op.getValue(), 3, hr, r), "Ton");
				ok(hr.getInt(0), "Ton");
			} finally {
				free(op.getValue());
			}
			client = r.getValue();
			try {
				Memory f = new Memory(18);
				f.setShort(0, (short) 1);
				f.setShort(2, (short) 2);
				f.setInt(4, 48000);
				f.setInt(8, 192000);
				f.setShort(12, (short) 4);
				f.setShort(14, (short) 16);
				f.setShort(16, (short) 0);
				ok(call(client, 3, 0, 0x88020000, 2_000_000L, 0L, f, null), "Tonformat");
				ok(call(client, 14, iid("C8ADBD64-E71E-48a0-A4DE-185C395CD317"), r), "Tonabruf");
				cap = r.getValue();
				ok(call(client, 10), "Tonstart");
			} catch (RuntimeException e) {
				close();
				throw e;
			}
		}

		/** Alles, was seit dem letzten Mal gespielt wurde. */
		byte[] read() {
			java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(8192);
			Memory m = new Memory(16);
			for (int i = 0; i < 50; i++) {
				if (call(cap, 3, m, m.share(8), m.share(12), null, null) != 0) break;
				int n = m.getInt(8);
				if (n == 0) break;
				o.writeBytes((m.getInt(12) & 2) != 0 ? new byte[n * 4] : m.getPointer(0).getByteArray(0, n * 4));
				call(cap, 4, n);
			}
			return o.toByteArray();
		}

		@Override
		public void close() {
			if (client != null) call(client, 11);
			free(cap);
			free(client);
			cap = client = null;
		}
	}

	private static final List<Object> HOLD = java.util.Collections.synchronizedList(new ArrayList<>());
}
