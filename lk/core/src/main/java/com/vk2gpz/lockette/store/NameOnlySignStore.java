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
 * Used only where a sign cannot hold the records (an old server whose internals are not as expected):
 * nothing is kept, and the names on Lockette signs are matched to players by name each time.
 */
public final class NameOnlySignStore implements SignStore {
	@Nullable
	@Override
	public LineRecord read(@NotNull Sign sign, int line) {
		return null;
	}

	@Override
	public void write(@NotNull Sign sign, int line, @Nullable LineRecord record) {
		// nowhere to keep it
	}

	@NotNull
	@Override
	public String getDescription() {
		return "nowhere: names are matched to players by name";
	}

	@Override
	public void clear(@NotNull Block block) {
	}
}
