package joshxviii.plantz.api

import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

interface SolarDisplaySource {
    val solarDisplay: SolarDisplayState
}

class SolarDisplayState {
    var cost: Int = 0
        private set
    var enough: Boolean = false
        private set

    fun update(cost: Int, enough: Boolean): Boolean {
        if (this.cost == cost && this.enough == enough) return false
        this.cost = cost
        this.enough = enough
        return true
    }

    fun save(output: ValueOutput) {
        output.putInt("plantz:DisplayCost", cost)
        output.putBoolean("plantz:DisplayEnough", enough)
    }

    fun load(input: ValueInput) {
        cost = input.getIntOr("plantz:DisplayCost", 0)
        enough = input.getBooleanOr("plantz:DisplayEnough", false)
    }
}
