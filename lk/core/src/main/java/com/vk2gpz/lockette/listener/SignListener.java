//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.listener;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.PlayerState;
import com.vk2gpz.lockette.compat.Materials;
import com.vk2gpz.lockette.protection.AccessResolver;
import com.vk2gpz.lockette.protection.LockRules;
import com.vk2gpz.lockette.protection.LockType;
import com.vk2gpz.lockette.protection.Protection;
import com.vk2gpz.lockette.protection.ProtectionFinder;
import com.vk2gpz.lockette.protection.SignTags;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;

import java.util.UUID;

/**
 * Writing [Private] and [More Users] signs.
 * <p>
 * A [Private] sign locks the container it hangs on, or a container right next to it (the sign is then moved
 * onto that container), or the door below or above the block it hangs on, or the trapdoors hinged on that block.
 * Line 2 is the owner: the player who writes the sign, or any name for admins with lockette.admin.create.*.
 * Lines 3 and 4 (and the lines of [More Users] signs) list the users: player names, [Everyone], [Operators],
 * [group] names, and [Timer:n] for doors.
 */
public final class SignListener implements Listener {
	private final Lockette plugin;

	public SignListener(Lockette plugin) {
		this.plugin = plugin;
	}

	private Lockette lk() {
		return this.plugin;
	}

	private static final class Target {
		final Block block;
		final LockType type;
		final BlockFace facing;

		Target(Block block, LockType type, BlockFace facing) {
			this.block = block;
			this.type = type;
			this.facing = facing;
		}
	}

	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void onSignChange(SignChangeEvent event) {
		Lockette lk = lk();
		Block block = event.getBlock();
		Player player = event.getPlayer();
		SignTags tags = lk.getSignTags();

		// the text of a Lockette sign is only changed with /lockette <line> <text>, except right after quick
		// protect filled it: then the sign editor is still open and what is typed there are the users
		BlockState state = block.getState();
		if (state instanceof Sign && tags.tagOf((Sign) state) != null && PlayerState.takeQuickEdit(player, block)) {
			Sign sign = (Sign) state;
			boolean privateSign = tags.tagOf(sign) == SignTags.Tag.PRIVATE;
			event.setLine(0, sign.getLine(0));
			int first = 1;
			if (privateSign) {
				event.setLine(1, sign.getLine(1));
				first = 2;
			}
			for (int i = first; i < 4; i++) {
				String line = event.getLine(i);
				if (line == null) {
					line = "";
				} else if (lk.getLocketteConfig().isColorTags()) {
					line = ChatColor.translateAlternateColorCodes('&', line);
				}
				event.setLine(i, line);
			}
			finishLater(lk, block, null, false, privateSign ? player.getUniqueId() : null);
			return;
		}
		if (state instanceof Sign && tags.tagOf((Sign) state) != null) {
			Sign sign = (Sign) state;
			event.setCancelled(true);
			for (int i = 0; i < 4; i++) {
				event.setLine(i, sign.getLine(i));
			}
			// the player's client shows what was typed: send the real text again
			lk.getScheduler().runTask(block.getLocation(), () -> {
				BlockState now = block.getState();
				if (now instanceof Sign) {
					lk.getSignStore().update((Sign) now, true);
				}
			});
			return;
		}

		if (lk.getLocketteConfig().isColorTags()) {
			for (int i = 0; i < 4; i++) {
				String line = event.getLine(i);
				if (line != null) {
					event.setLine(i, ChatColor.translateAlternateColorCodes('&', line));
				}
			}
		}

		SignTags.Tag tag = tags.tagOf(event.getLine(0));
		if (tag == null) {
			return;
		}
		Materials m = lk.getMaterials();
		boolean wall = m.isWallSign(block);
		if (!wall && !m.isStandingSign(block)) {
			// e.g. a hanging sign
			event.setLine(0, "[?]");
			lk.getMessages().send(player, "msg-error-claim");
			return;
		}
		if (tag == SignTags.Tag.PRIVATE) {
			createPrivate(event, lk, player, block, wall);
		} else {
			createMoreUsers(event, lk, player, block, wall);
		}
	}

	private void createPrivate(SignChangeEvent event, Lockette lk, Player player, Block block, boolean wall) {
		ProtectionFinder finder = lk.getFinder();
		Materials m = lk.getMaterials();
		Target target = null;
		boolean conflict = false;
		boolean zoneDeny = false;
		boolean deny = false;

		// what the sign hangs on, then the containers next to it
		Block attached = wall ? finder.getAttachedBlock(block) : null;
		BlockFace facing = wall ? lk.getBlockAccess().getWallSignFacing(block) : null;
		if (attached != null && facing != null) {
			LockType type = finder.getTargetType(attached);
			if (type != null) {
				String reason = LockRules.checkCreate(lk, player, type, attached);
				if (reason != null) {
					zoneDeny = reason.equals("msg-error-zone");
					deny = !zoneDeny;
				} else if (finder.find(attached, block) != null) {
					conflict = !type.isContainer();
				} else {
					target = new Target(attached, type, facing);
				}
			}
		}
		if (target == null) {
			for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
				Block c = block.getRelative(face);
				LockType type = m.getType(c);
				if (type == null || !type.isContainer() || c.equals(attached)) {
					continue;
				}
				String reason = LockRules.checkCreate(lk, player, type, c);
				if (reason != null) {
					if (reason.equals("msg-error-zone")) {
						zoneDeny = true;
					} else {
						deny = true;
					}
					continue;
				}
				if (finder.find(c, block) != null) {
					continue; // locked already
				}
				target = new Target(c, type, face.getOppositeFace());
				break;
			}
		}

		if (target == null) {
			event.setLine(0, "[?]");
			if (conflict) {
				lk.getMessages().send(player, "msg-error-claim-conflict");
			} else if (zoneDeny) {
				lk.getMessages().send(player, "msg-error-zone", LockRules.ZONE_OWNER);
			} else if (deny) {
				lk.getMessages().send(player, "msg-error-permission");
			} else {
				lk.getMessages().send(player, "msg-error-claim");
			}
			return;
		}

		// the owner
		String typed = SignTags.clean(event.getLine(1));
		boolean forOther = !typed.isEmpty() && !typed.equalsIgnoreCase(player.getName())
				&& player.hasPermission(target.type.getAdminPermission());
		UUID owner;
		if (forOther) {
			owner = lk.getPlayerLookup().find(typed);
		} else {
			owner = player.getUniqueId();
			event.setLine(1, player.getName());
		}

		boolean move = !wall || target.facing != facing;
		finishLater(lk, block, target.facing, move, owner);

		if (forOther) {
			lk.getLogger().info("(Admin) " + player.getName() + " has claimed a container for " + typed + ".");
			lk.getMessages().send(player, Bukkit.getPlayerExact(typed) == null ? "msg-admin-claim-error" : "msg-admin-claim", typed);
		} else {
			lk.getLogger().info(player.getName() + " has claimed a container.");
			lk.getMessages().send(player, "msg-owner-claim");
		}
	}

	private void createMoreUsers(SignChangeEvent event, Lockette lk, Player player, Block block, boolean wall) {
		ProtectionFinder finder = lk.getFinder();
		AccessResolver r = lk.getResolver();
		boolean debug = lk.getLocketteConfig().isDebugMode();
		Protection last = null;
		BlockFace targetFacing = null;

		Block attached = wall ? finder.getAttachedBlock(block) : null;
		BlockFace facing = wall ? lk.getBlockAccess().getWallSignFacing(block) : null;
		if (attached != null && facing != null) {
			Protection p = finder.find(attached);
			if (p != null) {
				last = p;
				if (debug || r.isOwner(p, player)) {
					targetFacing = facing;
				}
			}
		}
		if (targetFacing == null) {
			for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
				Block c = block.getRelative(face);
				if (!lk.getMaterials().isContainer(c)) {
					continue;
				}
				Protection p = finder.find(c);
				if (p == null) {
					continue;
				}
				last = p;
				if (debug || r.isOwner(p, player)) {
					targetFacing = face.getOppositeFace();
					break;
				}
			}
		}

		if (targetFacing == null) {
			event.setLine(0, "[?]");
			if (last != null) {
				lk.getMessages().send(player, "msg-error-adduser-owned", r.getOwnerName(last));
			} else {
				lk.getMessages().send(player, "msg-error-adduser");
			}
			return;
		}
		finishLater(lk, block, targetFacing, !wall || targetFacing != facing, null);
		lk.getMessages().send(player, "msg-owner-adduser");
	}

	/**
	 * After the server has written the text: moves the sign onto its container if needed, and ties the names to
	 * players.
	 */
	private static void finishLater(Lockette lk, Block block, BlockFace facing, boolean move, UUID owner) {
		lk.getScheduler().runTask(block.getLocation(), () -> {
			BlockState state = block.getState();
			if (!(state instanceof Sign)) {
				return;
			}
			if (move) {
				if (!lk.getBlockAccess().setWallSign(block, facing, ((Sign) state).getLines())) {
					return;
				}
				state = block.getState();
				if (!(state instanceof Sign)) {
					return;
				}
			}
			lk.getResolver().bindLines((Sign) state, owner);
			lk.getOwnerCache().clear();
		});
	}
}
