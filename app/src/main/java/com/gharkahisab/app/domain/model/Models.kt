package com.gharkahisab.app.domain.model

enum class ServiceEngine(val label: String) {
    QUANTITY("Quantity"),
    MONTHLY("Monthly"),
    ON_DEMAND("On-Demand")
}

enum class BillingCycleType(val label: String) {
    ON_PAYMENT("On Payment"),
    MONTH_END("Month End"),
    CUSTOM_DAY("Custom Date")
}

enum class DeductionBasis(val label: String) {
    CALENDAR_DAYS("Calendar Days"),
    FIXED_30("Fixed 30")
}

enum class LogStatus {
    DELIVERED,
    MISSED,
    HOLIDAY,
    SKIPPED
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK("Bank"),
    OTHERS("Others")
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class DeviceTier { FLAGSHIP, STANDARD_LOW }

data class ServiceTemplate(
    val key: String,
    val nameEn: String,
    val nameHi: String,
    val subtitle: String,
    val engine: ServiceEngine,
    val defaultQty: Double,
    val unitLabel: String,
    val freeLeaves: Int = 0,
    val alternateDays: Boolean = false
)

/**
 * Per-service smart unit & quantity preset rules so:
 * - Milk ONLY offers L and mL (tap pills — zero keyboard!)
 * - Newspaper ONLY offers whole copies (never liters!)
 * - Water Can ONLY offers whole cans/jars/bottles
 * - Monthly services hide quantity completely
 */
data class ServiceUnitRule(
    val iconKey: String,
    val baseUnit: String,
    val unitOptions: List<String>,
    val isLiquidLiterMl: Boolean = false,
    val defaultQty: Double = 1.0,
    val qtyPresets: List<Double> = listOf(1.0, 2.0, 3.0, 4.0),
    val qtyStep: Double = 1.0,
    val minQty: Double = 1.0,
    val allowHalfStep: Boolean = false,
    val showQuantity: Boolean = true
) {
    fun rateLabel(selectedUnit: String): String = when {
        !showQuantity || selectedUnit == "mo" -> "Monthly Salary (₹)"
        isLiquidLiterMl -> "Price per 1 L (₹)"
        else -> "Price per $selectedUnit (₹)"
    }
}

object ServiceUnitRules {
    val allIconKeys = listOf("milk", "maid", "water", "news", "tiffin", "iron", "driver", "custom")

    fun forIconKey(iconKey: String, engine: ServiceEngine = ServiceEngine.QUANTITY): ServiceUnitRule {
        if (engine == ServiceEngine.MONTHLY) {
            return ServiceUnitRule(
                iconKey = iconKey,
                baseUnit = "mo",
                unitOptions = listOf("mo"),
                showQuantity = false
            )
        }
        return when (iconKey.lowercase()) {
            "milk" -> ServiceUnitRule(
                iconKey = "milk",
                baseUnit = "L",
                unitOptions = listOf("L", "mL"),
                isLiquidLiterMl = true,
                defaultQty = 1.0,
                qtyPresets = listOf(0.5, 1.0, 1.5, 2.0),
                qtyStep = 0.5,
                minQty = 0.25,
                allowHalfStep = true
            )
            "water" -> ServiceUnitRule(
                iconKey = "water",
                baseUnit = "can",
                unitOptions = listOf("can", "jar", "bottle"),
                defaultQty = 1.0,
                qtyPresets = listOf(1.0, 2.0, 3.0, 4.0),
                qtyStep = 1.0,
                minQty = 1.0
            )
            "news" -> ServiceUnitRule(
                iconKey = "news",
                baseUnit = "copy",
                unitOptions = listOf("copy"),
                defaultQty = 1.0,
                qtyPresets = listOf(1.0, 2.0, 3.0, 4.0),
                qtyStep = 1.0,
                minQty = 1.0
            )
            "tiffin" -> ServiceUnitRule(
                iconKey = "tiffin",
                baseUnit = "plate",
                unitOptions = listOf("plate", "tiffin", "meal"),
                defaultQty = 1.0,
                qtyPresets = listOf(1.0, 2.0, 3.0, 4.0),
                qtyStep = 1.0,
                minQty = 1.0
            )
            "iron" -> ServiceUnitRule(
                iconKey = "iron",
                baseUnit = "pc",
                unitOptions = listOf("pc", "kg", "pair"),
                defaultQty = 1.0,
                qtyPresets = listOf(1.0, 2.0, 5.0, 10.0),
                qtyStep = 1.0,
                minQty = 1.0
            )
            "maid", "driver" -> ServiceUnitRule(
                iconKey = iconKey,
                baseUnit = "mo",
                unitOptions = listOf("mo"),
                showQuantity = false
            )
            else -> ServiceUnitRule(
                iconKey = "custom",
                baseUnit = "unit",
                unitOptions = listOf("unit", "pc", "kg", "L", "copy", "can", "hr", "day"),
                defaultQty = 1.0,
                qtyPresets = listOf(1.0, 2.0, 3.0, 5.0),
                qtyStep = 1.0,
                minQty = 0.5,
                allowHalfStep = true
            )
        }
    }

    fun presetsForUnit(rule: ServiceUnitRule, unit: String): List<Double> = when {
        rule.isLiquidLiterMl && unit == "mL" -> listOf(0.25, 0.5, 0.75, 1.0) // stored in Liters!
        rule.isLiquidLiterMl -> listOf(0.5, 1.0, 1.5, 2.0)
        unit == "kg" -> listOf(0.5, 1.0, 2.0, 5.0)
        unit == "pc" || unit == "pair" -> listOf(1.0, 2.0, 5.0, 10.0)
        else -> rule.qtyPresets
    }

    fun stepForUnit(rule: ServiceUnitRule, unit: String): Double = when {
        rule.isLiquidLiterMl && unit == "mL" -> 0.25 // 250 mL
        rule.isLiquidLiterMl -> 0.5
        unit == "kg" -> 0.5
        else -> 1.0
    }

    fun minForUnit(rule: ServiceUnitRule, unit: String): Double = when {
        rule.isLiquidLiterMl && unit == "mL" -> 0.25
        rule.isLiquidLiterMl -> 0.5
        unit == "kg" -> 0.5
        else -> 1.0
    }
}

object HouseholdTemplates {
    val all: List<ServiceTemplate> = listOf(
        ServiceTemplate("milk", "Milk", "दूध", "Daily Dairy", ServiceEngine.QUANTITY, 1.0, "L"),
        ServiceTemplate("maid", "Maid", "बाई", "House Help", ServiceEngine.MONTHLY, 1.0, "mo", freeLeaves = 2),
        ServiceTemplate("water", "Water Can", "पानी कैन", "Water Jar", ServiceEngine.QUANTITY, 1.0, "can"),
        ServiceTemplate("news", "Newspaper", "अख़बार", "Daily Paper", ServiceEngine.QUANTITY, 1.0, "copy"),
        ServiceTemplate("tiffin", "Tiffin", "टिफ़िन", "Home Meal", ServiceEngine.QUANTITY, 1.0, "plate"),
        ServiceTemplate("iron", "Laundry", "धोबी / इस्त्री", "On-Demand", ServiceEngine.ON_DEMAND, 1.0, "pc"),
        ServiceTemplate("driver", "Driver", "ड्राइवर", "Monthly Salary", ServiceEngine.MONTHLY, 1.0, "mo", freeLeaves = 2)
    )

    fun byKey(key: String): ServiceTemplate? = all.firstOrNull { it.key.equals(key, ignoreCase = true) }
}

data class RateSplitLine(
    val fromDate: String,
    val toDate: String,
    val qtyOrDays: Double,
    val rate: Double,
    val amount: Double
)

data class CycleCalculation(
    val serviceId: String,
    val startDate: String,
    val endDate: String,
    val subtotal: Double,
    val carryForwardIn: Double,
    val totalDue: Double,
    val deliveredCount: Int,
    val missedCount: Int,
    val holidayCount: Int,
    val totalQty: Double,
    val extraLeavesDeducted: Int,
    val rateSplits: List<RateSplitLine>
)
