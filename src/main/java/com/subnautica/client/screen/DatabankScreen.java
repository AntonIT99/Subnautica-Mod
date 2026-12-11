package com.subnautica.client.screen;

import com.subnautica.pda.Knowledge;
import com.subnautica.pda.ScanEntries;
import com.subnautica.pda.ScanEntry;
import com.subnautica.pda.ScanProgress;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The databank: everything the PDA has learned, read straight out of the data.
 *
 * <p>
 * This screen knows the names of no entries and no categories. It walks the scan entry registry,
 * which the server syncs, and the player's own progress, which is a synced attachment, so adding an
 * entry really does need no Java — including a category this class has never heard of, which is why
 * a missing category translation falls back to the raw key instead of printing a lang path at the
 * player.
 *
 * <p>
 * Entries never scanned are not listed at all. A databank that showed every blank page would be a
 * table of contents for the whole game, which is the opposite of what scanning is for.
 */
public class DatabankScreen extends Screen
{
    private static final int PANEL_WIDTH = 340;
    private static final int PANEL_HEIGHT = 200;
    private static final int LIST_WIDTH = 126;
    private static final int ROW_HEIGHT = 12;
    private static final int PADDING = 8;

    private static final int PANEL_COLOUR = 0xE8081A24;
    private static final int BORDER_COLOUR = 0xFF2E8FA8;
    private static final int SELECTED_COLOUR = 0x404FC3F7;
    private static final int TITLE_COLOUR = 0xFF9BE7F5;
    private static final int TEXT_COLOUR = 0xFFD6E6EA;
    private static final int DIM_COLOUR = 0xFF6E8A93;

    private final List<Row> rows = new ArrayList<>();
    private int left;
    private int top;
    private int scroll;
    private int selected;
    private int total;

    public DatabankScreen()
    {
        super(Component.translatable("screen.subnautica.databank"));
    }

    @Override
    protected void init()
    {
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT) / 2;
        collect();
    }

    /** Reads the registry and the player's progress into rows, grouped by category. */
    private void collect()
    {
        rows.clear();
        if (minecraft == null || minecraft.level == null || minecraft.player == null)
        {
            return;
        }
        ScanProgress progress = Knowledge.of(minecraft.player);
        total = ScanEntries.entries(minecraft.level).size();

        List<Seen> seen = new ArrayList<>();
        for (Holder.Reference<ScanEntry> holder : ScanEntries.entries(minecraft.level).holders().toList())
        {
            ResourceLocation id = holder.key().location();
            int scans = progress.scansOf(id);
            if (scans > 0)
            {
                seen.add(new Seen(id, holder.value(), scans));
            }
        }
        seen.sort(Comparator.comparing((Seen entry) -> entry.entry().category()).thenComparing(entry -> title(entry.id()).getString()));

        String category = null;
        for (Seen entry : seen)
        {
            if (!entry.entry().category().equals(category))
            {
                category = entry.entry().category();
                rows.add(new Row(null, categoryLabel(category), 0, 0));
            }
            rows.add(new Row(entry.id(), title(entry.id()), entry.scans(), entry.entry().scans()));
        }
        selected = firstEntryRow();
    }

    private int firstEntryRow()
    {
        for (int index = 0; index < rows.size(); index++)
        {
            if (rows.get(index).id() != null)
            {
                return index;
            }
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, PANEL_COLOUR);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 1, BORDER_COLOUR);
        graphics.fill(left, top + PANEL_HEIGHT - 1, left + PANEL_WIDTH, top + PANEL_HEIGHT, BORDER_COLOUR);
        graphics.fill(left + LIST_WIDTH, top + 1, left + LIST_WIDTH + 1, top + PANEL_HEIGHT - 1, BORDER_COLOUR);

        graphics.drawString(font, title, left + PADDING, top + PADDING, TITLE_COLOUR, false);
        graphics.drawString(font, Component.translatable("screen.subnautica.databank.count", known(), total),
            left + PANEL_WIDTH - PADDING - font.width(Component.translatable("screen.subnautica.databank.count", known(), total)), top + PADDING, DIM_COLOUR, false);

        if (rows.isEmpty())
        {
            graphics.drawWordWrap(font, Component.translatable("screen.subnautica.databank.empty"), left + PADDING, top + PADDING + 24, PANEL_WIDTH - PADDING * 2, DIM_COLOUR);
            return;
        }
        renderList(graphics);
        renderEntry(graphics);
    }

    private void renderList(GuiGraphics graphics)
    {
        int y = top + PADDING + 18;
        int bottom = top + PANEL_HEIGHT - PADDING;
        for (int index = scroll; index < rows.size() && y + ROW_HEIGHT <= bottom; index++)
        {
            Row row = rows.get(index);
            if (row.id() == null)
            {
                graphics.drawString(font, row.label(), left + PADDING, y + 2, DIM_COLOUR, false);
            }
            else
            {
                if (index == selected)
                {
                    graphics.fill(left + 2, y, left + LIST_WIDTH - 2, y + ROW_HEIGHT, SELECTED_COLOUR);
                }
                graphics.drawString(font, row.label(), left + PADDING + 6, y + 2, row.isComplete() ? TEXT_COLOUR : DIM_COLOUR, false);
            }
            y += ROW_HEIGHT;
        }
    }

    private void renderEntry(GuiGraphics graphics)
    {
        if (selected < 0 || selected >= rows.size())
        {
            return;
        }
        Row row = rows.get(selected);
        int x = left + LIST_WIDTH + PADDING + 2;
        int y = top + PADDING + 18;
        int wrap = PANEL_WIDTH - LIST_WIDTH - PADDING * 2 - 4;

        graphics.drawString(font, row.label(), x, y, TITLE_COLOUR, false);
        y += 14;

        if (!row.isComplete())
        {
            graphics.drawString(font, Component.translatable("screen.subnautica.databank.fragment", row.scans(), row.required()), x, y, DIM_COLOUR, false);
            y += 12;
            graphics.drawWordWrap(font, Component.translatable("screen.subnautica.databank.incomplete"), x, y, wrap, DIM_COLOUR);
            return;
        }

        for (FormattedCharSequence line : font.split(body(row.id()), wrap))
        {
            graphics.drawString(font, line, x, y, TEXT_COLOUR, false);
            y += 10;
        }
    }

    private int known()
    {
        return (int) rows.stream().filter(row -> row.id() != null && row.isComplete()).count();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button)
    {
        int index = rowAt(mouseX, mouseY);
        if (index >= 0 && rows.get(index).id() != null)
        {
            selected = index;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int rowAt(double mouseX, double mouseY)
    {
        if (mouseX < left || mouseX > left + LIST_WIDTH)
        {
            return -1;
        }
        int offset = (int) (mouseY - (top + PADDING + 18));
        if (offset < 0)
        {
            return -1;
        }
        int index = scroll + offset / ROW_HEIGHT;
        return index < rows.size() ? index : -1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY)
    {
        int visible = (PANEL_HEIGHT - PADDING * 2 - 18) / ROW_HEIGHT;
        int maximum = Math.max(0, rows.size() - visible);
        scroll = Math.clamp(scroll - (int) Math.signum(deltaY), 0, maximum);
        return true;
    }

    /** The screen pauses nothing and blocks nothing: it is a notebook, not a container. */
    @Override
    public boolean isPauseScreen()
    {
        return false;
    }

    private static Component title(ResourceLocation id)
    {
        return Component.translatable("databank." + id.getNamespace() + "." + id.getPath() + ".title");
    }

    private static FormattedText body(ResourceLocation id)
    {
        return Component.translatable("databank." + id.getNamespace() + "." + id.getPath() + ".text");
    }

    /**
     * A category's label, falling back to the raw name when a datapack brings one we have no
     * translation for. Printing {@code databank.subnautica.category.whatever} at a player would be
     * the screen admitting it only supports categories it shipped with.
     */
    private static Component categoryLabel(String category)
    {
        String key = "databank.subnautica.category." + category;
        if (I18n.exists(key))
        {
            return Component.translatable(key);
        }
        return Component.literal(category.substring(0, 1).toUpperCase(Locale.ROOT) + category.substring(1).replace('_', ' '));
    }

    private record Seen(ResourceLocation id, ScanEntry entry, int scans)
    {}

    /** A line in the list: either a category heading, when {@code id} is null, or an entry. */
    private record Row(ResourceLocation id, Component label, int scans, int required)
    {
        boolean isComplete()
        {
            return scans >= required;
        }
    }
}
