package com.onxon.giveaways.giveaway;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.onxon.giveaways.OnxonGiveaways;
import com.onxon.giveaways.config.Settings;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Completed giveaways, saved to config/onxon-giveaways/history.json (newest first). */
public final class History {
	public record Entry(String title, long timestampMillis, String mode, long entryPrice, long prize,
			long totalCollected, int participantCount, String winner, int wheelSeconds, List<String> participants) {}

	public record Stats(int giveaways, long participantsTotal, long collected, long prizesAwarded,
			int successfulRaffles, String lastWinner) {}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type LIST_TYPE = new TypeToken<List<Entry>>() {}.getType();
	private static final List<Entry> ENTRIES = new ArrayList<>();

	private History() {}

	private static Path file() {
		return Settings.configDir().resolve("history.json");
	}

	public static synchronized void load() {
		Path f = file();
		if (!Files.exists(f)) {
			return;
		}
		try {
			List<Entry> loaded = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), LIST_TYPE);
			ENTRIES.clear();
			if (loaded != null) {
				ENTRIES.addAll(loaded);
			}
		} catch (Exception e) {
			OnxonGiveaways.LOGGER.error("Could not read giveaway history", e);
		}
	}

	public static synchronized void add(Entry entry) {
		ENTRIES.add(0, entry);
		try {
			Files.writeString(file(), GSON.toJson(ENTRIES), StandardCharsets.UTF_8);
		} catch (IOException e) {
			OnxonGiveaways.LOGGER.error("Could not save giveaway history", e);
		}
	}

	public static synchronized List<Entry> all() {
		return List.copyOf(ENTRIES);
	}

	public static synchronized Stats stats() {
		long participants = 0;
		long collected = 0;
		long prizes = 0;
		int raffles = 0;
		String last = null;
		for (Entry e : ENTRIES) {
			participants += e.participantCount();
			collected += e.totalCollected();
			if (e.winner() != null) {
				prizes += e.prize();
				raffles++;
				if (last == null) {
					last = e.winner();
				}
			}
		}
		return new Stats(ENTRIES.size(), participants, collected, prizes, raffles, last);
	}
}
