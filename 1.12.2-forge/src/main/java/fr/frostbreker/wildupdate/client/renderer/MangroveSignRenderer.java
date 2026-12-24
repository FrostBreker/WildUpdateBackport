package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.MangroveSign;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.client.model.ModelSign;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

/** The sign of the game with the texture of the mangrove. */
@SideOnly(Side.CLIENT)
public class MangroveSignRenderer extends TileEntitySpecialRenderer<MangroveSign.Tile> {
    private static final ResourceLocation TEXTURE = WildUpdateMod.id("textures/entity/signs/mangrove.png");
    private final ModelSign model = new ModelSign();

    @Override
    public void render(MangroveSign.Tile sign, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        GlStateManager.pushMatrix();
        boolean standing = sign.getBlockType() instanceof MangroveSign.Standing;
        if (standing) {
            GlStateManager.translate(x + 0.5D, y + 0.5D, z + 0.5D);
            GlStateManager.rotate(-(sign.getBlockMetadata() * 360) / 16.0F, 0.0F, 1.0F, 0.0F);
        } else {
            int meta = sign.getBlockMetadata();
            float angle = meta == 2 ? 180.0F : meta == 4 ? 90.0F : meta == 5 ? -90.0F : 0.0F;
            GlStateManager.translate(x + 0.5D, y + 0.5D, z + 0.5D);
            GlStateManager.rotate(-angle, 0.0F, 1.0F, 0.0F);
            GlStateManager.translate(0.0F, -0.3125F, -0.4375F);
        }
        this.model.signStick.showModel = standing;
        if (destroyStage >= 0) {
            this.bindTexture(DESTROY_STAGES[destroyStage]);
            GlStateManager.matrixMode(5890);
            GlStateManager.pushMatrix();
            GlStateManager.scale(4.0F, 2.0F, 1.0F);
            GlStateManager.translate(0.0625F, 0.0625F, 0.0625F);
            GlStateManager.matrixMode(5888);
        } else {
            this.bindTexture(TEXTURE);
        }
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();
        GlStateManager.scale(0.6666667F, -0.6666667F, -0.6666667F);
        this.model.renderSign();
        GlStateManager.popMatrix();
        if (destroyStage >= 0) {
            GlStateManager.matrixMode(5890);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5888);
        } else {
            this.renderText(sign);
        }
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    private void renderText(MangroveSign.Tile sign) {
        FontRenderer font = this.getFontRenderer();
        GlStateManager.translate(0.0F, 0.33333334F, 0.046666667F);
        GlStateManager.scale(0.010416667F, -0.010416667F, 0.010416667F);
        GlStateManager.glNormal3f(0.0F, 0.0F, -0.010416667F);
        GlStateManager.depthMask(false);
        for (int line = 0; line < sign.signText.length; line++) {
            if (sign.signText[line] == null) {
                continue;
            }
            List<ITextComponent> parts = GuiUtilRenderComponents.splitText(sign.signText[line], 90, font, false, true);
            String text = parts.isEmpty() ? "" : parts.get(0).getFormattedText();
            if (line == sign.lineBeingEdited) {
                text = "> " + text + " <";
            }
            font.drawString(text, -font.getStringWidth(text) / 2, line * 10 - sign.signText.length * 5, 0);
        }
        GlStateManager.depthMask(true);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
