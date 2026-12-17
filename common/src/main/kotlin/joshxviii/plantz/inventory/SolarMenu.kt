package joshxviii.plantz.inventory

interface SolarMenu {
    val requiredSun: Int
    val availableSun: Int
    val hasEnoughSun: Boolean get() = availableSun >= requiredSun
}
