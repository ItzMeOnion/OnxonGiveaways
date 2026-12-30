package com.onxon.giveaways.giveaway;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/**
 * Holds the accepted entries for one giveaway. Keys are normalised usernames, so one
 * player can only ever hold one entry, however many times their payment is seen.
 */
public final class ParticipantManager {
	public record Participant(String name, long amountPaid, long enteredAtMillis, int entryNumber, boolean manual) {}

	public record Rejection(String name, long amount, String reason, long atMillis) {}

	public enum Result { ADDED, DUPLICATE, WRONG_AMOUNT, FULL, INVALID_NAME, ENTRIES_CLOSED }

	private final LinkedHashMap<String, Participant> entries = new LinkedHashMap<>();
	private final List<Rejection> rejections = new ArrayList<>();
	private int nextNumber = 1;

	public static String key(String name) {
		return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
	}

	public synchronized Result tryAdd(String name, long amount, long expected, int maxParticipants, boolean manual) {
		String key = key(name);
		if (key.isEmpty()) {
			return Result.INVALID_NAME;
		}
		if (entries.containsKey(key)) {
			reject(name, amount, "already entered");
			return Result.DUPLICATE;
		}
		if (!manual && amount != expected) {
			reject(name, amount, "wrong amount");
			return Result.WRONG_AMOUNT;
		}
		if (maxParticipants > 0 && entries.size() >= maxParticipants) {
			reject(name, amount, "giveaway full");
			return Result.FULL;
		}
		entries.put(key, new Participant(name.trim(), amount, System.currentTimeMillis(), nextNumber++, manual));
		return Result.ADDED;
	}

	public synchronized boolean remove(String name) {
		return entries.remove(key(name)) != null;
	}

	public synchronized boolean contains(String name) {
		return entries.containsKey(key(name));
	}

	public synchronized int size() {
		return entries.size();
	}

	public synchronized List<Participant> snapshot() {
		return List.copyOf(entries.values());
	}

	public synchronized List<Rejection> rejections() {
		return List.copyOf(rejections);
	}

	public synchronized void clear() {
		entries.clear();
		rejections.clear();
		nextNumber = 1;
	}

	private void reject(String name, long amount, String reason) {
		rejections.add(new Rejection(name == null ? "" : name.trim(), amount, reason, System.currentTimeMillis()));
	}
}
