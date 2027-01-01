package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.storage.StorageChestTier;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.EnumSet;

/** One rig for the item and placed chest. A double chest is authored across both cells,
 * then split at x=16, so there is one centre lock and no interior end caps. */
public final class CondensedChestModels {
    private CondensedChestModels() {}

    public static SpriteId sprite(StorageChestTier tier) {
        return Sheets.CHEST_MAPPER.apply(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, tier.id()));
    }

    public static MultiblockChestResources<ChestModel> variants(StorageChestTier tier) {
        return new MultiblockChestResources<>(bake(tier, ChestType.SINGLE),
                bake(tier, ChestType.LEFT), bake(tier, ChestType.RIGHT));
    }

    public static ChestModel bake(StorageChestTier tier, ChestType type) {
        var rig = new Rig(type);
        switch (tier) {
            case QIANKUN_I -> rig.qiankun(1);
            case QIANKUN_II -> rig.qiankun(2);
            case QIANKUN_III -> rig.qiankun(3);
            case XUMI_I -> rig.xumi(1);
            case XUMI_II -> rig.xumi(2);
            case XUMI_III -> rig.xumi(3);
            case JIEZI -> rig.jiezi();
        }
        return rig.build();
    }

    // Eight 64 x 32 UV cells, in the same order as functional-chests.mjs.
    private enum Finish { PANEL, TRIM, FRAME, GEM, INSET, SILK, BRIGHT, CREST }

    private static final class Rig {
        private final ChestType type;
        private final int mid;
        private final CubeListBuilder bottom = CubeListBuilder.create();
        private final CubeListBuilder lid = CubeListBuilder.create();
        private final CubeListBuilder lock = CubeListBuilder.create();

        Rig(ChestType type) {
            this.type = type;
            mid = type == ChestType.SINGLE ? 8 : 16;
        }

        private void box(CubeListBuilder part, Finish finish, int x, int y, int z, int width, int height, int depth) {
            int start = type == ChestType.LEFT ? 16 : 0;
            int left = Math.max(x, start);
            int right = Math.min(x + width, start + 16);
            if (right <= left) return;
            var faces = EnumSet.allOf(Direction.class);
            if (x < left) faces.remove(Direction.WEST);
            if (x + width > right) faces.remove(Direction.EAST);
            boolean hinged = part != bottom;
            int tile = finish.ordinal();
            part.texOffs(tile % 2 * 64, tile / 2 * 32)
                    .addBox(left - start, y - (hinged ? 9 : 0), z - (hinged ? 1 : 0),
                            right - left, height, depth, faces);
        }

        private void across(CubeListBuilder part, Finish material, int margin, int y, int z, int h, int d) {
            box(part, material, margin, y, z, 2 * (mid - margin), h, d);
        }

        // A real cavity rather than a solid cuboid under the hinge. End walls only occur at
        // the outside of the combined width; there is no divider down a double chest.
        private void walls(Finish material, int margin, int y, int h) {
            across(bottom, material, margin, y, margin, h, 1);
            across(bottom, material, margin, y, 15 - margin, h, 1);
            for (int x : new int[]{margin, mid * 2 - margin - 1}) {
                box(bottom, material, x, y, margin + 1, 1, h, 14 - 2 * margin);
            }
        }

        // Rounded travelling coffer, paired straps and a circular sky/earth clasp.
        void qiankun(int rank) {
            across(bottom, Finish.FRAME, 1, 0, 1, 2, 14);
            walls(Finish.PANEL, 2, 2, 6);
            walls(Finish.TRIM, 1, 8, 1);
            walls(Finish.FRAME, 2, 8, 1);
            across(lid, Finish.FRAME, 1, 9, 1, 2, 14);
            across(lid, Finish.PANEL, 1, 11, 2, 2, 12);
            across(lid, Finish.PANEL, 1, 13, 4, 1, 8);
            for (int x : new int[]{2, mid * 2 - 4}) {
                for (int z : new int[]{1, 14}) {
                    box(bottom, Finish.FRAME, x, 2, z, 2, 6, 1);
                    box(lid, Finish.TRIM, x, 11, z, 2, 2, 1);
                }
                for (int z : new int[]{3, 12}) {
                    box(lid, Finish.TRIM, x, 13, z, 2, 1, 1);
                }
                box(lid, Finish.TRIM, x, 14, 4, 2, 1, 8);
            }
            // A two-pixel centre mark splits cleanly across the double chest seam.
            if (rank != 2) box(bottom, Finish.BRIGHT, mid - 1, 3, 14, 2, 2, 1);
            if (rank >= 2) {
                box(bottom, Finish.BRIGHT, mid - rank, 3, 14, 1, 2, 1);
                box(bottom, Finish.BRIGHT, mid + rank - 1, 3, 14, 1, 2, 1);
            }
            for (int x : new int[]{mid - 2, mid + 1}) box(lock, Finish.TRIM, x, 7, 15, 1, 3, 1);
            for (int y : new int[]{6, 10}) box(lock, Finish.TRIM, mid - 1, y, 15, 2, 1, 1);
            box(lock, Finish.GEM, mid - 1, 7, 15, 2, 3, 1);
            if (rank > 1) box(lid, Finish.CREST, mid - 3, 14, 5, 6, 1, 6);
            if (rank == 3) box(lid, Finish.GEM, mid - 2, 15, 6, 4, 1, 4);
        }

        // Bronze reliquary with folded eaves and an ascending mountain motif.
        void xumi(int rank) {
            across(bottom, Finish.FRAME, 2, 0, 2, 2, 12);
            across(bottom, Finish.PANEL, 1, 2, 1, 1, 14);
            across(bottom, Finish.FRAME, 3, 3, 3, 1, 10);
            walls(Finish.INSET, 2, 3, 6);
            across(lid, Finish.TRIM, 1, 9, 1, 1, 14);
            across(lid, Finish.PANEL, 1, 10, 1, 2, 14);
            across(lid, Finish.FRAME, 3, 12, 3, 1, 10);
            across(lid, Finish.PANEL, 4, 13, 5, 1, 6);
            for (int x : new int[]{1, mid * 2 - 3}) {
                for (int z : new int[]{1, 13}) {
                    box(bottom, Finish.TRIM, x, 3, z == 1 ? 1 : 14, 2, 6, 1);
                    box(bottom, Finish.TRIM, x == 1 ? 1 : mid * 2 - 2, 3, z == 1 ? 2 : 13, 1, 6, 1);
                    box(lid, Finish.BRIGHT, x, 12, z, 2, 1 + rank / 2, 2);
                }
            }
            for (int step = 0; step < rank; step++) {
                int span = 8 - step * 2;
                box(bottom, Finish.PANEL, mid - span / 2, 3 + step, 14, span, 1, 1);
            }
            box(lock, Finish.BRIGHT, mid - 2, 9, 15, 4, 2, 1);
            box(lock, Finish.GEM, mid - 1, 6, 15, 2, 3, 1);
            box(lid, Finish.TRIM, mid - 2, 14, 6, 4, 1, 4);
            if (rank == 3) box(lid, Finish.GEM, mid - 1, 15, 7, 2, 1, 2);
        }

        // A lacquer seed casket: folded jade petals close over a small golden seed.
        void jiezi() {
            across(bottom, Finish.SILK, 3, 0, 3, 1, 10);
            across(bottom, Finish.TRIM, 2, 1, 2, 2, 12);
            walls(Finish.FRAME, 2, 3, 5);
            walls(Finish.PANEL, 1, 8, 1);
            walls(Finish.TRIM, 2, 8, 1);
            across(lid, Finish.TRIM, 1, 9, 1, 1, 14);
            across(lid, Finish.SILK, 2, 10, 2, 2, 12);
            across(lid, Finish.PANEL, 4, 12, 4, 2, 8);
            for (int x : new int[]{1, mid * 2 - 2}) {
                box(bottom, Finish.PANEL, x, 4, 4, 1, 4, 8);
                box(lid, Finish.GEM, x, 10, 5, 1, 3, 6);
            }
            for (int z : new int[]{1, 14}) {
                box(bottom, Finish.SILK, mid - 4, 3, z, 8, 5, 1);
                box(lid, Finish.GEM, mid - 3, 10, z, 6, 3, 1);
                for (int x : new int[]{mid - 5, mid + 4}) {
                    box(bottom, Finish.TRIM, x, 4, z, 1, 4, 1);
                }
            }
            box(lid, Finish.CREST, mid - 3, 14, 5, 6, 1, 6);
            box(lid, Finish.BRIGHT, mid - 1, 15, 7, 2, 1, 2);
            box(lock, Finish.TRIM, mid - 3, 8, 15, 6, 2, 1);
            box(lock, Finish.GEM, mid - 1, 5, 15, 2, 3, 1);
        }

        ChestModel build() {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            var hinge = PartPose.offset(0, 9, 1);
            root.addOrReplaceChild("bottom", bottom, PartPose.ZERO);
            root.addOrReplaceChild("lid", lid, hinge);
            root.addOrReplaceChild("lock", lock, hinge);
            return new ChestModel(LayerDefinition.create(mesh, 128, 128).bakeRoot());
        }
    }
}
