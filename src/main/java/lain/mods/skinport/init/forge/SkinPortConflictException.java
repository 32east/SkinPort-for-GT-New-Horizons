package lain.mods.skinport.init.forge;

import cpw.mods.fml.client.CustomModLoadingErrorDisplayException;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiErrorScreen;

final class SkinPortConflictException extends CustomModLoadingErrorDisplayException
{
    private static final long serialVersionUID = 1L;
    private static final String TITLE = "SkinPort and SimpleSkinBackport conflict";
    private static final String ACTION = "Disable SimpleSkinBackport in the client instance and restart Minecraft.";

    SkinPortConflictException()
    {
        super(TITLE + ". " + ACTION, null);
    }

    @Override
    public void initGui(GuiErrorScreen screen, FontRenderer fontRenderer)
    {
    }

    @Override
    public void drawScreen(GuiErrorScreen screen, FontRenderer fontRenderer, int mouseX, int mouseY, float partialTicks)
    {
        screen.drawCenteredString(fontRenderer, TITLE, screen.width / 2, screen.height / 2 - 12, 0xFFFFFF);
        screen.drawCenteredString(fontRenderer, ACTION, screen.width / 2, screen.height / 2 + 8, 0xFFFFFF);
    }
}
