package com.example.ui.components

import com.example.R
import com.example.model.StatDelta
import kotlin.math.abs
import kotlin.math.roundToInt

fun formatSignedPct(v: Double): String {
    val pct = v * 100.0
    val formatted = if (abs(pct - pct.roundToInt()) < 0.05) {
        pct.roundToInt().toString()
    } else {
        String.format("%.1f", pct)
    }
    return if (pct >= 0.0) "+$formatted%" else "$formatted%"
}

fun formatStatDelta(d: StatDelta, scale: Double = 1.0): String {
    val parts = mutableListOf<String>()
    if (d.dmgMult != 0.0) parts += "${formatSignedPct(d.dmgMult * scale)} dmg"
    if (d.rateMult != 0.0) parts += "${formatSignedPct(d.rateMult * scale)} rate"
    if (d.hpMult != 0.0) parts += "${formatSignedPct(d.hpMult * scale)} HP"
    if (d.heatMult != 0.0) parts += "${formatSignedPct(d.heatMult * scale)} heat"
    if (d.moveMult != 0.0) parts += "${formatSignedPct(d.moveMult * scale)} speed"
    if (d.xpMult != 0.0) parts += "${formatSignedPct(d.xpMult * scale)} XP"
    if (d.luckMult != 0.0) parts += "${formatSignedPct(d.luckMult * scale)} luck"
    if (d.crit != 0.0) parts += "${formatSignedPct(d.crit * scale)} crit"
    if (d.armor != 0.0) parts += "+${(d.armor * scale).roundToInt()} armor"
    if (d.evasion != 0.0) parts += "+${(d.evasion * scale).roundToInt()} evasion"
    if (d.ward != 0.0) parts += "+${(d.ward * scale).roundToInt()} ward"
    if (d.dodge != 0.0) parts += "${formatSignedPct(d.dodge * scale)} dodge"
    if (d.allElemMult != 0.0) parts += "${formatSignedPct(d.allElemMult * scale)} all elem"
    for ((elem, valMult) in d.elemMult) {
        if (valMult != 0.0) parts += "${formatSignedPct(valMult * scale)} $elem"
    }
    return parts.joinToString(" · ").ifEmpty { "Passive modifier" }
}

fun weaponIconRes(arch: String): Int = when (arch) {
    "rifle" -> R.drawable.ic_weapon_rifle
    "shotgun" -> R.drawable.ic_weapon_shotgun
    "beam" -> R.drawable.ic_weapon_beam
    "arc" -> R.drawable.ic_weapon_arc
    "plasma" -> R.drawable.ic_weapon_plasma
    else -> R.drawable.ic_core_overclock
}

fun gemIconRes(gemId: String): Int = when (gemId) {
    "fireball" -> R.drawable.ic_gem_fireball
    "frostbolt" -> R.drawable.ic_gem_frostbolt
    "shock" -> R.drawable.ic_gem_shock
    "void" -> R.drawable.ic_gem_void
    "true" -> R.drawable.ic_gem_true
    "phys" -> R.drawable.ic_gem_phys
    else -> R.drawable.ic_core_overclock
}
