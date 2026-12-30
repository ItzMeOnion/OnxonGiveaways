package com.onxon.giveaways.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.onxon.giveaways.OnxonGiveaways;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent settings, stored as JSON in config/onxon-giveaways/settings.json.
 * The payment pattern can be edited there if DonutSMP changes its chat format.
 */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Settings instance = new Settings();

	// Giveaway defaults
	public String giveawayTitle = "ONXON'S DONUTSMP GIVEAWAY";
	public long prize = 1_000_000L;
	public long entryPrice = 100_000L;
	public int durationSeconds = 300;
	/** 0 means unlimited. */
	public int maxParticipants = 0;
	public int wheelDurationSeconds = 30;
	/** The name players pay, shown in /pay instructions. */
	public String payeeName = "Onxon";

	// Payment detection. Group 1 = payer name, group 2 = amount.
	// This is a best guess at the DonutSMP message format and MUST be checked against real messages.
	public boolean autoPaymentDetection = true;
	public String paymentPattern = "^(?:\\[[^\\]]*\\]\\s*)?([A-Za-z0-9_]{3,16}) (?:paid you|sent you) \\$?([0-9][0-9,]*)";

	// Feedback
	public boolean soundEnabled = true;
	public boolean notificationsEnabled = true;

	// HUD
	public boolean hudVisible = true;
	public int hudX = 8;
	public int hudY = 8;
	public int hudWidth = 190;

	private Settings() {}

	public static Settings get() {
		return instance;
	}

	public static Path configDir() {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve(OnxonGiveaways.MOD_ID);
		try {
			Files.createDirectories(dir);
		} catch (IOException e) {
			OnxonGiveaways.LOGGER.error("Could not create config folder", e);
		}
		return dir;
	}

	public static void load() {
		Path file = configDir().resolve("settings.json");
		if (!Files.exists(file)) {
			save();
			return;
		}
		try {
			Settings loaded = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Settings.class);
			if (loaded != null) {
				instance = loaded;
			}
		} catch (Exception e) {
			OnxonGiveaways.LOGGER.error("Could not read settings, using defaults", e);
		}
	}

	public static void save() {
		try {
			Files.writeString(configDir().resolve("settings.json"), GSON.toJson(instance), StandardCharsets.UTF_8);
		} catch (IOException e) {
			OnxonGiveaways.LOGGER.error("Could not save settings", e);
		}
	}
}
