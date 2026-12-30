package com.onxon.giveaways.client.ui;

import com.onxon.giveaways.config.Settings;
import com.onxon.giveaways.giveaway.GiveawayManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Giveaway setup: title, prize, entry price, duration, participant limit and wheel length. */
public final class SetupScreen extends Screen implements GiveawayScreen {
	private static final int[] PRESETS = {10, 20, 30, 45};
	private static final long[] UNITS = {1L, 60L, 3600L};
	private static final String[] UNIT_NAMES = {"SECONDS", "MINUTES", "HOURS"};
	private static final String DEFAULT_TITLE = "ONXON'S DONUTSMP GIVEAWAY";

	private TextFieldWidget titleField;
	private TextFieldWidget prizeField;
	private TextFieldWidget priceField;
	private TextFieldWidget durationField;
	private TextFieldWidget maxField;
	private ButtonWidget unitButton;
	private ButtonWidget presetButton;
	private int unitIndex;
	private int presetIndex;
	private String error = "";

	public SetupScreen() {
		super(Text.literal("Create Giveaway"));
	}

	private int pw() {
		return Math.min(400, width - 20);
	}

	private int left() {
		return width / 2 - pw() / 2;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		UiKit.backdrop(ctx, width, height);
		UiKit.panel(ctx, left(), 22, pw(), 262);
	}

	@Override
	protected void init() {
		Settings s = Settings.get();
		int l = left();
		int w = pw();
		int fw = w - 24;
		int colW = (w - 36) / 2;
		int col1 = l + 12;
		int col2 = l + 24 + colW;

		titleField = field(col1, 42, fw, s.giveawayTitle);
		titleField.setMaxLength(60);
		prizeField = field(col1, 82, colW, String.valueOf(s.prize));
		priceField = field(col2, 82, colW, String.valueOf(s.entryPrice));

		unitIndex = s.durationSeconds > 0 && s.durationSeconds % 3600 == 0 ? 2
				: s.durationSeconds > 0 && s.durationSeconds % 60 == 0 ? 1 : 0;
		durationField = field(col1, 122, colW - 96, String.valueOf(s.durationSeconds / UNITS[unitIndex]));
		unitButton = addDrawableChild(UiKit.button(UNIT_NAMES[unitIndex], col1 + colW - 90, 122, 90, 20, () -> {
			unitIndex = (unitIndex + 1) % UNIT_NAMES.length;
			unitButton.setMessage(Text.literal(UNIT_NAMES[unitIndex]));
		}));

		maxField = field(col1, 162, colW, String.valueOf(s.maxParticipants));

		presetIndex = 2;
		for (int i = 0; i < PRESETS.length; i++) {
			if (PRESETS[i] == s.wheelDurationSeconds) {
				presetIndex = i;
			}
		}
		presetButton = addDrawableChild(UiKit.button(presetLabel(), col2, 162, colW, 20, () -> {
			presetIndex = (presetIndex + 1) % PRESETS.length;
			presetButton.setMessage(Text.literal(presetLabel()));
		}));

		addDrawableChild(UiKit.button("START GIVEAWAY", l + 12, 226, fw, 22, this::start));
		addDrawableChild(UiKit.button("BACK", l + 12, 254, fw, 16,
				() -> UiKit.mc().setScreen(new HubScreen())));
	}

	private TextFieldWidget field(int x, int y, int w, String value) {
		TextFieldWidget f = addDrawableChild(new TextFieldWidget(textRenderer, x, y, w, 20, Text.literal(value)));
		f.setMaxLength(24);
		f.setText(value);
		return f;
	}

	private String presetLabel() {
		return "WHEEL: " + PRESETS[presetIndex] + " SECONDS";
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		int l = left();
		int w = pw();
		int colW = (w - 36) / 2;
		int col1 = l + 12;
		int col2 = l + 24 + colW;

		ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("CREATE GIVEAWAY"), width / 2, 8, UiKit.GOLD_BRIGHT);
		ctx.drawText(textRenderer, Text.literal("GIVEAWAY TITLE"), col1, 30, UiKit.MUTED, false);
		ctx.drawText(textRenderer, Text.literal("PRIZE (MONEY)"), col1, 70, UiKit.MUTED, false);
		ctx.drawText(textRenderer, Text.literal("ENTRY PRICE"), col2, 70, UiKit.MUTED, false);
		ctx.drawText(textRenderer, Text.literal("ENTRY DURATION"), col1, 110, UiKit.MUTED, false);
		ctx.drawText(textRenderer, Text.literal("MAX PARTICIPANTS (0 = UNLIMITED)"), col1, 150, UiKit.MUTED, false);
		ctx.drawText(textRenderer, Text.literal("WHEEL SPIN DURATION"), col2, 150, UiKit.MUTED, false);

		Long price = UiKit.parseNumber(priceField.getText());
		Long prize = UiKit.parseNumber(prizeField.getText());
		String summary = price == null || prize == null
				? "Enter a prize and entry price to preview the payment line."
				: "Players pay: /pay " + Settings.get().payeeName + " " + price + "   Prize: $" + UiKit.money(prize);
		ctx.drawText(textRenderer, Text.literal(summary), col1, 192, UiKit.TEXT, false);
		if (!error.isEmpty()) {
			ctx.drawText(textRenderer, Text.literal(error), col1, 206, UiKit.RED, false);
		}
	}

	private void start() {
		Long prize = UiKit.parseNumber(prizeField.getText());
		Long price = UiKit.parseNumber(priceField.getText());
		Long value = UiKit.parseNumber(durationField.getText());
		Long max = UiKit.parseNumber(maxField.getText());
		String title = titleField.getText().trim();
		if (title.isEmpty()) {
			title = DEFAULT_TITLE;
		}

		if (prize == null || prize <= 0) {
			error = "Enter a prize above zero.";
			return;
		}
		if (price == null || price <= 0) {
			error = "Enter an entry price above zero.";
			return;
		}
		if (value == null || value <= 0) {
			error = "Enter an entry duration above zero.";
			return;
		}
		long seconds = value * UNITS[unitIndex];
		if (seconds > 86_400L) {
			error = "The entry window can be at most 24 hours.";
			return;
		}
		if (max == null || max > 100_000L) {
			error = "Max participants must be a number (0 = unlimited).";
			return;
		}

		Settings s = Settings.get();
		s.giveawayTitle = title;
		s.prize = prize;
		s.entryPrice = price;
		s.durationSeconds = (int) seconds;
		s.maxParticipants = max.intValue();
		s.wheelDurationSeconds = PRESETS[presetIndex];
		Settings.save();

		if (!GiveawayManager.get().openEntries(title, prize, price, seconds, max.intValue())) {
			error = "A giveaway is already running. Cancel it from the dashboard first.";
			return;
		}
		UiKit.feedback("Entries are open! Players pay: /pay " + s.payeeName + " " + price);
		UiKit.mc().setScreen(null);
	}
}
