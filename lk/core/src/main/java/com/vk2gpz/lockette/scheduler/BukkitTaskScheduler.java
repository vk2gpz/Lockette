//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

/**
 * {@link TaskScheduler} on the Bukkit scheduler.
 */
final class BukkitTaskScheduler implements TaskScheduler {
	private final Plugin plugin;

	BukkitTaskScheduler(Plugin plugin) {
		this.plugin = plugin;
	}

	private static final class Task implements ScheduledTask {
		private final BukkitTask task;
		private volatile boolean cancelled;

		Task(BukkitTask task) {
			this.task = task;
		}

		@Override
		public void cancel() {
			this.cancelled = true;
			this.task.cancel();
		}

		@Override
		public boolean isCancelled() {
			// BukkitTask.isCancelled() is not in the 1.8 API
			return this.cancelled;
		}
	}

	@NotNull
	@Override
	public ScheduledTask runTask(@NotNull Runnable task) {
		return new Task(Bukkit.getScheduler().runTask(this.plugin, task));
	}

	@NotNull
	@Override
	public ScheduledTask runTask(@NotNull Location location, @NotNull Runnable task) {
		return runTask(task);
	}

	@NotNull
	@Override
	public ScheduledTask runTaskTimer(@NotNull Runnable task, long delay, long period) {
		return new Task(Bukkit.getScheduler().runTaskTimer(this.plugin, task, delay, period));
	}

	@NotNull
	@Override
	public ScheduledTask runTaskAsynchronously(@NotNull Runnable task) {
		return new Task(Bukkit.getScheduler().runTaskAsynchronously(this.plugin, task));
	}

	@NotNull
	@Override
	public ScheduledTask runTaskTimerAsynchronously(@NotNull Runnable task, long delay, long period) {
		return new Task(Bukkit.getScheduler().runTaskTimerAsynchronously(this.plugin, task, delay, period));
	}
}
