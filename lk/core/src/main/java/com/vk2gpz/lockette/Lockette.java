//
// This file is a component of Lockette for Bukkit, originally written by Acru Jovian,
// updated by ElgarL and now maintained by vk2gpz.
// Distributed under the The Non-Profit Open Software License version 3.0 (NPOSL-3.0)
// http://www.opensource.org/licenses/NOSL3.0
//
package com.vk2gpz.lockette;

import com.vk2gpz.lockette.api.LocketteProvider;
import com.vk2gpz.lockette.command.LocketteCommand;
import com.vk2gpz.lockette.compat.BlockAccess;
import com.vk2gpz.lockette.compat.BlockAccessFactory;
import com.vk2gpz.lockette.compat.Materials;
import com.vk2gpz.lockette.door.DoorController;
import com.vk2gpz.lockette.listener.BlockListener;
import com.vk2gpz.lockette.listener.ChunkListener;
import com.vk2gpz.lockette.listener.DebugListener;
import com.vk2gpz.lockette.listener.EnvironmentListener;
import com.vk2gpz.lockette.listener.InventoryListener;
import com.vk2gpz.lockette.listener.PlayerListener;
import com.vk2gpz.lockette.listener.SignListener;
import com.vk2gpz.lockette.protection.AccessResolver;
import com.vk2gpz.lockette.protection.LocketteAPIImpl;
import com.vk2gpz.lockette.protection.OwnerCache;
import com.vk2gpz.lockette.protection.PlayerLookup;
import com.vk2gpz.lockette.protection.ProtectionFinder;
import com.vk2gpz.lockette.protection.QuickProtectPrefs;
import com.vk2gpz.lockette.protection.SignTags;
import com.vk2gpz.lockette.scheduler.TaskScheduler;
import com.vk2gpz.lockette.store.InsertionSignStore;
import com.vk2gpz.lockette.store.NameOnlySignStore;
import com.vk2gpz.lockette.store.SignStore;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lockette: lock containers and doors with [Private] signs.
 */
public class Lockette extends JavaPlugin {
	/**
	 * The debug keys that /lockette debug can turn on.
	 */
	public static final List<String> DEBUG_KEYS = Collections.unmodifiableList(Arrays.asList("resolve", "quick", "blocks"));
	private static final Set<String> DEBUGGED = ConcurrentHashMap.newKeySet();

	private static Lockette INSTANCE;

	public static Lockette getInstance() {
		return INSTANCE;
	}

	public static boolean isDebugged(String key) {
		return DEBUGGED.contains(key);
	}

	/**
	 * @return the debug keys that are on now.
	 */
	public static Set<String> getDebugged() {
		return Collections.unmodifiableSet(DEBUGGED);
	}

	public static void setDebugged(String key, boolean on) {
		if (on) {
			DEBUGGED.add(key);
		} else {
			DEBUGGED.remove(key);
		}
	}

	private TaskScheduler scheduler;
	private BlockAccess blockAccess;
	private Materials materials;
	private SignStore signStore;
	private PlayerLookup playerLookup;
	private ProtectionFinder finder;
	private AccessResolver resolver;
	private OwnerCache ownerCache;
	private QuickProtectPrefs quickProtectPrefs;
	private DoorController doors;
	private Messages messages;
	private volatile SignTags signTags;
	private LocketteConfig config;

	@Override
	public void onEnable() {
		INSTANCE = this;
		PluginDescriptionFile pdfile = getDescription();

		this.blockAccess = BlockAccessFactory.create(getLogger());
		if (this.blockAccess == null) {
			getLogger().severe("This server version is not supported; Lockette is disabled.");
			getServer().getPluginManager().disablePlugin(this);
			return;
		}
		getLogger().info("Using " + this.blockAccess.getName());

		this.scheduler = TaskScheduler.create(this);
		this.materials = new Materials(this.blockAccess);
		getLogger().info("Block kinds are read " + this.materials.getDescription());
		// the owners' UUIDs are kept on the signs themselves
		this.signStore = this.blockAccess.createSignStore(this); // 1.14+: persistent data
		if (this.signStore == null) {
			this.signStore = InsertionSignStore.create(this); // 1.8 - 1.13: in the sign text
		}
		if (this.signStore == null) {
			getLogger().warning("Owner UUIDs cannot be kept on this server version; names on signs are matched by name.");
			this.signStore = new NameOnlySignStore();
		}
		getLogger().info("Sign owners are kept " + this.signStore.getDescription() + ".");
		this.playerLookup = new PlayerLookup();
		for (Player p : getServer().getOnlinePlayers()) {
			this.playerLookup.remember(p);
		}
		this.finder = new ProtectionFinder(this);
		this.resolver = new AccessResolver(this);
		this.ownerCache = new OwnerCache();
		this.quickProtectPrefs = new QuickProtectPrefs(this, this.scheduler);
		this.doors = new DoorController(this);
		this.messages = new Messages(this);

		saveDefaultConfig();
		this.messages.saveBundled();
		this.config = new LocketteConfig(this);

		PluginManager pm = getServer().getPluginManager();
		pm.registerEvents(new BlockListener(this), this);
		pm.registerEvents(new SignListener(this), this);
		pm.registerEvents(new PlayerListener(this), this);
		pm.registerEvents(new EnvironmentListener(this), this);
		pm.registerEvents(new InventoryListener(this), this);
		pm.registerEvents(new DebugListener(this), this);
		ChunkListener chunks = new ChunkListener(this);
		pm.registerEvents(chunks, this);
		// old name-only signs get their owners' UUIDs once the names of the players are known
		this.playerLookup.loadAsync(this, this.scheduler, chunks::scanLoadedChunks);

		PluginCommand command = getCommand("lockette");
		if (command != null) {
			LocketteCommand executor = new LocketteCommand(this);
			command.setExecutor(executor);
			command.setTabCompleter(executor);
		}

		LocketteProvider.register(new LocketteAPIImpl(this));
		getLogger().info(pdfile.getName() + " version " + pdfile.getVersion() + " is Enabled. Ready to protect your containers.");
	}

	@Override
	public void onDisable() {
		LocketteProvider.register(null);
		if (this.doors != null) {
			this.doors.stop();
		}
		if (this.signStore != null) {
			this.signStore.close();
		}
		DEBUGGED.clear();
		PluginDescriptionFile pdFile = getDescription();
		getLogger().info(pdFile.getName() + " version " + pdFile.getVersion() + " is Disabled");
	}

	public TaskScheduler getScheduler() {
		return this.scheduler;
	}

	public BlockAccess getBlockAccess() {
		return this.blockAccess;
	}

	public Materials getMaterials() {
		return this.materials;
	}

	public SignStore getSignStore() {
		return this.signStore;
	}

	public PlayerLookup getPlayerLookup() {
		return this.playerLookup;
	}

	public ProtectionFinder getFinder() {
		return this.finder;
	}

	public AccessResolver getResolver() {
		return this.resolver;
	}

	public OwnerCache getOwnerCache() {
		return this.ownerCache;
	}

	public QuickProtectPrefs getQuickProtectPrefs() {
		return this.quickProtectPrefs;
	}

	public DoorController getDoors() {
		return this.doors;
	}

	public Messages getMessages() {
		return this.messages;
	}

	public SignTags getSignTags() {
		return this.signTags;
	}

	void setSignTags(SignTags tags) {
		this.signTags = tags;
	}

	public LocketteConfig getLocketteConfig() {
		// LocketteConfig's constructor loads the config, before this.config is assigned
		return this.config != null ? this.config : LocketteConfig.getInstance();
	}
}
