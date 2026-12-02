//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * {@link TaskScheduler} on Folia's region schedulers. Lockette is built against the 1.8 API, so Folia's schedulers
 * are called by reflection.
 */
final class FoliaTaskScheduler implements TaskScheduler {
	static boolean isFolia() {
		try {
			Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
			return true;
		} catch (ClassNotFoundException e) {
			return false;
		}
	}

	private final Plugin plugin;
	private final Object global;
	private final Object region;
	private final Object async;
	private final Method globalRun;
	private final Method globalRunAtFixedRate;
	private final Method regionRun;
	private final Method asyncRunNow;
	private final Method asyncRunAtFixedRate;
	private final Method taskCancel;
	private final Method taskIsCancelled;

	FoliaTaskScheduler(Plugin plugin) throws ReflectiveOperationException {
		this.plugin = plugin;
		Server server = Bukkit.getServer();
		this.global = Server.class.getMethod("getGlobalRegionScheduler").invoke(server);
		this.region = Server.class.getMethod("getRegionScheduler").invoke(server);
		this.async = Server.class.getMethod("getAsyncScheduler").invoke(server);
		Class<?> g = Class.forName("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler");
		Class<?> r = Class.forName("io.papermc.paper.threadedregions.scheduler.RegionScheduler");
		Class<?> a = Class.forName("io.papermc.paper.threadedregions.scheduler.AsyncScheduler");
		Class<?> t = Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");
		this.globalRun = g.getMethod("run", Plugin.class, Consumer.class);
		this.globalRunAtFixedRate = g.getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class);
		this.regionRun = r.getMethod("run", Plugin.class, Location.class, Consumer.class);
		this.asyncRunNow = a.getMethod("runNow", Plugin.class, Consumer.class);
		this.asyncRunAtFixedRate = a.getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class, TimeUnit.class);
		this.taskCancel = t.getMethod("cancel");
		this.taskIsCancelled = t.getMethod("isCancelled");
	}

	private final class Task implements ScheduledTask {
		private final Object task;

		Task(Object task) {
			this.task = task;
		}

		@Override
		public void cancel() {
			try {
				FoliaTaskScheduler.this.taskCancel.invoke(this.task);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}

		@Override
		public boolean isCancelled() {
			try {
				return (Boolean) FoliaTaskScheduler.this.taskIsCancelled.invoke(this.task);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	private Task call(Method method, Object target, Object... args) {
		try {
			return new Task(method.invoke(target, args));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Folia scheduler call failed: " + method.getName(), e);
		}
	}

	private static Consumer<Object> wrap(Runnable task) {
		return ignored -> task.run();
	}

	@NotNull
	@Override
	public ScheduledTask runTask(@NotNull Runnable task) {
		return call(this.globalRun, this.global, this.plugin, wrap(task));
	}

	@NotNull
	@Override
	public ScheduledTask runTask(@NotNull Location location, @NotNull Runnable task) {
		return call(this.regionRun, this.region, this.plugin, location, wrap(task));
	}

	@NotNull
	@Override
	public ScheduledTask runTaskTimer(@NotNull Runnable task, long delay, long period) {
		return call(this.globalRunAtFixedRate, this.global, this.plugin, wrap(task), Math.max(1L, delay), Math.max(1L, period));
	}

	@NotNull
	@Override
	public ScheduledTask runTaskAsynchronously(@NotNull Runnable task) {
		return call(this.asyncRunNow, this.async, this.plugin, wrap(task));
	}

	@NotNull
	@Override
	public ScheduledTask runTaskTimerAsynchronously(@NotNull Runnable task, long delay, long period) {
		return call(this.asyncRunAtFixedRate, this.async, this.plugin, wrap(task),
				Math.max(1L, delay) * 50L, Math.max(1L, period) * 50L, TimeUnit.MILLISECONDS);
	}
}
