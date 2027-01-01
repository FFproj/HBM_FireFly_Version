import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.jar.JarFile;

/**
 * Ecology art pass: recolour the vanilla amethyst/sculk stand-ins and generate the new molten,
 * giant apple/melon and food textures. Run from the project root:
 *
 * <pre>
 *   javac -d /tmp hbm_work/gen/tools/EcologyTextureGen.java
 *   java -cp /tmp EcologyTextureGen
 * </pre>
 *
 * <p>Vanilla textures are read from the ForgeGradle client jar. This tool is an asset generator,
 * not part of the mod build.</p>
 */
public final class EcologyTextureGen {

    private static final String DEFAULT_JAR =
        "C:/Users/Administrator/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client.jar";
    // Relative on purpose: the project path contains Chinese characters, and hard-coding it in
    // the compiled source is interpreted with the platform charset (mojibake on Windows).
    private static final String DEFAULT_RES =
        "hbm1.20.1_machine/hbm1201machine/src/main/resources";

    private static Path nuclearBlocks;
    private static Path nuclearItems;
    private static Path resourceItems;

    private EcologyTextureGen() {}

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path jarPath = Path.of(args.length > 0 ? args[0] : DEFAULT_JAR);
        Path res = Path.of(args.length > 1 ? args[1] : DEFAULT_RES);
        nuclearBlocks = res.resolve("assets/hbm1201nuclear/textures/block");
        nuclearItems = res.resolve("assets/hbm1201nuclear/textures/item");
        resourceItems = res.resolve("assets/hbm1201resource/textures/item");

        try (JarFile jar = new JarFile(jarPath.toFile())) {
            BufferedImage amethyst = readJar(jar, "assets/minecraft/textures/block/amethyst_block.png");
            BufferedImage budding = readJar(jar, "assets/minecraft/textures/block/budding_amethyst.png");
            BufferedImage cluster = readJar(jar, "assets/minecraft/textures/block/amethyst_cluster.png");
            BufferedImage sculk = readJar(jar, "assets/minecraft/textures/block/sculk.png");
            BufferedImage sculkVein = readJar(jar, "assets/minecraft/textures/block/sculk_vein.png");
            BufferedImage catalystSide = readJar(jar, "assets/minecraft/textures/block/sculk_catalyst_side.png");
            BufferedImage catalystTop = readJar(jar, "assets/minecraft/textures/block/sculk_catalyst_top.png");
            BufferedImage catalystBottom = readJar(jar, "assets/minecraft/textures/block/sculk_catalyst_bottom.png");
            BufferedImage melonSide = readJar(jar, "assets/minecraft/textures/block/melon_side.png");
            BufferedImage melonTop = readJar(jar, "assets/minecraft/textures/block/melon_top.png");
            BufferedImage pumpkinSide = readJar(jar, "assets/minecraft/textures/block/pumpkin_side.png");
            BufferedImage pumpkinTop = readJar(jar, "assets/minecraft/textures/block/pumpkin_top.png");
            BufferedImage carvedPumpkin = readJar(jar, "assets/minecraft/textures/block/carved_pumpkin.png");
            BufferedImage fire = readJar(jar, "assets/minecraft/textures/block/fire_0.png");
            BufferedImage bambooItem = readJar(jar, "assets/minecraft/textures/item/bamboo.png");
            BufferedImage kelpItem = readJar(jar, "assets/minecraft/textures/item/kelp.png");
            BufferedImage cakeTop = readJar(jar, "assets/minecraft/textures/block/cake_top.png");
            BufferedImage cakeSide = readJar(jar, "assets/minecraft/textures/block/cake_side.png");
            BufferedImage cakeBottom = readJar(jar, "assets/minecraft/textures/block/cake_bottom.png");
            BufferedImage calcite = readJar(jar, "assets/minecraft/textures/block/calcite.png");
            BufferedImage stone = readJar(jar, "assets/minecraft/textures/block/stone.png");
            BufferedImage bambooStalk = readJar(jar, "assets/minecraft/textures/block/bamboo_stalk.png");
            BufferedImage kelpPlant = readJar(jar, "assets/minecraft/textures/block/kelp_plant.png");
            BufferedImage kelpHead = readJar(jar, "assets/minecraft/textures/block/kelp.png");
            BufferedImage chicken = readJar(jar, "assets/minecraft/textures/entity/chicken.png");
            BufferedImage phantom = readJar(jar, "assets/minecraft/textures/entity/phantom.png");
            BufferedImage apple = readJar(jar, "assets/minecraft/textures/item/apple.png");
            BufferedImage melonSlice = readJar(jar, "assets/minecraft/textures/item/melon_slice.png");
            BufferedImage amethystShard = readJar(jar, "assets/minecraft/textures/item/amethyst_shard.png");
            BufferedImage echoShard = readJar(jar, "assets/minecraft/textures/item/echo_shard.png");
            BufferedImage spyglass = readJar(jar, "assets/minecraft/textures/item/spyglass.png");
            BufferedImage paper = readJar(jar, "assets/minecraft/textures/item/paper.png");

            // --- amethyst: scorched brown, waste cold blue-grey, radiant toxic green -------------
            write(nuclearBlocks, "scorched_amethyst_block", recolor(amethyst, 22, 0.45F, 0.38F));
            write(nuclearBlocks, "waste_amethyst_block", recolor(amethyst, 200, 0.35F, 0.68F));
            write(nuclearBlocks, "radiant_amethyst_block", recolor(amethyst, 145, 0.95F, 1.12F));
            write(nuclearBlocks, "budding_waste_amethyst", recolor(budding, 200, 0.35F, 0.72F));
            write(nuclearBlocks, "budding_radiant_amethyst", recolor(budding, 145, 0.95F, 1.15F));
            write(nuclearBlocks, "waste_amethyst_cluster", recolor(cluster, 200, 0.35F, 0.75F));
            write(nuclearBlocks, "radiant_amethyst_cluster", recolor(cluster, 145, 0.95F, 1.15F));

            write(nuclearItems, "radiant_amethyst_shard", recolor(amethystShard, 145, 1.0F, 1.12F));
            write(nuclearItems, "waste_amethyst_shard", recolor(amethystShard, 200, 0.35F, 0.82F));
            write(nuclearItems, "radiant_lens", recolor(spyglass, 145, 0.9F, 1.1F));
            write(nuclearItems, "resonance_crystal", recolor(echoShard, 145, 1.0F, 1.15F));

            // --- sculk: hot amber body, toxic green vein, gold catalyst --------------------------
            write(nuclearBlocks, "irradiated_sculk", recolor(sculk, 35, 1.0F, 0.82F));
            write(nuclearBlocks, "irradiated_sculk_vein", recolor(sculkVein, 90, 1.0F, 0.92F));
            write(nuclearBlocks, "irradiated_sculk_catalyst_side", recolor(catalystSide, 45, 1.0F, 0.9F));
            write(nuclearBlocks, "irradiated_sculk_catalyst_top", recolor(catalystTop, 45, 1.0F, 1.05F));
            write(nuclearBlocks, "irradiated_sculk_catalyst_bottom", recolor(catalystBottom, 45, 1.0F, 0.8F));

            write(nuclearItems, "resonant_sculk_cell", recolor(echoShard, 35, 1.0F, 1.12F));
            write(nuclearItems, "sculk_filter", recolor(paper, 90, 0.95F, 0.55F));

            // sculk.png / sculk_vein.png are 16x64 animated strips (4 frames). Without the
            // mcmeta Minecraft treats the whole strip as one sprite and the atlas/UV looks
            // like two sculk frames sliced into one tile.
            String sculkMeta = "{\n  \"animation\": {\n    \"frametime\": 20,\n"
                + "    \"interpolate\": true\n  }\n}\n";
            Files.writeString(nuclearBlocks.resolve("irradiated_sculk.png.mcmeta"), sculkMeta);
            Files.writeString(nuclearBlocks.resolve("irradiated_sculk_vein.png.mcmeta"), sculkMeta);
            Files.writeString(nuclearBlocks.resolve("molten_sculk.png.mcmeta"), sculkMeta);

            // --- post-nuke molten crystal / sculk ------------------------------------------------
            write(nuclearBlocks, "molten_amethyst", molten(amethyst, 12, 42, 0xA3E1L));
            // Molten sculk keeps the organic teal palette: dark crust + cyan-green cracks.
            write(nuclearBlocks, "molten_sculk", molten(sculk, 170, 155, 0x5C0FL));

            // --- apples / melons -----------------------------------------------------------------
            write(nuclearItems, "apple_wildfire", recolor(apple, 100, 1.5F, 1.25F));
            write(nuclearItems, "melon_golden", recolor(melonSlice, 45, 1.0F, 1.12F));
            write(nuclearItems, "melon_wildfire", recolor(melonSlice, 90, 1.4F, 1.2F));
            write(nuclearItems, "melon_schrabidium", recolor(melonSlice, 190, 1.1F, 1.2F));
            write(nuclearItems, "melon_schrabidium_ingot", recolor(melonSlice, 190, 1.1F, 1.3F));
            write(nuclearItems, "melon_schrabidium_block", recolor(melonSlice, 190, 1.1F, 1.4F));

            // Giant apples: layered flat-colour body, top stem/leaf, bottom calyx.
            write(nuclearBlocks, "giant_apple_side",
                solidCropSide(0xB01818, 0x6E0A0A, 0xF05050));
            write(nuclearBlocks, "giant_apple_top",
                solidCropTop(0xB01818, 0x6E0A0A, 0x3A1A08, 0x3F6F1F));
            write(nuclearBlocks, "giant_apple_bottom",
                solidCropBottom(0xB01818, 0x5E0808, 0xA01010));
            write(nuclearBlocks, "giant_apple_schrabidium_side",
                solidCropSide(0x2AA0B8, 0x0A4A56, 0x8AEEFF));
            write(nuclearBlocks, "giant_apple_schrabidium_top",
                solidCropTop(0x2AA0B8, 0x0A4A56, 0x103A44, 0x2AA8A8));
            write(nuclearBlocks, "giant_apple_schrabidium_bottom",
                solidCropBottom(0x2AA0B8, 0x083840, 0x1A7A8A));

            // Old balefire is a 16x512 animated flame strip rendered on a cross model.
            // Recolour that same strip blue for the SA flame.
            BufferedImage balefire = ImageIO.read(
                Path.of("hbm_work/audit/jarclasses/assets/hbm/textures/blocks/balefire.png")
                    .toFile());
            BufferedImage saFlame = recolor(balefire, 190, 1.3F, 1.2F);
            write(nuclearBlocks, "sa_flame", saFlame);
            write(nuclearItems, "sa_flame_item", saFlame.getSubimage(0, 0, 16, 16));
            Files.writeString(nuclearBlocks.resolve("sa_flame.png.mcmeta"),
                "{\n  \"animation\": {}\n}\n");
            write(nuclearBlocks, "explosion_cake_top", recolor(cakeTop, 0, 1.3F, 1.0F));
            write(nuclearBlocks, "explosion_cake_side", recolor(cakeSide, 0, 1.3F, 1.0F));
            write(nuclearBlocks, "explosion_cake_bottom", recolor(cakeBottom, 0, 1.2F, 0.9F));

            // Two giant pumpkin variants (normal + carved front).
            write(nuclearBlocks, "giant_pumpkin_side", pumpkinSide);
            write(nuclearBlocks, "giant_pumpkin_top", pumpkinTop);
            write(nuclearBlocks, "giant_carved_pumpkin_front", carvedPumpkin);

            // Sedimentary banding replaces the flat vanilla stone/calcite recolours.
            write(nuclearBlocks, "limestone", sedimentary(stone, 45, 0.3F, 0.95F,
                0.12F, 0x6B5F45, 0x11L));
            write(nuclearBlocks, "scorched_limestone", sedimentary(stone, 20, 0.4F, 0.38F,
                0.2F, 0x140C06, 0x12L));
            write(nuclearBlocks, "waste_limestone", sedimentary(stone, 120, 0.3F, 0.62F,
                0.15F, 0x2F4A2A, 0x13L));
            write(nuclearBlocks, "scorched_calcite", sedimentary(calcite, 30, 0.15F, 0.7F,
                0.18F, 0x2A2118, 0x14L));
            write(nuclearBlocks, "waste_calcite", sedimentary(calcite, 120, 0.25F, 0.78F,
                0.15F, 0x3C5A38, 0x15L));

            write(nuclearBlocks, "irradiated_bamboo", radioactiveBamboo(bambooStalk, 0x41L));
            write(nuclearBlocks, "irradiated_kelp", radioactiveKelp(kelpHead, 0x51L));
            write(nuclearBlocks, "irradiated_kelp_plant", radioactiveKelp(kelpPlant, 0x53L));
            String kelpMeta = "{\n  \"animation\": {\n    \"frametime\": 2\n  }\n}\n";
            Files.writeString(nuclearBlocks.resolve("irradiated_kelp.png.mcmeta"), kelpMeta);
            Files.writeString(nuclearBlocks.resolve("irradiated_kelp_plant.png.mcmeta"),
                kelpMeta);
            write(nuclearItems, "irradiated_bamboo_item",
                radioactiveBamboo(bambooItem, 0x42L));
            write(nuclearItems, "irradiated_kelp_item", radioactiveKelp(kelpItem, 0x52L));

            // Permafrost variants of every overworld tree: frozen log/top, leaves, planks.
            String[] frozenSpecies = {"oak", "birch", "spruce", "jungle", "acacia",
                "dark_oak", "mangrove", "cherry"};
            for (int i = 0; i < frozenSpecies.length; i++) {
                String species = frozenSpecies[i];
                long seed = 0x180L + i * 4L;
                BufferedImage log = readJar(jar,
                    "assets/minecraft/textures/block/" + species + "_log.png");
                BufferedImage logTop = readJar(jar,
                    "assets/minecraft/textures/block/" + species + "_log_top.png");
                BufferedImage leaves = readJar(jar,
                    "assets/minecraft/textures/block/" + species + "_leaves.png");
                BufferedImage planks = readJar(jar,
                    "assets/minecraft/textures/block/" + species + "_planks.png");
                // Match the smooth pale-blue old frozen_log/frozen_planks, not frost speckles.
                write(nuclearBlocks, "frozen_" + species + "_log",
                    frozenTint(log, 0x6E9AA0, 0xC2E0E4, 0.75F));
                write(nuclearBlocks, "frozen_" + species + "_log_top",
                    frozenTint(logTop, 0x6E9AA0, 0xC2E0E4, 0.75F));
                write(nuclearBlocks, "frozen_" + species + "_leaves",
                    frozenTint(leaves, 0x6E9AA0, 0xB0D6DC, 0.35F));
                write(nuclearBlocks, "frozen_" + species + "_planks",
                    frozenTint(planks, 0x7FAAB0, 0xC0DEE2, 0.60F));
            }

            Path entityDir = nuclearBlocks.getParent().resolve("entity");
            // Whole-body tint: hue-shifting vanilla white/grey feathers leaves them grey.
            write(entityDir, "wildfire_chicken", tintAll(chicken, 0x0E3A00, 0xB6FF3A));
            write(entityDir, "sa328_chicken", tintAll(chicken, 0x1A6A8A, 0xB6F6FF));
            write(entityDir, "wildfire_phantom", recolor(phantom, 100, 1.5F, 1.15F));
            write(entityDir, "sa328_phantom", tintAll(phantom, 0x1A5A7A, 0x9AE8FF));
            BufferedImage balefireEgg = ImageIO.read(
                Path.of("hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/"
                    + "hbm1201nuclear/textures/item/egg_balefire.png").toFile());
            write(nuclearItems, "egg_sa328", recolor(balefireEgg, 190, 1.1F, 1.3F));
            write(nuclearBlocks, "golden_melon_side", recolor(melonSide, 45, 0.95F, 1.12F));
            write(nuclearBlocks, "golden_melon_top", recolor(melonTop, 45, 0.95F, 1.12F));
            write(nuclearBlocks, "wildfire_melon_side", recolor(melonSide, 90, 1.3F, 1.15F));
            write(nuclearBlocks, "wildfire_melon_top", recolor(melonTop, 90, 1.3F, 1.15F));
            write(nuclearBlocks, "giant_melon_schrabidium_side", recolor(melonSide, 190, 1.1F, 1.3F));
            write(nuclearBlocks, "giant_melon_schrabidium_top", recolor(melonTop, 190, 1.1F, 1.3F));
        }

        System.out.println("[ecology-textures] written under " + nuclearBlocks.getParent());
    }

    private static BufferedImage readJar(JarFile jar, String entry) throws Exception {
        try (InputStream in = jar.getInputStream(jar.getEntry(entry))) {
            if (in == null) throw new IllegalStateException("missing jar entry " + entry);
            return ImageIO.read(in);
        }
    }

    /** Hue-shift every non-transparent pixel to {@code hueDeg}; keep alpha and relative value. */
    private static BufferedImage recolor(BufferedImage src, float hueDeg,
                                         float satMul, float valMul) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(),
            BufferedImage.TYPE_INT_ARGB);
        float[] hsb = new float[3];
        float hue = hueDeg / 360.0F;
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    out.setRGB(x, y, argb);
                    continue;
                }
                Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, hsb);
                float sat = clamp(hsb[1] * satMul);
                float val = clamp(hsb[2] * valMul);
                int rgb = Color.HSBtoRGB(hue, sat, val);
                out.setRGB(x, y, (alpha << 24) | (rgb & 0xFFFFFF));
            }
        }
        return out;
    }

    /** A stylised blue flame silhouette on a transparent background (cross-model icon). */
    private static BufferedImage blueFlame() {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(0xB1A2EL);
        for (int y = 0; y < 16; y++) {
            float ny = (15 - y) / 15.0F; // 0 bottom, 1 top
            for (int x = 0; x < 16; x++) {
                float nx = (x - 7.5F) / 7.5F;
                float width = 0.88F * (float) Math.pow(Math.max(0.0F, 1.0F - ny), 0.55D) + 0.04F;
                if (ny < 0.96F && Math.abs(nx) < width) {
                    float core = 1.0F - Math.abs(nx) / width;
                    float val = Math.min(1.0F, 0.55F + 0.5F * core);
                    float sat = Math.max(0.0F, 0.9F - 0.55F * core);
                    int rgb = Color.HSBtoRGB(190.0F / 360.0F, sat, val);
                    if (core > 0.6F && ny < 0.5F) {
                        rgb = lerpColor(rgb, 0xFFFFFF, (core - 0.6F) * 1.8F);
                    }
                    out.setRGB(x, y, 0xFF000000 | rgb);
                }
            }
        }
        // A few detached sparks above the flame tip.
        for (int i = 0; i < 7; i++) {
            int sx = 5 + random.nextInt(7);
            int sy = 1 + random.nextInt(5);
            if (((out.getRGB(sx, sy) >>> 24) & 0xFF) == 0) {
                out.setRGB(sx, sy, 0xFF8AEEFF);
            }
        }
        return out;
    }

    /** Bamboo base tint + high-contrast radioactive green/amber speckles and dark nodes. */
    private static BufferedImage radioactiveBamboo(BufferedImage src, long seed) {
        BufferedImage out = recolor(src, 90, 1.15F, 1.15F);
        Random random = new Random(seed);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int argb = out.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) continue;
                int roll = random.nextInt(100);
                int rgb = argb & 0xFFFFFF;
                if (roll < 12) rgb = 0x9BFF4A;
                else if (roll < 18) rgb = 0xFFC040;
                else if (roll < 26) rgb = lerpColor(rgb, 0x18300A, 0.45F);
                out.setRGB(x, y, (alpha << 24) | rgb);
            }
        }
        return out;
    }

    /** Green radioactive kelp with bright spores; still reads as a kelp strand. */
    private static BufferedImage radioactiveKelp(BufferedImage src, long seed) {
        BufferedImage out = recolor(src, 125, 1.3F, 1.15F);
        Random random = new Random(seed);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int argb = out.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) continue;
                int roll = random.nextInt(100);
                int rgb = argb & 0xFFFFFF;
                if (roll < 10) rgb = 0x8AFF9A;
                else if (roll < 16) rgb = 0x3AE070;
                else if (roll < 24) rgb = lerpColor(rgb, 0x0E3A1A, 0.45F);
                out.setRGB(x, y, (alpha << 24) | rgb);
            }
        }
        return out;
    }

    /**
     * Old-HBM frozen wood look: map the source luminance onto a narrow pale-blue ramp.
     * No random frost specks; the wood pattern survives at low contrast.
     */
    private static BufferedImage frozenTint(BufferedImage src, int darkRgb, int lightRgb,
                                            float contrast) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(),
            BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    out.setRGB(x, y, argb);
                    continue;
                }
                float lum = (0.2126F * ((argb >> 16) & 0xFF)
                    + 0.7152F * ((argb >> 8) & 0xFF)
                    + 0.0722F * (argb & 0xFF)) / 255.0F;
                float t = clamp((lum - 0.5F) * contrast + 0.5F);
                int rgb = lerpColor(darkRgb, lightRgb, t);
                out.setRGB(x, y, (alpha << 24) | rgb);
            }
        }
        return out;
    }

    /** Icy overlay: cold hue shift plus white/ice-blue frost and a few deep-ice specks. */
    private static BufferedImage frost(BufferedImage src, float hueDeg, float satMul,
                                       float valMul, long seed, int frostChance) {
        BufferedImage out = recolor(src, hueDeg, satMul, valMul);
        Random random = new Random(seed);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int argb = out.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) continue;
                int roll = random.nextInt(100);
                int rgb = argb & 0xFFFFFF;
                if (roll < frostChance) {
                    rgb = roll < frostChance / 2 ? 0xE8FBFF : 0x9AD8E8;
                } else if (roll < frostChance + 6) {
                    rgb = lerpColor(rgb, 0x143A4A, 0.4F);
                }
                out.setRGB(x, y, (alpha << 24) | rgb);
            }
        }
        return out;
    }

    /** Dark crust + hot glowing cracks, seeded so reruns are stable. */
    private static BufferedImage molten(BufferedImage src, float crustHue, float hotHue, long seed) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(),
            BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(seed);
        float[] hsb = new float[3];
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    out.setRGB(x, y, argb);
                    continue;
                }
                Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, hsb);
                float t = hsb[2] + (random.nextFloat() - 0.5F) * 0.25F;
                float hue;
                float sat;
                float val;
                if (t > 0.55F) {
                    hue = hotHue / 360.0F;
                    sat = 0.95F;
                    val = 1.0F;
                } else if (t > 0.35F) {
                    hue = ((hotHue + crustHue) * 0.5F) / 360.0F;
                    sat = 1.0F;
                    val = 0.62F;
                } else {
                    hue = crustHue / 360.0F;
                    sat = 0.72F;
                    val = 0.16F + Math.max(0.0F, t) * 0.35F;
                }
                int rgb = Color.HSBtoRGB(hue, sat, val);
                out.setRGB(x, y, (alpha << 24) | (rgb & 0xFFFFFF));
            }
        }
        return out;
    }

    /** Replace the whole sprite with a dark→light gradient of one hue (chicken feathers). */
    private static BufferedImage tintAll(BufferedImage src, int darkRgb, int lightRgb) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(),
            BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    out.setRGB(x, y, argb);
                    continue;
                }
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                float lum = (0.2126F * r + 0.7152F * g + 0.0722F * b) / 255.0F;
                int rgb = lerpColor(darkRgb, lightRgb, clamp((lum - 0.12F) / 0.72F));
                out.setRGB(x, y, (alpha << 24) | rgb);
            }
        }
        return out;
    }

    /** 16x16 apple side: layered shading, darker rim/speckles and two highlights. */
    private static BufferedImage solidCropSide(int baseRgb, int darkRgb, int lightRgb) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int rgb = shade(baseRgb, 1.0F + (7 - y) * 0.010F);
                if (x <= 1 || x >= 14 || y == 0 || y == 15) rgb = darkRgb;
                else if (x == 2 || x == 13) rgb = lerpColor(baseRgb, darkRgb, 0.45F);
                else if (x >= 6 && x <= 7 && y >= 5 && y <= 9) {
                    rgb = lerpColor(baseRgb, lightRgb, 0.32F);
                }
                if ((x == 4 || x == 5) && (y == 3 || y == 4 || y == 5)) {
                    rgb = lerpColor(lightRgb, 0xFFFFFF, 0.35F);
                }
                if (x == 6 && y == 4) rgb = lightRgb;
                if ((x == 10 && y == 7) || (x == 9 && y == 11)) rgb = lightRgb;
                if ((x == 9 && y == 10) || (x == 10 && y == 11) || (x == 8 && y == 12)) {
                    rgb = lerpColor(baseRgb, darkRgb, 0.5F);
                }
                out.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        return out;
    }

    /** 16x16 apple top: layered body, dark stem, small leaf and highlight ring. */
    private static BufferedImage solidCropTop(int baseRgb, int darkRgb, int stemRgb, int leafRgb) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int rgb = shade(baseRgb, 1.0F + (7 - x) * 0.008F);
                if (x == 0 || x == 15 || y == 0 || y == 15) rgb = darkRgb;
                else if (x == 1 || x == 14 || y == 1 || y == 14) {
                    rgb = lerpColor(baseRgb, darkRgb, 0.45F);
                }
                if (x >= 7 && x <= 8 && y >= 6 && y <= 8) rgb = stemRgb;
                if ((x == 9 || x == 10) && y == 7) rgb = leafRgb;
                if ((x == 4 || x == 5) && (y == 3 || y == 4)) {
                    rgb = lerpColor(baseRgb, 0xFFFFFF, 0.28F);
                }
                if ((x == 3 && y == 5) || (x == 11 && y == 9)) {
                    rgb = lerpColor(baseRgb, darkRgb, 0.35F);
                }
                out.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        return out;
    }

    /** 16x16 apple bottom: dark underside with a small calyx. */
    private static BufferedImage solidCropBottom(int baseRgb, int darkRgb, int centerRgb) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int rgb = lerpColor(baseRgb, darkRgb, 0.35F);
                if (x == 0 || x == 15 || y == 0 || y == 15) rgb = darkRgb;
                if (x >= 6 && x <= 9 && y >= 6 && y <= 9) rgb = centerRgb;
                if (x >= 7 && x <= 8 && y >= 7 && y <= 8) rgb = darkRgb;
                out.setRGB(x, y, 0xFF000000 | rgb);
            }
        }
        return out;
    }

    private static int shade(int rgb, float factor) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = Math.min(255, Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }

    private static int lerpColor(int fromRgb, int toRgb, float t) {
        float clamped = clamp(t);
        int r = Math.round(((fromRgb >> 16) & 0xFF) * (1 - clamped)
            + ((toRgb >> 16) & 0xFF) * clamped);
        int g = Math.round(((fromRgb >> 8) & 0xFF) * (1 - clamped)
            + ((toRgb >> 8) & 0xFF) * clamped);
        int b = Math.round((fromRgb & 0xFF) * (1 - clamped)
            + (toRgb & 0xFF) * clamped);
        return (r << 16) | (g << 8) | b;
    }

    /** Horizontal sedimentary bands + sparse specks for limestone/calcite variants. */
    private static BufferedImage sedimentary(BufferedImage src, float hueDeg, float satMul,
                                             float valMul, float bandStrength, int speckRgb,
                                             long seed) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(),
            BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(seed);
        float[] hsb = new float[3];
        float hue = hueDeg / 360.0F;
        for (int y = 0; y < src.getHeight(); y++) {
            float band = 1.0F - bandStrength
                * (0.5F + 0.5F * (float) Math.sin(y * 0.9D + 0.4D));
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha == 0) {
                    out.setRGB(x, y, argb);
                    continue;
                }
                Color.RGBtoHSB((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, hsb);
                float sat = clamp(hsb[1] * satMul);
                float val = clamp(hsb[2] * valMul * band);
                int rgb = Color.HSBtoRGB(hue, sat, val);
                if (random.nextInt(48) == 0) rgb = speckRgb;
                out.setRGB(x, y, (alpha << 24) | (rgb & 0xFFFFFF));
            }
        }
        return out;
    }

    /** Fill the transparent background with a colour so a 16x16 item reads as a cube face. */
    private static BufferedImage onBackground(BufferedImage icon, Color background) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = out.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.setColor(background);
        graphics.fillRect(0, 0, 16, 16);
        graphics.drawImage(icon, 0, 0, 16, 16, null);
        graphics.dispose();
        return out;
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static void write(Path dir, String name, BufferedImage image) throws Exception {
        Path file = dir.resolve(name + ".png");
        Files.createDirectories(dir);
        ImageIO.write(image, "png", file.toFile());
        System.out.println("  " + file);
    }
}
