package joshxviii.plantz.api

import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput

interface SolarDisplaySource {
    val solarDisplay: SolarDisplayState
}

class SolarDisplayState {
    var connected: Boolean = false
        private set
    var total: Int = 0
        private set
    var cost: Int? = null
        private set

    val enough: Boolean get() = connected && cost?.let { total >= it } == true

    fun update(connected: Boolean, total: Int, cost: Int?): Boolean {
        if (this.connected == connected && this.total == total && this.cost == cost) return false
        this.connected = connected
        this.total = total
        this.cost = cost
        return true
    }

    fun save(output: ValueOutput) {
        output.putBoolean("plantz:Connected", connected)
        output.putInt("plantz:Total", total)
        output.putInt("plantz:Cost", cost ?: -1)
    }

    fun load(input: ValueInput) {
        connected = input.getBooleanOr("plantz:Connected", false)
        total = input.getIntOr("plantz:Total", 0)
        cost = input.getIntOr("plantz:Cost", -1).takeIf { it >= 0 }
    }
}
