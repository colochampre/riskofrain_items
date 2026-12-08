package io.github.colochampre.riskofrain_items.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.colochampre.riskofrain_items.RoRMod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The cuboids of the Small Chest block model, read from its Blockbench JSON so the model stays the single source of
 * truth: the elements of the "cover" group are the lid and everything else is the body. They are drawn by hand
 * because the block renderer cannot rotate the lid or tilt the chest.
 */
@Environment(EnvType.CLIENT)
public final class SmallChestModel {
  private static final ResourceLocation MODEL = new ResourceLocation(RoRMod.MOD_ID, "models/block/small_chest.json");
  private static final String LID_GROUP = "cover";
  // The order of the uv arrays below
  private static final String[] FACES = {"down", "up", "north", "south", "west", "east"};

  private static SmallChestModel instance;
  // A failed load is not retried (and logged again) until the next resource reload
  private static boolean loadFailed;

  private final List<Cuboid> body = new ArrayList<>();
  private final List<Cuboid> lid = new ArrayList<>();
  // Hinge of the lid in block units, from the rotation origin the model gives to its lid elements
  private float hingeX = 0.5F;
  private float hingeY = 0.375F;
  private float hingeZ = 0.75F;

  private record Cuboid(float x1, float y1, float z1, float x2, float y2, float z2, float[][] uv) {
  }

  private SmallChestModel() {
  }

  /** The parsed model, loaded on first use after each resource reload; null if the JSON cannot be read. */
  public static SmallChestModel get() {
    if (instance == null && !loadFailed) {
      instance = load();
      loadFailed = instance == null;
    }
    return instance;
  }

  static void invalidate() {
    instance = null;
    loadFailed = false;
  }

  private static SmallChestModel load() {
    SmallChestModel model = new SmallChestModel();
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            Minecraft.getInstance().getResourceManager().getResourceOrThrow(MODEL).open(), StandardCharsets.UTF_8))) {
      JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
      List<Integer> lidIndexes = new ArrayList<>();
      collectLid(root.getAsJsonArray("groups"), false, lidIndexes);
      JsonArray elements = root.getAsJsonArray("elements");
      for (int i = 0; i < elements.size(); i++) {
        JsonObject element = elements.get(i).getAsJsonObject();
        Cuboid cuboid = parseCuboid(element);
        if (lidIndexes.contains(i)) {
          model.lid.add(cuboid);
          JsonArray origin = element.getAsJsonObject("rotation").getAsJsonArray("origin");
          model.hingeX = origin.get(0).getAsFloat() / 16.0F;
          model.hingeY = origin.get(1).getAsFloat() / 16.0F;
          model.hingeZ = origin.get(2).getAsFloat() / 16.0F;
        } else {
          model.body.add(cuboid);
        }
      }
    } catch (Exception e) {
      RoRMod.LOGGER.error("Could not read the Small Chest model {}", MODEL, e);
      return null;
    }
    return model;
  }

  // Walks the groups and collects the element indexes under the lid group
  private static void collectLid(JsonArray children, boolean inLid, List<Integer> out) {
    if (children == null) {
      return;
    }
    for (JsonElement child : children) {
      if (child.isJsonPrimitive()) {
        if (inLid) {
          out.add(child.getAsInt());
        }
      } else {
        JsonObject group = child.getAsJsonObject();
        boolean lidGroup = inLid || LID_GROUP.equals(group.has("name") ? group.get("name").getAsString() : "");
        collectLid(group.getAsJsonArray("children"), lidGroup, out);
      }
    }
  }

  private static Cuboid parseCuboid(JsonObject element) {
    JsonArray from = element.getAsJsonArray("from");
    JsonArray to = element.getAsJsonArray("to");
    JsonObject faces = element.getAsJsonObject("faces");
    float[][] uv = new float[FACES.length][];
    for (int i = 0; i < FACES.length; i++) {
      if (faces.has(FACES[i])) {
        JsonArray array = faces.getAsJsonObject(FACES[i]).getAsJsonArray("uv");
        // Block model uvs are 0..16 over the whole texture
        uv[i] = new float[]{array.get(0).getAsFloat() / 16.0F, array.get(1).getAsFloat() / 16.0F,
                array.get(2).getAsFloat() / 16.0F, array.get(3).getAsFloat() / 16.0F};
      }
    }
    return new Cuboid(from.get(0).getAsFloat() / 16.0F, from.get(1).getAsFloat() / 16.0F,
            from.get(2).getAsFloat() / 16.0F, to.get(0).getAsFloat() / 16.0F, to.get(1).getAsFloat() / 16.0F,
            to.get(2).getAsFloat() / 16.0F, uv);
  }

  public float hingeX() {
    return this.hingeX;
  }

  public float hingeY() {
    return this.hingeY;
  }

  public float hingeZ() {
    return this.hingeZ;
  }

  public void renderBody(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
    render(this.body, poseStack, consumer, light, overlay);
  }

  public void renderLid(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
    render(this.lid, poseStack, consumer, light, overlay);
  }

  private static void render(List<Cuboid> cuboids, PoseStack poseStack, VertexConsumer consumer, int light,
                             int overlay) {
    PoseStack.Pose pose = poseStack.last();
    Matrix4f matrix = pose.pose();
    Matrix3f normal = pose.normal();
    for (Cuboid c : cuboids) {
      // Vertex order and normals of each face, as the vanilla block model baker lays them out (counterclockwise
      // seen from outside); the uv corners map to the vertices as top-left, bottom-left, bottom-right, top-right
      quad(consumer, matrix, normal, light, overlay, c.uv[0], 0, -1, 0,
              c.x1, c.y1, c.z2, c.x1, c.y1, c.z1, c.x2, c.y1, c.z1, c.x2, c.y1, c.z2);
      quad(consumer, matrix, normal, light, overlay, c.uv[1], 0, 1, 0,
              c.x1, c.y2, c.z1, c.x1, c.y2, c.z2, c.x2, c.y2, c.z2, c.x2, c.y2, c.z1);
      quad(consumer, matrix, normal, light, overlay, c.uv[2], 0, 0, -1,
              c.x2, c.y2, c.z1, c.x2, c.y1, c.z1, c.x1, c.y1, c.z1, c.x1, c.y2, c.z1);
      quad(consumer, matrix, normal, light, overlay, c.uv[3], 0, 0, 1,
              c.x1, c.y2, c.z2, c.x1, c.y1, c.z2, c.x2, c.y1, c.z2, c.x2, c.y2, c.z2);
      quad(consumer, matrix, normal, light, overlay, c.uv[4], -1, 0, 0,
              c.x1, c.y2, c.z1, c.x1, c.y1, c.z1, c.x1, c.y1, c.z2, c.x1, c.y2, c.z2);
      quad(consumer, matrix, normal, light, overlay, c.uv[5], 1, 0, 0,
              c.x2, c.y2, c.z2, c.x2, c.y1, c.z2, c.x2, c.y1, c.z1, c.x2, c.y2, c.z1);
    }
  }

  private static void quad(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, int light, int overlay,
                           float[] uv, float nx, float ny, float nz, float... p) {
    if (uv == null) {
      return;
    }
    for (int i = 0; i < 4; i++) {
      float u = i < 2 ? uv[0] : uv[2];
      float v = i == 0 || i == 3 ? uv[1] : uv[3];
      consumer.vertex(matrix, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(255, 255, 255, 255).uv(u, v)
              .overlayCoords(overlay).uv2(light).normal(normal, nx, ny, nz).endVertex();
    }
  }
}
