package com.qingning.aura_recovery.client.bedrock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 零前置、对齐 Blockbench / YSM 基岩版规范的 `.geo.json` 几何模型解析与渲染器。
 *
 * <p>完整支持：
 * <ul>
 *   <li>标准 Bedrock 1.12.0+ `minecraft:geometry` 格式；</li>
 *   <li>任意层级父子骨骼继承（支持 YSM 命名：`Head`、`Body`、`RightArm`、`LeftArm`、`RightLeg`、`LeftLeg` 及头发/袖摆/裙摆/羽翼/尾骨等任意子骨骼）；</li>
 *   <li>每个立方体独立的 `pivot`、`rotation`、`inflate`、`mirror`；</li>
 *   <li>经典 Box UV（`[u, v]`）与精细 Per-Face UV（`{north, south, east, west, up, down}`）；</li>
 *   <li>配合 {@link BedrockModelRegistry} 按 F3+T 热重载，随时替换 Blockbench 精模零代码改动！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class BedrockGeometry {

    public static final class BonePose {
        public float posX, posY, posZ;
        public float rotX, rotY, rotZ;
        public float scaleX = 1.0F, scaleY = 1.0F, scaleZ = 1.0F;

        public void reset() {
            posX = posY = posZ = 0.0F;
            rotX = rotY = rotZ = 0.0F;
            scaleX = scaleY = scaleZ = 1.0F;
        }

        public void addRotation(float dx, float dy, float dz) {
            this.rotX += dx;
            this.rotY += dy;
            this.rotZ += dz;
        }

        public void addPosition(float dx, float dy, float dz) {
            this.posX += dx;
            this.posY += dy;
            this.posZ += dz;
        }

        public void mulScale(float sx, float sy, float sz) {
            this.scaleX *= sx;
            this.scaleY *= sy;
            this.scaleZ *= sz;
        }
    }

    public record Quad(
            float x0, float y0, float z0, float u0, float v0,
            float x1, float y1, float z1, float u1, float v1,
            float x2, float y2, float z2, float u2, float v2,
            float x3, float y3, float z3, float u3, float v3,
            float nx, float ny, float nz
    ) {
        public void emit(MatrixStack.Entry entry, VertexConsumer vc, int light, int overlay, int color) {
            int a = (color >>> 24) & 0xFF;
            int r = (color >>> 16) & 0xFF;
            int g = (color >>> 8) & 0xFF;
            int b = color & 0xFF;
            vc.vertex(entry, x0, y0, z0).color(r, g, b, a).texture(u0, v0).overlay(overlay).light(light).normal(entry, nx, ny, nz);
            vc.vertex(entry, x1, y1, z1).color(r, g, b, a).texture(u1, v1).overlay(overlay).light(light).normal(entry, nx, ny, nz);
            vc.vertex(entry, x2, y2, z2).color(r, g, b, a).texture(u2, v2).overlay(overlay).light(light).normal(entry, nx, ny, nz);
            vc.vertex(entry, x3, y3, z3).color(r, g, b, a).texture(u3, v3).overlay(overlay).light(light).normal(entry, nx, ny, nz);
        }
    }

    public record Cube(
            float pivotX, float pivotY, float pivotZ,
            float rotX, float rotY, float rotZ,
            boolean hasRotation,
            List<Quad> quads
    ) {
    }

    public static final class Bone {
        public final String name;
        public final String parentName;
        public final float pivotX, pivotY, pivotZ; // Bedrock 像素坐标
        public final float bindRotX, bindRotY, bindRotZ; // Bedrock 角度
        public final List<Cube> cubes;
        public final List<Bone> children = new ArrayList<>();

        public Bone(String name, String parentName,
                    float pivotX, float pivotY, float pivotZ,
                    float bindRotX, float bindRotY, float bindRotZ,
                    List<Cube> cubes) {
            this.name = name;
            this.parentName = parentName;
            this.pivotX = pivotX;
            this.pivotY = pivotY;
            this.pivotZ = pivotZ;
            this.bindRotX = bindRotX;
            this.bindRotY = bindRotY;
            this.bindRotZ = bindRotZ;
            this.cubes = cubes;
        }
    }

    private final int textureWidth;
    private final int textureHeight;
    private final Map<String, Bone> bonesByName;
    private final List<Bone> rootBones;

    private BedrockGeometry(int textureWidth, int textureHeight, Map<String, Bone> bonesByName, List<Bone> rootBones) {
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.bonesByName = bonesByName;
        this.rootBones = rootBones;
    }

    public int textureWidth() {
        return this.textureWidth;
    }

    public int textureHeight() {
        return this.textureHeight;
    }

    public Map<String, Bone> bones() {
        return Collections.unmodifiableMap(this.bonesByName);
    }

    public boolean hasBone(String name) {
        return this.bonesByName.containsKey(name);
    }

    /** 渲染整棵骨骼树到指定顶点缓冲。 */
    public void render(MatrixStack matrices, VertexConsumer vc, int light, int overlay, int color,
                       Map<String, BonePose> poses) {
        for (Bone root : this.rootBones) {
            renderBone(root, 0.0F, 0.0F, 0.0F, matrices, vc, light, overlay, color, poses);
        }
    }

    private void renderBone(Bone bone, float parentPivotX, float parentPivotY, float parentPivotZ,
                            MatrixStack matrices, VertexConsumer vc, int light, int overlay, int color,
                            Map<String, BonePose> poses) {
        matrices.push();

        // 移动到当前骨骼枢轴（相对父骨骼枢轴的像素差值 -> 方块米，Bedrock X 取反映射到 MC 右手系）
        float relX = -(bone.pivotX - parentPivotX) / 16.0F;
        float relY = (bone.pivotY - parentPivotY) / 16.0F;
        float relZ = (bone.pivotZ - parentPivotZ) / 16.0F;
        matrices.translate(relX, relY, relZ);

        BonePose pose = poses != null ? poses.get(bone.name) : null;
        if (pose != null && (pose.posX != 0.0F || pose.posY != 0.0F || pose.posZ != 0.0F)) {
            matrices.translate(-pose.posX / 16.0F, pose.posY / 16.0F, pose.posZ / 16.0F);
        }

        float rx = bone.bindRotX + (pose != null ? pose.rotX : 0.0F);
        float ry = bone.bindRotY + (pose != null ? pose.rotY : 0.0F);
        float rz = bone.bindRotZ + (pose != null ? pose.rotZ : 0.0F);
        applyBedrockRotation(matrices, rx, ry, rz);

        if (pose != null && (pose.scaleX != 1.0F || pose.scaleY != 1.0F || pose.scaleZ != 1.0F)) {
            matrices.scale(pose.scaleX, pose.scaleY, pose.scaleZ);
        }

        // 渲染本骨骼自带的所有立方体
        for (Cube cube : bone.cubes) {
            if (cube.hasRotation) {
                matrices.push();
                float cRelX = -(cube.pivotX - bone.pivotX) / 16.0F;
                float cRelY = (cube.pivotY - bone.pivotY) / 16.0F;
                float cRelZ = (cube.pivotZ - bone.pivotZ) / 16.0F;
                matrices.translate(cRelX, cRelY, cRelZ);
                applyBedrockRotation(matrices, cube.rotX, cube.rotY, cube.rotZ);
                matrices.translate(-cRelX, -cRelY, -cRelZ);
                MatrixStack.Entry entry = matrices.peek();
                for (Quad q : cube.quads) {
                    q.emit(entry, vc, light, overlay, color);
                }
                matrices.pop();
            } else {
                MatrixStack.Entry entry = matrices.peek();
                for (Quad q : cube.quads) {
                    q.emit(entry, vc, light, overlay, color);
                }
            }
        }

        // 递归渲染子骨骼（自然继承父骨骼旋转与位移）
        for (Bone child : bone.children) {
            renderBone(child, bone.pivotX, bone.pivotY, bone.pivotZ, matrices, vc, light, overlay, color, poses);
        }

        matrices.pop();
    }

    /** Bedrock Z -> Y -> X 欧拉旋转（已适配 Bedrock X 镜像至 MC 右手坐标系）。 */
    private static void applyBedrockRotation(MatrixStack matrices, float rxDeg, float ryDeg, float rzDeg) {
        if (rzDeg != 0.0F) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rzDeg));
        }
        if (ryDeg != 0.0F) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-ryDeg));
        }
        if (rxDeg != 0.0F) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-rxDeg));
        }
    }

    /** 从标准 Blockbench / YSM `.geo.json` 根节点解析几何体。 */
    public static BedrockGeometry parse(JsonObject root) {
        JsonObject geoObj = null;
        if (root.has("minecraft:geometry") && root.get("minecraft:geometry").isJsonArray()) {
            JsonArray arr = root.getAsJsonArray("minecraft:geometry");
            if (!arr.isEmpty() && arr.get(0).isJsonObject()) {
                geoObj = arr.get(0).getAsJsonObject();
            }
        } else {
            // 兼容极少数旧版 1.8 geometry.xxx 顶层格式
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                if (e.getKey().startsWith("geometry.") && e.getValue().isJsonObject()) {
                    geoObj = e.getValue().getAsJsonObject();
                    break;
                }
            }
        }
        if (geoObj == null) {
            throw new IllegalArgumentException("No minecraft:geometry definition found");
        }

        int texW = 64;
        int texH = 64;
        if (geoObj.has("description") && geoObj.get("description").isJsonObject()) {
            JsonObject desc = geoObj.getAsJsonObject("description");
            texW = getInt(desc, "texture_width", 64);
            texH = getInt(desc, "texture_height", 64);
        } else {
            texW = getInt(geoObj, "texturewidth", 64);
            texH = getInt(geoObj, "textureheight", 64);
        }

        Map<String, Bone> byName = new LinkedHashMap<>();
        if (geoObj.has("bones") && geoObj.get("bones").isJsonArray()) {
            for (JsonElement el : geoObj.getAsJsonArray("bones")) {
                if (!el.isJsonObject()) {
                    continue;
                }
                JsonObject bObj = el.getAsJsonObject();
                String name = bObj.has("name") ? bObj.get("name").getAsString() : "unnamed";
                String parent = bObj.has("parent") ? bObj.get("parent").getAsString() : null;
                float[] pivot = getVec3(bObj, "pivot", 0.0F, 0.0F, 0.0F);
                float[] rot = getVec3(bObj, "rotation", 0.0F, 0.0F, 0.0F);
                boolean boneMirror = bObj.has("mirror") && bObj.get("mirror").getAsBoolean();

                List<Cube> cubes = new ArrayList<>();
                if (bObj.has("cubes") && bObj.get("cubes").isJsonArray()) {
                    for (JsonElement cEl : bObj.getAsJsonArray("cubes")) {
                        if (!cEl.isJsonObject()) {
                            continue;
                        }
                        cubes.add(parseCube(cEl.getAsJsonObject(), pivot, boneMirror, texW, texH));
                    }
                }
                byName.put(name, new Bone(name, parent, pivot[0], pivot[1], pivot[2], rot[0], rot[1], rot[2], cubes));
            }
        }

        List<Bone> roots = new ArrayList<>();
        for (Bone b : byName.values()) {
            Bone p = b.parentName != null ? byName.get(b.parentName) : null;
            if (p != null && p != b) {
                p.children.add(b);
            } else {
                roots.add(b);
            }
        }
        return new BedrockGeometry(texW, texH, byName, roots);
    }

    private static Cube parseCube(JsonObject cObj, float[] bonePivot, boolean boneMirror, int texW, int texH) {
        float[] origin = getVec3(cObj, "origin", 0.0F, 0.0F, 0.0F);
        float[] size = getVec3(cObj, "size", 1.0F, 1.0F, 1.0F);
        float inflate = cObj.has("inflate") ? cObj.get("inflate").getAsFloat() : 0.0F;
        boolean mirror = cObj.has("mirror") ? cObj.get("mirror").getAsBoolean() : boneMirror;
        float[] cubePivot = cObj.has("pivot") ? getVec3(cObj, "pivot", bonePivot[0], bonePivot[1], bonePivot[2]) : bonePivot;
        float[] cubeRot = getVec3(cObj, "rotation", 0.0F, 0.0F, 0.0F);
        boolean hasRot = cubeRot[0] != 0.0F || cubeRot[1] != 0.0F || cubeRot[2] != 0.0F;

        // 将 Bedrock 像素坐标转换为相对当前骨骼枢轴的局部方块米坐标（X 取反：bx -> -bx）
        float bx0 = origin[0] - inflate;
        float bx1 = origin[0] + size[0] + inflate;
        float by0 = origin[1] - inflate;
        float by1 = origin[1] + size[1] + inflate;
        float bz0 = origin[2] - inflate;
        float bz1 = origin[2] + size[2] + inflate;

        // 局部空间中 x0 < x1（bx1 对应 -bx1 为较小 x0，bx0 对应 -bx0 为较大 x1）
        float x0 = -(bx1 - bonePivot[0]) / 16.0F;
        float x1 = -(bx0 - bonePivot[0]) / 16.0F;
        float y0 = (by0 - bonePivot[1]) / 16.0F;
        float y1 = (by1 - bonePivot[1]) / 16.0F;
        float z0 = (bz0 - bonePivot[2]) / 16.0F;
        float z1 = (bz1 - bonePivot[2]) / 16.0F;

        List<Quad> quads = new ArrayList<>(6);
        float tw = Math.max(1.0F, (float) texW);
        float th = Math.max(1.0F, (float) texH);

        if (cObj.has("uv") && cObj.get("uv").isJsonObject()) {
            // Per-Face UV 模式
            JsonObject uvObj = cObj.getAsJsonObject("uv");
            addPerFaceQuad(quads, uvObj, "north", tw, th,
                    x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1);
            addPerFaceQuad(quads, uvObj, "south", tw, th,
                    x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1);
            addPerFaceQuad(quads, uvObj, "west", tw, th,
                    x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0);
            addPerFaceQuad(quads, uvObj, "east", tw, th,
                    x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0);
            addPerFaceQuad(quads, uvObj, "up", tw, th,
                    x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0);
            addPerFaceQuad(quads, uvObj, "down", tw, th,
                    x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0);
        } else {
            // 标准 Bedrock Box UV 模式
            float u = 0.0F;
            float v = 0.0F;
            if (cObj.has("uv") && cObj.get("uv").isJsonArray()) {
                JsonArray uvArr = cObj.getAsJsonArray("uv");
                if (uvArr.size() >= 2) {
                    u = uvArr.get(0).getAsFloat();
                    v = uvArr.get(1).getAsFloat();
                }
            }
            float w = (float) Math.floor(size[0]);
            float h = (float) Math.floor(size[1]);
            float d = (float) Math.floor(size[2]);

            // North (-Z, 前面)
            addBoxFace(quads, tw, th, u + d, v + d, w, h, mirror,
                    x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1);
            // South (+Z, 背面)
            addBoxFace(quads, tw, th, u + d + w + d, v + d, w, h, mirror,
                    x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1);
            // West (+X 局部 = 角色右侧)
            float westU = mirror ? (u + d + w) : u;
            float eastU = mirror ? u : (u + d + w);
            addBoxFace(quads, tw, th, westU, v + d, d, h, mirror,
                    x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0);
            // East (-X 局部 = 角色左侧)
            addBoxFace(quads, tw, th, eastU, v + d, d, h, mirror,
                    x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0);
            // Up (+Y, 顶面)
            addBoxFace(quads, tw, th, u + d, v, w, d, mirror,
                    x1, y1, z1, x1, y1, z0, x0, y1, z0, x0, y1, z1, 0, 1, 0);
            // Down (-Y, 底面)
            addBoxFace(quads, tw, th, u + d + w, v, w, d, mirror,
                    x1, y0, z0, x1, y0, z1, x0, y0, z1, x0, y0, z0, 0, -1, 0);
        }

        return new Cube(cubePivot[0], cubePivot[1], cubePivot[2], cubeRot[0], cubeRot[1], cubeRot[2], hasRot, quads);
    }

    private static void addBoxFace(List<Quad> out, float tw, float th,
                                   float u, float v, float uw, float vh, boolean mirror,
                                   float x0, float y0, float z0,
                                   float x1, float y1, float z1,
                                   float x2, float y2, float z2,
                                   float x3, float y3, float z3,
                                   float nx, float ny, float nz) {
        if (uw <= 0.0F && vh <= 0.0F) {
            return;
        }
        float uMin = u / tw;
        float uMax = (u + uw) / tw;
        float vMin = v / th;
        float vMax = (v + vh) / th;
        float uL = mirror ? uMax : uMin;
        float uR = mirror ? uMin : uMax;
        out.add(new Quad(
                x0, y0, z0, uL, vMin,
                x1, y1, z1, uL, vMax,
                x2, y2, z2, uR, vMax,
                x3, y3, z3, uR, vMin,
                nx, ny, nz
        ));
    }

    private static void addPerFaceQuad(List<Quad> out, JsonObject uvObj, String faceKey, float tw, float th,
                                       float x0, float y0, float z0,
                                       float x1, float y1, float z1,
                                       float x2, float y2, float z2,
                                       float x3, float y3, float z3,
                                       float nx, float ny, float nz) {
        if (!uvObj.has(faceKey) || !uvObj.get(faceKey).isJsonObject()) {
            return;
        }
        JsonObject f = uvObj.getAsJsonObject(faceKey);
        if (!f.has("uv") || !f.has("uv_size")) {
            return;
        }
        JsonArray uv = f.getAsJsonArray("uv");
        JsonArray sz = f.getAsJsonArray("uv_size");
        if (uv.size() < 2 || sz.size() < 2) {
            return;
        }
        float u0 = uv.get(0).getAsFloat() / tw;
        float v0 = uv.get(1).getAsFloat() / th;
        float u1 = (uv.get(0).getAsFloat() + sz.get(0).getAsFloat()) / tw;
        float v1 = (uv.get(1).getAsFloat() + sz.get(1).getAsFloat()) / th;
        out.add(new Quad(
                x0, y0, z0, u0, v0,
                x1, y1, z1, u0, v1,
                x2, y2, z2, u1, v1,
                x3, y3, z3, u1, v0,
                nx, ny, nz
        ));
    }

    private static int getInt(JsonObject obj, String key, int def) {
        return obj.has(key) ? obj.get(key).getAsInt() : def;
    }

    private static float[] getVec3(JsonObject obj, String key, float dx, float dy, float dz) {
        if (!obj.has(key) || !obj.get(key).isJsonArray()) {
            return new float[]{dx, dy, dz};
        }
        JsonArray a = obj.getAsJsonArray(key);
        return new float[]{
                a.size() > 0 ? a.get(0).getAsFloat() : dx,
                a.size() > 1 ? a.get(1).getAsFloat() : dy,
                a.size() > 2 ? a.get(2).getAsFloat() : dz
        };
    }
}
