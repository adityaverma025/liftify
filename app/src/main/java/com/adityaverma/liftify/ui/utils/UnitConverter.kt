package com.adityaverma.liftify.ui.utils

import kotlin.math.roundToInt

object UnitConverter {
    fun kgToLb(kg: Double): Double = kg * 2.20462
    fun lbToKg(lb: Double): Double = lb / 2.20462
    
    fun cmToFtIn(cm: Double): Pair<Int, Int> {
        val totalInches = (cm / 2.54).roundToInt()
        val ft = totalInches / 12
        val inches = totalInches % 12
        return Pair(ft, inches)
    }
    
    fun ftInToCm(ft: Int, inches: Int): Double {
        val totalInches = ft * 12 + inches
        return totalInches * 2.54
    }

    fun formatWeight(weightKg: Double, isMetric: Boolean): String {
        return if (isMetric) {
            "${weightKg.roundTo(1)} kg"
        } else {
            "${kgToLb(weightKg).roundTo(1)} lb"
        }
    }

    fun formatHeight(heightCm: Double, isMetric: Boolean): String {
        return if (isMetric) {
            "${heightCm.roundToInt()} cm"
        } else {
            val (ft, inches) = cmToFtIn(heightCm)
            "$ft' $inches\""
        }
    }

    private fun Double.roundTo(decimals: Int): Double {
        var multiplier = 1.0
        repeat(decimals) { multiplier *= 10 }
        return (this * multiplier).roundToInt() / multiplier
    }
}
