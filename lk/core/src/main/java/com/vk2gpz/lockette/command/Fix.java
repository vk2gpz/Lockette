//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import com.vk2gpz.lockette.LocketteConfig;
import com.vk2gpz.lockette.protection.LockType;
import com.vk2gpz.lockette.protection.Protection;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * /lockette fix - opens or closes the locked door the owner is looking at (for a door left in the wrong state).
 */
final class Fix extends SubCommand {
	Fix(Lockette plugin) {
		super(plugin);
	}

	@NotNull
	@Override
	String getName() {
		return "fix";
	}

	@Override
	@SuppressWarnings("deprecation")
	void execute(@NotNull CommandSender sender, @NotNull String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage("[Lockette] Only players can use this command.");
			return;
		}
		Player player = (Player) sender;
		Lockette lk = this.plugin;
		LocketteConfig config = lk.getLocketteConfig();
		Block block = player.getTargetBlock((Set<Material>) null, 10);
		LockType type = (block == null) ? null : lk.getMaterials().getType(block);
		boolean door = (type == LockType.DOOR && config.isProtectDoors()) || (type == LockType.TRAPDOOR && config.isProtectTrapDoors());
		Protection p = door ? lk.getFinder().find(block) : null;
		if (p == null || !lk.getResolver().isOwner(p, player)) {
			lk.getMessages().send(player, "msg-error-fix");
			return;
		}
		boolean open = !lk.getBlockAccess().isOpen(block);
		lk.getBlockAccess().setOpen(block, open);
		lk.getBlockAccess().playToggleSound(block, open);
	}
}
