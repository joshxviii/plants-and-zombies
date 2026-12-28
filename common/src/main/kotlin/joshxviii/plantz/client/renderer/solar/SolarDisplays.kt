package joshxviii.plantz.client.renderer.solar

object SolarDisplays {
    val TIME_MACHINE = solarDisplay {
        face(DisplaySide.FRONT, x = 5f, y = 10f, z = -1f, width = 8f, height = 4f)
    }

    val PLANT_CONDENSER = solarDisplay {
        face(DisplaySide.FRONT, x = 8f, y = 8f, z = -1f, width = 6f, height = 3f)
    }
}
