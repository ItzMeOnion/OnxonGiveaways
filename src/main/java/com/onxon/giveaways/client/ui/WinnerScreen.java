package com.onxon.giveaways.client.ui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Winner reveal. Stays on screen until the player dismisses it. */
public final class WinnerScreen extends Screen implements GiveawayScreen {
	private static final int[] CONFETTI = {UiKit.GOLD, UiKit.GOLD_BRIGHT, 0xFF9B6BFF, 0xFF5C8CFF, 0xFFFFFFFF};
	private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

	private static final class Piece {
		float x;
		float y;
		final float vx;
		final float vy;
		final int colour;
		final float size;

		Piece(float x, float y, float vx, float vy, int colour, float size) {
			this.x = x;
			this.y = y;
			this.vx = vx;
			this.vy = vy;
			this.colour = colour;
			this.size = size;
		}
	}

	private final String winner;
	private final String title;
	private final long prize;
	private final long price;
	private final int participants;
	private final long timestamp;
	private final List<Piece> pieces = new ArrayList<>();
	private final Random random = new Random();
	private long openedAt = -1L;
	private long lastFrame;

	public WinnerScreen(String winner, String title, long prize, long price, int participants, long timestamp) {
		super(Text.literal("Winner"));
		this.winner = winner;
		this.title = title;
		this.prize = prize;
		this.price = price;
		this.participants = participants;
		this.timestamp = timestamp;
	}

	@Override
	protected void init() {
		int cx = width / 2;
		int y = height / 2 + 58;
		addDrawableChild(UiKit.button("COPY USERNAME", cx - 154, y, 150, 20, () -> {
			UiKit.copy(winner);
			UiKit.feedback("Copied " + winner + " to the clipboard.");
		}));
		addDrawableChild(UiKit.button("COPY PAYMENT COMMAND", cx + 4, y, 150, 20, () -> {
			String command = "/pay " + winner + " " + prize;
			UiKit.copy(command);
			UiKit.feedback("Copied " + command + " (not sent).");
		}));
		addDrawableChild(UiKit.button("VIEW PARTICIPANTS", cx - 154, y + 26, 150, 20,
				() -> UiKit.mc().setScreen(new ParticipantsScreen())));
		addDrawableChild(UiKit.button("START ANOTHER", cx + 4, y + 26, 150, 20,
				() -> UiKit.mc().setScreen(new SetupScreen())));
		addDrawableChild(UiKit.button("CLOSE", cx - 75, y + 52, 150, 20, () -> UiKit.mc().setScreen(null)));
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		UiKit.backdrop(ctx, width, height);
		UiKit.panel(ctx, width / 2 - 210, height / 2 - 130, 420, 266);
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		if (openedAt < 0) {
			openedAt = now;
			lastFrame = now;
			spawnConfetti();
			UiKit.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
		}
		float dt = Math.min(0.05f, (now - lastFrame) / 1e9f);
		lastFrame = now;

		super.render(ctx, mouseX, mouseY, delta);

		int cx = width / 2;
		int cy = height / 2;
		updateConfetti(ctx, dt);

		float pulse = (float) (0.5 + 0.5 * Math.sin(now / 2.5e8));
		ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(title.toUpperCase(Locale.ROOT)), cx, cy - 118, UiKit.MUTED);
		ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("WE HAVE A WINNER!"), cx, cy - 100, UiKit.GOLD_BRIGHT);
		UiKit.scaledCentered(ctx, textRenderer, winner, cx, cy - 66, 3f, UiKit.blend(UiKit.GOLD_BRIGHT, UiKit.TEXT, pulse));
		ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("CONGRATULATIONS! YOU HAVE WON"), cx, cy - 26, UiKit.TEXT);
		UiKit.scaledCentered(ctx, textRenderer, "$" + UiKit.money(prize), cx, cy - 12, 2f, UiKit.GOLD_BRIGHT);
		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal("Entry price " + UiKit.money(price) + "  |  " + participants + " participants"), cx, cy + 14, UiKit.MUTED);
		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal(FMT.format(Instant.ofEpochMilli(timestamp))), cx, cy + 26, UiKit.MUTED);
		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal("PAY THIS PLAYER: " + winner + "   PRIZE: " + UiKit.money(prize)), cx, cy + 40, UiKit.GOLD);
	}

	private void spawnConfetti() {
		for (int i = 0; i < 140; i++) {
			pieces.add(new Piece(
					random.nextFloat() * width,
					-random.nextFloat() * height,
					-20f + random.nextFloat() * 40f,
					40f + random.nextFloat() * 90f,
					CONFETTI[random.nextInt(CONFETTI.length)],
					2f + random.nextFloat() * 2f));
		}
	}

	private void updateConfetti(DrawContext ctx, float dt) {
		for (Piece p : pieces) {
			p.y += p.vy * dt;
			p.x += p.vx * dt;
			if (p.y > height) {
				p.y = -random.nextFloat() * 40f;
				p.x = random.nextFloat() * width;
			}
			int px = (int) p.x;
			int py = (int) p.y;
			ctx.fill(px, py, px + (int) p.size, py + (int) (p.size * 1.6f), p.colour);
		}
	}
}
