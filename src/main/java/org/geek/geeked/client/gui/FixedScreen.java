package org.geek.geeked.client.gui;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** The native Screen size and background remain in Minecraft coordinates. */
public abstract class FixedScreen extends Screen {
    protected int uiWidth;
    protected int uiHeight;

    protected FixedScreen(Text title) { super(title); }

    @Override protected void init() {
        super.init();
        uiWidth = UiScale.width();
        uiHeight = UiScale.height();
    }

    @Override public final void render(DrawContext ctx, int x, int y, float delta) {
        UiScale.push(ctx);
        try {
            renderUi(ctx, (int) Math.floor(UiScale.x(x)), (int) Math.floor(UiScale.y(y)), delta);
        } finally {
            ctx.getMatrices().popMatrix();
        }
    }

    protected void renderUi(DrawContext ctx, int x, int y, float delta) {
        super.render(ctx, x, y, delta);
    }

    @Override public final boolean mouseClicked(Click c, boolean doubled) {
        return clickUi(UiScale.click(c), doubled);
    }

    protected boolean clickUi(Click c, boolean doubled) { return super.mouseClicked(c, doubled); }

    @Override public final boolean mouseDragged(Click c, double dx, double dy) {
        return dragUi(UiScale.click(c), UiScale.x(dx), UiScale.y(dy));
    }

    protected boolean dragUi(Click c, double dx, double dy) { return super.mouseDragged(c, dx, dy); }

    @Override public final boolean mouseReleased(Click c) { return releaseUi(UiScale.click(c)); }

    protected boolean releaseUi(Click c) { return super.mouseReleased(c); }

    @Override public final boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return scrollUi(UiScale.x(x), UiScale.y(y), horizontal, vertical);
    }

    protected boolean scrollUi(double x, double y, double horizontal, double vertical) {
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public void mouseMoved(double x, double y) {
        super.mouseMoved(UiScale.x(x), UiScale.y(y));
    }
}

