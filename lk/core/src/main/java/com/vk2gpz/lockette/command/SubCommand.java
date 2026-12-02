//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette.command;

import com.vk2gpz.lockette.Lockette;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * One /lockette sub command.
 */
abstract class SubCommand {
	protected final Lockette plugin;

	SubCommand(Lockette plugin) {
		this.plugin = plugin;
	}

	/**
	 * @return the first argument that runs this command.
	 */
	@NotNull
	abstract String getName();

	/**
	 * @return the permission needed, or null for none.
	 */
	@Nullable
	String getPermission() {
		return null;
	}

	/**
	 * @return true if this command handles these arguments (args has at least one element).
	 */
	boolean matches(@NotNull String[] args) {
		return args[0].equalsIgnoreCase(getName());
	}

	final boolean canPerform(@NotNull CommandSender sender) {
		String perm = getPermission();
		return perm == null || sender.hasPermission(perm);
	}

	abstract void execute(@NotNull CommandSender sender, @NotNull String[] args);

	/**
	 * @return completions for args[args.length - 1], where args[0] matched this command.
	 */
	@NotNull
	List<String> tabComplete(@NotNull CommandSender sender, @NotNull String[] args) {
		return Collections.emptyList();
	}
}
