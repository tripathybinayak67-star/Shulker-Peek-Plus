package com.shulkerpeekplus;

import com.misterpemodder.shulkerboxtooltip.api.PreviewContext;
import com.misterpemodder.shulkerboxtooltip.api.provider.PreviewProvider;
import com.shulkerpeekplus.config.PeekPlusConfig;
import com.shulkerpeekplus.features.ClipboardExporter;
import com.shulkerpeekplus.features.ContainerDiffTracker;
import com.shulkerpeekplus.features.ContainerPinManager;
import com.shulkerpeekplus.features.ContainerSearchState;
import com.shulkerpeekplus.features.HoverInteractionState;
import com.shulkerpeekplus.features.PeekCommandHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.List;

public class ShulkerPeekPlusClient implements ClientModInitializer {
  public static final String MOD_ID = "shulkerpeekplus";
  public static final Logger LOGGER = LogManager.getLogger("ShulkerPeek+");

  @Override
  public void onInitializeClient() {
    PeekPlusConfig.get();
    PeekCommandHandler.register();

    HudElementRegistry.addLast(
        Identifier.fromNamespaceAndPath(MOD_ID, "pinned_previews"),
        ContainerPinManager::renderHud
    );

    ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
      if (!(screen instanceof AbstractContainerScreen<?>)) {
        return;
      }

      ScreenEvents.afterExtract(screen).register((s, graphics) -> ContainerSearchState.renderSearchBar(graphics));

      ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
        int key = event.key();
        int mods = event.modifiers();
        boolean ctrl = (mods & 2) != 0;
        boolean shift = (mods & 1) != 0;

        if (ctrl && key == InputConstants.KEY_F) {
          if (ContainerSearchState.isActive()) {
            ContainerSearchState.close(false);
          } else {
            ContainerSearchState.open();
          }
          return false;
        }

        if (ContainerSearchState.isActive()) {
          if (key == InputConstants.KEY_ESCAPE) {
            ContainerSearchState.close(true);
            return false;
          }
          if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            ContainerSearchState.close(false);
            return false;
          }
          if (key == InputConstants.KEY_BACKSPACE) {
            ContainerSearchState.backspace();
            return false;
          }
          return false;
        }

        if (HoverInteractionState.hasActiveHover()) {
          ItemStack hovered = HoverInteractionState.getLastHoveredStack();
          PreviewProvider provider = HoverInteractionState.getLastProvider();
          PreviewContext ctx = HoverInteractionState.getLastContext();

          if (provider != null && ctx != null) {
            if (ctrl && shift && key == InputConstants.KEY_C) {
              ClipboardExporter.copyManifest(
                  hovered.getHoverName().getString(),
                  provider.getInventory(ctx),
                  provider.getInventoryMaxSize(ctx)
              );
              return false;
            }
            if (key == InputConstants.KEY_P) {
              if (shift) {
                ContainerPinManager.clearAll();
              } else {
                List<ItemStack> inv = provider.getInventory(ctx);
                int accent = 0xFF000000 | provider.getWindowColorKey(ctx).rgb();
                ContainerPinManager.pin(hovered.getHoverName().getString(), accent, inv, provider.getInventoryMaxSize(ctx));
              }
              return false;
            }
            if (key == InputConstants.KEY_C && !ctrl) {
              ContainerDiffTracker.setReference(hovered.getHoverName().getString(), provider.getInventory(ctx));
              return false;
            }
            if (key == InputConstants.KEY_TAB) {
              PeekPlusConfig cfg = PeekPlusConfig.get();
              cfg.sortMode = cfg.sortMode.next();
              cfg.save();
              toast("Preview sort: " + cfg.sortMode.label);
              return false;
            }
            if (key == InputConstants.KEY_T) {
              PeekPlusConfig cfg = PeekPlusConfig.get();
              cfg.theme = cfg.theme.next();
              cfg.save();
              toast("Theme: " + cfg.theme.displayName);
              return false;
            }
          }
        }
        return true;
      });

      ScreenKeyboardEvents.allowCharType(screen).register((s, event) -> {
        if (ContainerSearchState.isActive()) {
          if (event.isAllowedChatCharacter()) {
            ContainerSearchState.appendChar(event.codepointAsString());
          }
          return false;
        }
        return true;
      });

      ScreenMouseEvents.allowMouseScroll(screen).register((s, mouseX, mouseY, horiz, vert) -> {
        if (HoverInteractionState.hasActiveHover() && vert != 0.0) {
          PreviewProvider provider = HoverInteractionState.getLastProvider();
          PreviewContext ctx = HoverInteractionState.getLastContext();
          if (provider != null && ctx != null) {
            int maxRows = PeekPlusConfig.get().maxVisibleRows;
            int rowSize = Math.max(1, provider.getMaxRowSize(ctx));
            int totalRows = (int) Math.ceil(provider.getInventoryMaxSize(ctx) / (double) rowSize);
            if (totalRows > maxRows) {
              int maxPage = Math.max(0, totalRows - maxRows);
              HoverInteractionState.adjustScrollPage(vert < 0 ? 1 : -1, maxPage);
              return false;
            }
          }
        }
        return true;
      });
    });

    LOGGER.info("ShulkerPeek+ ready (theme: {}, sort: {})",
        PeekPlusConfig.get().theme.displayName, PeekPlusConfig.get().sortMode.label);
  }

  public static boolean isInCombatAutoHide() {
    PeekPlusConfig cfg = PeekPlusConfig.get();
    if (!cfg.combatAutoHide) return false;
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) return false;
    return mc.player.getHealth() <= cfg.combatHealthThreshold || mc.player.hurtTime > 0;
  }

  private static void toast(String message) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player != null) {
      mc.player.sendOverlayMessage(Component.literal(message));
    }
  }
}
