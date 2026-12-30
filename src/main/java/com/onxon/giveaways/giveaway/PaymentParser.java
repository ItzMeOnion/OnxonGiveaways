package com.onxon.giveaways.giveaway;

import com.onxon.giveaways.config.Settings;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Turns an incoming chat line into a payment, using the configurable pattern in settings.
 * Only lines that match the pattern count. Typing /pay never counts on its own.
 */
public final class PaymentParser {
	public record Payment(String name, long amount) {}

	private static String cachedSource;
	private static Pattern cachedPattern;

	private PaymentParser() {}

	public static Optional<Payment> parse(String line) {
		Settings s = Settings.get();
		if (!s.autoPaymentDetection || line == null) {
			return Optional.empty();
		}
		Pattern pattern = compile(s.paymentPattern);
		if (pattern == null) {
			return Optional.empty();
		}
		Matcher m = pattern.matcher(line.strip());
		if (m.groupCount() < 2 || !m.find()) {
			return Optional.empty();
		}
		Long amount = parseAmount(m.group(2));
		if (amount == null) {
			return Optional.empty();
		}
		return Optional.of(new Payment(m.group(1), amount));
	}

	public static Long parseAmount(String raw) {
		String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
		if (digits.isEmpty() || digits.length() > 15) {
			return null;
		}
		return Long.parseLong(digits);
	}

	public static boolean isValid(String source) {
		try {
			Pattern.compile(source);
			return true;
		} catch (PatternSyntaxException e) {
			return false;
		}
	}

	private static synchronized Pattern compile(String source) {
		if (source == null) {
			return null;
		}
		if (!source.equals(cachedSource)) {
			cachedSource = source;
			try {
				cachedPattern = Pattern.compile(source);
			} catch (PatternSyntaxException e) {
				cachedPattern = null;
			}
		}
		return cachedPattern;
	}
}
