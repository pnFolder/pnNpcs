package dev.inventorytype.pnNpcs.model

/** Цвет контура свечения: цвет команды, в которую клиент помещает NPC. Ключ совпадает с именем цвета в Adventure. */
enum class GlowColor(val icon: String) {
    BLACK("BLACK_DYE"), DARK_BLUE("BLUE_DYE"), DARK_GREEN("GREEN_DYE"), DARK_AQUA("CYAN_DYE"),
    DARK_RED("RED_DYE"), DARK_PURPLE("PURPLE_DYE"), GOLD("ORANGE_DYE"), GRAY("LIGHT_GRAY_DYE"),
    DARK_GRAY("GRAY_DYE"), BLUE("LAPIS_LAZULI"), GREEN("LIME_DYE"), AQUA("LIGHT_BLUE_DYE"),
    RED("REDSTONE"), LIGHT_PURPLE("MAGENTA_DYE"), YELLOW("YELLOW_DYE"), WHITE("BONE_MEAL");

    val key: String get() = name.lowercase()

    fun next(step: Int): GlowColor = values()[(ordinal + step + values().size) % values().size]

    companion object {
        fun byName(name: String): GlowColor? = values().firstOrNull { it.name.equals(name.replace('-', '_'), ignoreCase = true) }
    }
}

/** Поза тела. Работает у игроков и большинства мобов. Приседание отдельно, флагом. */
enum class NpcPose(val icon: String) {
    STANDING("LEATHER_BOOTS"), SWIMMING("WATER_BUCKET"), SLEEPING("WHITE_BED"), FALL_FLYING("ELYTRA"), SPIN_ATTACK("TRIDENT");

    fun next(step: Int): NpcPose = values()[(ordinal + step + values().size) % values().size]

    companion object {
        fun byName(name: String): NpcPose? = values().firstOrNull { it.name.equals(name.replace('-', '_'), ignoreCase = true) }
    }
}

/** Части тела стойки для брони: только у неё можно поворачивать голову, руки и ноги. */
enum class Limb(val icon: String) {
    HEAD("PLAYER_HEAD"), BODY("LEATHER_CHESTPLATE"), LEFT_ARM("STICK"), RIGHT_ARM("BONE"), LEFT_LEG("LEATHER_LEGGINGS"), RIGHT_LEG("LEATHER_BOOTS");

    companion object {
        fun byName(name: String): Limb? = values().firstOrNull { it.name.equals(name.replace('-', '_'), ignoreCase = true) }
    }
}

/** Поворот части тела в градусах по трём осям. */
data class Angle(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    fun plus(dx: Float, dy: Float, dz: Float) = Angle(wrap(x + dx), wrap(y + dy), wrap(z + dz))

    private fun wrap(value: Float): Float = ((value % 360f) + 360f) % 360f
}

/** Готовые позы для стойки. */
enum class PosePreset(val limbs: Map<Limb, Angle>, val arms: Boolean) {
    RESET(emptyMap(), false),
    WAVE(mapOf(Limb.RIGHT_ARM to Angle(-150f, 0f, 20f), Limb.LEFT_ARM to Angle(10f, 0f, -10f)), true),
    ZOMBIE(mapOf(Limb.RIGHT_ARM to Angle(-90f, 0f, 0f), Limb.LEFT_ARM to Angle(-90f, 0f, 0f)), true),
    SIT(mapOf(Limb.RIGHT_LEG to Angle(-90f, 15f, 0f), Limb.LEFT_LEG to Angle(-90f, -15f, 0f), Limb.RIGHT_ARM to Angle(-30f, 0f, 0f), Limb.LEFT_ARM to Angle(-30f, 0f, 0f)), true),
    DANCE(mapOf(Limb.HEAD to Angle(0f, 0f, 20f), Limb.RIGHT_ARM to Angle(-140f, 0f, 40f), Limb.LEFT_ARM to Angle(-40f, 0f, -40f), Limb.RIGHT_LEG to Angle(-30f, 0f, 0f), Limb.LEFT_LEG to Angle(20f, 0f, 0f)), true),
    TORN_OFF(mapOf(Limb.RIGHT_ARM to Angle(120f, 60f, 90f), Limb.LEFT_ARM to Angle(120f, -60f, -90f), Limb.RIGHT_LEG to Angle(80f, 0f, 40f), Limb.LEFT_LEG to Angle(80f, 0f, -40f), Limb.HEAD to Angle(0f, 0f, 45f)), true);

    companion object {
        fun byName(name: String): PosePreset? = values().firstOrNull { it.name.equals(name.replace('-', '_'), ignoreCase = true) }
    }
}

/** Внешний вид сверх флагов: цвет свечения, поза и повороты частей тела стойки. */
data class NpcStyle(
    val glow: GlowColor? = null,
    val pose: NpcPose = NpcPose.STANDING,
    val limbs: Map<Limb, Angle> = emptyMap(),
)
