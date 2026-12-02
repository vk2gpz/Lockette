//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.listener;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.LocketteConfig;
import com.vk2gpz.lockette.Messages;
import com.vk2gpz.lockette.PlayerState;
import com.vk2gpz.lockette.compat.Materials;
import com.vk2gpz.lockette.protection.AccessResolver;
import com.vk2gpz.lockette.protection.LockRules;
import com.vk2gpz.lockette.protection.LockType;
import com.vk2gpz.lockette.protection.LocketteBuildCheckEvent;
import com.vk2gpz.lockette.protection.Protection;
import com.vk2gpz.lockette.protection.ProtectionFinder;
import com.vk2gpz.lockette.protection.SignTags;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockRedstoneEvent;

import java.util.UUID;

/**
 * Breaking, placing, pistons, redstone and fire.
 */
public final class BlockListener implements Listener {
	private final Lockette plugin;

	public BlockListener(Lockette plugin) {
		this.plugin = plugin;
	}

	private Lockette lk() {
		return this.plugin;
	}

	/* ---------------------------------------------------------------- breaking */

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onBlockBreak(BlockBreakEvent event) {
		Lockette lk = lk();
		Player player = event.getPlayer();
		Block block = event.getBlock();

		if (lk.getMaterials().isWallSign(block)) {
			breakSign(event, lk, player, block);
			return;
		}

		Protection p = lk.getFinder().find(block);
		if (p == null) {
			return;
		}
		AccessResolver r = lk.getResolver();
		if (r.isOwner(p, player)) {
			forgetSignsOn(lk, block, p, player);
			return;
		}
		String owner = r.getOwnerName(p);
		if (LockRules.canAdminBreak(lk, player)) {
			lk.getLogger().info("(Admin) " + player.getName() + " has broken open a container owned by " + owner + "!");
			lk.getMessages().send(player, lk.getLocketteConfig().getBroadcastBreakTarget(), "msg-admin-release", owner, null);
			forgetSignsOn(lk, block, p, player);
			return;
		}
		event.setCancelled(true);
		lk.getMessages().send(player, "msg-user-break-owned", owner);
	}

	private void breakSign(BlockBreakEvent event, Lockette lk, Player player, Block block) {
		SignTags.Tag tag = lk.getSignTags().tagOf(block);
		if (tag == null) {
			return;
		}
		AccessResolver r = lk.getResolver();
		Messages msg = lk.getMessages();

		if (tag == SignTags.Tag.PRIVATE) {
			BlockState state = block.getState();
			String owner = (state instanceof Sign) ? SignTags.clean(((Sign) state).getLine(1)) : "";
			if (r.isOwnerOfSign(block, player)) {
				lk.getLogger().info(player.getName() + " has released a container.");
				released(lk, block);
				msg.send(player, "msg-owner-release");
				return;
			}
			if (LockRules.canAdminBreak(lk, player)) {
				lk.getLogger().info("(Admin) " + player.getName() + " has broken open a container owned by " + owner + "!");
				released(lk, block);
				msg.send(player, lk.getLocketteConfig().getBroadcastBreakTarget(), "msg-admin-release", owner, null);
				return;
			}
			cancelSignBreak(event, lk, block);
			msg.send(player, "msg-user-release-owned", owner);
			return;
		}

		// [More Users]
		Block attached = lk.getFinder().getAttachedBlock(block);
		Protection p = (attached == null) ? null : lk.getFinder().find(attached);
		if (p == null || r.isOwner(p, player) || LockRules.canAdminBreak(lk, player)) {
			released(lk, block);
			if (p != null && r.isOwner(p, player)) {
				msg.send(player, "msg-owner-remove");
			}
			return;
		}
		cancelSignBreak(event, lk, block);
		msg.send(player, "msg-user-remove-owned", r.getOwnerName(p));
	}

	private static void cancelSignBreak(BlockBreakEvent event, Lockette lk, Block block) {
		event.setCancelled(true);
		// some clients show the sign blank after a cancelled break: send its text again
		lk.getScheduler().runTask(block.getLocation(), () -> {
			BlockState state = block.getState();
			if (state instanceof Sign) {
				lk.getSignStore().update((Sign) state, true);
			}
		});
	}

	private static void released(Lockette lk, Block sign) {
		lk.getSignStore().clear(sign);
		lk.getOwnerCache().clear();
	}

	/**
	 * The signs hanging on a broken block drop with it.
	 */
	private static void forgetSignsOn(Lockette lk, Block block, Protection p, Player player) {
		ProtectionFinder finder = lk.getFinder();
		for (Block sign : p.getSigns()) {
			if (block.equals(finder.getAttachedBlock(sign))) {
				released(lk, sign);
				if (sign.equals(p.getPrivateSign())) {
					lk.getLogger().info(player.getName() + " has released a container.");
				}
			}
		}
	}

	/* ---------------------------------------------------------------- placing */

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onBlockPlace(BlockPlaceEvent event) {
		if (event instanceof LocketteBuildCheckEvent) {
			return;
		}
		Lockette lk = lk();
		Materials m = lk.getMaterials();
		Player player = event.getPlayer();
		Block placed = event.getBlockPlaced();
		Block against = event.getBlockAgainst();

		// a block placed against a Lockette sign (by accident, usually)
		if (m.isWallSign(against) && lk.getSignTags().tagOf(against) != null) {
			event.setCancelled(true);
			return;
		}

		if (m.isWallSign(placed)) {
			LocketteConfig config = lk.getLocketteConfig();
			boolean quick = config.isQuickProtect() && lk.getQuickProtectPrefs().isOn(player.getUniqueId(), config.isQuickProtectDefault());
			if (!quick) {
				quickDebug(lk, player, placed, config.isQuickProtect() ? "the player turned quick protect off" : "enable-quick-protect is false");
			} else {
				quickProtect(event, lk, player, placed);
			}
			return;
		}

		LockType type = m.getType(placed);
		if (type == null) {
			return;
		}
		// a chest that joins a locked chest, a door next to a locked door, a trapdoor on a locked hinge...
		Protection p = lk.getFinder().find(placed);
		AccessResolver r = lk.getResolver();
		if (p != null && !r.isOwner(p, player)) {
			event.setCancelled(true);
			if (type == LockType.DOOR || type == LockType.TRAPDOOR) {
				lk.getMessages().send(player, "msg-user-conflict-door");
			} else if (type == LockType.CHEST) {
				lk.getMessages().send(player, "msg-user-resize-owned", r.getOwnerName(p));
			} else {
				lk.getMessages().send(player, "msg-user-denied");
			}
			return;
		}

		if (type == LockType.HOPPER) {
			// a hopper under or over someone else's container
			for (BlockFace face : new BlockFace[]{BlockFace.UP, BlockFace.DOWN}) {
				Block b = placed.getRelative(face);
				if (!m.isContainer(b)) {
					continue;
				}
				Protection q = lk.getFinder().find(b);
				if (q != null && !r.isOwner(q, player)) {
					event.setCancelled(true);
					lk.getMessages().send(player, "msg-user-denied");
					return;
				}
			}
		}

		if (p == null && type == LockType.CHEST && PlayerState.firstChestHelp(player)) {
			lk.getMessages().send(player, "msg-help-chest");
		}
	}

	/**
	 * Quick protect: a wall sign placed on something a [Private] sign could lock (a container, the block above or
	 * below a door, the block trapdoors hang on) becomes a [Private] sign of the player right away; on the player's
	 * own locked block it becomes a [More Users] sign. Each player can turn it off with /lockette quick.
	 * The names the player types in the sign editor that opens become the users (lines 3 and 4 of a [Private]
	 * sign, lines 2 to 4 of a [More Users] sign).
	 * Sneaking does not matter: it is how signs are placed on chests.
	 */
	private void quickProtect(BlockPlaceEvent event, Lockette lk, Player player, Block sign) {
		Block attached = lk.getFinder().getAttachedBlock(sign);
		if (attached == null) {
			quickDebug(lk, player, sign, "the sign is not attached to a block");
			return;
		}
		LockType type = lk.getFinder().getTargetType(attached);
		if (type == null) {
			quickDebug(lk, player, sign, attached.getType() + " is nothing Lockette can lock");
			return;
		}
		SignTags tags = lk.getSignTags();
		Protection locked = lk.getFinder().find(attached, sign);
		if (locked != null) {
			if (!lk.getResolver().isOwner(locked, player)) {
				quickDebug(lk, player, sign, "the " + type + " is locked by " + lk.getResolver().getOwnerName(locked));
				return;
			}
			// the player's own lock: a sign for more users
			fillLater(lk, player, sign, new String[]{tags.getMoreUsersTag(), "", "", ""}, null);
			lk.getMessages().send(player, "msg-owner-adduser");
			return;
		}
		String deny = LockRules.checkCreate(lk, player, type, attached);
		if (deny != null) {
			quickDebug(lk, player, sign, "not allowed (" + deny + ")");
			return; // leave a plain sign
		}
		fillLater(lk, player, sign, new String[]{tags.getPrivateTag(), player.getName(), "", ""}, player.getUniqueId());
		lk.getLogger().info(player.getName() + " has protected a block or door.");
		lk.getMessages().send(player, "msg-owner-claim");
	}

	private static void quickDebug(Lockette lk, Player player, Block sign, String reason) {
		if (Lockette.isDebugged("quick")) {
			lk.getLogger().info("[quick] " + player.getName() + "'s sign at " + sign.getX() + "," + sign.getY() + ","
					+ sign.getZ() + " left plain: " + reason);
		}
	}

	/**
	 * Writes the sign a tick later, after the server has finished placing it.
	 */
	private static void fillLater(Lockette lk, Player player, Block block, String[] lines, UUID owner) {
		PlayerState.expectQuickEdit(player, block);
		lk.getScheduler().runTask(block.getLocation(), () -> {
			BlockState state = block.getState();
			if (!(state instanceof Sign)) {
				return;
			}
			Sign sign = (Sign) state;
			for (int i = 0; i < 4; i++) {
				sign.setLine(i, lines[i]);
			}
			lk.getSignStore().update(sign, true);
			state = block.getState();
			if (state instanceof Sign) {
				lk.getResolver().bindLines((Sign) state, owner);
			}
			lk.getOwnerCache().clear();
		});
	}

	/* ---------------------------------------------------------------- pistons, redstone, fire */

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onPistonExtend(BlockPistonExtendEvent event) {
		ProtectionFinder finder = lk().getFinder();
		for (Block b : event.getBlocks()) {
			if (finder.isProtected(b)) {
				event.setCancelled(true);
				return;
			}
		}
		// the space the blocks are pushed into (a door there would break)
		Block end = event.getBlock().getRelative(event.getDirection(), event.getBlocks().size() + 1);
		if (finder.isProtected(end)) {
			event.setCancelled(true);
		}
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onPistonRetract(BlockPistonRetractEvent event) {
		if (!event.isSticky()) {
			return;
		}
		ProtectionFinder finder = lk().getFinder();
		for (Block b : event.getBlocks()) {
			if (finder.isProtected(b)) {
				event.setCancelled(true);
				return;
			}
		}
	}

	/**
	 * Redstone only opens locked doors that list [Everyone].
	 */
	@EventHandler(priority = EventPriority.LOW)
	public void onRedstone(BlockRedstoneEvent event) {
		Lockette lk = lk();
		Block block = event.getBlock();
		LockType type = lk.getMaterials().getType(block);
		LocketteConfig config = lk.getLocketteConfig();
		if (!((type == LockType.DOOR && config.isProtectDoors()) || (type == LockType.TRAPDOOR && config.isProtectTrapDoors()))) {
			return;
		}
		Protection p = lk.getFinder().find(block);
		if (p != null && !lk.getResolver().isEveryone(p)) {
			event.setNewCurrent(event.getOldCurrent());
		}
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onBurn(BlockBurnEvent event) {
		if (lk().getFinder().isProtected(event.getBlock())) {
			event.setCancelled(true);
		}
	}
}
