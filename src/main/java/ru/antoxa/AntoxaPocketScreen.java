package ru.antoxa;

import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.client.gui.screens.inventory
    .AbstractContainerScreen;

import net.minecraft.network.chat.Component;

import net.minecraft.world.entity.player.Inventory;

import net.minecraft.world.inventory.Slot;

public class AntoxaPocketScreen
    extends AbstractContainerScreen<AntoxaPocketMenu> {

    public AntoxaPocketScreen(
        AntoxaPocketMenu menu,
        Inventory inventory,
        Component title
    ) {
        super(menu, inventory, title);

        imageWidth = 176;
        imageHeight = 194;
    }

    private void drawSlot(
        GuiGraphics graphics,
        int x,
        int y
    ) {

        graphics.fill(
            x - 1,
            y - 1,
            x + 17,
            y + 17,
            0xFF373737
        );

        graphics.fill(
            x,
            y,
            x + 17,
            y + 17,
            0xFFFFFFFF
        );

        graphics.fill(
            x,
            y,
            x + 16,
            y + 16,
            0xFF8B8B8B
        );
    }

    @Override
    protected void renderBg(
        GuiGraphics graphics,
        float partialTick,
        int mouseX,
        int mouseY
    ) {

        int x = leftPos;
        int y = topPos;

        graphics.fill(
            x - 2,
            y - 2,
            x + imageWidth + 2,
            y + imageHeight + 2,
            0xFF151515
        );

        graphics.fill(
            x,
            y,
            x + imageWidth,
            y + imageHeight,
            0xFFC6C6C6
        );

        graphics.fill(
            x + 2,
            y + 2,
            x + imageWidth - 2,
            y + 4,
            0xFFFFFFFF
        );

        graphics.fill(
            x + 3,
            y + 95,
            x + imageWidth - 3,
            y + 96,
            0xFF999999
        );

        for (Slot slot : menu.slots) {

            drawSlot(
                graphics,
                x + slot.x,
                y + slot.y
            );
        }
    }

    @Override
    protected void renderLabels(
        GuiGraphics graphics,
        int mouseX,
        int mouseY
    ) {

        graphics.drawCenteredString(
            font,
            Component.translatable("antoxa.pockets"),
            imageWidth / 2,
            7,
            0xFF343434
        );

        graphics.drawString(
            font,
            Component.translatable("antoxa.helmet"),
            32,
            24,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            Component.translatable("antoxa.chest"),
            32,
            42,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            Component.translatable("antoxa.legs"),
            32,
            60,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            Component.translatable("antoxa.feet"),
            32,
            78,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            Component.translatable("antoxa.weapon"),
            100,
            74,
            0xFF404040,
            false
        );

        graphics.drawString(
            font,
            Component.translatable("antoxa.inv"),
            8,
            96,
            0xFF404040,
            false
        );
    }

    @Override
    public void render(
        GuiGraphics graphics,
        int mouseX,
        int mouseY,
        float partialTick
    ) {

        renderBackground(graphics);

        super.render(
            graphics,
            mouseX,
            mouseY,
            partialTick
        );

        renderTooltip(
            graphics,
            mouseX,
            mouseY
        );
    }
}
