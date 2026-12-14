package com.shulkerpeekplus.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.shulkerpeekplus.ShulkerPeekPlusClient;
import com.shulkerpeekplus.features.PeekTheme;
import com.shulkerpeekplus.features.PreviewSortMode;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class PeekPlusConfig {
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
  private static final Path CONFIG_PATH = FabricLoader.getInstance()
      .getConfigDir()
      .resolve("shulkerpeekplus_extras.json");

  private static PeekPlusConfig instance;

  public PeekTheme theme = PeekTheme.CLASSIC;
  public PreviewSortMode sortMode = PreviewSortMode.NATIVE;

  public boolean showCapacityBar = true;
  public boolean showEnchantBadges = true;
  public boolean showDurabilityBadges = true;
  public float lowDurabilityThreshold = 0.15f;
  public boolean showCategoryColors = true;
  public boolean showRarityBadge = true;
  public boolean showAutoLabel = true;
  public boolean showDuplicateDetector = true;
  public boolean showFoodStats = true;
  public boolean showFuelStats = true;
  public boolean showExplosiveStats = true;
  public boolean showResourceEquivalents = true;
  public boolean showPotionBadges = true;
  public boolean showNestedDepthBadge = true;
  public boolean showSnapshotDelta = true;
  public boolean showInventoryItemBadges = true;
  public boolean showHotkeyFooter = true;
  public boolean combatAutoHide = true;
  public float combatHealthThreshold = 6.0f;
  public int maxPinnedContainers = 3;
  public int maxVisibleRows = 6;

  public static PeekPlusConfig get() {
    if (instance == null) {
      instance = load();
    }
    return instance;
  }

  public static PeekPlusConfig load() {
    if (Files.exists(CONFIG_PATH)) {
      try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
        PeekPlusConfig loaded = GSON.fromJson(reader, PeekPlusConfig.class);
        if (loaded != null) {
          loaded.sanitize();
          return loaded;
        }
      } catch (Exception e) {
        ShulkerPeekPlusClient.LOGGER.warn("Could not read {}, using defaults: {}", CONFIG_PATH.getFileName(), e.getMessage());
      }
    }
    PeekPlusConfig defaults = new PeekPlusConfig();
    defaults.save();
    return defaults;
  }

  public void save() {
    sanitize();
    try {
      Files.createDirectories(CONFIG_PATH.getParent());
      try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
        GSON.toJson(this, writer);
      }
    } catch (IOException e) {
      ShulkerPeekPlusClient.LOGGER.warn("Could not save {}: {}", CONFIG_PATH.getFileName(), e.getMessage());
    }
  }

  private void sanitize() {
    if (theme == null) theme = PeekTheme.CLASSIC;
    if (sortMode == null) sortMode = PreviewSortMode.NATIVE;
    lowDurabilityThreshold = Math.clamp(lowDurabilityThreshold, 0.05f, 0.50f);
    combatHealthThreshold = Math.clamp(combatHealthThreshold, 2.0f, 16.0f);
    maxPinnedContainers = Math.clamp(maxPinnedContainers, 1, 5);
    maxVisibleRows = Math.clamp(maxVisibleRows, 3, 12);
  }

  public boolean toggleByName(String key) {
    if (key == null) return false;
    switch (key.toLowerCase()) {
      case "capacity", "capacitybar" -> showCapacityBar = !showCapacityBar;
      case "enchants", "enchantbadges" -> showEnchantBadges = !showEnchantBadges;
      case "durability", "durabilitybadges" -> showDurabilityBadges = !showDurabilityBadges;
      case "categories", "categorycolors" -> showCategoryColors = !showCategoryColors;
      case "rarity", "raritybadge" -> showRarityBadge = !showRarityBadge;
      case "autolabel", "label" -> showAutoLabel = !showAutoLabel;
      case "duplicates", "merge" -> showDuplicateDetector = !showDuplicateDetector;
      case "food", "rations" -> showFoodStats = !showFoodStats;
      case "fuel", "smelting" -> showFuelStats = !showFuelStats;
      case "explosives", "rockets" -> showExplosiveStats = !showExplosiveStats;
      case "resources", "blocks" -> showResourceEquivalents = !showResourceEquivalents;
      case "potions", "potionbadges" -> showPotionBadges = !showPotionBadges;
      case "nested", "xray" -> showNestedDepthBadge = !showNestedDepthBadge;
      case "delta", "snapshot" -> showSnapshotDelta = !showSnapshotDelta;
      case "badges", "slotbadges" -> showInventoryItemBadges = !showInventoryItemBadges;
      case "combat", "combathide" -> combatAutoHide = !combatAutoHide;
      case "hotkeys", "footer" -> showHotkeyFooter = !showHotkeyFooter;
      default -> {
        return false;
      }
    }
    save();
    return true;
  }
}
