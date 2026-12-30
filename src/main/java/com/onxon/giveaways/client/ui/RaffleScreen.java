package com.onxon.giveaways.client.ui;

import com.onxon.giveaways.giveaway.GiveawayManager;
import com.onxon.giveaways.giveaway.History;
import com.onxon.giveaways.giveaway.ParticipantManager.Participant;
import com.onxon.giveaways.giveaway.WheelMath;
import com.onxon.giveaways.giveaway.WinnerSelector;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The spinning wheel. The winner is already chosen when this screen opens; the wheel
 * is only animated towards that result, with an ease-out curve so it slows to a stop.
 */
public final class RaffleScreen extends Screen {
	private static final int REVOLUTIONS = 8;
	private static final long INTRO_NANOS = 900_000_000L;
	private static final long REVEAL_DELAY_NANOS = 2_200_000_000L;
	private static final long TICK_GAP_NANOS = 70_000_000L;

	private final List<String> names = new ArrayList<>();
	private final int winnerIndex;
	private final int wheelSeconds;
	private final long spinNanos;
	private final double finalRotation;

	private long openedAt = -1L;
	private long spinStart;
	private long landedAt;
	private boolean landed;
	private boolean finished;
	private double rotation;
	private int lastSection = -1;
	private long lastTick;

	public RaffleScreen(List<Participant> entries, int winnerIndex, int wheelSeconds) {
		super(Text.literal("Raffle"));
		for (Participant p : entries) {
			names.add(p.name());
		}
		this.winnerIndex = winnerIndex;
		this.wheelSeconds = Math.max(5, wheelSeconds);
		this.spinNanos = this.wheelSeconds * 1_000_000_000L;
		double target = WheelMath.targetRotation(names.size(), winnerIndex, WinnerSelector.visualJitter());
		this.finalRotation = WheelMath.finalRotation(0.0, target, REVOLUTIONS);
		// Self-check: the animation must land on the predetermined winner.
		if (WheelMath.sectionAtPointer(finalRotation, names.size()) != winnerIndex) {
			throw new IllegalStateException("Wheel maths does not land on the predetermined winner");
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		if (openedAt < 0) {
			openedAt = now;
			spinStart = now;
		}
		int n = names.size();
		double intro = Math.min(1.0, (now - openedAt) / (double) INTRO_NANOS);

		if (!landed) {
			double t = Math.min(1.0, (now - spinStart) / (double) spinNanos);
			rotation = finalRotation * WheelMath.easeOutQuint(t);
			if (t >= 1.0) {
				rotation = finalRotation;
				landed = true;
				landedAt = now;
				UiKit.sound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f);
			} else {
				int sec = WheelMath.sectionAtPointer(rotation, n);
				if (sec != lastSection && now - lastTick >= TICK_GAP_NANOS) {
					lastSection = sec;
					lastTick = now;
					UiKit.sound(SoundEvents.UI_BUTTON_CLICK, (float) (1.4 - 0.7 * t));
				}
			}
		} else if (!finished && now - landedAt >= REVEAL_DELAY_NANOS) {
			finished = true;
			reveal();
			return;
		}

		float pulse = (float) (0.5 + 0.5 * Math.sin(now / 1.5e8));
		UiKit.backdrop(ctx, width, height);

		int radius = (int) (Math.min(width, height) * 0.36 * (0.7 + 0.3 * intro));
		radius = Math.max(50, Math.min(260, radius));
		int cx = width / 2;
		int cy = height / 2 + 8;
		int highlight = landed ? winnerIndex : -1;
		WheelRenderer.draw(ctx, textRenderer, cx, cy, radius, rotation, names, highlight, pulse);
		WheelRenderer.drawPointer(ctx, cx, cy, radius, landed ? pulse : 0.2f);

		UiKit.scaledCentered(ctx, textRenderer, UiKit.title().toUpperCase(Locale.ROOT), cx, 8, 1.5f, UiKit.GOLD_BRIGHT);
		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal(landed ? "WINNER SELECTED" : "DRAWING THE WINNER"), cx, 30, UiKit.MUTED);

		int shown = landed ? winnerIndex : WheelMath.sectionAtPointer(rotation, n);
		UiKit.scaledCentered(ctx, textRenderer, names.get(shown), cx, height - 34, 2f,
				landed ? UiKit.GOLD_BRIGHT : UiKit.TEXT);
	}

	/** Records the result, then hands over to the winner screen, which stays until dismissed. */
	private void reveal() {
		GiveawayManager gm = GiveawayManager.get();
		GiveawayManager.Config config = gm.config();
		Participant winner = gm.winner();
		if (config == null || winner == null) {
			UiKit.mc().setScreen(null);
			return;
		}
		History.add(gm.buildHistoryEntry(wheelSeconds));
		gm.finishRaffle();
		UiKit.mc().setScreen(new WinnerScreen(winner.name(), config.title(), config.prize(),
				config.entryPrice(), gm.wheelEntries().size(), System.currentTimeMillis()));
	}
}
