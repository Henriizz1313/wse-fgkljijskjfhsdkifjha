package net.henrysmod;

import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.Sound;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.WeightedSoundSet;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.floatprovider.ConstantFloatProvider;

/** Spielt einen Sound aus {@link Synth} über die normale Minecraft-Ausgabe (Lautstärke-Regler gelten also). */
public class SynthSound extends AbstractSoundInstance {
	public static final String PATH = "sounds/synth/";

	public SynthSound(String id, float volume, float pitch) {
		super(Identifier.of("henrysmod", "synth/" + id), SoundCategory.UI, net.minecraft.client.sound.SoundInstance.createRandom());
		this.volume = volume;
		this.pitch = pitch;
		this.relative = true;
		this.attenuationType = AttenuationType.NONE;
	}

	/** Seite, aus der es klingt: -1 ganz links bis 1 ganz rechts. */
	public SynthSound pan(float side) {
		x = side;
		z = -1;
		return this;
	}

	@Override
	public WeightedSoundSet getSoundSet(SoundManager manager) {
		ConstantFloatProvider one = ConstantFloatProvider.create(1f);
		sound = new Sound(id, one, one, 1, Sound.RegistrationType.FILE, false, false, 16);
		WeightedSoundSet set = new WeightedSoundSet(id, null);
		set.add(sound);
		return set;
	}
}
