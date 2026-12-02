//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The bracketed tags on Lockette signs: [Private], [More Users], [Everyone], [Operators], [Timer:n],
 * in English and in the language of the strings file.
 */
public final class SignTags {
	public enum Tag {
		PRIVATE,
		MORE_USERS
	}

	private final String privateTag;
	private final String moreUsersTag;
	private final String everyoneTag;
	private final String operatorsTag;
	private final String timerWord;

	/**
	 * @param altPrivate   the localized word for Private, without brackets
	 * @param altMoreUsers the localized words for More Users
	 * @param altEveryone  the localized word for Everyone
	 * @param altOperators the localized word for Operators
	 * @param altTimer     the localized word for Timer
	 */
	public SignTags(String altPrivate, String altMoreUsers, String altEveryone, String altOperators, String altTimer) {
		this.privateTag = "[" + altPrivate + "]";
		this.moreUsersTag = "[" + altMoreUsers + "]";
		this.everyoneTag = "[" + altEveryone + "]";
		this.operatorsTag = "[" + altOperators + "]";
		this.timerWord = altTimer;
	}

	/**
	 * @return the line without colors and surrounding spaces ("" for null).
	 */
	@NotNull
	public static String clean(@Nullable String line) {
		return (line == null) ? "" : ChatColor.stripColor(line).trim();
	}

	/**
	 * @return true for "[anything]".
	 */
	public static boolean isBracketed(@NotNull String cleaned) {
		return cleaned.length() >= 2 && cleaned.charAt(0) == '[' && cleaned.charAt(cleaned.length() - 1) == ']';
	}

	/**
	 * @return the tag of a sign's first line, or null.
	 */
	@Nullable
	public Tag tagOf(@Nullable String line0) {
		String text = clean(line0);
		if (text.equalsIgnoreCase("[Private]") || text.equalsIgnoreCase(this.privateTag)) {
			return Tag.PRIVATE;
		}
		if (text.equalsIgnoreCase("[More Users]") || text.equalsIgnoreCase(this.moreUsersTag)) {
			return Tag.MORE_USERS;
		}
		return null;
	}

	@Nullable
	public Tag tagOf(@NotNull Sign sign) {
		return tagOf(sign.getLine(0));
	}

	/**
	 * @return the tag of the sign at this block, or null if it is not a Lockette sign.
	 */
	@Nullable
	public Tag tagOf(@NotNull Block block) {
		BlockState state = block.getState();
		return (state instanceof Sign) ? tagOf((Sign) state) : null;
	}

	public boolean isEveryone(@Nullable String line) {
		String text = clean(line);
		return text.equalsIgnoreCase("[Everyone]") || text.equalsIgnoreCase(this.everyoneTag);
	}

	public boolean isOperators(@Nullable String line) {
		String text = clean(line);
		return text.equalsIgnoreCase("[Operators]") || text.equalsIgnoreCase(this.operatorsTag);
	}

	/**
	 * @return true for [Timer] or [Timer:n].
	 */
	public boolean isTimer(@Nullable String line) {
		return timerValue(clean(line), Integer.MIN_VALUE) != null;
	}

	/**
	 * @return the door timer of a [Private] sign in seconds (lines 2 and 3): n for [Timer:n],
	 * the default for [Timer] or no timer.
	 */
	public int getTimer(@NotNull Sign sign, int defaultValue) {
		for (int i = 2; i <= 3; i++) {
			Integer value = timerValue(clean(sign.getLine(i)), defaultValue);
			if (value != null) {
				return value;
			}
		}
		return defaultValue;
	}

	@Nullable
	private Integer timerValue(String text, int defaultValue) {
		if (!isBracketed(text)) {
			return null;
		}
		String inner = text.substring(1, text.length() - 1);
		int colon = inner.indexOf(':');
		String word = (colon < 0 ? inner : inner.substring(0, colon)).trim();
		if (!word.equalsIgnoreCase("Timer") && !word.equalsIgnoreCase(this.timerWord)) {
			return null;
		}
		if (colon < 0) {
			return defaultValue;
		}
		// keep only the digits, e.g. [Timer: 5s] -> 5
		StringBuilder digits = new StringBuilder();
		for (char c : inner.substring(colon + 1).toCharArray()) {
			if (Character.isDigit(c)) {
				digits.append(c);
			} else if (digits.length() > 0) {
				break;
			}
		}
		try {
			return digits.length() == 0 ? defaultValue : Integer.parseInt(digits.toString());
		} catch (NumberFormatException e) {
			return defaultValue;
		}
	}

	/**
	 * @return the localized [Private] tag, to write on new signs.
	 */
	@NotNull
	public String getPrivateTag() {
		return this.privateTag;
	}

	@NotNull
	public String getMoreUsersTag() {
		return this.moreUsersTag;
	}

	@NotNull
	public String getEveryoneTag() {
		return this.everyoneTag;
	}

	@NotNull
	public String getOperatorsTag() {
		return this.operatorsTag;
	}
}
