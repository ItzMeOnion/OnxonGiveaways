package com.onxon.giveaways.client.ui;

import com.onxon.giveaways.config.Settings;
import com.onxon.giveaways.giveaway.GiveawayManager;
import com.onxon.giveaways.giveaway.ParticipantManager;
import com.onxon.giveaways.giveaway.ParticipantManager.Participant;
import com.onxon.giveaways.giveaway.ParticipantManager.Rejection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Participant list: search, remove, manual add, rejected payments and CSV export. */
public final class ParticipantsScreen extends Screen implements GiveawayScreen {
	private static final int ROWS = 9;
	private static final int ROW_H = 18;
	private static final int ROW_TOP = 62;
	private static final int FOOTER_Y = ROW_TOP + ROWS * ROW_H + 8;

	private String search = "";
	private boolean showRejected;
	private int page;
	private TextFieldWidget searchField;
	private TextFieldWidget addField;

	public ParticipantsScreen() {
		super(Text.literal("Participants"));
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
		UiKit.panel(ctx, left(), 30, pw(), FOOTER_Y + 80 - 30);
	}

	private List<Participant> filtered() {
		String q = search.trim().toLowerCase(Locale.ROOT);
		List<Participant> all = GiveawayManager.get().participants().snapshot();
		if (q.isEmpty()) {
			return all;
		}
		return all.stream().filter(p -> p.name().toLowerCase(Locale.ROOT).contains(q)).toList();
	}

	private static int pages(int total) {
		return Math.max(1, (total + ROWS - 1) / ROWS);
	}

	@Override
	protected void init() {
		GiveawayManager gm = GiveawayManager.get();
		int l = left();
		int w = pw();
		boolean editable = gm.canEditParticipants() && !showRejected;

		searchField = addDrawableChild(new TextFieldWidget(textRenderer, l + 12, 38, w - 24, 18, Text.literal("Search")));
		searchField.setMaxLength(32);
		searchField.setText(search);
		// Set the listener after setText, so restoring the text does not trigger a rebuild loop.
		searchField.setChangedListener(text -> {
			search = text;
			page = 0;
			clearAndInit();
		});
		setInitialFocus(searchField);

		List<Participant> view = filtered();
		List<Rejection> rejected = gm.participants().rejections();
		int total = showRejected ? rejected.size() : view.size();
		int pages = pages(total);
		if (page >= pages) {
			page = pages - 1;
		}
		int start = page * ROWS;

		if (editable) {
			for (int i = 0; i < ROWS && start + i < view.size(); i++) {
				final String name = view.get(start + i).name();
				addDrawableChild(UiKit.button("REMOVE", l + w - 72, ROW_TOP + i * ROW_H + 1, 60, 16, () -> {
					if (GiveawayManager.get().removeParticipant(name)) {
						UiKit.feedback("Removed " + name + ".");
					}
					clearAndInit();
				}));
			}
			addField = addDrawableChild(new TextFieldWidget(textRenderer, l + 12, FOOTER_Y + 26, w - 110, 18, Text.literal("Username")));
			addField.setMaxLength(16);
			addDrawableChild(UiKit.button("ADD", l + w - 90, FOOTER_Y + 26, 78, 18, this::addManually));
		}

		addDrawableChild(UiKit.button("PREV", l + 12, FOOTER_Y, 70, 18, () -> {
			if (page > 0) {
				page--;
				clearAndInit();
			}
		}));
		addDrawableChild(UiKit.button("NEXT", l + w - 82, FOOTER_Y, 70, 18, () -> {
			if (page < pages(total) - 1) {
				page++;
				clearAndInit();
			}
		}));
		addDrawableChild(UiKit.button(showRejected ? "SHOW PARTICIPANTS" : "SHOW REJECTED (" + rejected.size() + ")",
				l + 12, FOOTER_Y + 52, 150, 18, () -> {
					showRejected = !showRejected;
					page = 0;
					clearAndInit();
				}));
		addDrawableChild(UiKit.button("EXPORT CSV", l + 170, FOOTER_Y + 52, 110, 18, this::exportCsv));
		addDrawableChild(UiKit.button("BACK", l + w - 82, FOOTER_Y + 52, 70, 18,
				() -> UiKit.mc().setScreen(new HubScreen())));
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		int l = left();
		int w = pw();
		int cx = width / 2;
		GiveawayManager gm = GiveawayManager.get();

		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal("PARTICIPANTS (" + gm.participants().size() + ")"), cx, 12, UiKit.GOLD_BRIGHT);

		int total;
		if (showRejected) {
			List<Rejection> rej = gm.participants().rejections();
			total = rej.size();
			int start = page * ROWS;
			for (int i = 0; i < ROWS && start + i < rej.size(); i++) {
				Rejection r = rej.get(start + i);
				int y = ROW_TOP + i * ROW_H + 5;
				ctx.drawText(textRenderer, Text.literal(r.name()), l + 12, y, UiKit.TEXT, false);
				ctx.drawText(textRenderer, Text.literal(UiKit.money(r.amount())), l + (int) (w * 0.42), y, UiKit.MUTED, false);
				ctx.drawText(textRenderer, Text.literal(r.reason()), l + (int) (w * 0.62), y, UiKit.RED, false);
			}
			if (rej.isEmpty()) {
				ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("No rejected payments."), cx, ROW_TOP + 40, UiKit.MUTED);
			}
		} else {
			List<Participant> view = filtered();
			total = view.size();
			int start = page * ROWS;
			for (int i = 0; i < ROWS && start + i < view.size(); i++) {
				Participant p = view.get(start + i);
				int y = ROW_TOP + i * ROW_H + 5;
				ctx.drawText(textRenderer, Text.literal(p.name()), l + 12, y, UiKit.TEXT, false);
				ctx.drawText(textRenderer, Text.literal(UiKit.money(p.amountPaid())), l + (int) (w * 0.42), y, UiKit.MUTED, false);
				ctx.drawText(textRenderer, Text.literal("#" + p.entryNumber() + (p.manual() ? " (manual)" : "")),
						l + (int) (w * 0.62), y, UiKit.MUTED, false);
			}
			if (view.isEmpty()) {
				ctx.drawCenteredTextWithShadow(textRenderer,
						Text.literal(search.isBlank() ? "No participants yet." : "No matches."), cx, ROW_TOP + 40, UiKit.MUTED);
			}
		}

		ctx.drawCenteredTextWithShadow(textRenderer,
				Text.literal("Page " + (page + 1) + " / " + pages(total)), cx, FOOTER_Y + 5, UiKit.MUTED);
		if (!gm.canEditParticipants() && !showRejected) {
			ctx.drawCenteredTextWithShadow(textRenderer,
					Text.literal("The list is frozen for this giveaway."), cx, FOOTER_Y + 30, UiKit.MUTED);
		}
	}

	private void addManually() {
		String name = addField == null ? "" : addField.getText().trim();
		ParticipantManager.Result result = GiveawayManager.get().addManually(name);
		switch (result) {
			case ADDED -> UiKit.feedback("Added " + name + ".");
			case DUPLICATE -> UiKit.feedback(name + " has already entered.");
			case FULL -> UiKit.feedback("The giveaway is full.");
			case ENTRIES_CLOSED -> UiKit.feedback("Entries are closed.");
			default -> UiKit.feedback("Enter a valid username.");
		}
		clearAndInit();
	}

	private void exportCsv() {
		List<String> lines = new ArrayList<>();
		lines.add("entry_number,username,amount_paid,entered_at_utc,manual");
		for (Participant p : GiveawayManager.get().participants().snapshot()) {
			lines.add(p.entryNumber() + "," + p.name() + "," + p.amountPaid() + ","
					+ Instant.ofEpochMilli(p.enteredAtMillis()) + "," + p.manual());
		}
		Path file = Settings.configDir().resolve("participants-" + System.currentTimeMillis() + ".csv");
		try {
			Files.write(file, lines, StandardCharsets.UTF_8);
			UiKit.feedback("Exported " + (lines.size() - 1) + " participants to " + file.getFileName() + ".");
		} catch (IOException e) {
			UiKit.feedback("Export failed: " + e.getMessage());
		}
	}
}
