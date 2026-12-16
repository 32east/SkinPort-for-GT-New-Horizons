package lain.mods.skinport.impl.forge;

import java.awt.image.BufferedImage;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public class SkinPortWearRenderer extends ModelRenderer
{

    private final SkinPortModelPlayer owner;
    private final SkinCustomization part;
    private final float baseInset;

    public SkinPortWearRenderer(ModelBase base, int textureOffsetX, int textureOffsetY, SkinPortModelPlayer owner, SkinCustomization part, float baseInset)
    {
        super(base, textureOffsetX, textureOffsetY);
        this.owner = owner;
        this.part = part;
        this.baseInset = baseInset;
    }

    @Override
    public void render(float scale)
    {
        if (isHidden || !showModel)
            return;
        boolean cullWasEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        if (cullWasEnabled)
            GlCompat.disable(GL11.GL_CULL_FACE);
        renderWear(scale);
        if (cullWasEnabled)
            GlCompat.enable(GL11.GL_CULL_FACE);
    }

    private void renderWear(float scale)
    {
        ExtrudedSkinLayers.MeshEntry entry = extrudedEntry();
        if (entry == null)
        {
            super.render(scale);
            return;
        }
        GL11.glTranslatef(offsetX, offsetY, offsetZ);
        if (rotateAngleX == 0.0F && rotateAngleY == 0.0F && rotateAngleZ == 0.0F)
        {
            if (rotationPointX == 0.0F && rotationPointY == 0.0F && rotationPointZ == 0.0F)
            {
                drawEntry(entry, scale);
                renderChildren(scale);
            }
            else
            {
                GL11.glTranslatef(rotationPointX * scale, rotationPointY * scale, rotationPointZ * scale);
                drawEntry(entry, scale);
                renderChildren(scale);
                GL11.glTranslatef(-rotationPointX * scale, -rotationPointY * scale, -rotationPointZ * scale);
            }
        }
        else
        {
            GL11.glPushMatrix();
            GL11.glTranslatef(rotationPointX * scale, rotationPointY * scale, rotationPointZ * scale);
            if (rotateAngleZ != 0.0F)
                GL11.glRotatef(rotateAngleZ * (180F / (float) Math.PI), 0.0F, 0.0F, 1.0F);
            if (rotateAngleY != 0.0F)
                GL11.glRotatef(rotateAngleY * (180F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
            if (rotateAngleX != 0.0F)
                GL11.glRotatef(rotateAngleX * (180F / (float) Math.PI), 1.0F, 0.0F, 0.0F);
            drawEntry(entry, scale);
            renderChildren(scale);
            GL11.glPopMatrix();
        }
        GL11.glTranslatef(-offsetX, -offsetY, -offsetZ);
    }

    @Override
    public void renderWithRotation(float scale)
    {
        if (isHidden || !showModel)
            return;
        boolean cullWasEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        if (cullWasEnabled)
            GlCompat.disable(GL11.GL_CULL_FACE);
        renderWearWithRotation(scale);
        if (cullWasEnabled)
            GlCompat.enable(GL11.GL_CULL_FACE);
    }

    private void renderWearWithRotation(float scale)
    {
        ExtrudedSkinLayers.MeshEntry entry = extrudedEntry();
        if (entry == null)
        {
            super.renderWithRotation(scale);
            return;
        }
        GL11.glPushMatrix();
        GL11.glTranslatef(rotationPointX * scale, rotationPointY * scale, rotationPointZ * scale);
        if (rotateAngleY != 0.0F)
            GL11.glRotatef(rotateAngleY * (180F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
        if (rotateAngleX != 0.0F)
            GL11.glRotatef(rotateAngleX * (180F / (float) Math.PI), 1.0F, 0.0F, 0.0F);
        if (rotateAngleZ != 0.0F)
            GL11.glRotatef(rotateAngleZ * (180F / (float) Math.PI), 0.0F, 0.0F, 1.0F);
        drawEntry(entry, scale);
        GL11.glPopMatrix();
    }

    private ExtrudedSkinLayers.MeshEntry extrudedEntry()
    {
        if (!ExtrudedSkinLayers.enabledFor(part))
            return null;
        BufferedImage image = owner == null ? null : owner.layerImage;
        if (image == null)
            return null;
        if (owner != null && !ExtrudedSkinLayers.withinDistance(owner.layerDistance))
            return null;
        return ExtrudedSkinLayers.getOrBuild(image, this, part, owner.smallArms, baseInset);
    }

    private void drawEntry(ExtrudedSkinLayers.MeshEntry entry, float scale)
    {
        if (entry.empty)
            return;
        GL11.glPushMatrix();
        GL11.glScalef(scale, scale, scale);
        GL11.glCallList(entry.displayList);
        GL11.glPopMatrix();
    }

    private void renderChildren(float scale)
    {
        if (childModels != null)
        {
            for (int i = 0; i < childModels.size(); i++)
                childModels.get(i).render(scale);
        }
    }

}
