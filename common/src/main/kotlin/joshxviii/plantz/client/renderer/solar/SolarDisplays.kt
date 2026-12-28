package joshxviii.plantz.client.renderer.solar

object SolarDisplays {
    val TIME_MACHINE = solarDisplay {
        face(DisplaySide.FRONT, x = 5f, y = 10f, z = -1f, width = 8f, height = 4f)
    }

    val SOLAR_MONITOR = solarDisplay(hiddenBelow = 0) {
        face(DisplaySide.FRONT, x = 2.5f, y = 1f, z = -4f, width = 11f, height = 5f)
    }

    val PLANT_CONDENSER = solarDisplay {
        face(DisplaySide.FRONT, x = 8.5f, y = 8f, z = -1f, width = 6f, height = 3f)
    }
}
