package com.shulkerpeekplus.analysis;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ContainerAnalytics {

  private ContainerAnalytics() {}

  public enum ItemCategory {
    COMBAT("Combat Gear", 0xFFE05252),
    TOOLS("Tool Box", 0xFF38BDF8),
    FOOD("Food Crate", 0xFF4ADE80),
    REDSTONE("Redstone Lab", 0xFFDC2626),
    POTIONS("Brewing Pack", 0xFFC084FC),
    VALUABLES("Ore Vault", 0xFFFACC15),
    BLOCKS("Builder's Box", 0xFF94A3B8),
    MISC("Mixed Storage", 0xFFCBD5E1);

    public final String autoLabel;
    public final int color;

    ItemCategory(String autoLabel, int color) {
      this.autoLabel = autoLabel;
      this.color = color;
    }
  }

  public enum RarityTier {
    COMMON("Common", 0xFF9CA3AF),
    UNCOMMON("Uncommon", 0xFF4ADE80),
    RARE("Rare", 0xFF38BDF8),
    EPIC("Epic", 0xFFC084FC),
    MYTHIC("Mythic", 0xFFFBBF24);

    public final String label;
    public final int color;

    RarityTier(String label, int color) {
      this.label = label;
      this.color = color;
    }

    public static RarityTier fromScore(int score) {
      if (score >= 420) return MYTHIC;
      if (score >= 220) return EPIC;
      if (score >= 100) return RARE;
      if (score >= 35) return UNCOMMON;
      return COMMON;
    }
  }

  public record ContainerReport(
      int occupiedSlots,
      int totalSlots,
      float fillRatio,
      int totalItems,
      double stackEquivalents,
      int nestedContainerCount,
      int maxNestingDepth,
      int nestedItemCount,
      int enchantedItemCount,
      int lowDurabilityCount,
      float lowestDurabilityRatio,
      int duplicateMergeableSlots,
      Set<Integer> mergeableSlotIndices,
      int totalNutrition,
      float totalSaturation,
      int totalSmeltItems,
      int tntCount,
      int endCrystalCount,
      int respawnAnchorCount,
      int rocketCount,
      int maxRocketFlight,
      Map<String, Integer> blockEquivalents,
      int rarityScore,
      RarityTier rarityTier,
      String suggestedLabel
  ) {
    public int fillPercent() {
      return Math.round(fillRatio * 100f);
    }
  }

  public static ContainerReport analyze(List<ItemStack> stacks, int capacity, float lowDurabilityThreshold) {
    int totalSlots = Math.max(capacity, stacks.size());
    int occupied = 0;
    int totalItems = 0;
    double stackEq = 0.0;
    int nestedContainers = 0;
    int maxDepth = 0;
    int nestedItems = 0;
    int enchantedCount = 0;
    int lowDurabilityCount = 0;
    float lowestDurability = 1.0f;
    int totalNutrition = 0;
    float totalSaturation = 0f;
    int totalSmelt = 0;
    int tntCount = 0;
    int crystalCount = 0;
    int anchorCount = 0;
    int rocketCount = 0;
    int maxFlight = 0;
    int rarityScore = 0;

    Map<ItemCategory, Integer> categoryWeights = new EnumMap<>(ItemCategory.class);
    Map<String, List<Integer>> partialSlotsByKey = new HashMap<>();
    Map<String, Integer> rawResources = new LinkedHashMap<>();

    for (int i = 0; i < stacks.size(); i++) {
      ItemStack stack = stacks.get(i);
      if (stack.isEmpty()) continue;

      occupied++;
      int count = stack.getCount();
      totalItems += count;
      stackEq += (double) count / Math.max(1, stack.getMaxStackSize());

      if (hasAnyEnchantment(stack)) {
        enchantedCount++;
      }

      if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
        float dur = 1.0f - ((float) stack.getDamageValue() / stack.getMaxDamage());
        if (dur < lowestDurability) lowestDurability = dur;
        if (dur <= lowDurabilityThreshold) lowDurabilityCount++;
      }

      ItemCategory cat = classify(stack);
      categoryWeights.merge(cat, count, Integer::sum);

      if (count < stack.getMaxStackSize()) {
        String mergeKey = BuiltInRegistries.ITEM.getKey(stack.getItem()) + "|" + stack.getComponents().hashCode();
        partialSlotsByKey.computeIfAbsent(mergeKey, k -> new ArrayList<>()).add(i);
      }

      FoodProperties food = stack.get(DataComponents.FOOD);
      if (food != null) {
        totalNutrition += food.nutrition() * count;
        totalSaturation += food.saturation() * count;
      }

      totalSmelt += smeltPowerPerItem(stack.getItem()) * count;

      Item item = stack.getItem();
      if (item == Items.TNT) tntCount += count;
      else if (item == Items.END_CRYSTAL) crystalCount += count;
      else if (item == Items.RESPAWN_ANCHOR) anchorCount += count;
      else if (item == Items.FIREWORK_ROCKET) {
        rocketCount += count;
        Fireworks fw = stack.get(DataComponents.FIREWORKS);
        if (fw != null && fw.flightDuration() > maxFlight) {
          maxFlight = fw.flightDuration();
        }
      }

      accumulateResourceEquivalents(item, count, rawResources);
      rarityScore += scoreStack(stack);

      int[] nestedMetrics = inspectNested(stack, 1, 4);
      if (nestedMetrics[0] > 0) {
        nestedContainers += nestedMetrics[0];
        maxDepth = Math.max(maxDepth, nestedMetrics[1]);
        nestedItems += nestedMetrics[2];
      }
    }

    Set<Integer> mergeableIndices = new HashSet<>();
    int wastedSlots = 0;
    for (List<Integer> indices : partialSlotsByKey.values()) {
      if (indices.size() > 1) {
        int combined = 0;
        int maxStack = stacks.get(indices.getFirst()).getMaxStackSize();
        for (int idx : indices) {
          combined += stacks.get(idx).getCount();
        }
        int needed = (combined + maxStack - 1) / maxStack;
        if (needed < indices.size()) {
          wastedSlots += (indices.size() - needed);
          mergeableIndices.addAll(indices);
        }
      }
    }

    Map<String, Integer> blockEquiv = new LinkedHashMap<>();
    for (Map.Entry<String, Integer> entry : rawResources.entrySet()) {
      int blocks = entry.getValue() / 9;
      if (blocks > 0) {
        blockEquiv.put(entry.getKey(), blocks);
      }
    }

    String suggestedLabel = computeAutoLabel(categoryWeights, occupied, totalItems);
    float fillRatio = totalSlots <= 0 ? 0f : Math.min(1f, (float) occupied / totalSlots);

    return new ContainerReport(
        occupied,
        totalSlots,
        fillRatio,
        totalItems,
        stackEq,
        nestedContainers,
        maxDepth,
        nestedItems,
        enchantedCount,
        lowDurabilityCount,
        lowestDurability,
        wastedSlots,
        mergeableIndices,
        totalNutrition,
        totalSaturation,
        totalSmelt,
        tntCount,
        crystalCount,
        anchorCount,
        rocketCount,
        maxFlight,
        blockEquiv,
        rarityScore,
        RarityTier.fromScore(rarityScore),
        suggestedLabel
    );
  }

  private static int[] inspectNested(ItemStack stack, int depth, int maxAllowedDepth) {
    if (depth > maxAllowedDepth || stack.isEmpty()) {
      return new int[]{0, 0, 0};
    }
    List<ItemStack> children = extractDirectContents(stack);
    if (children.isEmpty()) {
      return new int[]{0, 0, 0};
    }
    int containers = 1;
    int deepest = depth;
    int items = 0;
    for (ItemStack child : children) {
      if (child.isEmpty()) continue;
      items += child.getCount();
      int[] sub = inspectNested(child, depth + 1, maxAllowedDepth);
      containers += sub[0];
      deepest = Math.max(deepest, sub[1]);
      items += sub[2];
    }
    return new int[]{containers, deepest, items};
  }

  public static List<ItemStack> extractDirectContents(ItemStack stack) {
    List<ItemStack> result = new ArrayList<>();
    ItemContainerContents container = stack.get(DataComponents.CONTAINER);
    if (container != null) {
      for (ItemStackTemplate tmpl : container.nonEmptyItems()) {
        ItemStack inner = tmpl.create();
        if (!inner.isEmpty()) result.add(inner);
      }
      return result;
    }
    BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
    if (bundle != null) {
      for (ItemStackTemplate tmpl : bundle.items()) {
        ItemStack inner = tmpl.create();
        if (!inner.isEmpty()) result.add(inner);
      }
    }
    return result;
  }

  public static boolean isContainerItem(ItemStack stack) {
    if (stack.isEmpty()) return false;
    if (stack.get(DataComponents.CONTAINER) != null || stack.get(DataComponents.BUNDLE_CONTENTS) != null) {
      return true;
    }
    Item item = stack.getItem();
    return item == Items.ENDER_CHEST
        || (item instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock);
  }

  public static boolean hasAnyEnchantment(ItemStack stack) {
    ItemEnchantments ench = stack.get(DataComponents.ENCHANTMENTS);
    if (ench != null && !ench.isEmpty()) return true;
    ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
    return stored != null && !stored.isEmpty();
  }

  public static String topEnchantBadge(ItemStack stack) {
    ItemEnchantments ench = stack.get(DataComponents.ENCHANTMENTS);
    if (ench == null || ench.isEmpty()) {
      ench = stack.get(DataComponents.STORED_ENCHANTMENTS);
    }
    if (ench == null || ench.isEmpty()) {
      return "";
    }
    String bestTag = "";
    int bestLevel = -1;
    for (Holder<Enchantment> holder : ench.keySet()) {
      int level = ench.getLevel(holder);
      if (level > bestLevel) {
        bestLevel = level;
        String path = holder.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        bestTag = abbreviateEnchant(path, level);
      }
    }
    return bestTag;
  }

  private static String abbreviateEnchant(String path, int level) {
    String prefix = switch (path) {
      case "mending" -> "M";
      case "unbreaking" -> "U";
      case "protection" -> "P";
      case "sharpness" -> "S";
      case "efficiency" -> "E";
      case "fortune" -> "F";
      case "silk_touch" -> "ST";
      case "looting" -> "L";
      case "power" -> "PW";
      case "infinity" -> "IN";
      case "feather_falling" -> "FF";
      case "fire_aspect" -> "FA";
      case "thorns" -> "TH";
      case "respiration" -> "RS";
      case "depth_strider" -> "DS";
      case "frost_walker" -> "FW";
      case "soul_speed" -> "SS";
      case "swift_sneak" -> "SN";
      case "wind_burst" -> "WB";
      case "breach" -> "BR";
      case "density" -> "DN";
      default -> path.isEmpty() ? "*" : path.substring(0, Math.min(2, path.length())).toUpperCase();
    };
    return (level <= 1 && (prefix.equals("M") || prefix.equals("ST") || prefix.equals("IN")))
        ? prefix
        : prefix + level;
  }

  public static String potionBadge(ItemStack stack) {
    PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
    if (contents == null) return "";
    for (MobEffectInstance effect : contents.getAllEffects()) {
      Holder<MobEffect> holder = effect.getEffect();
      String path = holder.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
      return switch (path) {
        case "strength" -> "STR";
        case "speed" -> "SPD";
        case "regeneration" -> "REG";
        case "fire_resistance" -> "FIR";
        case "instant_health" -> "HEL";
        case "invisibility" -> "INV";
        case "night_vision" -> "NV";
        case "water_breathing" -> "WTR";
        case "jump_boost" -> "JMP";
        case "slow_falling" -> "SF";
        case "poison" -> "PSN";
        case "weakness" -> "WK";
        case "slowness" -> "SLW";
        case "instant_damage" -> "DMG";
        case "turtle_master" -> "TRT";
        default -> path.isEmpty() ? "POT" : path.substring(0, Math.min(3, path.length())).toUpperCase();
      };
    }
    return "";
  }

  public static ItemCategory classify(ItemStack stack) {
    if (stack.isEmpty()) return ItemCategory.MISC;
    if (stack.get(DataComponents.FOOD) != null) return ItemCategory.FOOD;
    if (stack.get(DataComponents.POTION_CONTENTS) != null) return ItemCategory.POTIONS;

    String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    if (id.contains("sword") || id.contains("bow") || id.contains("trident") || id.contains("mace")
        || id.contains("shield") || id.contains("helmet") || id.contains("chestplate")
        || id.contains("leggings") || id.contains("boots") || id.contains("arrow")
        || id.equals("totem_of_undying") || id.equals("tnt") || id.equals("end_crystal")) {
      return ItemCategory.COMBAT;
    }
    if (id.contains("pickaxe") || id.contains("axe") || id.contains("shovel") || id.contains("hoe")
        || id.contains("shears") || id.contains("flint_and_steel") || id.contains("fishing_rod")
        || id.equals("elytra") || id.equals("brush") || id.equals("spyglass")) {
      return ItemCategory.TOOLS;
    }
    if (id.contains("redstone") || id.contains("repeater") || id.contains("comparator")
        || id.contains("piston") || id.contains("observer") || id.contains("hopper")
        || id.contains("dispenser") || id.contains("dropper") || id.contains("lever")
        || id.contains("crafter") || id.contains("target") || id.contains("sculk_sensor")) {
      return ItemCategory.REDSTONE;
    }
    if (id.contains("diamond") || id.contains("netherite") || id.contains("emerald")
        || id.contains("gold_ingot") || id.contains("gold_block") || id.contains("iron_ingot")
        || id.contains("iron_block") || id.contains("lapis") || id.contains("ancient_debris")
        || id.contains("nether_star") || id.equals("beacon") || id.equals("dragon_egg")
        || id.equals("heavy_core") || id.equals("enchanted_golden_apple")) {
      return ItemCategory.VALUABLES;
    }
    if (stack.getItem() instanceof BlockItem) {
      return ItemCategory.BLOCKS;
    }
    return ItemCategory.MISC;
  }

  public static int scoreStack(ItemStack stack) {
    if (stack.isEmpty()) return 0;
    int base = 1;
    Rarity rarity = stack.getRarity();
    if (rarity == Rarity.UNCOMMON) base += 6;
    else if (rarity == Rarity.RARE) base += 18;
    else if (rarity == Rarity.EPIC) base += 45;

    String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    if (id.contains("netherite")) base += 30;
    else if (id.contains("diamond")) base += 12;
    else if (id.equals("elytra") || id.equals("totem_of_undying") || id.equals("beacon") || id.equals("nether_star")) base += 40;
    else if (id.contains("shulker")) base += 15;
    else if (id.contains("emerald") || id.contains("gold")) base += 4;

    ItemEnchantments ench = stack.get(DataComponents.ENCHANTMENTS);
    if (ench != null) {
      for (Holder<Enchantment> h : ench.keySet()) {
        base += 8 * ench.getLevel(h);
      }
    }
    ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
    if (stored != null) {
      for (Holder<Enchantment> h : stored.keySet()) {
        base += 6 * stored.getLevel(h);
      }
    }
    return base + Math.min(stack.getCount(), 64) / 8;
  }

  private static int smeltPowerPerItem(Item item) {
    if (item == Items.LAVA_BUCKET) return 100;
    if (item == Items.COAL_BLOCK) return 80;
    if (item == Items.DRIED_KELP_BLOCK) return 20;
    if (item == Items.BLAZE_ROD) return 12;
    if (item == Items.COAL || item == Items.CHARCOAL) return 8;
    String id = BuiltInRegistries.ITEM.getKey(item).getPath();
    if (id.endsWith("_planks") || id.endsWith("_log") || id.endsWith("_wood")) return 1;
    return 0;
  }

  private static void accumulateResourceEquivalents(Item item, int count, Map<String, Integer> map) {
    if (item == Items.DIAMOND) map.merge("Diamond", count, Integer::sum);
    else if (item == Items.DIAMOND_BLOCK) map.merge("Diamond", count * 9, Integer::sum);
    else if (item == Items.IRON_INGOT || item == Items.RAW_IRON) map.merge("Iron", count, Integer::sum);
    else if (item == Items.IRON_BLOCK || item == Items.RAW_IRON_BLOCK) map.merge("Iron", count * 9, Integer::sum);
    else if (item == Items.GOLD_INGOT || item == Items.RAW_GOLD) map.merge("Gold", count, Integer::sum);
    else if (item == Items.GOLD_BLOCK || item == Items.RAW_GOLD_BLOCK) map.merge("Gold", count * 9, Integer::sum);
    else if (item == Items.EMERALD) map.merge("Emerald", count, Integer::sum);
    else if (item == Items.EMERALD_BLOCK) map.merge("Emerald", count * 9, Integer::sum);
    else if (item == Items.NETHERITE_INGOT) map.merge("Netherite", count, Integer::sum);
    else if (item == Items.NETHERITE_BLOCK) map.merge("Netherite", count * 9, Integer::sum);
    else if (item == Items.COAL) map.merge("Coal", count, Integer::sum);
    else if (item == Items.COAL_BLOCK) map.merge("Coal", count * 9, Integer::sum);
    else if (item == Items.REDSTONE) map.merge("Redstone", count, Integer::sum);
    else if (item == Items.REDSTONE_BLOCK) map.merge("Redstone", count * 9, Integer::sum);
  }

  private static String computeAutoLabel(Map<ItemCategory, Integer> weights, int occupied, int totalItems) {
    if (occupied == 0 || totalItems == 0) return "Empty Container";
    ItemCategory top = ItemCategory.MISC;
    int max = -1;
    for (Map.Entry<ItemCategory, Integer> entry : weights.entrySet()) {
      if (entry.getValue() > max) {
        max = entry.getValue();
        top = entry.getKey();
      }
    }
    if ((double) max / totalItems >= 0.45) {
      return top.autoLabel;
    }
    return "Mixed Kit";
  }
}
