package com.onxon.giveaways.client.ui;

import com.onxon.giveaways.config.Settings;
import com.onxon.giveaways.giveaway.GiveawayManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;

import java.util.Locale;

/** Shared palette and drawing helpers for the giveaway interface. */
public final class UiKit {
	public static final int VOID = 0xFF050506;
	public static final int PANEL_EDGE = 0xFF3A3322;
	public static final int GOLD = 0xFFD4AF37;
	public static final int GOLD_BRIGHT = 0xFFFFE28A;
	public static final int TEXT = 0xFFF4F4F6;
	public static final int MUTED = 0xFF9A9AA6;
	public static final int GREEN = 0xFF5FD38D;
	public static final int RED = 0xFFE5484D;
	public static final int CHARCOAL = 0xFF26262E;
	public static final int PURPLE = 0xFF3D1F63;
	public static final int NAVY = 0xFF16295E;

	private UiKit() {}

	public static MinecraftClient mc() {
		return MinecraftClient.getInstance();
	}

	public static void backdrop(DrawContext ctx, int w, int h) {
		ctx.fillGradient(0, 0, w, h, 0xF8101018, 0xF8020203);
	}

	/** Dark gradient panel with a gold top edge and a soft outer glow. */
	public static void panel(DrawContext ctx, int x, int y, int w, int h) {
		ctx.fill(x - 2, y - 2, x + w + 2, y + h + 2, withAlpha(GOLD, 35));
		ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, PANEL_EDGE);
		ctx.fillGradient(x, y, x + w, y + h, 0xEE1C1C24, 0xEE0C0C10);
		ctx.fill(x, y, x + w, y + 1, GOLD);
	}

	public static ButtonWidget button(String label, int x, int y, int w, int h, Runnable action) {
		return ButtonWidget.builder(Text.literal(label), b -> action.run()).dimensions(x, y, w, h).build();
	}

	/** Draws text at a larger size by scaling the matrix stack. */
	public static void scaledCentered(DrawContext ctx, TextRenderer tr, String text, int cx, int y, float scale, int colour) {
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().scale(scale, scale);
		ctx.drawCenteredTextWithShadow(tr, Text.literal(text), (int) (cx / scale), (int) (y / scale), colour);
		ctx.getMatrices().popMatrix();
	}

	public static void feedback(String message) {
		MinecraftClient mc = mc();
		if (mc.player != null) {
			mc.player.sendMessage(Text.literal("[Giveaways] " + message), false);
		}
	}

	public static void copy(String text) {
		mc().keyboard.setClipboard(text);
	}

	public static void sound(SoundEvent event, float pitch) {
		if (!Settings.get().soundEnabled) {
			return;
		}
		mc().getSoundManager().play(PositionedSoundInstance.master(event, pitch));
	}

	/** Overload for sound constants that are registry references rather than plain sound events. */
	public static void sound(RegistryEntry<SoundEvent> event, float pitch) {
		if (!Settings.get().soundEnabled) {
			return;
		}
		mc().getSoundManager().play(PositionedSoundInstance.master(event, pitch));
	}

	public static String title() {
		GiveawayManager.Config c = GiveawayManager.get().config();
		return c == null ? Settings.get().giveawayTitle : c.title();
	}

	/** Accepts "1,000,000", "1000000" or " 100 000 ". Returns null if the text is not a whole number. */
	public static Long parseNumber(String raw) {
		if (raw == null) {
			return null;
		}
		String digits = raw.replace(",", "").replace(" ", "").trim();
		if (!digits.matches("\\d{1,15}")) {
			return null;
		}
		return Long.parseLong(digits);
	}

	public static String money(long value) {
		return String.format(Locale.US, "%,d", value);
	}

	public static String formatDuration(long millis) {
		long total = Math.max(0, millis / 1000);
		long h = total / 3600;
		long m = (total % 3600) / 60;
		long s = total % 60;
		return h > 0
				? String.format(Locale.US, "%d:%02d:%02d", h, m, s)
				: String.format(Locale.US, "%02d:%02d", m, s);
	}

	public static int withAlpha(int argb, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (argb & 0x00FFFFFF);
	}

	/** Linear blend of two opaque colours. */
	public static int blend(int from, int to, float t) {
		float k = Math.max(0f, Math.min(1f, t));
		int r = (int) (((from >> 16) & 0xFF) * (1 - k) + ((to >> 16) & 0xFF) * k);
		int g = (int) (((from >> 8) & 0xFF) * (1 - k) + ((to >> 8) & 0xFF) * k);
		int b = (int) ((from & 0xFF) * (1 - k) + (to & 0xFF) * k);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	public static String onOff(String label, boolean value) {
		return label + ": " + (value ? "ON" : "OFF");
	}
}
