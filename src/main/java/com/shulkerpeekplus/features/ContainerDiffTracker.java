package com.shulkerpeekplus.features;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ContainerDiffTracker {
  public record DiffSummary(int addedTypes, int removedTypes, int netItemDelta, String referenceTitle) {}

  private static String referenceTitle = null;
  private static Map<String, Integer> referenceCounts = null;

  private static final Map<String, Map<String, Integer>> SESSION_SNAPSHOTS = new HashMap<>();
  private static final Map<String, DiffSummary> LAST_DELTAS = new HashMap<>();

  private ContainerDiffTracker() {}

  public static void setReference(String title, List<ItemStack> stacks) {
    referenceTitle = title;
    referenceCounts = tally(stacks);
    Minecraft mc = Minecraft.getInstance();
    if (mc.player != null) {
      mc.player.sendOverlayMessage(Component.literal("Compare reference set: " + title));
    }
  }

  public static void clearReference() {
    referenceTitle = null;
    referenceCounts = null;
  }

  public static boolean hasReference() {
    return referenceTitle != null && referenceCounts != null;
  }

  public static DiffSummary compareWithReference(String currentTitle, List<ItemStack> currentStacks) {
    if (!hasReference() || currentTitle.equals(referenceTitle)) {
      return null;
    }
    return computeDiff(referenceCounts, tally(currentStacks), referenceTitle);
  }

  public static DiffSummary recordAndCheckSessionDelta(String containerKey, List<ItemStack> stacks) {
    if (containerKey == null || containerKey.isBlank()) {
      return null;
    }
    Map<String, Integer> current = tally(stacks);
    Map<String, Integer> previous = SESSION_SNAPSHOTS.get(containerKey);
    if (previous == null) {
      SESSION_SNAPSHOTS.put(containerKey, current);
      return null;
    }
    if (!previous.equals(current)) {
      DiffSummary delta = computeDiff(previous, current, containerKey);
      SESSION_SNAPSHOTS.put(containerKey, current);
      LAST_DELTAS.put(containerKey, delta);
      return delta;
    }
    return LAST_DELTAS.get(containerKey);
  }

  private static DiffSummary computeDiff(Map<String, Integer> base, Map<String, Integer> target, String label) {
    int added = 0;
    int removed = 0;
    int net = 0;
    for (Map.Entry<String, Integer> e : target.entrySet()) {
      int prev = base.getOrDefault(e.getKey(), 0);
      int diff = e.getValue() - prev;
      if (diff > 0) added++;
      else if (diff < 0) removed++;
      net += diff;
    }
    for (Map.Entry<String, Integer> e : base.entrySet()) {
      if (!target.containsKey(e.getKey())) {
        removed++;
        net -= e.getValue();
      }
    }
    return new DiffSummary(added, removed, net, label);
  }

  private static Map<String, Integer> tally(List<ItemStack> stacks) {
    Map<String, Integer> map = new HashMap<>();
    for (ItemStack stack : stacks) {
      if (stack.isEmpty()) continue;
      String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
      map.merge(id, stack.getCount(), Integer::sum);
    }
    return map;
  }
}
