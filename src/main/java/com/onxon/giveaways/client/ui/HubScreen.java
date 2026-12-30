package com.onxon.giveaways.client.ui;

import com.onxon.giveaways.client.OnxonGiveawaysClient;
import com.onxon.giveaways.giveaway.GiveawayManager;
import com.onxon.giveaways.giveaway.GiveawayManager.Phase;
import com.onxon.giveaways.giveaway.History;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Main dashboard: statistics, the current giveaway, and navigation. */
public final class HubScreen extends Screen implements GiveawayScreen {
	public HubScreen() {
		super(Text.literal("Onxon's Giveaways"));
	}

	private int pw() {
		return Math.min(440, width - 20);
	}

	private int left() {
		return width / 2 - pw() / 2;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		UiKit.backdrop(ctx, width, height);
		UiKit.panel(ctx, left(), 34, pw(), 62);
		UiKit.panel(ctx, left(), 106, pw(), 84);
	}

	@Override
	protected void init() {
		int l = left();
		int w = pw();
		int half = (w - 30) / 2;
		int third = (w - 40) / 3;

		addDrawableChild(UiKit.button("CLOSE ENTRIES", l + 10, 166, third, 20,
				() -> {
					GiveawayManager.get().closeEntries();
					UiKit.feedback("Entries closed.");
				}));
		addDrawableChild(UiKit.button("START RAFFLE", l + 20 + third, 166, third, 20,
				() -> OnxonGiveawaysClient.startRaffle(UiKit.mc())));
		addDrawableChild(UiKit.button("CANCEL GIVEAWAY", l + 30 + 2 * third, 166, third, 20, () -> {
			if (GiveawayManager.get().cancel()) {
				UiKit.feedback("Giveaway cancelled.");
			} else {
				UiKit.feedback("A raffle in progress cannot be cancelled.");
			}
		}));

		addDrawableChild(UiKit.button("CREATE GIVEAWAY", l + 10, 200, half, 20,
				() -> UiKit.mc().setScreen(new SetupScreen())));
		addDrawableChild(UiKit.button("PARTICIPANTS", l + 20 + half, 200, half, 20,
				() -> UiKit.mc().setScreen(new ParticipantsScreen())));
		addDrawableChild(UiKit.button("HISTORY", l + 10, 226, half, 20,
				() -> UiKit.mc().setScreen(new HistoryScreen())));
		addDrawableChild(UiKit.button("SETTINGS", l + 20 + half, 226, half, 20,
				() -> UiKit.mc().setScreen(new SettingsScreen())));
		addDrawableChild(UiKit.button("CLOSE", width / 2 - 60, 256, 120, 20,
				() -> UiKit.mc().setScreen(null)));
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		int l = left();
		int w = pw();
		int cx = width / 2;

		UiKit.scaledCentered(ctx, textRenderer, "ONXON'S GIVEAWAYS", cx, 10, 2f, UiKit.GOLD_BRIGHT);

		History.Stats st = History.stats();
		String[][] stats = {
				{"GIVEAWAYS HOSTED", String.valueOf(st.giveaways())},
				{"TOTAL PARTICIPANTS", String.valueOf(st.participantsTotal())},
				{"MONEY COLLECTED", "$" + UiKit.money(st.collected())},
				{"LAST WINNER", st.lastWinner() == null ? "-" : st.lastWinner()},
				{"SUCCESSFUL RAFFLES", String.valueOf(st.successfulRaffles())},
				{"PRIZES AWARDED", "$" + UiKit.money(st.prizesAwarded())}
		};
		int colW = (w - 24) / 3;
		for (int i = 0; i < stats.length; i++) {
			int x = l + 12 + (i % 3) * colW;
			int y = 42 + (i / 3) * 28;
			ctx.drawText(textRenderer, Text.literal(stats[i][0]), x, y, UiKit.MUTED, false);
			ctx.drawText(textRenderer, Text.literal(stats[i][1]), x, y + 10, UiKit.TEXT, true);
		}

		GiveawayManager gm = GiveawayManager.get();
		Phase phase = gm.phase();
		GiveawayManager.Config c = gm.config();
		ctx.drawText(textRenderer, Text.literal("CURRENT GIVEAWAY"), l + 12, 112, UiKit.GOLD, true);
		ctx.drawText(textRenderer, Text.literal(phaseLabel(phase)), l + 12, 124, UiKit.TEXT, false);
		if (c != null) {
			String timer = phase == Phase.ACCEPTING
					? "Time left " + UiKit.formatDuration(gm.remainingMillis())
					: "Entries closed";
			ctx.drawText(textRenderer,
					Text.literal(timer + "  |  Participants " + gm.participants().size()),
					l + 12, 136, UiKit.MUTED, false);
			ctx.drawText(textRenderer,
					Text.literal("Prize $" + UiKit.money(c.prize()) + "  |  Entry price " + UiKit.money(c.entryPrice())),
					l + 12, 148, UiKit.MUTED, false);
		}
	}

	private static String phaseLabel(Phase phase) {
		return switch (phase) {
			case IDLE -> "No giveaway running.";
			case ACCEPTING -> "Accepting entries.";
			case CLOSED -> "Entries closed, ready for the raffle.";
			case RAFFLE -> "Raffle in progress.";
			case FINISHED -> "Finished. Winner saved to history.";
		};
	}
}
