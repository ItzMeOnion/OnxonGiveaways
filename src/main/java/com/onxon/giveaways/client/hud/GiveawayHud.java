package com.onxon.giveaways.client.hud;

import com.onxon.giveaways.client.ui.UiKit;
import com.onxon.giveaways.config.Settings;
import com.onxon.giveaways.giveaway.GiveawayManager;
import com.onxon.giveaways.giveaway.GiveawayManager.Config;
import com.onxon.giveaways.giveaway.GiveawayManager.Phase;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/** Top-left HUD with the entry instructions, timer, and a queue of "NEW ENTRY" notices. */
public final class GiveawayHud {
	private static final long NOTICE_NANOS = 3_000_000_000L;
	private static final long FADE_NANOS = 500_000_000L;
	private static final Deque<String> QUEUE = new ArrayDeque<>();
	private static String notice;
	private static long noticeStart;

	private GiveawayHud() {}

	/** Called once per client tick. Moves new entries into the notice queue and advances the current notice. */
	public static void tick() {
		GiveawayManager gm = GiveawayManager.get();
		for (Optional<String> a = gm.pollAnnouncement(); a.isPresent(); a = gm.pollAnnouncement()) {
			if (Settings.get().notificationsEnabled) {
				QUEUE.add(a.get());
			}
		}
		long now = System.nanoTime();
		if (notice != null && now - noticeStart >= NOTICE_NANOS) {
			notice = null;
		}
		if (notice == null && !QUEUE.isEmpty()) {
			notice = QUEUE.poll();
			noticeStart = now;
			UiKit.sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.25f);
		}
	}

	public static void render(DrawContext ctx) {
		Settings s = Settings.get();
		if (!s.hudVisible) {
			return;
		}
		GiveawayManager gm = GiveawayManager.get();
		Phase phase = gm.phase();
		Config c = gm.config();
		if (c == null || (phase != Phase.ACCEPTING && phase != Phase.CLOSED)) {
			return;
		}

		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		int x = s.hudX;
		int y = s.hudY;
		int w = Math.max(160, Math.min(400, s.hudWidth));
		int h = 114;
		float pulse = (float) (0.5 + 0.5 * Math.sin(System.nanoTime() / 2.0e8));

		UiKit.panel(ctx, x, y, w, h);
		ctx.drawText(tr, Text.literal("ONXON'S GIVEAWAY"), x + 10, y + 8, UiKit.GOLD_BRIGHT, true);
		ctx.drawText(tr, Text.literal("ENTRY PRICE: " + UiKit.money(c.entryPrice())), x + 10, y + 24, UiKit.TEXT, true);

		long remaining = gm.remainingMillis();
		if (phase == Phase.ACCEPTING) {
			int timerColour = remaining <= 30_000L ? UiKit.blend(UiKit.RED, UiKit.TEXT, pulse) : UiKit.TEXT;
			ctx.drawText(tr, Text.literal("TIME LEFT: " + UiKit.formatDuration(remaining)), x + 10, y + 38, timerColour, true);
		} else {
			ctx.drawText(tr, Text.literal("ENTRIES CLOSED"), x + 10, y + 38, UiKit.RED, true);
		}

		ctx.drawText(tr, Text.literal("PARTICIPANTS: " + gm.participants().size()), x + 10, y + 52, UiKit.TEXT, true);
		ctx.drawText(tr, Text.literal("PRIZE: " + UiKit.money(c.prize())), x + 10, y + 66, UiKit.TEXT, true);
		ctx.drawText(tr, Text.literal("PAY TO ENTER:"), x + 10, y + 84, UiKit.MUTED, true);
		ctx.drawText(tr, Text.literal("/pay " + s.payeeName + " " + c.entryPrice()), x + 10, y + 98, UiKit.GOLD_BRIGHT, true);

		if (notice != null && phase == Phase.ACCEPTING && s.notificationsEnabled) {
			long age = System.nanoTime() - noticeStart;
			int alpha = age > NOTICE_NANOS - FADE_NANOS
					? (int) (255L * Math.max(0, NOTICE_NANOS - age) / FADE_NANOS)
					: 255;
			if (alpha > 0) {
				int ny = y + h + 6;
				UiKit.panel(ctx, x, ny, w, 34);
				ctx.drawText(tr, Text.literal("NEW ENTRY!"), x + 10, ny + 6, UiKit.withAlpha(UiKit.GOLD_BRIGHT, alpha), true);
				ctx.drawText(tr, Text.literal(tr.trimToWidth(notice + " has joined the giveaway!", w - 20)),
						x + 10, ny + 18, UiKit.withAlpha(UiKit.TEXT, alpha), true);
			}
		}
	}
}
