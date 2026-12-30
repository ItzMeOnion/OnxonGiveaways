package com.onxon.giveaways.client.ui;

import com.onxon.giveaways.giveaway.History;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Saved giveaways, newest first, with running totals. */
public final class HistoryScreen extends Screen implements GiveawayScreen {
	private static final int PER_PAGE = 6;
	private static final int ROW_TOP = 62;
	private static final int ROW_H = 34;
	private static final int FOOTER_Y = ROW_TOP + PER_PAGE * ROW_H + 6;
	private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

	private int page;

	public HistoryScreen() {
		super(Text.literal("History"));
	}

	private int pw() {
		return Math.min(440, width - 20);
	}

	private int left() {
		return width / 2 - pw() / 2;
	}

	private static int pages(int total) {
		return Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		UiKit.backdrop(ctx, width, height);
		UiKit.panel(ctx, left(), 30, pw(), FOOTER_Y + 26 - 30);
	}

	@Override
	protected void init() {
		int l = left();
		int w = pw();
		int total = History.all().size();
		int pages = pages(total);
		if (page >= pages) {
			page = pages - 1;
		}
		addDrawableChild(UiKit.button("PREV", l + 12, FOOTER_Y, 70, 18, () -> {
			if (page > 0) {
				page--;
				clearAndInit();
			}
		}));
		addDrawableChild(UiKit.button("NEXT", l + w - 82, FOOTER_Y, 70, 18, () -> {
			if (page < pages(History.all().size()) - 1) {
				page++;
				clearAndInit();
			}
		}));
		addDrawableChild(UiKit.button("BACK", width / 2 - 40, FOOTER_Y, 80, 18,
				() -> UiKit.mc().setScreen(new HubScreen())));
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		int l = left();
		int w = pw();
		int cx = width / 2;
		History.Stats st = History.stats();
		List<History.Entry> all = History.all();

		ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("GIVEAWAY HISTORY"), cx, 12, UiKit.GOLD_BRIGHT);
		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal("Giveaways " + st.giveaways() + "   Participants " + st.participantsTotal()
						+ "   Raffles " + st.successfulRaffles()), cx, 36, UiKit.TEXT);
		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal("Collected $" + UiKit.money(st.collected()) + "   Prizes $" + UiKit.money(st.prizesAwarded())
						+ "   Last winner " + (st.lastWinner() == null ? "-" : st.lastWinner())), cx, 48, UiKit.MUTED);

		if (all.isEmpty()) {
			ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("No giveaways saved yet."), cx, ROW_TOP + 40, UiKit.MUTED);
		}

		int start = page * PER_PAGE;
		for (int i = 0; i < PER_PAGE && start + i < all.size(); i++) {
			History.Entry e = all.get(start + i);
			int y = ROW_TOP + i * ROW_H;
			String date = FMT.format(Instant.ofEpochMilli(e.timestampMillis()));
			ctx.drawText(textRenderer, Text.literal(textRenderer.trimToWidth(e.title(), w - 150)), l + 12, y + 2, UiKit.TEXT, false);
			ctx.drawText(textRenderer, Text.literal(date), l + w - 12 - textRenderer.getWidth(date), y + 2, UiKit.MUTED, false);
			ctx.drawText(textRenderer,
					Text.literal("Winner " + (e.winner() == null ? "none" : e.winner())
							+ "  |  Prize $" + UiKit.money(e.prize())
							+ "  |  Players " + e.participantCount()
							+ "  |  Price " + UiKit.money(e.entryPrice())), l + 12, y + 14, UiKit.MUTED, false);
			ctx.fill(l + 12, y + ROW_H - 3, l + w - 12, y + ROW_H - 2, UiKit.withAlpha(UiKit.GOLD, 60));
		}

		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal("Page " + (page + 1) + " / " + pages(all.size())), cx, FOOTER_Y + 5, UiKit.MUTED);
	}
}
