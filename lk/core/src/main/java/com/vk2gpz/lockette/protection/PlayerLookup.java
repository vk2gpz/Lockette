//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.protection;

import com.vk2gpz.lockette.scheduler.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Finds the UUID for a name written on a sign, without asking Mojang: online players first, then every player
 * who has played on this server (read once, in the background, at startup).
 */
public final class PlayerLookup {
	private final Map<String, UUID> byName = new ConcurrentHashMap<>();
	private final Map<String, Long> lastPlayed = new ConcurrentHashMap<>();

	private volatile boolean loaded;

	/**
	 * @return true once the list of players who have played here has been read.
	 */
	public boolean isLoaded() {
		return this.loaded;
	}

	/**
	 * Reads the players who have played here, in the background.
	 *
	 * @param whenLoaded run on the main thread (Folia: global region) afterwards; may be null
	 */
	public void loadAsync(@NotNull Plugin plugin, @NotNull TaskScheduler scheduler, @Nullable Runnable whenLoaded) {
		scheduler.runTaskAsynchronously(() -> {
			try {
				int count = 0;
				for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
					String name = op.getName();
					if (name != null) {
						put(name, op.getUniqueId(), op.getLastPlayed());
						count++;
					}
				}
				plugin.getLogger().info("Knows the names of " + count + " players.");
			} catch (Throwable t) {
				plugin.getLogger().log(Level.WARNING, "Could not read the list of players", t);
			}
			this.loaded = true;
			if (whenLoaded != null && plugin.isEnabled()) {
				scheduler.runTask(whenLoaded);
			}
		});
	}

	private void put(String name, UUID uuid, long played) {
		String key = name.toLowerCase();
		Long known = this.lastPlayed.get(key);
		if (known == null || played >= known) {
			this.byName.put(key, uuid);
			this.lastPlayed.put(key, played);
		}
	}

	public void remember(@NotNull Player player) {
		put(player.getName(), player.getUniqueId(), System.currentTimeMillis());
	}

	/**
	 * @param name a name as written on a sign. Old signs cut names at 15 characters; such a name matches a
	 *             longer one when only one known player starts with it.
	 * @return the player's UUID, or null if no player of that name is known.
	 */
	@Nullable
	public UUID find(@NotNull String name) {
		if (name.isEmpty()) {
			return null;
		}
		Player online = Bukkit.getPlayerExact(name);
		if (online != null) {
			return online.getUniqueId();
		}
		String key = name.toLowerCase();
		UUID uuid = this.byName.get(key);
		if (uuid != null || key.length() != 15) {
			return uuid;
		}
		UUID found = null;
		for (Map.Entry<String, UUID> e : this.byName.entrySet()) {
			if (e.getKey().length() > 15 && e.getKey().startsWith(key)) {
				if (found != null && !found.equals(e.getValue())) {
					return null; // more than one candidate
				}
				found = e.getValue();
			}
		}
		return found;
	}
}
