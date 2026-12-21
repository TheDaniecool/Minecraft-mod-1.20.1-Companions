package ru.antoxa;

import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.client.gui.components.Button;

import net.minecraft.client.gui.screens.inventory
    .AbstractContainerScreen;

import net.minecraft.network.chat.Component;

import net.minecraft.world.entity.player.Inventory;

public class AntoxaCommandScreen
    extends AbstractContainerScreen<AntoxaCommandMenu> {

    private static final String[] ACTIONS = {"follow", "stay", "relax", "five", "pockets"};
    private static final int SIZE = 38;

    public AntoxaCommandScreen(AntoxaCommandMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 146;
        imageHeight = 119;
    }

    private Component label(int id) {
        return Component.translatable("antoxa." + (id == 2 && menu.isRelaxed() ? "defend" : ACTIONS[id]));
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < ACTIONS.length; i++) {
            int id = i;
            int x = leftPos + (i < 3 ? 11 : 32) + i % 3 * 43;
            int y = topPos + 25 + i / 3 * 43;
            addRenderableWidget(new Button(x, y, SIZE, SIZE, label(id), b -> {
                if (minecraft.gameMode != null && menu.available(id))
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            }, supplier -> supplier.get()) {
                @Override
                public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                    active = menu.available(id);
                    setMessage(label(id));
                    int x = getX(), y = getY();
                    boolean selected = menu.selected(id);
                    boolean hover = isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard();
                    int border = hover ? 0xffffffff : selected ? 0xff80e897 : 0xff171923;
                    g.fill(x,y,x+SIZE,y+SIZE,border);
                    g.fill(x+2,y+2,x+36,y+36,0xff252630);
                    g.fill(x+2,y+2,x+35,y+34,0xff9298ab);
                    g.fill(x+3,y+4,x+35,y+34,selected ? 0xff366654 : hover ? 0xff676f91 : 0xff46495a);
                    g.blit(ICONS, x+7, y+7, 24, 24, (id == 2 && menu.isRelaxed() ? 5 : id)*16F, 0F, 16,16,96,16);
                    if (selected) g.fill(x+13,y+31,x+25,y+33,0xff9bffb2);
                    if (!active) g.fill(x+2,y+2,x+36,y+36,0xaa151621);
                }
            }).active = menu.available(id);
        }
    }

    private static final net.minecraft.resources.ResourceLocation ICONS =
        new net.minecraft.resources.ResourceLocation("antoxa", "textures/gui/commands.png");

    @Override
    protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.fill(leftPos, topPos, leftPos+imageWidth, topPos+imageHeight, 0xff11141c);
        g.fill(leftPos+2, topPos+2, leftPos+imageWidth-2, topPos+imageHeight-2, 0xff303340);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawCenteredString(font, title, imageWidth/2, 9, 0xfff5efe3);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        for (var child : children()) {
            if (child instanceof Button b && (b.isHovered() || b.isFocused() && minecraft.getLastInputType().isKeyboard())) {
                Component text = b.active ? b.getMessage() :
                    Component.translatable("antoxa.unavailable", b.getMessage());
                g.renderTooltip(font, text, mx, my);
                break;
            }
        }
    }
}
