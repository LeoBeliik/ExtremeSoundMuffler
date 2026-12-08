package com.leobeliik.extremesoundmuffler;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;

public class Constants {
    public static final String MOD_ID = "extremesoundmuffler";
    public static final Logger ESM_LOG = LoggerFactory.getLogger("Extreme Sound Muffler");
    public static final KeyMapping soundMufflerKey = SoundMufflerCommon.mufflerKey();
	public static final Map<String, List<String>> CACHE_BLOCK_SOUNDS = new HashMap<>();
	public static final Set<String> ALL_SOUNDS_CACHE = new HashSet<>();
	public static final String NUMBERS = "[^\\d-]+|-(?!\\d)";
	public static String EVERYTHING;
	public static Minecraft minecraft;
	public static Font font;
	public static boolean useGlobalConfig;
	public static boolean darkMode;
    public static boolean isCustomSkinLoader;
	public static boolean tempDisabledPlug;

	public static void loadBlockSounds(List<Block> blocks) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		// In case this runs at the wrong moment when datapacks are not yet loaded
		if (connection == null) {
			return;
		}
		CACHE_BLOCK_SOUNDS.clear();

		for (Block block : blocks) {
			List<String> sounds = block.defaultBlockState().getSounds()
					.flatMap(connection.registryAccess().lookupOrThrow(Registries.BLOCK_SOUND_SET)::get)
					.map(Holder::value)
					.map(set ->
							List.of(soundId(set.breakSound()), soundId(set.fallSound()), soundId(set.hitSound()), soundId(set.placeSound()), soundId(set.stepSound())))
					.orElseGet(List::of);

			if (!sounds.isEmpty())
				CACHE_BLOCK_SOUNDS.put(block.getName().getString(), sounds);
		}
	}

	private static String soundId(Optional<Holder<SoundEvent>> sound) {
		return sound.flatMap(Holder::unwrapKey)
				.map(key -> key.identifier().toString())
				.orElse("");
	}

	public static void cacheAllSounds() {
		if (ALL_SOUNDS_CACHE.isEmpty())
			BuiltInRegistries.SOUND_EVENT.forEach(k -> ALL_SOUNDS_CACHE.add(k.location().toString()));
	}

	public static void setMinecraft() {
		minecraft = Minecraft.getInstance();
		font = minecraft.font;
	}
}
