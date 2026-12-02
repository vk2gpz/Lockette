//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.door;

import com.vk2gpz.lockette.scheduler.ScheduledTask;
import com.vk2gpz.lockette.scheduler.TaskScheduler;
import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.compat.BlockAccess;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Opens and closes locked doors, and closes them again after their [Timer:n].
 */
public final class DoorController {
	private static final class Pending implements Comparable<Pending> {
		final long due;
		final String world;
		final int x, y, z;
		final boolean sound;

		Pending(long due, Block block, boolean sound) {
			this.due = due;
			this.world = block.getWorld().getName();
			this.x = block.getX();
			this.y = block.getY();
			this.z = block.getZ();
			this.sound = sound;
		}

		boolean isAt(Block b) {
			return b.getX() == this.x && b.getY() == this.y && b.getZ() == this.z && b.getWorld().getName().equals(this.world);
		}

		@Override
		public int compareTo(@NotNull Pending o) {
			return Long.compare(this.due, o.due);
		}
	}

	private final Lockette plugin;
	private final PriorityQueue<Pending> queue = new PriorityQueue<>();
	private ScheduledTask task;

	public DoorController(@NotNull Lockette plugin) {
		this.plugin = plugin;
	}

	private TaskScheduler scheduler() {
		return this.plugin.getScheduler();
	}

	/**
	 * Starts the task that closes doors (when door protection is on).
	 */
	public synchronized void start() {
		if (this.task == null || this.task.isCancelled()) {
			this.task = scheduler().runTaskTimer(this::tick, 20L, 10L);
		}
	}

	/**
	 * Stops the task and closes every door that is waiting to be closed.
	 */
	public void stop() {
		synchronized (this) {
			if (this.task != null) {
				this.task.cancel();
				this.task = null;
			}
		}
		closeAll();
	}

	/**
	 * Opens or closes the doors together, and plans to close them again after the timer.
	 *
	 * @param doors      the doors (see ProtectionFinder#getDoorGroup); the first one is the one that was clicked
	 * @param open       the new state
	 * @param timerSecs  seconds until the doors close again; 0 for never
	 */
	public void toggle(@NotNull List<Block> doors, boolean open, int timerSecs) {
		if (doors.isEmpty()) {
			return;
		}
		BlockAccess access = this.plugin.getBlockAccess();
		for (Block door : doors) {
			access.setOpen(door, open);
		}
		access.playToggleSound(doors.get(0), open);

		synchronized (this) {
			// a door that was closed (or opened again) by hand needs no closing any more
			Iterator<Pending> it = this.queue.iterator();
			while (it.hasNext()) {
				Pending p = it.next();
				for (Block door : doors) {
					if (p.isAt(door)) {
						it.remove();
						break;
					}
				}
			}
			if (open && timerSecs > 0) {
				long due = System.currentTimeMillis() + timerSecs * 1000L;
				boolean first = true;
				for (Block door : doors) {
					this.queue.add(new Pending(due, door, first));
					first = false;
				}
			}
		}
	}

	private void tick() {
		long now = System.currentTimeMillis();
		List<Pending> due = new ArrayList<>();
		synchronized (this) {
			while (!this.queue.isEmpty() && this.queue.peek().due <= now) {
				due.add(this.queue.poll());
			}
		}
		for (Pending p : due) {
			World world = Bukkit.getWorld(p.world);
			if (world == null) {
				continue;
			}
			Location loc = new Location(world, p.x, p.y, p.z);
			// on Folia the block belongs to a region thread
			scheduler().runTask(loc, () -> close(loc.getBlock(), p.sound));
		}
	}

	private void close(Block block, boolean sound) {
		BlockAccess access = this.plugin.getBlockAccess();
		if (this.plugin.getMaterials().getType(block) == null || !access.isOpen(block)) {
			return; // gone, or closed already
		}
		access.setOpen(block, false);
		if (sound) {
			access.playToggleSound(block, false);
		}
	}

	/**
	 * Closes every door that is waiting to be closed, right now (on disable).
	 */
	public void closeAll() {
		List<Pending> all;
		synchronized (this) {
			all = new ArrayList<>(this.queue);
			this.queue.clear();
		}
		for (Pending p : all) {
			World world = Bukkit.getWorld(p.world);
			if (world != null) {
				try {
					close(world.getBlockAt(p.x, p.y, p.z), false);
				} catch (Throwable ignore) {
					// e.g. not this region's thread on Folia
				}
			}
		}
	}
}
