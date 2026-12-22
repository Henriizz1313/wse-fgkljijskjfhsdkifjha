package net.henrysmod.gui;

import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.henrysmod.CleanHit;
import net.henrysmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RawProjectionMatrix;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.RenderDispatcher;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Echte Ich-Ansicht im Menü: zwei Hände mit deinem Skin, das Item in 3D und dieselbe Bewegung wie im Spiel
 * (einmal der normale Minecraft-Schlag, einmal Clean Hit).
 */
public final class HandsView extends SpecialGuiElementRenderer<HandsView.State> {
	private static final int LIGHT = 0xF000F0;
	/** Kamera etwas höher und weiter hinten als im Spiel und die Hände weiter außen, damit alles gut zu sehen ist. */
	private static final float UP = 0.28f, BACK = -0.12f, OUT = 0.12f, ARM = 0.66f;

	/** swing = normaler Schwung 0..1, clean = Clean Hit 0..1 (unter 0 = aus), sink = Absinken 0..1. */
	public record State(int x1, int y1, int x2, int y2, ItemStack main, ItemStack off, SkinTextures skin, boolean slim, boolean lefty,
						float swing, float clean, float sink, float time, int trick, float trickP, ScreenRect scissorArea) implements SpecialGuiElementRenderState {
		public State(int x1, int y1, int x2, int y2, ItemStack main, ItemStack off, SkinTextures skin, boolean slim, boolean lefty, float swing, float clean, float sink, float time, ScreenRect scissorArea) {
			this(x1, y1, x2, y2, main, off, skin, slim, lefty, swing, clean, sink, time, -1, 0, scissorArea);
		}

		@Override
		public float scale() {
			return 1f;
		}

		@Override
		public ScreenRect bounds() {
			return SpecialGuiElementRenderState.createBounds(x1, y1, x2, y2, scissorArea);
		}
	}

	private final RawProjectionMatrix projection = new RawProjectionMatrix("henrysmod hands");
	/** Je Hand ein eigener Zustand: gezeichnet wird erst am Ende, ein gemeinsamer würde überschrieben. */
	private final ItemRenderState mainItem = new ItemRenderState(), offItem = new ItemRenderState();
	private PlayerEntityModel wide, thin;

	public HandsView(VertexConsumerProvider.Immediate v) {
		super(v);
	}

	/** Zeichnet die Ansicht in echte Bildschirm-Koordinaten (nicht in die skalierten des Menüs). */
	public static void add(DrawContext c, State s) {
		c.state.addSpecialElement(s);
	}

	@Override
	public Class<State> getElementClass() {
		return State.class;
	}

	@Override
	protected String getName() {
		return "henrysmod hands";
	}

	@Override
	protected void render(State s, MatrixStack unused) {
		MinecraftClient mc = MinecraftClient.getInstance();
		float aspect = (s.x2 - s.x1) / (float) Math.max(1, s.y2 - s.y1);
		RenderSystem.setProjectionMatrix(projection.set(new Matrix4f().perspective((float) Math.toRadians(70), aspect, 0.05f, 100f)), ProjectionType.PERSPECTIVE);
		RenderSystem.getModelViewStack().pushMatrix().identity();
		try {
			RenderDispatcher d = mc.gameRenderer.getEntityRenderDispatcher();
			MatrixStack m = new MatrixStack();
			m.translate(0f, UP, BACK);
			// Arme und Zweithand-Item zuerst, dann das Hauptitem: jede Gruppe mit dem Licht, das ihr am besten steht
			for (int pass = 0; pass < 2; pass++) {
				mc.gameRenderer.getDiffuseLighting().setShaderLights(pass == 0 ? DiffuseLighting.Type.ITEMS_FLAT : DiffuseLighting.Type.ITEMS_3D);
				hand(mc, d, m, s, true, pass == 0);
				hand(mc, d, m, s, false, pass == 0);
				d.render();
				vertexConsumers.draw();
			}
		} finally {
			RenderSystem.getModelViewStack().popMatrix();
		}
	}

	private void hand(MinecraftClient mc, RenderDispatcher d, MatrixStack m, State s, boolean main, boolean arms) {
		boolean right = main != s.lefty;
		int side = right ? 1 : -1;
		ItemStack st = main ? s.main : s.off;
		boolean block = st.getItem() instanceof BlockItem;
		m.push();
		// ruhiges Atmen, damit die Hände lebendig wirken
		m.translate(side * OUT + side * 0.004f * MathHelper.sin(s.time * 1.4f), 0.007f * MathHelper.sin(s.time * 1.9f + side), 0f);
		if (main && s.clean >= 0) CleanHit.pose(m, st, right, s.clean, 0f);
		m.translate(side * 0.56f, -0.52f - (main ? 0.6f * s.sink : 0f), -0.72f);
		if (main && s.swing > 0) {
			// Bewegung wie in HeldItemRenderer
			float q = MathHelper.sqrt(s.swing), a = MathHelper.sin(s.swing * s.swing * MathHelper.PI), b = MathHelper.sin(q * MathHelper.PI);
			m.translate(side * -0.4f * b, 0.2f * MathHelper.sin(q * MathHelper.TAU), -0.2f * MathHelper.sin(s.swing * MathHelper.PI));
			m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (45f + a * -20f)));
			m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * b * -20f));
			m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(b * -80f));
			m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -45f));
		}
		if (main && s.trick >= 0) net.henrysmod.WeaponTricks.hand(m, s.trick, s.trickP, right);
		if (arms) arm(mc, d, m, s, right, st.isEmpty() ? new Vector3f(side * -0.02f, 0.02f, -0.02f) : block ? new Vector3f(side * 0.02f, -0.24f, 0.05f) : new Vector3f(side * 0.07f, -0.05f, 0f));
		if (arms != main && !st.isEmpty()) {
			ItemRenderState item = main ? mainItem : offItem;
			Config cfg = Config.get();
			float k = Config.on("hand") ? main ? cfg.handMain : cfg.handOff : 1f;
			if (main && s.trick >= 0) net.henrysmod.WeaponTricks.item(m, s.trick, s.trickP, right, k, 1f);
			m.scale(k, k, k);
			mc.getItemModelManager().clearAndUpdate(item, st, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, mc.world, mc.player, 0);
			item.render(m, d.getQueue(), LIGHT, OverlayTexture.DEFAULT_UV, 0);
		}
		m.pop();
	}

	/** Arm mit deinem Skin; die Faust liegt am Griff, die Schulter bleibt beim Schlag an ihrem Platz unten außen. */
	private void arm(MinecraftClient mc, RenderDispatcher d, MatrixStack m, State s, boolean right, Vector3f grip) {
		if (wide == null) {
			wide = new PlayerEntityModel(mc.getLoadedEntityModels().getModelPart(EntityModelLayers.PLAYER), false);
			thin = new PlayerEntityModel(mc.getLoadedEntityModels().getModelPart(new EntityModelLayer(net.minecraft.util.Identifier.ofVanilla("player_slim"), "main")), true);
		}
		PlayerEntityModel model = s.slim ? thin : wide;
		ModelPart p = right ? model.rightArm : model.leftArm;
		int side = right ? 1 : -1;
		Vector3f fist = m.peek().getPositionMatrix().transformPosition(new Vector3f(grip));
		float rest = ARM * 0.86f;
		Vector3f shoulder = new Vector3f(side * 0.42f, -0.80f, 0.30f).normalize(rest)
			.add(side * (0.56f + OUT) + grip.x, UP - 0.52f + grip.y, BACK - 0.72f + grip.z);
		Vector3f dir = shoulder.sub(fist);
		float len = dir.length();
		m.push();
		m.loadIdentity();
		m.translate(fist.x, fist.y, fist.z);
		m.multiply(new Quaternionf().rotationTo(new Vector3f(0, -1, 0), dir.div(Math.max(0.01f, len))));
		m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 20f));
		// ist die Faust weit vorn, wird der Arm etwas länger, damit er immer aus dem Bild läuft
		m.scale(ARM, ARM * MathHelper.clamp(len / rest, 1f, 1.7f), ARM);
		// Faust-Mitte in den Ursprung; Arm-Quader: Mitte bei x = -/+1 (schmal 0,5), unten bei y = 10
		p.resetTransform();
		p.visible = true;
		p.originX = side * (s.slim ? 0.5f : 1f);
		p.originY = -7.5f;
		p.originZ = 0;
		d.getQueue().submitModelPart(p, m, RenderLayers.entityTranslucent(s.skin.body().texturePath()), LIGHT, OverlayTexture.DEFAULT_UV, null);
		m.pop();
	}

	@Override
	public void close() {
		super.close();
		projection.close();
	}
}
