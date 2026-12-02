//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.store;

import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the {@link LineRecord}s of Lockette signs (lines 1 to 3; line 0 is the tag).
 * <p>
 * On 1.14+ they are kept on the sign itself (PersistentDataContainer: the UUID string and the name per line).
 * On 1.8 - 1.13 they are kept in the sign's text (see {@link InsertionSignStore}). Either way they move and
 * vanish with the sign.
 */
public interface SignStore {
	@Nullable
	LineRecord read(@NotNull Sign sign, int line);

	/**
	 * Sets or clears (record null) one line. The change is made on the given state: call
	 * {@link #update(Sign, boolean)} afterwards so it reaches the world.
	 */
	void write(@NotNull Sign sign, int line, @Nullable LineRecord record);

	/**
	 * @return where the records are kept, for messages: "on the signs (...)" or "in ...".
	 */
	@NotNull
	String getDescription();

	/**
	 * Writes the sign state (text and records) to the world. Lockette writes Lockette signs only through this,
	 * never with {@code sign.update(...)}, so stores that keep the records in the text keep them.
	 */
	default boolean update(@NotNull Sign sign, boolean force) {
		return sign.update(force, false);
	}

	/**
	 * Forgets everything about the sign at this block, e.g. when it is broken.
	 */
	void clear(@NotNull Block block);

	/**
	 * Writes pending changes; called on disable.
	 */
	default void close() {
	}
}
