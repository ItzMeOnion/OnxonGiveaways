package com.onxon.giveaways;

import com.onxon.giveaways.config.Settings;
import com.onxon.giveaways.giveaway.History;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint: loads persisted settings and giveaway history. */
public class OnxonGiveaways implements ModInitializer {
	public static final String MOD_ID = "onxon-giveaways";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Settings.load();
		History.load();
		LOGGER.info("Onxon's DonutSMP Giveaways initialised");
	}
}
