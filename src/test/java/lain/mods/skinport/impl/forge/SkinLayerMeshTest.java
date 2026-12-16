package lain.mods.skinport.impl.forge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import org.junit.Test;

public class SkinLayerMeshTest
{

    private static final float EPSILON = 0.001F;

    private static ModelRenderer wearBox()
    {
        ModelBiped biped = new ModelBiped(0.0F, 0.0F, 64, 64);
        ModelRenderer renderer = new ModelRenderer(biped, 0, 0);
        renderer.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, 0.5F);
        return renderer;
    }

    private static BufferedImage filledImage()
    {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_4BYTE_ABGR);
        for (int y = 0; y < 64; y++)
        {
            for (int x = 0; x < 64; x++)
                image.setRGB(x, y, 0xFFFF0000);
        }
        return image;
    }

    @Test
    public void opaqueBoxBuildsClosedShellWithinInflatedBounds()
    {
        float[][] faces = ExtrudedSkinLayers.extractFaces(wearBox(), 0.5F);
        SkinLayerMesh mesh = SkinLayerMesh.create(filledImage(), faces, 0.25F);

        assertTrue(mesh.vertices.length > 0);
        assertEquals(0, mesh.vertices.length % 32);
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        Set<String> normals = new HashSet<>();
        for (int i = 0; i < mesh.vertices.length; i += 8)
        {
            float x = mesh.vertices[i];
            float y = mesh.vertices[i + 1];
            float z = mesh.vertices[i + 2];
            float u = mesh.vertices[i + 3];
            float v = mesh.vertices[i + 4];
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
            assertTrue("x out of bounds: " + x, x >= -4.25F - EPSILON && x <= 4.25F + EPSILON);
            assertTrue("y out of bounds: " + y, y >= -8.25F - EPSILON && y <= 0.25F + EPSILON);
            assertTrue("z out of bounds: " + z, z >= -4.25F - EPSILON && z <= 4.25F + EPSILON);
            assertTrue("u out of range: " + u, u >= -EPSILON && u <= 1.0F + EPSILON);
            assertTrue("v out of range: " + v, v >= -EPSILON && v <= 1.0F + EPSILON);
            normals.add((mesh.vertices[i + 5] + 0.0F) + "," + (mesh.vertices[i + 6] + 0.0F) + "," + (mesh.vertices[i + 7] + 0.0F));
        }
        assertTrue("front face reaches the thickness offset", maxX > 4.24F && minX < -4.24F && maxY > 0.24F && minY < -8.24F && maxZ > 4.24F && minZ < -4.24F);
        assertTrue(normals.contains("1.0,0.0,0.0"));
        assertTrue(normals.contains("-1.0,0.0,0.0"));
        assertTrue(normals.contains("0.0,1.0,0.0"));
        assertTrue(normals.contains("0.0,-1.0,0.0"));
        assertTrue(normals.contains("0.0,0.0,1.0"));
        assertTrue(normals.contains("0.0,0.0,-1.0"));
    }

    @Test
    public void transparentImageBuildsNothing()
    {
        float[][] faces = ExtrudedSkinLayers.extractFaces(wearBox(), 0.5F);
        SkinLayerMesh mesh = SkinLayerMesh.create(new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB), faces, 0.25F);
        assertEquals(0, mesh.vertices.length);
    }

    @Test
    public void singleOpaquePixelBuildsPrismWithFourWalls()
    {
        float[][] faces = ExtrudedSkinLayers.extractFaces(wearBox(), 0.5F);
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(12, 4, 0xFF00FF00);
        SkinLayerMesh mesh = SkinLayerMesh.create(image, faces, 0.25F);

        assertEquals("front, back and four walls", 6 * 32, mesh.vertices.length);
        int walls = 0;
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int quad = 0; quad < mesh.vertices.length; quad += 32)
        {
            float u = mesh.vertices[quad + 3];
            float v = mesh.vertices[quad + 4];
            boolean sameUv = true;
            for (int vertex = 0; vertex < 4; vertex++)
            {
                int at = quad + vertex * 8;
                minY = Math.min(minY, mesh.vertices[at + 1]);
                maxY = Math.max(maxY, mesh.vertices[at + 1]);
                if (mesh.vertices[at + 3] != u || mesh.vertices[at + 4] != v)
                    sameUv = false;
            }
            if (sameUv)
                walls++;
        }
        assertEquals(4, walls);
        assertTrue("back sits on the base box", maxY > -8.01F);
        assertTrue("front is offset by the thickness", minY < -8.24F);
    }

}
