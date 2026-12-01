package com.starfantasy.pigworld;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** Server gameplay settings stored under the shared pig_world config directory. */
public final class PigWorldConfig {
    public static final ForgeConfigSpec STRUCTURE_SPEC, VILLAGE_SPEC;
    public static final ForgeConfigSpec.BooleanValue VILLAGE_ENABLED, SPAWN_RESIDENTS, REQUIRE_BEDS;
    public static final ForgeConfigSpec.BooleanValue FARMER_IGNORE_MOB_GRIEFING;
    public static final ForgeConfigSpec.BooleanValue ZHUGELIANG_NATURAL_ONLY, ALCHEMIST_NATURAL_ONLY;
    public static final ForgeConfigSpec.IntValue ALCHEMIST_MAX_GOLD;
    public static final String GARDEN = "berry_garden";
    public static final String OCEAN = "far_dream_ocean";
    public static final String OCEAN_SURFACE = "far_dream_ocean_surface";
    public static final String SCENERY = "garden_scenery";
    public static final ForgeConfigSpec.BooleanValue SCENERY_ENABLED;
    public static final ForgeConfigSpec.IntValue SCENERY_SPACING, SCENERY_SEPARATION;
    public static final Map<String, ForgeConfigSpec.ConfigValue<Integer>> SPACING, SEPARATION;
    public static final ForgeConfigSpec.DoubleValue NITWIT_CHANCE, EXPERIENCE_MULTIPLIER, FLYING_PIG_MOVEMENT_SPEED;
    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> ZHUGELIANG_BLACKLIST;
    public static final Map<String, ForgeConfigSpec.IntValue> RESIDENT_COUNTS;
    public static final Map<String, StructureOptions> STRUCTURES;
    public record StructureOptions(ForgeConfigSpec.BooleanValue enabled,ForgeConfigSpec.IntValue weight){}

    static {
        var structure = new ForgeConfigSpec.Builder();
        structure.comment("结构生成间距，单位为区块").push("spacing");
        SPACING = Map.of(OCEAN, structure.comment("远梦汪洋").worldRestart().define(OCEAN, 12),
                OCEAN_SURFACE, structure.comment("远梦汪洋海面").worldRestart().define(OCEAN_SURFACE, 36),
                GARDEN, structure.comment("梦幻花园").worldRestart().define(GARDEN, 24));
        structure.pop();
        structure.comment("每个结构的最小间隔，单位为区块").push("separation");
        SEPARATION = Map.of(OCEAN, structure.comment("远梦汪洋").worldRestart().define(OCEAN, 8),
                OCEAN_SURFACE, structure.comment("远梦汪洋海面").worldRestart().define(OCEAN_SURFACE, 24),
                GARDEN, structure.comment("梦幻花园").worldRestart().define(GARDEN, 16));
        structure.pop();
        var structures=new LinkedHashMap<String,StructureOptions>();
        structure.push("structures");
        record DefaultStructure(String id, String title, int weight) {}
        for (var entry : java.util.List.of(
                new DefaultStructure("pig_village", "猪咪村庄", 16),
                new DefaultStructure("fisherman_cottage", "渔夫小屋", 8),
                new DefaultStructure("farmer_cottage", "农夫小屋", 8),
                new DefaultStructure("cloud_vine_carrot_house", "胡萝卜小屋", 2),
                new DefaultStructure("strategist_cottage", "军师小屋", 6),
                new DefaultStructure("alchemist_cottage", "炼金小屋", 6),
                new DefaultStructure("heart_pond", "爱心许愿池", 3),
                new DefaultStructure("giant_pig_statue", "巨大猪雕像", 1),
                new DefaultStructure("giant_cherry", "巨型樱花树", 2),
                new DefaultStructure("wishing_well", "星铃许愿井", 3),
                new DefaultStructure("drift_bottle", "漂流瓶", 3),
                new DefaultStructure("diving_bell_ruins", "潜水钟遗迹", 2),
                new DefaultStructure("moon_jelly_garden", "海月水母庭", 2),
                new DefaultStructure("sleeping_giant_clam", "沉眠巨蚌", 2),
                new DefaultStructure("ocean_shelter", "海洋庇护所", 1),
                new DefaultStructure("great_pig_ship", "伟大猪咪号", 1),
                new DefaultStructure("pig_ship", "猪咪号", 2),
                new DefaultStructure("pig_skiff", "猪咪小艇", 3))) {
            structure.comment(entry.title()).push(entry.id());
            var enabled=structure.comment("是否生成").worldRestart().define("enabled",true);
            var weight=structure.comment("生成权重").worldRestart().defineInRange("weight",entry.weight(),1,10000);
            structures.put(entry.id(),new StructureOptions(enabled,weight));
            structure.pop();
        }
        structure.comment("花园小景").push(SCENERY);
        SCENERY_ENABLED = structure.comment("是否生成").worldRestart().define("enabled", true);
        SCENERY_SPACING = structure.comment("生成间距，单位为区块").worldRestart().defineInRange("spacing", 6, 1, 4096);
        SCENERY_SEPARATION = structure.comment("最小间隔，单位为区块").worldRestart().defineInRange("separation", 4, 0, 4095);
        structure.pop();
        structure.pop();
        STRUCTURES=java.util.Collections.unmodifiableMap(structures);
        VILLAGE_ENABLED=STRUCTURES.get("pig_village").enabled();
        STRUCTURE_SPEC=structure.build();

        var village = new ForgeConfigSpec.Builder();
        FLYING_PIG_MOVEMENT_SPEED = village.comment("飞猪的基础移动速度").defineInRange("flying_pig_movement_speed", 0.25, 0.0, 1024.0);
        village.push("spawn");
        SPAWN_RESIDENTS = village.comment("群友是否随建筑生成").worldRestart().define("enabled", true);
        NITWIT_CHANCE = village.comment("建筑生成群友时，啥子猪的概率").defineInRange("nitwit_chance", 1.0 / 12.0, 0.0, 1.0);
        village.push("counts");
        var counts = new LinkedHashMap<String, ForgeConfigSpec.IntValue>();
        for (String name : new String[]{"a", "b", "c", "d", "e", "f"}) {
            counts.put("houses/cottage_" + name, village.comment("住宅 " + name.toUpperCase(java.util.Locale.ROOT) + " 的群友数量")
                    .worldRestart().defineInRange("cottage_" + name, name.equals("e") ? 2 : 1, 0, 64));
        }
        counts.put("houses/storehouse", village.comment("仓库的群友数量").worldRestart().defineInRange("storehouse", 0, 0, 64));
        counts.put("plots/carrot_farm", village.comment("萝卜田的群友数量").worldRestart().defineInRange("carrot_farm", 0, 0, 64));
        counts.put("plots/cherry_garden", village.comment("樱花庭院的群友数量").worldRestart().defineInRange("cherry_garden", 0, 0, 64));
        counts.put("town_centers/carrot_fountain", village.comment("胡萝卜喷泉的群友数量").worldRestart().defineInRange("carrot_fountain", 0, 0, 64));
        RESIDENT_COUNTS = java.util.Collections.unmodifiableMap(counts);
        village.pop(2);
        village.push("breeding");
        REQUIRE_BEDS = village.comment("繁殖群友时是否检查空床位。").define("require_beds", true);
        village.pop();
        village.push("career");
        EXPERIENCE_MULTIPLIER = village.comment("群友经验获取倍率。").defineInRange("experience_multiplier", 1.0, 0.0, Double.MAX_VALUE);
        village.pop();
        village.push("farmer");
        FARMER_IGNORE_MOB_GRIEFING = village.comment("收菜时无视生物破坏规则").define("ignore_mob_griefing", true);
        village.pop();
        village.push("zhugeliang");
        ZHUGELIANG_NATURAL_ONLY = village.comment("只允许自然生成").define("natural_spawn_only", true);
        ZHUGELIANG_BLACKLIST = village.comment("黑名单附魔").defineListAllowEmpty("blacklisted_enchantments",java.util.List.of("minecraft:binding_curse","minecraft:vanishing_curse"),v->v instanceof String s&&net.minecraft.resources.ResourceLocation.tryParse(s)!=null);
        village.pop();
        village.push("alchemist");
        ALCHEMIST_NATURAL_ONLY=village.comment("只允许自然生成").define("natural_spawn_only",true);
        ALCHEMIST_MAX_GOLD=village.comment("炼金产出最大粗金数量(计算时还会乘以职业等级)").defineInRange("max_raw_gold",20,1,10000);
        village.pop();
        VILLAGE_SPEC = village.build();
    }

    public static void register() {
        var context = ModLoadingContext.get();
        String file = "starfantasy_pigworld/pig_world/structure.toml";
        context.registerConfig(ModConfig.Type.COMMON, STRUCTURE_SPEC, file);
        context.registerConfig(ModConfig.Type.COMMON, VILLAGE_SPEC, "starfantasy_pigworld/pig_world/pig_village.toml");
    }

    public static int spacing(String biome) {
        return Mth.clamp(SPACING.get(biome).get(), minimumSeparation(biome) + 1, 4096);
    }

    public static int separation(String biome) {
        return Mth.clamp(SEPARATION.get(biome).get(), minimumSeparation(biome), spacing(biome) - 1);
    }

    private static int minimumSeparation(String group) {
        return OCEAN.equals(group) ? 0 : SharedStructurePlacement.MIN_SEPARATION;
    }

    private PigWorldConfig() { }
}
