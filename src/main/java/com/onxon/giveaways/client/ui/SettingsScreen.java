package com.onxon.giveaways.client.ui;

import com.onxon.giveaways.config.Settings;
import com.onxon.giveaways.giveaway.PaymentParser;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Settings: toggles, wheel duration, HUD size and nudge controls.
 * Arrow buttons move the HUD, so no mouse-drag handling is needed.
 */
public final class SettingsScreen extends Screen implements GiveawayScreen {
	private static final int[] PRESETS = {10, 20, 30, 45};

	private ButtonWidget soundButton;
	private ButtonWidget notifButton;
	private ButtonWidget paymentButton;
	private ButtonWidget hudButton;
	private ButtonWidget presetButton;

	public SettingsScreen() {
		super(Text.literal("Settings"));
	}

	private int pw() {
		return Math.min(360, width - 20);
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
		int x = l + 12;
		int bw = w - 24;
		int half = (bw - 6) / 2;
		int quarter = (bw - 9) / 4;

		soundButton = addDrawableChild(UiKit.button(UiKit.onOff("Sound effects", s.soundEnabled), x, 36, bw, 20, () -> {
			Settings st = Settings.get();
			st.soundEnabled = !st.soundEnabled;
			Settings.save();
			soundButton.setMessage(Text.literal(UiKit.onOff("Sound effects", st.soundEnabled)));
		}));
		notifButton = addDrawableChild(UiKit.button(UiKit.onOff("Entry notifications", s.notificationsEnabled), x, 60, bw, 20, () -> {
			Settings st = Settings.get();
			st.notificationsEnabled = !st.notificationsEnabled;
			Settings.save();
			notifButton.setMessage(Text.literal(UiKit.onOff("Entry notifications", st.notificationsEnabled)));
		}));
		paymentButton = addDrawableChild(UiKit.button(UiKit.onOff("Automatic payment detection", s.autoPaymentDetection), x, 84, bw, 20, () -> {
			Settings st = Settings.get();
			st.autoPaymentDetection = !st.autoPaymentDetection;
			Settings.save();
			paymentButton.setMessage(Text.literal(UiKit.onOff("Automatic payment detection", st.autoPaymentDetection)));
		}));
		hudButton = addDrawableChild(UiKit.button(UiKit.onOff("Giveaway HUD", s.hudVisible), x, 108, bw, 20, () -> {
			Settings st = Settings.get();
			st.hudVisible = !st.hudVisible;
			Settings.save();
			hudButton.setMessage(Text.literal(UiKit.onOff("Giveaway HUD", st.hudVisible)));
		}));
		presetButton = addDrawableChild(UiKit.button(presetLabel(), x, 132, bw, 20, () -> {
			Settings st = Settings.get();
			int next = 0;
			for (int i = 0; i < PRESETS.length; i++) {
				if (PRESETS[i] == st.wheelDurationSeconds) {
					next = (i + 1) % PRESETS.length;
				}
			}
			st.wheelDurationSeconds = PRESETS[next];
			Settings.save();
			presetButton.setMessage(Text.literal(presetLabel()));
		}));

		addDrawableChild(UiKit.button("HUD NARROWER", x, 158, half, 20, () -> resizeHud(-20)));
		addDrawableChild(UiKit.button("HUD WIDER", x + half + 6, 158, half, 20, () -> resizeHud(20)));

		addDrawableChild(UiKit.button("LEFT", x, 184, quarter, 20, () -> nudgeHud(-5, 0)));
		addDrawableChild(UiKit.button("UP", x + quarter + 3, 184, quarter, 20, () -> nudgeHud(0, -5)));
		addDrawableChild(UiKit.button("DOWN", x + 2 * (quarter + 3), 184, quarter, 20, () -> nudgeHud(0, 5)));
		addDrawableChild(UiKit.button("RIGHT", x + 3 * (quarter + 3), 184, quarter, 20, () -> nudgeHud(5, 0)));
		addDrawableChild(UiKit.button("RESET HUD POSITION", x, 210, bw, 20, () -> {
			Settings st = Settings.get();
			st.hudX = 8;
			st.hudY = 8;
			st.hudWidth = 190;
			Settings.save();
		}));

		addDrawableChild(UiKit.button("BACK", x, 236, bw, 16, () -> UiKit.mc().setScreen(new HubScreen())));
	}

	private static String presetLabel() {
		return "WHEEL SPIN: " + Settings.get().wheelDurationSeconds + " SECONDS";
	}

	private void nudgeHud(int dx, int dy) {
		Settings st = Settings.get();
		st.hudX = Math.max(0, Math.min(Math.max(0, width - 60), st.hudX + dx));
		st.hudY = Math.max(0, Math.min(Math.max(0, height - 40), st.hudY + dy));
		Settings.save();
	}

	private void resizeHud(int dw) {
		Settings st = Settings.get();
		st.hudWidth = Math.max(160, Math.min(400, st.hudWidth + dw));
		Settings.save();
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		super.render(ctx, mouseX, mouseY, delta);
		Settings s = Settings.get();
		ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("SETTINGS"), width / 2, 8, UiKit.GOLD_BRIGHT);
		ctx.drawText(textRenderer,
				Text.literal("HUD at " + s.hudX + ", " + s.hudY + "  width " + s.hudWidth), left() + 12, 258, UiKit.MUTED, false);
		ctx.drawText(textRenderer,
				Text.literal("Payment pattern: edit settings.json if the chat format changes."), left() + 12, 270, UiKit.MUTED, false);
		if (!PaymentParser.isValid(s.paymentPattern)) {
			ctx.drawText(textRenderer, Text.literal("Payment pattern in settings.json is invalid."), left() + 12, 282, UiKit.RED, false);
		}
	}
}
