//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette;

import com.vk2gpz.lockette.compat.Materials;
import com.vk2gpz.lockette.hook.Groups;
import com.vk2gpz.lockette.protection.LockType;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * config.yml. The keys are the same as in older Lockette versions, so their config files keep working;
 * numeric block ids in custom-lockable-block-list are turned into names once.
 */
public final class LocketteConfig {
	private static final String[] OBSOLETE = {"enable-uuid-support", "enable-chest-rotation", "linked-plugin-ignore-list"};

	private static LocketteConfig INSTANCE;

	public static LocketteConfig getInstance() {
		return INSTANCE;
	}

	private boolean msgUser;
	private boolean msgOwner;
	private boolean msgAdmin;
	private boolean msgError;
	private boolean msgHelp;
	private boolean explosionProtectionAll;
	private boolean usePermissions;
	private boolean protectDoors;
	private boolean protectTrapDoors;
	private boolean adminSnoop;
	private boolean adminBypass;
	private boolean adminBreak;
	private boolean hopperBlocking;
	private boolean quickProtect;
	private boolean quickProtectDefault;
	private boolean colorTags;
	private boolean buildCheck;
	private boolean debugMode;
	private int defaultDoorTimer;
	private String broadcastSnoopTarget;
	private String broadcastBreakTarget;
	private String broadcastReloadTarget;
	private String stringsFileName;

	private final Lockette plugin;

	LocketteConfig(Lockette plugin) {
		this.plugin = plugin;
		INSTANCE = this;
		load(plugin.getConfig());
	}

	private Lockette lockette() {
		return this.plugin;
	}

	/**
	 * Reads config.yml and the strings file again.
	 */
	public void reload() {
		this.plugin.reloadConfig();
		load(this.plugin.getConfig());
	}

	private void load(FileConfiguration config) {
		Lockette lk = lockette();

		this.msgUser = config.getBoolean("enable-messages-user", true);
		this.msgOwner = config.getBoolean("enable-messages-owner", false);
		this.msgAdmin = config.getBoolean("enable-messages-admin", true);
		this.msgError = config.getBoolean("enable-messages-error", true);
		this.msgHelp = config.getBoolean("enable-messages-help", true);

		this.explosionProtectionAll = config.getBoolean("explosion-protection-all", true);
		this.usePermissions = config.getBoolean("enable-permissions", false);
		this.protectDoors = config.getBoolean("enable-protection-doors", true);
		this.protectTrapDoors = config.getBoolean("enable-protection-trapdoors", true);
		this.adminSnoop = config.getBoolean("allow-admin-snoop", false);
		this.adminBypass = config.getBoolean("allow-admin-bypass", true);
		this.adminBreak = config.getBoolean("allow-admin-break", true);
		this.hopperBlocking = config.getBoolean("enable-hopper-blocking", true);
		this.quickProtect = config.getBoolean("enable-quick-protect", true);
		this.quickProtectDefault = config.getBoolean("quick-protect-default", true);
		this.colorTags = config.getBoolean("enable-color-tags", true);
		this.buildCheck = config.getBoolean("enable-build-check", true);
		this.defaultDoorTimer = Math.max(0, config.getInt("default-door-timer", 0));
		this.broadcastSnoopTarget = config.getString("broadcast-snoop-target", "[Everyone]");
		this.broadcastBreakTarget = config.getString("broadcast-break-target", "[Everyone]");
		this.broadcastReloadTarget = config.getString("broadcast-reload-target", "[Operators]");
		String file = config.getString("strings-file-name", Messages.DEFAULT_FILE);
		this.stringsFileName = (file == null || file.trim().isEmpty()) ? Messages.DEFAULT_FILE : file.trim();

		for (String key : Lockette.DEBUG_KEYS) {
			Lockette.setDebugged(key, false);
		}
		for (String key : config.getStringList("debug-keys")) {
			if (Lockette.DEBUG_KEYS.contains(key)) {
				Lockette.setDebugged(key, true);
			} else {
				lk.getLogger().warning("debug-keys: unknown key " + key + " (known: " + Lockette.DEBUG_KEYS + ")");
			}
		}
		if (!Lockette.getDebugged().isEmpty()) {
			lk.getLogger().info("Debug output on for " + Lockette.getDebugged());
		}
		this.debugMode = config.getBoolean("enable-debug", false);
		if (this.debugMode) {
			lk.getLogger().warning("enable-debug is on: Lockette signs can be edited by anyone and are NOT secure.");
		}
		for (String key : OBSOLETE) {
			if (config.isSet(key)) {
				lk.getLogger().info("The option " + key + " is no longer used and can be removed from config.yml.");
			}
		}

		Set<Material> custom = loadBlockList(config, "custom-lockable-block-list");
		Set<Material> excluded = loadBlockList(config, "excluded-lockable-block-list");
		lk.getMaterials().setCustom(custom);
		lk.getMaterials().setExcluded(excluded);
		if (!custom.isEmpty()) {
			lk.getLogger().info("Custom lockable blocks: " + custom);
		}
		if (!excluded.isEmpty()) {
			lk.getLogger().info("Blocks that cannot be locked: " + excluded);
		}
		if (Lockette.isDebugged("blocks")) {
			for (Map.Entry<LockType, Set<Material>> e : lk.getMaterials().getLockable().entrySet()) {
				lk.getLogger().info("[blocks] " + e.getKey() + " (" + e.getValue().size() + "): " + e.getValue());
			}
		}

		lk.getMessages().load(this.stringsFileName);
		lk.setSignTags(lk.getMessages().createTags());
		lk.getOwnerCache().clear();
		Groups.reset();

		if (this.protectDoors || this.protectTrapDoors) {
			lk.getDoors().start();
		} else {
			lk.getDoors().stop();
		}
	}

	/**
	 * Reads a list of blocks: names, name patterns ({@code *_SHELF}) and block tags ({@code #campfires}). Old
	 * numeric block ids are replaced with names in the config, once.
	 */
	private Set<Material> loadBlockList(FileConfiguration config, String key) {
		Set<Material> set = EnumSet.noneOf(Material.class);
		List<?> list = config.getList(key);
		if (list == null) {
			return set;
		}
		List<String> names = new ArrayList<>();
		boolean migrated = false;
		for (Object entry : list) {
			if (entry == null) {
				continue;
			}
			String text = entry.toString().trim();
			if (text.startsWith("#") || text.contains("*")) {
				// a block tag (#wooden_shelves) or a name pattern (*_SHELF): whatever this version has of it
				Set<Material> matched = text.startsWith("#") ? lockette().getBlockAccess().getTagged(text) : Materials.matchBlocks(text);
				if (matched == null || matched.isEmpty()) {
					lockette().getLogger().info(key + ": " + text + " matches no blocks on this server version, ignored.");
				} else {
					set.addAll(matched);
				}
				names.add(text);
				continue;
			}
			Material m = MaterialNames.resolve(entry);
			if (MaterialNames.isId(entry)) {
				if (m == null) {
					lockette().getLogger().warning(key + ": unknown block id " + entry + " was removed.");
				} else {
					names.add(m.name());
				}
				migrated = true;
			} else {
				names.add(text);
			}
			if (m == null) {
				if (!MaterialNames.isId(entry)) {
					lockette().getLogger().info(key + ": " + text + " is not a block on this server version, ignored.");
				}
			} else if (m.isBlock()) {
				set.add(m);
			}
		}
		if (migrated) {
			// replace the numeric ids of older versions with names, once
			config.set(key, names);
			lockette().saveConfig();
			lockette().getLogger().info(key + ": block ids were replaced with names.");
		}
		return set;
	}

	public boolean isMsgUser() {
		return this.msgUser;
	}

	public boolean isMsgOwner() {
		return this.msgOwner;
	}

	public boolean isMsgAdmin() {
		return this.msgAdmin;
	}

	public boolean isMsgError() {
		return this.msgError;
	}

	public boolean isMsgHelp() {
		return this.msgHelp;
	}

	/**
	 * @return true if explosions spare every lockable container, locked or not.
	 */
	public boolean isExplosionProtectionAll() {
		return this.explosionProtectionAll;
	}

	/**
	 * @return true if locking needs the lockette.user.create.* permissions.
	 */
	public boolean isUsePermissions() {
		return this.usePermissions;
	}

	public boolean isProtectDoors() {
		return this.protectDoors;
	}

	public boolean isProtectTrapDoors() {
		return this.protectTrapDoors;
	}

	public boolean isAdminSnoop() {
		return this.adminSnoop;
	}

	public boolean isAdminBypass() {
		return this.adminBypass;
	}

	public boolean isAdminBreak() {
		return this.adminBreak;
	}

	public boolean isHopperBlocking() {
		return this.hopperBlocking;
	}

	public boolean isQuickProtect() {
		return this.quickProtect;
	}

	/**
	 * @return quick protect for players who have not used /lockette quick.
	 */
	public boolean isQuickProtectDefault() {
		return this.quickProtectDefault;
	}

	public boolean isColorTags() {
		return this.colorTags;
	}

	/**
	 * @return true if region / claim plugins are asked before a block is locked.
	 */
	public boolean isBuildCheck() {
		return this.buildCheck;
	}

	/**
	 * @return true if enable-debug is on: anybody may edit Lockette signs.
	 */
	public boolean isDebugMode() {
		return this.debugMode;
	}

	public int getDefaultDoorTimer() {
		return this.defaultDoorTimer;
	}

	@NotNull
	public String getBroadcastSnoopTarget() {
		return this.broadcastSnoopTarget == null ? "" : this.broadcastSnoopTarget;
	}

	@NotNull
	public String getBroadcastBreakTarget() {
		return this.broadcastBreakTarget == null ? "" : this.broadcastBreakTarget;
	}

	@NotNull
	public String getBroadcastReloadTarget() {
		return this.broadcastReloadTarget == null ? "" : this.broadcastReloadTarget;
	}
}
