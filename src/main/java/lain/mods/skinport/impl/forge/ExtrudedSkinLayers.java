package lain.mods.skinport.impl.forge;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import lain.mods.skins.impl.SkinLog;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;
import net.minecraft.client.model.TexturedQuad;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

public final class ExtrudedSkinLayers
{

    public static final float DEFAULT_THICKNESS = 0.35F;

    public static final class MeshEntry
    {

        public final int displayList;
        public final boolean empty;

        MeshEntry(int displayList, boolean empty)
        {
            this.displayList = displayList;
            this.empty = empty;
        }

    }

    private static final class MeshKey
    {

        private final BufferedImage image;
        private final SkinCustomization part;
        private final boolean smallArms;

        MeshKey(BufferedImage image, SkinCustomization part, boolean smallArms)
        {
            this.image = image;
            this.part = part;
            this.smallArms = smallArms;
        }

        @Override
        public boolean equals(Object other)
        {
            if (!(other instanceof MeshKey))
                return false;
            MeshKey that = (MeshKey) other;
            return image == that.image && part == that.part && smallArms == that.smallArms;
        }

        @Override
        public int hashCode()
        {
            int hash = System.identityHashCode(image);
            hash = 31 * hash + part.hashCode();
            hash = 31 * hash + (smallArms ? 1 : 0);
            return hash;
        }

    }

    private static final int MAX_ENTRIES = 30;
    private static final Map<MeshKey, MeshEntry> CACHE = new LinkedHashMap<MeshKey, MeshEntry>(16, 0.75F, true)
    {

        @Override
        protected boolean removeEldestEntry(Map.Entry<MeshKey, MeshEntry> eldest)
        {
            if (size() <= MAX_ENTRIES)
                return false;
            delete(eldest.getValue());
            return true;
        }

    };

    private static volatile boolean enabled;
    private static volatile float thickness = DEFAULT_THICKNESS;
    private static volatile float distance = 12.0F;
    private static final EnumMap<SkinCustomization, Boolean> PARTS = new EnumMap<>(SkinCustomization.class);

    static
    {
        for (SkinCustomization part : SkinCustomization.values())
            PARTS.put(part, Boolean.TRUE);
    }

    private static Field quadListField;
    private static boolean quadListResolved;

    private ExtrudedSkinLayers()
    {
    }

    public static synchronized void configure(boolean enabled, float thickness, float distance, boolean hat, boolean jacket, boolean leftSleeve, boolean rightSleeve, boolean leftTrouser, boolean rightTrouser)
    {
        boolean thicknessChanged = Float.compare(ExtrudedSkinLayers.thickness, thickness) != 0;
        ExtrudedSkinLayers.enabled = enabled;
        ExtrudedSkinLayers.thickness = thickness;
        ExtrudedSkinLayers.distance = distance;
        PARTS.put(SkinCustomization.hat, hat);
        PARTS.put(SkinCustomization.jacket, jacket);
        PARTS.put(SkinCustomization.left_sleeve, leftSleeve);
        PARTS.put(SkinCustomization.right_sleeve, rightSleeve);
        PARTS.put(SkinCustomization.left_pants_leg, leftTrouser);
        PARTS.put(SkinCustomization.right_pants_leg, rightTrouser);
        if (thicknessChanged)
            clear();
        SkinLog.debug("extruded layers: enabled=%s thickness=%s distance=%s", enabled, thickness, distance);
    }

    public static boolean isEnabled()
    {
        return enabled;
    }

    public static void setEnabled(boolean value)
    {
        enabled = value;
    }

    public static float getThickness()
    {
        return thickness;
    }

    public static float getDistance()
    {
        return distance;
    }

    public static synchronized boolean isPartEnabled(SkinCustomization part)
    {
        return Boolean.TRUE.equals(PARTS.get(part));
    }

    public static boolean enabledFor(SkinCustomization part)
    {
        return enabled && isPartEnabled(part);
    }

    public static boolean withinDistance(double distanceToCamera)
    {
        return distanceToCamera <= ExtrudedSkinLayers.distance;
    }

    public static MeshEntry getOrBuild(BufferedImage image, ModelRenderer renderer, SkinCustomization part, boolean smallArms, float baseInset)
    {
        if (image == null || renderer == null)
            return null;
        MeshKey key = new MeshKey(image, part, smallArms);
        synchronized (CACHE)
        {
            MeshEntry cached = CACHE.get(key);
            if (cached != null)
                return cached;
            float[][] faces = extractFaces(renderer, baseInset);
            if (faces == null)
                return null;
            SkinLayerMesh mesh = SkinLayerMesh.create(image, faces, thickness);
            MeshEntry entry;
            if (mesh.vertices.length == 0)
            {
                entry = new MeshEntry(0, true);
            }
            else
            {
                int displayList = GLAllocation.generateDisplayLists(1);
                GL11.glNewList(displayList, GL11.GL_COMPILE);
                draw(mesh);
                GL11.glEndList();
                entry = new MeshEntry(displayList, false);
                SkinLog.debug("extruded %s (%s arms): built %d vertices", part, smallArms ? "slim" : "wide", mesh.vertices.length / 8);
            }
            CACHE.put(key, entry);
            return entry;
        }
    }

    public static float[][] extractFaces(ModelRenderer renderer, float baseInset)
    {
        if (renderer == null || renderer.cubeList == null)
            return null;
        Field field = quadListField();
        if (field == null)
            return null;
        try
        {
            int faceCount = 0;
            for (ModelBox box : renderer.cubeList)
            {
                TexturedQuad[] quads = (TexturedQuad[]) field.get(box);
                if (quads != null)
                    faceCount += quads.length;
            }
            float[][] faces = new float[faceCount][21];
            int index = 0;
            for (ModelBox box : renderer.cubeList)
            {
                TexturedQuad[] quads = (TexturedQuad[]) field.get(box);
                if (quads == null)
                    continue;
                for (TexturedQuad quad : quads)
                {
                    float[] face = faces[index++];
                    face[20] = baseInset;
                    for (int i = 0; i < 4; i++)
                    {
                        PositionTextureVertex vertex = quad.vertexPositions[i];
                        face[i * 5] = (float) vertex.vector3D.xCoord;
                        face[i * 5 + 1] = (float) vertex.vector3D.yCoord;
                        face[i * 5 + 2] = (float) vertex.vector3D.zCoord;
                        face[i * 5 + 3] = vertex.texturePositionX;
                        face[i * 5 + 4] = vertex.texturePositionY;
                    }
                }
            }
            return faces;
        }
        catch (IllegalAccessException e)
        {
            SkinLog.warn("extruded layers: cannot read model box faces", e);
            quadListField = null;
            quadListResolved = true;
            return null;
        }
    }

    private static void draw(SkinLayerMesh mesh)
    {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        float[] data = mesh.vertices;
        for (int i = 0; i < data.length; i += 8)
        {
            tessellator.setNormal(data[i + 5], data[i + 6], data[i + 7]);
            tessellator.addVertexWithUV(data[i], data[i + 1], data[i + 2], data[i + 3], data[i + 4]);
        }
        tessellator.draw();
    }

    private static Field quadListField()
    {
        if (quadListResolved)
            return quadListField;
        quadListResolved = true;
        for (Field field : ModelBox.class.getDeclaredFields())
        {
            if (field.getType() == TexturedQuad[].class)
            {
                field.setAccessible(true);
                quadListField = field;
                return field;
            }
        }
        SkinLog.warn("extruded layers: no textured quad list field on ModelBox");
        return null;
    }

    private static void delete(MeshEntry entry)
    {
        if (entry != null && entry.displayList != 0)
            GLAllocation.deleteDisplayLists(entry.displayList);
    }

    private static void clear()
    {
        synchronized (CACHE)
        {
            for (MeshEntry entry : CACHE.values())
                delete(entry);
            CACHE.clear();
        }
    }

}
