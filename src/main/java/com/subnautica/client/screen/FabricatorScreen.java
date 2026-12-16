package com.subnautica.client.screen;

import com.subnautica.Subnautica;
import com.subnautica.crafting.FabricatingRecipe;
import com.subnautica.crafting.FabricatorTab;
import com.subnautica.crafting.MaterialCost;
import com.subnautica.menu.FabricatorMenu;
import com.subnautica.pda.Knowledge;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * The fabricator's screen: tabs along the top, the blueprints of the open tab in a grid, the
 * chosen one's materials beside it with how many the diver holds of each, and a button that
 * makes it.
 *
 * <p>
 * Everything shown here is read from the client's own copy of the recipes and the inventory, so
 * it is a forecast: the server decides, and says why in the action bar when it refuses.
 */
public class FabricatorScreen extends AbstractContainerScreen<FabricatorMenu>
{
    private static final ResourceLocation BACKGROUND = Subnautica.id("textures/gui/fabricator.png");

    private static final int WIDTH = 176;
    private static final int HEIGHT = 222;
    private static final int TAB_X = 8;
    private static final int TAB_Y = 16;
    private static final int TAB_WIDTH = 38;
    private static final int TAB_HEIGHT = 18;
    private static final int TAB_SPACING = 40;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 38;
    private static final int GRID_COLUMNS = 5;
    private static final int GRID_ROWS = 3;
    private static final int CELL = 18;
    private static final int SCROLL_X = 98;
    private static final int COST_X = 104;
    private static final int COST_Y = 38;
    private static final int COST_COLUMNS = 3;
    private static final int COST_ROWS = 2;
    private static final int STATUS_Y = 80;
    private static final int TRACK_X = 8;
    private static final int TRACK_Y = 101;
    private static final int TRACK_WIDTH = 66;
    private static final int TRACK_HEIGHT = 8;
    private static final int BUTTON_X = 102;
    private static final int BUTTON_Y = 94;
    private static final int BUTTON_WIDTH = 66;
    private static final int BUTTON_HEIGHT = 20;

    private static final int BAR_COLOUR = 0xFF4FC3F7;
    private static final int SELECTED_COLOUR = 0x804FC3F7;
    private static final int LOCKED_COLOUR = 0xB0202020;
    private static final int MISSING_COLOUR = 0x60FF4040;
    private static final int TEXT_COLOUR = 0x404040;

    private final List<FabricatorTab> tabs = new ArrayList<>();
    private FabricatorTab tab;
    private int scroll;
    private int costPage;
    private int selected = -1;
    private Button fabricate;

    public FabricatorScreen(FabricatorMenu menu, Inventory inventory, Component title)
    {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        for (FabricatorTab candidate : FabricatorTab.values())
        {
            if (menu.recipes().stream().anyMatch(holder -> holder.value().tab() == candidate))
            {
                tabs.add(candidate);
            }
        }
        tab = tabs.isEmpty() ? FabricatorTab.RESOURCES : tabs.getFirst();
    }

    @Override
    protected void init()
    {
        super.init();
        inventoryLabelY = FabricatorMenu.INVENTORY_Y - 11;
        fabricate = addRenderableWidget(
            Button.builder(Component.translatable("container.subnautica.fabricator.fabricate"), button -> order()).bounds(leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        fabricate.active = false;
    }

    private void order()
    {
        if (selected >= 0 && minecraft != null && minecraft.gameMode != null)
        {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
        }
    }

    private int lastVisibleCost(List<MaterialCost> costs)
    {
        return Math.min(costs.size(), (costPage + 1) * COST_COLUMNS * COST_ROWS);
    }

    private ItemStack displayedIngredient(ItemStack[] options)
    {
        return options[minecraft.player.tickCount / 20 % options.length];
    }

    /** The blueprints of the open tab, with their numbers in the menu's list. */
    private List<Integer> shown()
    {
        List<Integer> shown = new ArrayList<>();
        List<RecipeHolder<FabricatingRecipe>> all = menu.recipes();
        for (int index = 0; index < all.size(); index++)
        {
            if (all.get(index).value().tab() == tab)
            {
                shown.add(index);
            }
        }
        return shown;
    }

    private boolean locked(int index)
    {
        return Knowledge.isBlueprintLocked(minecraft.player, menu.recipes().get(index).id());
    }

    private boolean affordable(FabricatingRecipe recipe)
    {
        return minecraft.player.getAbilities().instabuild || recipe.canAfford(minecraft.player.getInventory().items);
    }

    @Override
    protected void containerTick()
    {
        super.containerTick();
        fabricate.active = selected >= 0 && !menu.busy() && !locked(selected) && affordable(menu.recipes().get(selected).value());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
    {
        // The texture is exactly the panel rather than a 256x256 sheet, so its real size is passed.
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);

        for (int index = 0; index < tabs.size(); index++)
        {
            int x = leftPos + TAB_X + index * TAB_SPACING;
            int y = topPos + TAB_Y;
            if (tabs.get(index) == tab)
            {
                graphics.fill(x, y, x + TAB_WIDTH, y + TAB_HEIGHT, SELECTED_COLOUR);
            }
            graphics.renderItem(tabs.get(index).icon(), x + (TAB_WIDTH - 16) / 2, y + 1);
        }

        List<Integer> shown = shown();
        int rows = (shown.size() + GRID_COLUMNS - 1) / GRID_COLUMNS;
        if (rows > GRID_ROWS)
        {
            int height = GRID_ROWS * CELL;
            int handle = Math.max(6, height * GRID_ROWS / rows);
            int x = leftPos + SCROLL_X;
            int y = topPos + GRID_Y;
            int offset = (height - handle) * scroll / (rows - GRID_ROWS);
            graphics.fill(x, y, x + 3, y + height, 0xFF8B8B8B);
            graphics.fill(x, y + offset, x + 3, y + offset + handle, BAR_COLOUR);
        }
        for (int cell = 0; cell < GRID_COLUMNS * GRID_ROWS; cell++)
        {
            int position = scroll * GRID_COLUMNS + cell;
            if (position >= shown.size())
            {
                break;
            }
            int index = shown.get(position);
            int x = leftPos + GRID_X + (cell % GRID_COLUMNS) * CELL;
            int y = topPos + GRID_Y + (cell / GRID_COLUMNS) * CELL;
            FabricatingRecipe recipe = menu.recipes().get(index).value();
            if (index == selected)
            {
                graphics.fill(x, y, x + 16, y + 16, SELECTED_COLOUR);
            }
            graphics.renderItem(recipe.result(), x, y);
            graphics.renderItemDecorations(font, recipe.result(), x, y);
            if (locked(index))
            {
                graphics.fill(x, y, x + 16, y + 16, LOCKED_COLOUR);
            }
            else if (!affordable(recipe))
            {
                graphics.fill(x, y, x + 16, y + 16, MISSING_COLOUR);
            }
        }

        if (selected >= 0)
        {
            renderCosts(graphics, menu.recipes().get(selected).value());
        }

        int filled = Math.round(TRACK_WIDTH * menu.fabricationFraction());
        if (filled > 0)
        {
            graphics.fill(leftPos + TRACK_X, topPos + TRACK_Y, leftPos + TRACK_X + filled, topPos + TRACK_Y + TRACK_HEIGHT, BAR_COLOUR);
        }
    }

    /** Each material once, with what the recipe needs written on it, red while the diver is short. */
    private void renderCosts(GuiGraphics graphics, FabricatingRecipe recipe)
    {
        List<MaterialCost> costs = recipe.costs();
        int first = costPage * COST_COLUMNS * COST_ROWS;
        for (int line = first; line < lastVisibleCost(costs); line++)
        {
            MaterialCost cost = costs.get(line);
            ItemStack[] options = cost.ingredient().getItems();
            if (options.length == 0)
            {
                continue;
            }
            int x = leftPos + COST_X + ((line - first) % COST_COLUMNS) * CELL;
            int y = topPos + COST_Y + ((line - first) / COST_COLUMNS) * CELL;
            boolean enough = minecraft.player.getAbilities().instabuild || FabricatingRecipe.held(cost, minecraft.player.getInventory().items) >= cost.count();
            ItemStack ingredient = displayedIngredient(options);
            graphics.renderItem(ingredient, x, y);
            String count = String.valueOf(cost.count());
            graphics.renderItemDecorations(font, ingredient, x, y, (enough ? ChatFormatting.WHITE : ChatFormatting.RED) + count);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
    {
        super.renderLabels(graphics, mouseX, mouseY);
        if (selected >= 0)
        {
            FabricatingRecipe recipe = menu.recipes().get(selected).value();
            graphics.drawString(font, font.plainSubstrByWidth(recipe.result().getHoverName().getString(), imageWidth - 16), 8, 118, TEXT_COLOUR, false);
            int pages = Math.ceilDiv(recipe.costs().size(), COST_COLUMNS * COST_ROWS);
            if (pages > 1)
            {
                graphics.drawString(font, Component.translatable("container.subnautica.fabricator.materials_page", costPage + 1, pages), COST_X, STATUS_Y, TEXT_COLOUR, false);
            }
            else if (locked(selected))
            {
                graphics.drawString(font, Component.translatable("container.subnautica.fabricator.locked"), COST_X - 2, STATUS_Y, TEXT_COLOUR, false);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderHoverTips(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderHoverTips(GuiGraphics graphics, int mouseX, int mouseY)
    {
        int tabIndex = tabAt(mouseX, mouseY);
        if (tabIndex >= 0)
        {
            graphics.renderTooltip(font, tabs.get(tabIndex).title(), mouseX, mouseY);
            return;
        }
        int index = recipeAt(mouseX, mouseY);
        if (index >= 0)
        {
            graphics.renderTooltip(font, menu.recipes().get(index).value().result(), mouseX, mouseY);
            return;
        }
        if (selected >= 0)
        {
            List<MaterialCost> costs = menu.recipes().get(selected).value().costs();
            int first = costPage * COST_COLUMNS * COST_ROWS;
            for (int line = first; line < lastVisibleCost(costs); line++)
            {
                int x = leftPos + COST_X + ((line - first) % COST_COLUMNS) * CELL;
                int y = topPos + COST_Y + ((line - first) / COST_COLUMNS) * CELL;
                ItemStack[] options = costs.get(line).ingredient().getItems();
                if (options.length > 0 && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16)
                {
                    int held = FabricatingRecipe.held(costs.get(line), minecraft.player.getInventory().items);
                    graphics.renderComponentTooltip(font,
                        List.of(displayedIngredient(options).getHoverName(), Component.translatable("container.subnautica.fabricator.held", held, costs.get(line).count())), mouseX, mouseY);
                    return;
                }
            }
        }
    }

    private int tabAt(double mouseX, double mouseY)
    {
        for (int index = 0; index < tabs.size(); index++)
        {
            int x = leftPos + TAB_X + index * TAB_SPACING;
            int y = topPos + TAB_Y;
            if (mouseX >= x && mouseX < x + TAB_WIDTH && mouseY >= y && mouseY < y + TAB_HEIGHT)
            {
                return index;
            }
        }
        return -1;
    }

    /** The menu's number for the blueprint under the mouse, or -1. */
    private int recipeAt(double mouseX, double mouseY)
    {
        int column = (int) Math.floor((mouseX - leftPos - GRID_X) / CELL);
        int row = (int) Math.floor((mouseY - topPos - GRID_Y) / CELL);
        if (column < 0 || column >= GRID_COLUMNS || row < 0 || row >= GRID_ROWS)
        {
            return -1;
        }
        int position = (scroll + row) * GRID_COLUMNS + column;
        List<Integer> shown = shown();
        return position < shown.size() ? shown.get(position) : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        if (button != 0)
        {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int tabIndex = tabAt(mouseX, mouseY);
        if (tabIndex >= 0)
        {
            tab = tabs.get(tabIndex);
            scroll = 0;
            costPage = 0;
            selected = -1;
            return true;
        }
        int index = recipeAt(mouseX, mouseY);
        if (index >= 0)
        {
            selected = index;
            costPage = 0;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
    {
        int rows = Math.ceilDiv(shown().size(), GRID_COLUMNS);
        int maximum = Math.max(0, rows - GRID_ROWS);
        boolean overGrid = mouseX >= leftPos + GRID_X && mouseX < leftPos + GRID_X + GRID_COLUMNS * CELL && mouseY >= topPos + GRID_Y && mouseY < topPos + GRID_Y + GRID_ROWS * CELL;
        if (maximum > 0 && overGrid)
        {
            scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, maximum);
            return true;
        }
        boolean overCosts = mouseX >= leftPos + COST_X && mouseX < leftPos + COST_X + COST_COLUMNS * CELL && mouseY >= topPos + COST_Y && mouseY < topPos + STATUS_Y + 9;
        if (selected >= 0 && overCosts)
        {
            int pages = Math.ceilDiv(menu.recipes().get(selected).value().costs().size(), COST_COLUMNS * COST_ROWS);
            costPage = Math.clamp(costPage - (int) Math.signum(scrollY), 0, Math.max(0, pages - 1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
