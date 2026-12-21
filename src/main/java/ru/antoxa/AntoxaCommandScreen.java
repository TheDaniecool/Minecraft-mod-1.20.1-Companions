package ru.antoxa;

import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.client.gui.components.Button;

import net.minecraft.client.gui.screens.inventory
    .AbstractContainerScreen;

import net.minecraft.network.chat.Component;

import net.minecraft.world.entity.player.Inventory;

public class AntoxaCommandScreen
    extends AbstractContainerScreen<AntoxaCommandMenu> {

    private Button combatButton;

    public AntoxaCommandScreen(
        AntoxaCommandMenu menu,
        Inventory inventory,
        Component title
    ) {
        super(menu, inventory, title);

        imageWidth = 202;
        imageHeight = 190;
    }

    private void send(int id) {

        if (minecraft != null
            && minecraft.gameMode != null) {

            minecraft.gameMode
                .handleInventoryButtonClick(
                    menu.containerId,
                    id
                );
        }
    }

    private Button button(
        String label,
        int y,
        int id
    ) {
        return addRenderableWidget(
            Button.builder(
                Component.literal(label),
                pressed -> send(id)
            )
            .bounds(
                leftPos + 15,
                topPos + y,
                172,
                20
            )
            .build()
        );
    }

    @Override
    protected void init() {

        super.init();

        button("Следуй за мной", 46, 0);

        button("Стой на месте", 70, 1);

        combatButton = button(
            menu.isRelaxed()
                ? "Приготовься"
                : "Расслабься",
            94,
            2
        );

        button("Дай 5!", 118, 3);

        button("Покажи карманы", 150, 4);
    }

    @Override
    protected void containerTick() {

        super.containerTick();

        if (combatButton != null) {

            combatButton.setMessage(
                Component.literal(
                    menu.isRelaxed()
                        ? "Приготовься"
                        : "Расслабься"
                )
            );
        }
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
            0xFF15131C
        );

        graphics.fill(
            x,
            y,
            x + imageWidth,
            y + imageHeight,
            0xEE252330
        );

        graphics.fill(
            x,
            y,
            x + imageWidth,
            y + 3,
            0xFFAD5683
        );

        graphics.fill(
            x + 15,
            y + 143,
            x + imageWidth - 15,
            y + 144,
            0xFF655168
        );
    }

    @Override
    protected void renderLabels(
        GuiGraphics graphics,
        int mouseX,
        int mouseY
    ) {

        graphics.drawCenteredString(
            font,
            "Antoxa",
            imageWidth / 2,
            10,
            0xFFFFD58B
        );

        graphics.drawCenteredString(
            font,
            "Меню команд",
            imageWidth / 2,
            24,
            0xFFE2DCE8
        );

        String state =
            menu.isSitting()
                ? "Сидит"
                : "Свободен";

        String mode =
            menu.isRelaxed()
                ? "Мирный"
                : "Защита";

        graphics.drawCenteredString(
            font,
            state + "  |  " + mode,
            imageWidth / 2,
            176,
            0xFFB5C4BA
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
