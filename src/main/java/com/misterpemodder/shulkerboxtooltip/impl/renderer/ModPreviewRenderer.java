package com.misterpemodder.shulkerboxtooltip.impl.renderer;

import com.misterpemodder.shulkerboxtooltip.api.PreviewContext;
import com.misterpemodder.shulkerboxtooltip.api.PreviewType;
import com.misterpemodder.shulkerboxtooltip.api.color.ColorKey;
import com.misterpemodder.shulkerboxtooltip.api.provider.PreviewProvider;
import com.misterpemodder.shulkerboxtooltip.api.renderer.RenderContext;
import com.shulkerpeekplus.analysis.ContainerAnalytics;
import com.shulkerpeekplus.config.PeekPlusConfig;
import com.shulkerpeekplus.features.ContainerSearchState;
import com.shulkerpeekplus.features.HoverInteractionState;
import com.shulkerpeekplus.features.PeekTheme;
import com.shulkerpeekplus.features.PreviewSortMode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static com.misterpemodder.shulkerboxtooltip.impl.util.ShulkerBoxTooltipUtil.id;

@Environment(EnvType.CLIENT)
public class ModPreviewRenderer extends BasePreviewRenderer {
  public static final ModPreviewRenderer INSTANCE = new ModPreviewRenderer();

  private static final Identifier DEFAULT_TEXTURE_LIGHT = id("shulker_box_tooltip");
  private static final Identifier SLOT_HIGHLIGHT_BACK_SPRITE = Identifier.withDefaultNamespace(
      "container/slot_highlight_back");
  private static final Identifier SLOT_HIGHLIGHT_FRONT_SPRITE = Identifier.withDefaultNamespace(
      "container/slot_highlight_front");

  private static final int HEADER_HEIGHT = 13;
  private static final int FOOTER_HEIGHT = 11;

  private ContainerAnalytics.ContainerReport currentReport;
  private List<ItemStack> displayItems = List.of();

  ModPreviewRenderer() {
    super(18, 18, 8, 8);
  }

  @Override
  public void setPreview(PreviewContext context, PreviewProvider provider) {
    super.setPreview(context, provider);
    PeekPlusConfig cfg = PeekPlusConfig.get();
    this.currentReport = ContainerAnalytics.analyze(
        this.fullItems,
        provider.getInventoryMaxSize(context),
        cfg.lowDurabilityThreshold
    );
    this.displayItems = cfg.sortMode == PreviewSortMode.NATIVE
        ? this.fullItems
        : cfg.sortMode.apply(this.fullItems);
  }

  @Override
  public int getOutsideXOffset() {
    return -4;
  }

  @Override
  public int getOutsideYOffset() {
    return 4;
  }

  private boolean hasHeader() {
    PeekPlusConfig cfg = PeekPlusConfig.get();
    return this.currentReport != null
        && (cfg.showRarityBadge || cfg.showAutoLabel || cfg.sortMode != PreviewSortMode.NATIVE
            || (cfg.showNestedDepthBadge && this.currentReport.nestedContainerCount() > 0));
  }

  private boolean hasFooter() {
    return this.currentReport != null && PeekPlusConfig.get().showCapacityBar;
  }

  private int getVisibleRows() {
    int totalRows = (int) Math.ceil(this.getInvSize() / (double) this.getMaxRowSize());
    return Math.min(Math.max(1, totalRows), PeekPlusConfig.get().maxVisibleRows);
  }

  @Override
  public int getWidth() {
    int base = 14 + Math.min(this.getMaxRowSize(), this.getInvSize()) * 18;
    return hasHeader() ? Math.max(base, 128) : base;
  }

  @Override
  public int getHeight() {
    int extra = (hasHeader() ? HEADER_HEIGHT : 0) + (hasFooter() ? FOOTER_HEIGHT : 0);
    return 14 + this.getVisibleRows() * 18 + extra;
  }

  private int getInvSize() {
    return this.previewType == PreviewType.COMPACT ?
        Math.max(1, this.compactItems.size()) :
        this.provider.getInventoryMaxSize(this.previewContext);
  }

  private int getColor() {
    ColorKey key;
    if (this.config.useColors()) {
      key = this.provider.getWindowColorKey(this.previewContext);
    } else {
      key = ColorKey.DEFAULT;
    }
    return 0xFF000000 | key.rgb();
  }

  private Identifier getTexture() {
    if (this.textureOverride != null)
      return this.textureOverride;
    return DEFAULT_TEXTURE_LIGHT;
  }

  private void drawBackground(int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
    PeekTheme theme = PeekPlusConfig.get().theme;
    if (theme.flatBackdrop) {
      graphics.fill(x, y, x + width, y + height, theme.panelFill);
      graphics.outline(x, y, width, height, theme.borderColor);
    } else {
      graphics.blitSprite(GuiPipeline.TEXTURED, this.getTexture(), x, y, width, height, this.getColor());
    }
  }

  private void drawHeader(int x, int y, int width, GuiGraphicsExtractor graphics, Font font) {
    if (!hasHeader() || this.currentReport == null) return;
    PeekPlusConfig cfg = PeekPlusConfig.get();
    PeekTheme theme = cfg.theme;

    graphics.fill(x + 2, y + 2, x + width - 2, y + HEADER_HEIGHT, theme.headerFill);

    int cursorX = x + 5;
    int textY = y + 4;

    if (cfg.showRarityBadge) {
      String tier = "[" + this.currentReport.rarityTier().label + "]";
      graphics.text(font, tier, cursorX, textY, this.currentReport.rarityTier().color, true);
      cursorX += font.width(tier) + 4;
    }

    if (cfg.showAutoLabel && this.previewContext != null
        && this.previewContext.stack().get(DataComponents.CUSTOM_NAME) == null) {
      String auto = this.currentReport.suggestedLabel();
      int avail = (x + width - 6) - cursorX;
      if (font.width(auto) <= avail) {
        graphics.text(font, auto, cursorX, textY, 0xFFE2E8F0, true);
      }
    }

    StringBuilder rightTag = new StringBuilder();
    if (cfg.showNestedDepthBadge && this.currentReport.nestedContainerCount() > 0) {
      rightTag.append('[').append(this.currentReport.maxNestingDepth() + 1).append("x] ");
    }
    if (cfg.sortMode != PreviewSortMode.NATIVE) {
      rightTag.append(cfg.sortMode.label);
    }
    if (!rightTag.isEmpty()) {
      String tagStr = rightTag.toString().trim();
      graphics.text(font, tagStr, x + width - font.width(tagStr) - 5, textY, 0xFF93C5FD, true);
    }
  }

  private void drawFooter(int x, int y, int width, int height, GuiGraphicsExtractor graphics, Font font) {
    if (!hasFooter() || this.currentReport == null) return;
    PeekTheme theme = PeekPlusConfig.get().theme;

    int barY = y + height - FOOTER_HEIGHT + 1;
    int barW = width - 12;
    int barX = x + 6;

    graphics.fill(barX, barY, barX + barW, barY + 4, 0x88000000);
    int fillW = Math.round(barW * this.currentReport.fillRatio());
    if (fillW > 0) {
      graphics.fill(barX, barY, barX + fillW, barY + 4, theme.barColorFor(this.currentReport.fillRatio()));
    }

    int totalRows = (int) Math.ceil(this.getInvSize() / (double) this.getMaxRowSize());
    int maxVisible = PeekPlusConfig.get().maxVisibleRows;
    String leftText = this.currentReport.occupiedSlots() + "/" + this.currentReport.totalSlots()
        + " (" + this.currentReport.fillPercent() + "%)";
    graphics.text(font, leftText, barX, barY + 5, 0xFFCBD5E1, false);

    if (totalRows > maxVisible) {
      int page = HoverInteractionState.getScrollPage();
      String scrollText = "Row " + (page + 1) + "/" + Math.max(1, totalRows - maxVisible + 1);
      graphics.text(font, scrollText, barX + barW - font.width(scrollText), barY + 5, 0xFFFACC15, false);
    }
  }

  private void drawInactiveSlots(int x, int y, GuiGraphicsExtractor graphics) {
    if (this.previewContext == null) {
      return;
    }

    int activeSlots = this.provider.getActiveSlotCount(this.previewContext);
    int invSize = this.getInvSize();
    int maxColumns = this.getMaxRowSize();
    int columns = Math.min(maxColumns, invSize);
    int rows = this.getVisibleRows();
    int displaySlots = columns * rows;

    if (activeSlots >= displaySlots) {
      return;
    }

    final int overlaySize = 16;
    final int inactiveColor = 0x40000000;
    final int excessiveColor = 0x70000000;

    for (int slotIndex = activeSlots; slotIndex < displaySlots; slotIndex++) {
      int column = slotIndex % maxColumns;
      int row = slotIndex / maxColumns;

      int left = x + this.slotXOffset + (column * this.slotWidth);
      int top = y + this.slotYOffset + (row * this.slotHeight);
      int right = left + overlaySize;
      int bottom = top + overlaySize;

      graphics.fill(left, top, right, bottom, slotIndex < invSize ? inactiveColor : excessiveColor);
    }
  }

  @Override
  public void draw(RenderContext context) {
    if (this.compactItems.isEmpty() || this.previewType == PreviewType.NO_PREVIEW)
      return;

    int viewportWidth = context.viewportWidth();
    int x = context.x();
    int y = context.y();
    var graphics = context.graphics();
    var font = context.font();
    int mouseX = context.mouseX();
    int mouseY = context.mouseY();
    int tooltipTopX = context.tooltipTopX();
    int tooltipTopY = context.tooltipTopY();

    int width = this.getWidth();
    int height = this.getHeight();
    int gridY = y + (hasHeader() ? HEADER_HEIGHT : 0);

    this.drawBackground(x, y, width, height, graphics);
    this.drawHeader(x, y, width, graphics, font);

    int maxCols = this.getMaxRowSize();
    int visibleRows = this.getVisibleRows();
    int startRow = HoverInteractionState.getScrollPage();
    int startIdx = startRow * maxCols;
    int endIdx = startIdx + visibleRows * maxCols;

    if (this.previewType == PreviewType.FULL) {
      this.drawInactiveSlots(x, gridY, graphics);
      int maxSlots = this.previewContext != null ?
          this.provider.getActiveSlotCount(this.previewContext) :
          Integer.MAX_VALUE;
      int mouseHoveredSlot = this.getSlotAt(mouseX - x, mouseY - gridY);
      int highlightedSlot = (this.selectedSlot >= 0) ? this.selectedSlot : mouseHoveredSlot;
      List<ItemStack> source = this.displayItems.isEmpty() ? this.fullItems : this.displayItems;
      for (int i = startIdx; i < Math.min(source.size(), Math.min(endIdx, maxSlots)); i++) {
        int visibleSlot = i - startIdx;
        this.drawSlot(source.get(i), x, gridY, graphics, font, visibleSlot, highlightedSlot == visibleSlot, false);
      }
    } else {
      this.drawSlots(x, gridY, graphics, font, mouseX, mouseY, visibleRows * maxCols - 1);
    }

    this.drawFooter(x, y, width, height, graphics, font);
    this.drawInnerTooltip(x, gridY, graphics, font, mouseX, mouseY);
    this.drawSelectedItemTooltip(viewportWidth, graphics, font, tooltipTopX, tooltipTopY);
  }

  @Override
  protected void drawSlot(ItemStack stack, int x, int y, GuiGraphicsExtractor graphics, Font font, int slot,
      boolean isHighlighted, boolean shortItemCount) {
    int maxRowSize = this.getMaxRowSize();
    int sx = this.slotXOffset + x + this.slotWidth * (slot % maxRowSize);
    int sy = this.slotYOffset + y + this.slotHeight * (slot / maxRowSize);
    PeekPlusConfig cfg = PeekPlusConfig.get();

    if (isHighlighted) {
      graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_HIGHLIGHT_BACK_SPRITE, sx - 4, sy - 4, 24, 24);
    }

    if (!stack.isEmpty()) {
      if (cfg.showCategoryColors) {
        int catColor = ContainerAnalytics.classify(stack).color;
        graphics.fill(sx, sy, sx + 3, sy + 1, catColor);
        graphics.fill(sx, sy, sx + 1, sy + 3, catColor);
      }

      this.drawItem(stack, sx, sy, graphics, font, shortItemCount);

      if (cfg.showEnchantBadges && ContainerAnalytics.hasAnyEnchantment(stack)) {
        graphics.fill(sx + 13, sy, sx + 16, sy + 3, 0xFFC084FC);
      }

      if (cfg.showPotionBadges) {
        String pot = ContainerAnalytics.potionBadge(stack);
        if (!pot.isEmpty()) {
          graphics.fill(sx, sy, sx + 16, sy + 3, 0xAA9333EA);
        }
      }

      if (cfg.showDurabilityBadges && stack.isDamageableItem() && stack.getMaxDamage() > 0) {
        float ratio = 1.0f - ((float) stack.getDamageValue() / stack.getMaxDamage());
        if (ratio <= cfg.lowDurabilityThreshold) {
          boolean pulse = (System.currentTimeMillis() / 350L) % 2 == 0;
          graphics.outline(sx, sy, 16, 16, pulse ? 0xFFFF3333 : 0xAAFF3333);
        }
      }

      if (cfg.showDuplicateDetector && this.currentReport != null
          && this.currentReport.mergeableSlotIndices().contains(slot)) {
        graphics.fill(sx + 13, sy + 13, sx + 16, sy + 16, 0xFF22D3EE);
      }

      if (ContainerSearchState.hasFilter() && ContainerSearchState.matchesStack(stack)) {
        boolean pulse = (System.currentTimeMillis() / 300L) % 2 == 0;
        graphics.outline(sx - 1, sy - 1, 18, 18, pulse ? 0xFFFACC15 : 0xFFFFF08A);
      }
    }

    if (isHighlighted) {
      graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_HIGHLIGHT_FRONT_SPRITE, sx - 4, sy - 4, 24, 24);
    }
  }
}
