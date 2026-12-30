package com.onxon.giveaways.client.ui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the raffle wheel as horizontal scanlines of DrawContext.fill calls.
 * This uses only the stable 2D API, so no custom GPU pipeline is needed.
 */
public final class WheelRenderer {
	private static final int ROW = 2;
	/** Above this many entries, wedges are too narrow for readable labels. */
	private static final int MAX_LABELS = 24;

	private WheelRenderer() {}

	public static void draw(DrawContext ctx, TextRenderer tr, int cx, int cy, int radius,
			double rotation, List<String> names, int highlight, float pulse) {
		int n = names.size();
		double s = 360.0 / n;

		fillDisc(ctx, cx, cy, radius + 12, UiKit.withAlpha(UiKit.GOLD, (int) (30 + 60 * pulse)));
		fillDisc(ctx, cx, cy, radius + 5, UiKit.GOLD);

		for (int dy = -radius; dy < radius; dy += ROW) {
			double y = dy + ROW / 2.0;
			double half = Math.sqrt(Math.max(0.0, (double) radius * radius - y * y));
			List<Double> cuts = new ArrayList<>();
			List<Double> separators = new ArrayList<>();
			cuts.add(-half);
			cuts.add(half);
			for (int k = 0; k < n; k++) {
				double g = Math.toRadians(k * s + rotation);
				double c = Math.cos(g);
				// The boundary ray only reaches this row on its own half-line.
				if (Math.abs(c) < 1e-9 || -y / c <= 0) {
					continue;
				}
				double x = -y * Math.tan(g);
				if (Math.abs(x) < half) {
					cuts.add(x);
					separators.add(x);
				}
			}
			cuts.sort(Double::compare);
			for (int i = 0; i + 1 < cuts.size(); i++) {
				double a = cuts.get(i);
				double b = cuts.get(i + 1);
				if (b - a < 0.5) {
					continue;
				}
				double mid = (a + b) / 2.0;
				double localDeg = normalise(Math.toDegrees(Math.atan2(mid, -y)) - rotation);
				int idx = Math.min(n - 1, (int) Math.floor(localDeg / s));
				ctx.fill(cx + round(a), cy + dy, cx + round(b), cy + dy + ROW,
						sectionColour(idx, n, idx == highlight, pulse));
			}
			for (double x : separators) {
				int px = cx + round(x);
				ctx.fill(px - 1, cy + dy, px + 1, cy + dy + ROW, UiKit.GOLD);
			}
		}

		fillDisc(ctx, cx, cy, radius / 7 + 3, UiKit.GOLD);
		fillDisc(ctx, cx, cy, radius / 7, UiKit.VOID);

		if (n <= MAX_LABELS) {
			double labelRadius = radius * 0.7;
			double arcAtLabel = 2 * labelRadius * Math.sin(Math.toRadians(s / 2));
			int maxWidth = (int) Math.max(14, Math.min(radius * 0.7, arcAtLabel * 0.92));
			for (int k = 0; k < n; k++) {
				double rad = Math.toRadians((k + 0.5) * s + rotation);
				String label = tr.trimToWidth(names.get(k), maxWidth);
				int lx = cx + (int) Math.round(Math.sin(rad) * labelRadius);
				int ly = cy - (int) Math.round(Math.cos(rad) * labelRadius) - 4;
				ctx.drawCenteredTextWithShadow(tr, Text.literal(label), lx, ly,
						k == highlight ? UiKit.VOID : UiKit.TEXT);
			}
		}
	}

	/** Gold pointer at the top of the wheel, pulsing when the wheel has landed. */
	public static void drawPointer(DrawContext ctx, int cx, int cy, int radius, float pulse) {
		int base = cy - radius - 14;
		int tip = cy - radius + 14;
		int colour = UiKit.blend(UiKit.GOLD, UiKit.GOLD_BRIGHT, pulse);
		for (int py = base; py <= tip; py++) {
			double t = (py - base) / (double) (tip - base);
			int half = (int) Math.round(14 * (1 - t)) + 2;
			ctx.fill(cx - half, py, cx + half + 1, py + 1, colour);
		}
	}

	private static int sectionColour(int idx, int n, boolean highlight, float pulse) {
		int base;
		if (n > 2 && n % 2 == 1 && idx == n - 1) {
			base = UiKit.NAVY;
		} else {
			base = idx % 2 == 0 ? UiKit.CHARCOAL : UiKit.PURPLE;
		}
		return highlight ? UiKit.blend(base, UiKit.GOLD_BRIGHT, 0.45f + 0.35f * pulse) : base;
	}

	private static void fillDisc(DrawContext ctx, int cx, int cy, int r, int colour) {
		for (int dy = -r; dy <= r; dy++) {
			int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
			ctx.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, colour);
		}
	}

	private static int round(double v) {
		return (int) Math.round(v);
	}

	private static double normalise(double d) {
		double r = d % 360.0;
		return r < 0 ? r + 360.0 : r;
	}
}
