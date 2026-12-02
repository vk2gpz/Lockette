//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Remembers for a second who owns a container, for the hopper check, which runs many times a second.
 */
public final class OwnerCache {
	private static final long TTL_MILLIS = 1000L;
	private static final int MAX_SIZE = 10000;
	/**
	 * Stands for "nobody" (not protected, or [Everyone]) in the map.
	 */
	private static final UUID NOBODY = new UUID(0L, 0L);

	private static final class Entry {
		final UUID owner;
		final long expires;

		Entry(UUID owner, long expires) {
			this.owner = owner;
			this.expires = expires;
		}
	}

	private final Map<String, Entry> map = new ConcurrentHashMap<>();

	private static String key(Block b) {
		return b.getWorld().getName() + ':' + b.getX() + ',' + b.getY() + ',' + b.getZ();
	}

	/**
	 * @param lookup finds the owner when not cached (null for nobody)
	 */
	@Nullable
	public UUID get(@NotNull Block block, @NotNull Function<Block, UUID> lookup) {
		long now = System.currentTimeMillis();
		String key = key(block);
		Entry e = this.map.get(key);
		if (e == null || e.expires < now) {
			if (this.map.size() > MAX_SIZE) {
				this.map.clear();
			}
			UUID owner = lookup.apply(block);
			e = new Entry(owner == null ? NOBODY : owner, now + TTL_MILLIS);
			this.map.put(key, e);
		}
		return (e.owner == NOBODY) ? null : e.owner;
	}

	public void clear() {
		this.map.clear();
	}
}
