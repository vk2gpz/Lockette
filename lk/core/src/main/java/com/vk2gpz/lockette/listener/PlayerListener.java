//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.listener;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.LocketteConfig;
import com.vk2gpz.lockette.PlayerState;
import com.vk2gpz.lockette.compat.Materials;
import com.vk2gpz.lockette.protection.AccessResolver;
import com.vk2gpz.lockette.protection.LockRules;
import com.vk2gpz.lockette.protection.LockType;
import com.vk2gpz.lockette.protection.Protection;
import com.vk2gpz.lockette.protection.ProtectionFinder;
import com.vk2gpz.lockette.protection.SignTags;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Using locked containers and doors, and selecting signs for editing.
 */
public final class PlayerListener implements Listener {
	private final Lockette plugin;

	public PlayerListener(Lockette plugin) {
		this.plugin = plugin;
	}

	private Lockette lk() {
		return this.plugin;
	}

	private static void deny(PlayerInteractEvent event) {
		event.setUseInteractedBlock(Event.Result.DENY);
		event.setUseItemInHand(Event.Result.DENY);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onInteract(PlayerInteractEvent event) {
		if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
			return;
		}
		Lockette lk = lk();
		Materials m = lk.getMaterials();
		Block block = event.getClickedBlock();
		Player player = event.getPlayer();
		boolean offHand = lk.getBlockAccess().isOffHand(event);

		if (m.isWallSign(block)) {
			clickSign(event, lk, player, block, offHand);
			return;
		}
		LockType type = m.getType(block);
		LocketteConfig config = lk.getLocketteConfig();
		if ((type == LockType.DOOR && config.isProtectDoors()) || (type == LockType.TRAPDOOR && config.isProtectTrapDoors())) {
			clickDoor(event, lk, player, block, offHand);
			return;
		}
		if (type != null && type.isContainer()) {
			clickContainer(event, lk, player, block, offHand);
			return;
		}

		// tilling the ground under a locked door would break it
		ItemStack item = event.getItem();
		if (item != null && m.isHoe(item.getType()) && m.isTillable(block.getType())) {
			ProtectionFinder finder = lk.getFinder();
			Block up = block.getRelative(BlockFace.UP);
			if ((m.isDoor(up) && finder.find(up) != null) || (finder.hasAttachedTrapDoor(block) && finder.find(block) != null)) {
				event.setUseInteractedBlock(Event.Result.DENY);
			}
		}
	}

	private void clickDoor(PlayerInteractEvent event, Lockette lk, Player player, Block block, boolean offHand) {
		Protection p = lk.getFinder().find(block);
		if (p == null) {
			return;
		}
		ItemStack item = event.getItem();
		if (player.isSneaking() && item != null && item.getType().isBlock() && !lk.getMaterials().isAir(item.getType())) {
			return; // placing a block against the door; the door does not open
		}
		// Lockette opens and closes locked doors itself (also iron ones), so the server must not
		deny(event);
		if (offHand) {
			return;
		}
		AccessResolver r = lk.getResolver();
		if (!r.isUser(p, player)) {
			if (!LockRules.canAdminBypass(lk, player)) {
				if (PlayerState.shouldNotify(player, block)) {
					lk.getMessages().send(player, "msg-user-denied-door");
				}
				return;
			}
			String owner = r.getOwnerName(p);
			lk.getLogger().info("(Admin) " + player.getName() + " has bypassed a door owned by " + owner);
			lk.getMessages().send(player, "msg-admin-bypass", owner);
		}

		List<Block> doors = lk.getFinder().getDoorGroup(block, p);
		boolean open = !lk.getBlockAccess().isOpen(block);
		int timer = lk.getLocketteConfig().getDefaultDoorTimer();
		BlockState state = p.getPrivateSign().getState();
		if (state instanceof Sign) {
			timer = lk.getSignTags().getTimer((Sign) state, timer);
		}
		lk.getDoors().toggle(doors, open, timer);
	}

	private void clickContainer(PlayerInteractEvent event, Lockette lk, Player player, Block block, boolean offHand) {
		ProtectionFinder finder = lk.getFinder();
		AccessResolver r = lk.getResolver();

		// A sign is put on a container by sneaking and right clicking it, as in vanilla; quick protect then fills it
		// (BlockListener). Lockette does not turn a plain right click into placing a sign: on newer servers,
		// denying the container while allowing the item cancels the whole click.
		Protection p = finder.find(block);
		if (p == null || r.isUser(p, player)) {
			return;
		}
		if (LockRules.canAdminSnoop(lk, player)) {
			if (!offHand) {
				String owner = r.getOwnerName(p);
				lk.getLogger().info("(Admin) " + player.getName() + " has snooped around in a container owned by " + owner + "!");
				lk.getMessages().send(player, lk.getLocketteConfig().getBroadcastSnoopTarget(), "msg-admin-snoop", owner, null);
			}
			return;
		}
		deny(event);
		if (!offHand && PlayerState.shouldNotify(player, block)) {
			lk.getMessages().send(player, "msg-user-denied");
		}
	}

	private void clickSign(PlayerInteractEvent event, Lockette lk, Player player, Block block, boolean offHand) {
		SignTags.Tag tag = lk.getSignTags().tagOf(block);
		if (tag == null) {
			return;
		}
		// no sign editor, dyes or wax on Lockette signs
		event.setUseInteractedBlock(Event.Result.DENY);
		if (offHand) {
			return;
		}
		AccessResolver r = lk.getResolver();
		boolean owner;
		String ownerName;
		if (tag == SignTags.Tag.PRIVATE) {
			owner = r.isOwnerOfSign(block, player);
			BlockState state = block.getState();
			ownerName = (state instanceof Sign) ? SignTags.clean(((Sign) state).getLine(1)) : "";
		} else {
			Block attached = lk.getFinder().getAttachedBlock(block);
			Protection p = (attached == null) ? null : lk.getFinder().find(attached);
			if (p == null) {
				return;
			}
			owner = r.isOwner(p, player);
			ownerName = r.getOwnerName(p);
		}

		if (owner || lk.getLocketteConfig().isDebugMode()) {
			if (PlayerState.select(player, block)) {
				lk.getMessages().send(player, "msg-help-select");
			}
		} else if (PlayerState.shouldNotify(player, block)) {
			lk.getMessages().send(player, "msg-user-touch-owned", ownerName);
		}
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onJoin(PlayerJoinEvent event) {
		lk().getPlayerLookup().remember(event.getPlayer());
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onQuit(PlayerQuitEvent event) {
		PlayerState.forget(event.getPlayer());
	}
}
