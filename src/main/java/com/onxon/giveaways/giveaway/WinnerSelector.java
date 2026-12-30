package com.onxon.giveaways.giveaway;

import com.onxon.giveaways.giveaway.ParticipantManager.Participant;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Chooses the winner before the wheel moves. The animation only shows the result. */
public final class WinnerSelector {
	private static final SecureRandom RANDOM = new SecureRandom();

	private WinnerSelector() {}

	/** Uniform index in [0, size). SecureRandom.nextInt(bound) is unbiased. */
	public static int pickIndex(int size) {
		if (size <= 0) {
			throw new IllegalArgumentException("No participants to draw from");
		}
		return RANDOM.nextInt(size);
	}

	/** Cosmetic offset inside a section, so the pointer does not always stop dead-centre. Never changes the winner. */
	public static double visualJitter() {
		return RANDOM.nextDouble() * 0.5 - 0.25;
	}

	public static void verifyUnique(List<Participant> participants) {
		Set<String> seen = new HashSet<>();
		for (Participant p : participants) {
			if (!seen.add(ParticipantManager.key(p.name()))) {
				throw new IllegalStateException("Duplicate participant: " + p.name());
			}
		}
	}
}
