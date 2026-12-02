//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//

package com.vk2gpz.lockette.api;

import org.jetbrains.annotations.Nullable;

/**
 * Holds the {@link LocketteAPI} while Lockette is enabled.
 */
@SuppressWarnings("unused")
public final class LocketteProvider {
	private static volatile LocketteAPI api;

	private LocketteProvider() {
	}

	/**
	 * @return the API, or null if Lockette is not enabled.
	 */
	@Nullable
	public static LocketteAPI get() {
		return api;
	}

	/**
	 * Called by Lockette itself.
	 */
	public static void register(@Nullable LocketteAPI instance) {
		api = instance;
	}
}
