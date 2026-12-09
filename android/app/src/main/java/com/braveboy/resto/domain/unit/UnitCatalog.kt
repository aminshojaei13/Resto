package com.braveboy.resto.domain.unit

enum class UnitFamily {
    WEIGHT,
    VOLUME,
    LENGTH,
    COUNT
}

data class UnitSpec(
    val name: String,
    val family: UnitFamily,
    /** نسبت به واحد مرجع خانواده (وزن: گرم، حجم: میلی‌لیتر، طول: متر، شمارش: ۱). */
    val ratioToAnchor: Double,
    val defaultStep: Double = 1.0,
    val allowDecimal: Boolean = true,
    val quickPresets: List<Double> = listOf(0.5, 1.0, 2.0, 5.0)
)

/**
 * کاتالوگ استاندارد واحدهای سنجش و ضرایب تبدیل طبیعی بین هم‌خانواده‌ها.
 *
 * برای مثال:
 * - زعفران: پایه «گرم»، واحدهای پیشنهادی: سوت (0.001 گرم)، مثقال (4.608 گرم)، کیلوگرم (1000 گرم)
 * - کالاهای عمده: پایه «کیلوگرم» یا «گرم»، تا «تن» (1000 کیلوگرم = 1,000,000 گرم)
 */
object UnitCatalog {

    val specs: List<UnitSpec> = listOf(
        // شمارش و بسته‌بندی
        UnitSpec(
            name = "عدد",
            family = UnitFamily.COUNT,
            ratioToAnchor = 1.0,
            defaultStep = 1.0,
            allowDecimal = false,
            quickPresets = listOf(1.0, 2.0, 5.0, 10.0, 20.0)
        ),
        UnitSpec(
            name = "بسته",
            family = UnitFamily.COUNT,
            ratioToAnchor = 1.0,
            defaultStep = 1.0,
            allowDecimal = false,
            quickPresets = listOf(1.0, 2.0, 5.0, 10.0)
        ),
        UnitSpec(
            name = "کارتُن",
            family = UnitFamily.COUNT,
            ratioToAnchor = 1.0,
            defaultStep = 1.0,
            allowDecimal = false,
            quickPresets = listOf(1.0, 2.0, 5.0, 10.0)
        ),
        UnitSpec(
            name = "جفت",
            family = UnitFamily.COUNT,
            ratioToAnchor = 1.0,
            defaultStep = 1.0,
            allowDecimal = false,
            quickPresets = listOf(1.0, 2.0, 5.0, 10.0)
        ),
        UnitSpec(
            name = "دست",
            family = UnitFamily.COUNT,
            ratioToAnchor = 1.0,
            defaultStep = 1.0,
            allowDecimal = false,
            quickPresets = listOf(1.0, 2.0, 5.0)
        ),
        UnitSpec(
            name = "سرویس",
            family = UnitFamily.COUNT,
            ratioToAnchor = 1.0,
            defaultStep = 1.0,
            allowDecimal = false,
            quickPresets = listOf(1.0, 2.0, 5.0)
        ),

        // وزن (مرجع = گرم)
        UnitSpec(
            name = "سوت",
            family = UnitFamily.WEIGHT,
            ratioToAnchor = 0.001,
            defaultStep = 1.0,
            allowDecimal = true,
            quickPresets = listOf(1.0, 5.0, 10.0, 50.0, 100.0)
        ),
        UnitSpec(
            name = "گرم",
            family = UnitFamily.WEIGHT,
            ratioToAnchor = 1.0,
            defaultStep = 1.0,
            allowDecimal = true,
            quickPresets = listOf(1.0, 5.0, 10.0, 50.0, 100.0, 250.0, 500.0)
        ),
        UnitSpec(
            name = "مثقال",
            family = UnitFamily.WEIGHT,
            ratioToAnchor = 4.608,
            defaultStep = 0.5,
            allowDecimal = true,
            quickPresets = listOf(0.25, 0.5, 1.0, 2.0, 5.0, 10.0)
        ),
        UnitSpec(
            name = "کیلوگرم",
            family = UnitFamily.WEIGHT,
            ratioToAnchor = 1_000.0,
            defaultStep = 0.5,
            allowDecimal = true,
            quickPresets = listOf(0.25, 0.5, 1.0, 2.0, 5.0, 10.0)
        ),
        UnitSpec(
            name = "تن",
            family = UnitFamily.WEIGHT,
            ratioToAnchor = 1_000_000.0,
            defaultStep = 0.5,
            allowDecimal = true,
            quickPresets = listOf(0.5, 1.0, 2.0, 5.0, 10.0)
        ),

        // حجم (مرجع = میلی‌لیتر)
        UnitSpec(
            name = "میلی‌لیتر",
            family = UnitFamily.VOLUME,
            ratioToAnchor = 1.0,
            defaultStep = 50.0,
            allowDecimal = true,
            quickPresets = listOf(50.0, 100.0, 250.0, 500.0)
        ),
        UnitSpec(
            name = "لیتر",
            family = UnitFamily.VOLUME,
            ratioToAnchor = 1_000.0,
            defaultStep = 0.5,
            allowDecimal = true,
            quickPresets = listOf(0.25, 0.5, 1.0, 2.0, 5.0, 20.0)
        ),

        // طول (مرجع = متر)
        UnitSpec(
            name = "سانتی‌متر",
            family = UnitFamily.LENGTH,
            ratioToAnchor = 0.01,
            defaultStep = 10.0,
            allowDecimal = true,
            quickPresets = listOf(10.0, 25.0, 50.0, 100.0)
        ),
        UnitSpec(
            name = "متر",
            family = UnitFamily.LENGTH,
            ratioToAnchor = 1.0,
            defaultStep = 0.5,
            allowDecimal = true,
            quickPresets = listOf(0.5, 1.0, 2.0, 5.0, 10.0)
        )
    )

    private val byName: Map<String, UnitSpec> = specs.associateBy { normalizeName(it.name) }

    val defaultUnitNames: List<String> = specs.map { it.name }

    fun normalizeName(raw: String?): String = when (val t = raw?.trim()?.lowercase().orEmpty()) {
        "", "pcs", "pc", "piece", "unit", "units", "عددی" -> "عدد"
        "kg", "kgs", "kilogram", "کیلو", "کیلوگرمی" -> "کیلوگرم"
        "g", "gr", "gram", "گرمی" -> "گرم"
        "mg", "sot", "سوت" -> "سوت"
        "mesghal", "mithqal", "مثقالی" -> "مثقال"
        "ton", "tons", "tonne", "تُن" -> "تن"
        "l", "ltr", "liter", "لیتری" -> "لیتر"
        "ml", "milliliter", "میلی لیتر", "سی‌سی", "cc" -> "میلی‌لیتر"
        "m", "mtr", "meter", "متری" -> "متر"
        "cm", "سانتی متر" -> "سانتی‌متر"
        "pack", "پک", "بسته‌ای" -> "بسته"
        "box", "carton", "کارتن", "جعبه" -> "کارتُن"
        "pair" -> "جفت"
        "set" -> "دست"
        "serving", "order" -> "سرویس"
        else -> raw?.trim().orEmpty().ifBlank { "عدد" }
    }

    fun specOf(unitName: String?): UnitSpec? = byName[normalizeName(unitName)]

    /**
     * ضریب تبدیل خودکار دو واحد هم‌خانواده (مثلاً مثقال → گرم = 4.608، کیلوگرم → گرم = 1000).
     * اگر دو واحد در یک خانواده قابل تبدیل نباشند (مثل بسته و عدد) null برمی‌گرداند.
     */
    fun conversionBetween(fromUnit: String, toBaseUnit: String): Double? {
        val fromNorm = normalizeName(fromUnit)
        val toNorm = normalizeName(toBaseUnit)
        if (fromNorm == toNorm) return 1.0

        val fromSpec = byName[fromNorm] ?: return null
        val toSpec = byName[toNorm] ?: return null
        if (fromSpec.family == UnitFamily.COUNT || fromSpec.family != toSpec.family) return null

        return fromSpec.ratioToAnchor / toSpec.ratioToAnchor
    }

    /** پیشنهاد واحدهای هم‌خانواده + بسته‌بندی برای افزودن واحد دوم روی یک کالا. */
    fun suggestedTradeUnitsFor(baseUnit: String): List<String> {
        val normBase = normalizeName(baseUnit)
        val baseSpec = byName[normBase]
        val familyUnits = if (baseSpec != null && baseSpec.family != UnitFamily.COUNT) {
            specs.filter { it.family == baseSpec.family && it.name != normBase }.map { it.name }
        } else {
            emptyList()
        }
        val packaging = listOf("بسته", "کارتُن", "جعبه").filter { it != normBase }
        return (familyUnits + packaging).distinct()
    }

    fun defaultStepFor(unitName: String?): Double =
        specOf(unitName)?.defaultStep ?: 1.0

    fun supportsDecimal(unitName: String?): Boolean {
        val spec = specOf(unitName) ?: return true
        return spec.allowDecimal
    }

    fun quickPresetsFor(unitName: String?): List<Double> =
        specOf(unitName)?.quickPresets ?: listOf(0.5, 1.0, 2.0, 5.0, 10.0)
}
