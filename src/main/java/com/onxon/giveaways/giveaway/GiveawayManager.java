package com.onxon.giveaways.giveaway;

import com.onxon.giveaways.giveaway.ParticipantManager.Participant;
import com.onxon.giveaways.giveaway.ParticipantManager.Result;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/** Owns the giveaway state machine: IDLE -> ACCEPTING -> CLOSED -> RAFFLE -> FINISHED. */
public final class GiveawayManager {
	public enum Phase { IDLE, ACCEPTING, CLOSED, RAFFLE, FINISHED }

	public record Config(String title, long prize, long entryPrice, long durationMillis,
			int maxParticipants, long startedAtMillis) {}

	private static final GiveawayManager INSTANCE = new GiveawayManager();

	public static GiveawayManager get() {
		return INSTANCE;
	}

	private final ParticipantManager participants = new ParticipantManager();
	private final Deque<String> announcements = new ArrayDeque<>();
	private Phase phase = Phase.IDLE;
	private Config config;
	private long deadlineNanos;
	private List<Participant> wheelEntries = List.of();
	private int winnerIndex = -1;

	private GiveawayManager() {}

	public synchronized Phase phase() {
		return phase;
	}

	public synchronized Config config() {
		return config;
	}

	/** Safe to call from any thread: ParticipantManager synchronises itself. */
	public ParticipantManager participants() {
		return participants;
	}

	/** Remaining entry time, measured with a real clock so it stays right even if the game stalls. */
	public synchronized long remainingMillis() {
		if (phase != Phase.ACCEPTING) {
			return 0L;
		}
		return Math.max(0L, (deadlineNanos - System.nanoTime()) / 1_000_000L);
	}

	public synchronized boolean openEntries(String title, long prize, long price, long durationSeconds, int max) {
		if (phase != Phase.IDLE && phase != Phase.FINISHED) {
			return false;
		}
		if (prize <= 0 || price <= 0 || durationSeconds <= 0) {
			return false;
		}
		long durationMillis = durationSeconds * 1000L;
		config = new Config(title, prize, price, durationMillis, max, System.currentTimeMillis());
		participants.clear();
		announcements.clear();
		wheelEntries = List.of();
		winnerIndex = -1;
		deadlineNanos = System.nanoTime() + durationMillis * 1_000_000L;
		phase = Phase.ACCEPTING;
		return true;
	}

	/** Called every client tick. Closes entries automatically when the timer runs out. */
	public synchronized void tick() {
		if (phase == Phase.ACCEPTING && remainingMillis() == 0L) {
			phase = Phase.CLOSED;
		}
	}

	public synchronized void closeEntries() {
		if (phase == Phase.ACCEPTING) {
			phase = Phase.CLOSED;
		}
	}

	/** Records a confirmed incoming payment. Only accepted while entries are open. */
	public synchronized Result acceptPayment(String name, long amount) {
		if (phase != Phase.ACCEPTING) {
			return Result.ENTRIES_CLOSED;
		}
		Result r = participants.tryAdd(name, amount, config.entryPrice(), config.maxParticipants(), false);
		if (r == Result.ADDED) {
			announcements.add(name.trim());
		}
		return r;
	}

	/** Manual entry, for payments the chat parser missed. */
	public synchronized Result addManually(String name) {
		if (!canEditParticipants()) {
			return Result.ENTRIES_CLOSED;
		}
		return participants.tryAdd(name, config.entryPrice(), config.entryPrice(), config.maxParticipants(), true);
	}

	public synchronized boolean canEditParticipants() {
		return phase == Phase.ACCEPTING || phase == Phase.CLOSED;
	}

	public synchronized boolean removeParticipant(String name) {
		return canEditParticipants() && participants.remove(name);
	}

	public synchronized Optional<String> pollAnnouncement() {
		return Optional.ofNullable(announcements.poll());
	}

	/** Draws the winner with SecureRandom and freezes the list. Only allowed once entries are closed. */
	public synchronized boolean beginRaffle() {
		if (phase != Phase.CLOSED) {
			return false;
		}
		List<Participant> list = participants.snapshot();
		if (list.isEmpty()) {
			return false;
		}
		WinnerSelector.verifyUnique(list);
		winnerIndex = WinnerSelector.pickIndex(list.size());
		wheelEntries = list;
		phase = Phase.RAFFLE;
		return true;
	}

	public synchronized List<Participant> wheelEntries() {
		return wheelEntries;
	}

	public synchronized int winnerIndex() {
		return winnerIndex;
	}

	public synchronized Participant winner() {
		return winnerIndex < 0 ? null : wheelEntries.get(winnerIndex);
	}

	public synchronized void finishRaffle() {
		if (phase == Phase.RAFFLE) {
			phase = Phase.FINISHED;
		}
	}

	/** Cancels a giveaway that has not started its raffle. Returns false while the raffle is running. */
	public synchronized boolean cancel() {
		if (phase == Phase.RAFFLE || phase == Phase.IDLE) {
			return false;
		}
		reset();
		return true;
	}

	/** Used on disconnect, so a stuck state cannot survive a world change. Entries are not saved. */
	public synchronized void forceReset() {
		reset();
	}

	public synchronized History.Entry buildHistoryEntry(int wheelSeconds) {
		List<String> names = wheelEntries.stream().map(Participant::name).toList();
		long collected = wheelEntries.stream().mapToLong(Participant::amountPaid).sum();
		Participant w = winner();
		return new History.Entry(
				config.title(),
				System.currentTimeMillis(),
				"Raffle Wheel",
				config.entryPrice(),
				config.prize(),
				collected,
				wheelEntries.size(),
				w == null ? null : w.name(),
				wheelSeconds,
				names);
	}

	private void reset() {
		phase = Phase.IDLE;
		config = null;
		participants.clear();
		announcements.clear();
		wheelEntries = List.of();
		winnerIndex = -1;
	}
}
