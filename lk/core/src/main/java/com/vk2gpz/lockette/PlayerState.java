//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What Lockette remembers about online players: the sign selected for /lockette editing, and which block they
 * were last told about (so clicking the same locked chest again does not repeat the message right away).
 */
public final class PlayerState {
	private static final long NOTICE_MILLIS = 5000L;

	private static final class Notice {
		final Location location;
		final long time;

		Notice(Location location, long time) {
			this.location = location;
			this.time = time;
		}
	}

	private static final Map<UUID, Location> SELECTED = new ConcurrentHashMap<>();
	private static final Map<UUID, Notice> NOTICES = new ConcurrentHashMap<>();
	private static final Set<UUID> CHEST_HELP = ConcurrentHashMap.newKeySet();
	private static final long QUICK_EDIT_MILLIS = 5 * 60 * 1000L;
	private static final Map<Location, QuickEdit> QUICK_EDITS = new ConcurrentHashMap<>();

	private static final class QuickEdit {
		final UUID player;
		final long time;

		QuickEdit(UUID player, long time) {
			this.player = player;
			this.time = time;
		}
	}

	private PlayerState() {
	}

	/**
	 * @return true if this is a different sign than the one selected before.
	 */
	public static boolean select(@NotNull Player player, @NotNull Block sign) {
		Location old = SELECTED.put(player.getUniqueId(), sign.getLocation());
		return !sign.getLocation().equals(old);
	}

	@Nullable
	public static Block getSelected(@NotNull Player player) {
		Location loc = SELECTED.get(player.getUniqueId());
		return (loc == null || loc.getWorld() == null) ? null : loc.getBlock();
	}

	/**
	 * @return true if the player should be told about this block now.
	 */
	public static boolean shouldNotify(@NotNull Player player, @NotNull Block block) {
		long now = System.currentTimeMillis();
		Location loc = block.getLocation();
		Notice old = NOTICES.get(player.getUniqueId());
		if (old != null && old.location.equals(loc) && now - old.time < NOTICE_MILLIS) {
			return false;
		}
		NOTICES.put(player.getUniqueId(), new Notice(loc, now));
		return true;
	}

	/**
	 * @return true the first time per session (the "how to lock a chest" hint).
	 */
	public static boolean firstChestHelp(@NotNull Player player) {
		return CHEST_HELP.add(player.getUniqueId());
	}

	/**
	 * Remembers a sign that quick protect has just filled, so the text the player types in the sign editor
	 * (which opens on placing a sign) is used for the user lines instead of being thrown away.
	 */
	public static void expectQuickEdit(@NotNull Player player, @NotNull Block sign) {
		long now = System.currentTimeMillis();
		QUICK_EDITS.values().removeIf(e -> now - e.time > QUICK_EDIT_MILLIS);
		QUICK_EDITS.put(sign.getLocation(), new QuickEdit(player.getUniqueId(), now));
	}

	/**
	 * @return true (once) if this player's sign editor for a quick protect sign at this block is still open.
	 */
	public static boolean takeQuickEdit(@NotNull Player player, @NotNull Block sign) {
		QuickEdit e = QUICK_EDITS.remove(sign.getLocation());
		return e != null && e.player.equals(player.getUniqueId()) && System.currentTimeMillis() - e.time <= QUICK_EDIT_MILLIS;
	}

	public static void forget(@NotNull Player player) {
		SELECTED.remove(player.getUniqueId());
		NOTICES.remove(player.getUniqueId());
		CHEST_HELP.remove(player.getUniqueId());
	}
}
