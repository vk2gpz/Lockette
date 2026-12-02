//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.scheduler;

import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Runs tasks on Bukkit / Spigot / Paper, or on Folia (where block changes must run on the region's thread).
 * Delays and periods are in ticks.
 */
public interface TaskScheduler {
	/**
	 * @return the scheduler for this server (Folia is found at runtime).
	 */
	@NotNull
	static TaskScheduler create(@NotNull Plugin plugin) {
		if (FoliaTaskScheduler.isFolia()) {
			try {
				return new FoliaTaskScheduler(plugin);
			} catch (Exception e) {
				plugin.getLogger().warning("Folia was found but its scheduler could not be used: " + e);
			}
		}
		return new BukkitTaskScheduler(plugin);
	}

	/**
	 * Runs on the main thread (Folia: the global region).
	 */
	@NotNull
	ScheduledTask runTask(@NotNull Runnable task);

	/**
	 * Runs on the thread that owns the location (the main thread outside Folia).
	 */
	@NotNull
	ScheduledTask runTask(@NotNull Location location, @NotNull Runnable task);

	@NotNull
	ScheduledTask runTaskTimer(@NotNull Runnable task, long delay, long period);

	@NotNull
	ScheduledTask runTaskAsynchronously(@NotNull Runnable task);

	@NotNull
	ScheduledTask runTaskTimerAsynchronously(@NotNull Runnable task, long delay, long period);
}
