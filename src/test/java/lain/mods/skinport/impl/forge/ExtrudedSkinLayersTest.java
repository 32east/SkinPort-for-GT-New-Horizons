package lain.mods.skinport.impl.forge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import org.junit.Test;

public class ExtrudedSkinLayersTest
{

    @Test
    public void extractFacesReadsTheInflatedBoxWithItsInset()
    {
        ModelBiped biped = new ModelBiped(0.0F, 0.0F, 64, 64);
        ModelRenderer renderer = new ModelRenderer(biped, 0, 0);
        renderer.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, 0.5F);

        float[][] faces = ExtrudedSkinLayers.extractFaces(renderer, 0.5F);

        assertEquals(6, faces.length);
        float minX = Float.MAX_VALUE;
        for (float[] face : faces)
        {
            assertEquals(21, face.length);
            assertEquals(0.5F, face[20], 0.0F);
            for (int vertex = 0; vertex < 4; vertex++)
                minX = Math.min(minX, face[vertex * 5]);
        }
        assertEquals(-4.5F, minX, 0.0F);
    }

    @Test
    public void settingsGatePartsAndDistance()
    {
        try
        {
            ExtrudedSkinLayers.configure(false, ExtrudedSkinLayers.DEFAULT_THICKNESS, 12.0F, true, true, true, true, true, true);
            assertFalse(ExtrudedSkinLayers.isEnabled());
            assertFalse(ExtrudedSkinLayers.enabledFor(SkinCustomization.jacket));
            ExtrudedSkinLayers.setEnabled(true);
            assertTrue(ExtrudedSkinLayers.isEnabled());
            assertTrue(ExtrudedSkinLayers.enabledFor(SkinCustomization.jacket));
            ExtrudedSkinLayers.setEnabled(false);
            assertFalse(ExtrudedSkinLayers.enabledFor(SkinCustomization.jacket));

            ExtrudedSkinLayers.configure(true, 0.3F, 12.0F, false, true, true, false, true, true);
            assertTrue(ExtrudedSkinLayers.isEnabled());
            assertEquals(0.3F, ExtrudedSkinLayers.getThickness(), 0.0F);
            assertEquals(12.0F, ExtrudedSkinLayers.getDistance(), 0.0F);
            assertFalse(ExtrudedSkinLayers.enabledFor(SkinCustomization.hat));
            assertTrue(ExtrudedSkinLayers.enabledFor(SkinCustomization.jacket));
            assertFalse(ExtrudedSkinLayers.enabledFor(SkinCustomization.right_sleeve));
            assertTrue(ExtrudedSkinLayers.enabledFor(SkinCustomization.left_pants_leg));
            assertFalse(ExtrudedSkinLayers.isPartEnabled(SkinCustomization.hat));
            assertTrue(ExtrudedSkinLayers.withinDistance(12.0));
            assertFalse(ExtrudedSkinLayers.withinDistance(12.01));
        }
        finally
        {
            ExtrudedSkinLayers.configure(false, ExtrudedSkinLayers.DEFAULT_THICKNESS, 12.0F, true, true, true, true, true, true);
        }
    }

}
