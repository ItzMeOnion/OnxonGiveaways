package com.onxon.giveaways.giveaway;

/**
 * Pure angle maths for the wheel. Angles are degrees, clockwise from the top pointer.
 * Kept free of Minecraft types so it can be unit-tested on its own.
 */
public final class WheelMath {
	private WheelMath() {}

	public static double sectionDegrees(int n) {
		return 360.0 / n;
	}

	/** Rotation that puts the centre of section {@code winner}, nudged by {@code jitter} sections, under the pointer. */
	public static double targetRotation(int n, int winner, double jitter) {
		return normalise(-(winner + 0.5 + jitter) * sectionDegrees(n));
	}

	/** Start angle plus whole revolutions plus the exact remaining angle, so the wheel ends on the target. */
	public static double finalRotation(double start, double target, int revolutions) {
		return start + revolutions * 360.0 + normalise(target - start);
	}

	/** Which section is under the top pointer at this rotation. */
	public static int sectionAtPointer(double rotation, int n) {
		int idx = (int) Math.floor(normalise(-rotation) / sectionDegrees(n));
		return Math.max(0, Math.min(n - 1, idx));
	}

	/** Starts fast and decelerates to zero, so the last sections pass very slowly. */
	public static double easeOutQuint(double t) {
		double u = 1.0 - Math.max(0.0, Math.min(1.0, t));
		return 1.0 - u * u * u * u * u;
	}

	public static double normalise(double degrees) {
		double r = degrees % 360.0;
		return r < 0 ? r + 360.0 : r;
	}
}
