package com.shulkerpeekplus.features;

import com.misterpemodder.shulkerboxtooltip.api.PreviewContext;
import com.misterpemodder.shulkerboxtooltip.api.ShulkerBoxTooltipApi;
import com.misterpemodder.shulkerboxtooltip.api.provider.PreviewProvider;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.shulkerpeekplus.analysis.ContainerAnalytics;
import com.shulkerpeekplus.config.PeekPlusConfig;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PeekCommandHandler {
  private PeekCommandHandler() {}

  public static void register() {
    ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
        dispatcher.register(ClientCommands.literal("shulkerpeek")
            .then(ClientCommands.literal("find")
                .then(ClientCommands.argument("query", StringArgumentType.greedyString())
                    .executes(ctx -> runFind(StringArgumentType.getString(ctx, "query")))))
            .then(ClientCommands.literal("clear")
                .executes(ctx -> {
                  ContainerSearchState.close(true);
                  send("Cleared ShulkerPeek+ search filter.");
                  return 1;
                }))
            .then(ClientCommands.literal("summary")
                .executes(ctx -> runSummary()))
            .then(ClientCommands.literal("theme")
                .then(ClientCommands.argument("name", StringArgumentType.word())
                    .executes(ctx -> {
                      PeekTheme theme = PeekTheme.byName(StringArgumentType.getString(ctx, "name"));
                      PeekPlusConfig cfg = PeekPlusConfig.get();
                      cfg.theme = theme;
                      cfg.save();
                      send("Theme switched to " + theme.displayName + ".");
                      return 1;
                    })))
            .then(ClientCommands.literal("sort")
                .then(ClientCommands.argument("mode", StringArgumentType.word())
                    .executes(ctx -> {
                      PreviewSortMode mode = PreviewSortMode.byName(StringArgumentType.getString(ctx, "mode"));
                      PeekPlusConfig cfg = PeekPlusConfig.get();
                      cfg.sortMode = mode;
                      cfg.save();
                      send("Preview sort mode set to " + mode.label + ".");
                      return 1;
                    })))
            .then(ClientCommands.literal("pin")
                .then(ClientCommands.literal("clear")
                    .executes(ctx -> {
                      ContainerPinManager.clearAll();
                      return 1;
                    })))
            .then(ClientCommands.literal("toggle")
                .then(ClientCommands.argument("feature", StringArgumentType.word())
                    .executes(ctx -> {
                      String feat = StringArgumentType.getString(ctx, "feature");
                      if (PeekPlusConfig.get().toggleByName(feat)) {
                        send("Toggled feature: " + feat);
                      } else {
                        send("Unknown feature '" + feat + "'. Try: capacity, enchants, durability, categories, rarity, autolabel, duplicates, food, fuel, explosives, resources, potions, nested, delta, badges, combat, hotkeys.");
                      }
                      return 1;
                    })))
        )
    );
  }

  private static int runFind(String query) {
    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null) return 0;

    ContainerSearchState.setQuery(query);
    String needle = query.toLowerCase(Locale.ROOT);
    List<String> hits = new ArrayList<>();

    for (int invSlot = 0; invSlot < player.getInventory().getContainerSize(); invSlot++) {
      ItemStack stack = player.getInventory().getItem(invSlot);
      if (stack.isEmpty()) continue;

      PreviewContext ctx = PreviewContext.builder(stack).withOwner(player).build();
      PreviewProvider provider = ShulkerBoxTooltipApi.getPreviewProviderForStackWithOverrides(stack);
      if (provider == null) continue;

      List<ItemStack> items = provider.getInventory(ctx);
      int matchedCount = 0;
      for (ItemStack inner : items) {
        if (ContainerSearchState.matchesStack(inner, needle, 0)) {
          matchedCount += inner.getCount();
        }
      }
      if (matchedCount > 0) {
        hits.add(stack.getHoverName().getString() + " (inv slot " + (invSlot + 1) + "): " + matchedCount + " matching");
      }
    }

    if (hits.isEmpty()) {
      send("No containers in your inventory contain '" + query + "'.");
    } else {
      send("Found '" + query + "' in " + hits.size() + " container(s) — matching boxes highlighted:");
      for (String hit : hits) {
        send("  - " + hit);
      }
    }
    return 1;
  }

  private static int runSummary() {
    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null) return 0;

    int containers = 0;
    int totalItems = 0;
    int occupiedSlots = 0;
    int totalSlots = 0;
    int foodTotal = 0;
    int smeltTotal = 0;

    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
      ItemStack stack = player.getInventory().getItem(i);
      if (stack.isEmpty()) continue;
      PreviewContext ctx = PreviewContext.builder(stack).withOwner(player).build();
      PreviewProvider provider = ShulkerBoxTooltipApi.getPreviewProviderForStackWithOverrides(stack);
      if (provider == null) continue;

      List<ItemStack> items = provider.getInventory(ctx);
      ContainerAnalytics.ContainerReport rep = ContainerAnalytics.analyze(
          items, provider.getInventoryMaxSize(ctx), PeekPlusConfig.get().lowDurabilityThreshold
      );
      containers++;
      totalItems += rep.totalItems();
      occupiedSlots += rep.occupiedSlots();
      totalSlots += rep.totalSlots();
      foodTotal += rep.totalNutrition();
      smeltTotal += rep.totalSmeltItems();
    }

    if (containers == 0) {
      send("No Shulker Boxes, Bundles, or previewable containers found in inventory.");
      return 1;
    }

    int pct = totalSlots == 0 ? 0 : Math.round((occupiedSlots * 100f) / totalSlots);
    send("Inventory Container Audit: " + containers + " containers | "
        + occupiedSlots + "/" + totalSlots + " slots (" + pct + "%) | "
        + totalItems + " items"
        + (foodTotal > 0 ? " | " + foodTotal + " hunger" : "")
        + (smeltTotal > 0 ? " | smelts " + smeltTotal : ""));
    return 1;
  }

  private static void send(String message) {
    LocalPlayer player = Minecraft.getInstance().player;
    if (player != null) {
      player.sendSystemMessage(
          Component.literal("[ShulkerPeek+] ").withStyle(ChatFormatting.LIGHT_PURPLE)
              .append(Component.literal(message).withStyle(ChatFormatting.WHITE))
      );
    }
  }
}
