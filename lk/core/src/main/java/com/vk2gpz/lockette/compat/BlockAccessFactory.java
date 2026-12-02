//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//

package com.vk2gpz.lockette.compat;

import org.jetbrains.annotations.Nullable;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Picks the {@link BlockAccess} for the running server.
 */
public final class BlockAccessFactory {
	private static final String LEGACY = "com.vk2gpz.lockette.compat.legacy.LegacyBlockAccess";
	private static final String MODERN = "com.vk2gpz.lockette.compat.modern.ModernBlockAccess";

	private BlockAccessFactory() {
	}

	/**
	 * @return true on 1.13+ (the server has BlockData).
	 */
	public static boolean isModern() {
		try {
			Class.forName("org.bukkit.block.data.BlockData");
			return true;
		} catch (ClassNotFoundException e) {
			return false;
		}
	}

	@Nullable
	public static BlockAccess create(Logger logger) {
		String name = isModern() ? MODERN : LEGACY;
		try {
			return (BlockAccess) Class.forName(name).getDeclaredConstructor().newInstance();
		} catch (Throwable t) {
			logger.log(Level.SEVERE, "Could not load the block access for this server version (" + name + ")", t);
			return null;
		}
	}
}
