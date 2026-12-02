//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.store;

import org.bukkit.ChatColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The player behind one line of a Lockette sign: the name that was written and the player's UUID.
 * <p>
 * A record only counts while the line still shows that name, so a sign whose text was changed by other
 * means (another plugin, WorldEdit) is never trusted with an old UUID.
 */
public final class LineRecord {
	private final String name;
	private final UUID uuid;

	public LineRecord(@NotNull String name, @NotNull UUID uuid) {
		this.name = name;
		this.uuid = uuid;
	}

	@NotNull
	public String getName() {
		return this.name;
	}

	@NotNull
	public UUID getUuid() {
		return this.uuid;
	}

	/**
	 * @param shown the line as it is on the sign (colors are ignored)
	 * @return true if the line still shows this record's name. Old signs cut names at 15 characters.
	 */
	public boolean matches(@NotNull String shown) {
		String text = ChatColor.stripColor(shown).trim();
		if (text.equalsIgnoreCase(this.name)) {
			return true;
		}
		return text.length() == 15 && this.name.length() > 15 && this.name.toLowerCase().startsWith(text.toLowerCase());
	}

	@NotNull
	public String serialize() {
		return this.uuid + "|" + this.name;
	}

	@Nullable
	public static LineRecord deserialize(@Nullable String value) {
		if (value == null) {
			return null;
		}
		int idx = value.indexOf('|');
		if (idx < 0) {
			return null;
		}
		try {
			return new LineRecord(value.substring(idx + 1), UUID.fromString(value.substring(0, idx)));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
