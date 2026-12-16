package joshxviii.plantz.client

import joshxviii.plantz.PazMenus
import joshxviii.plantz.client.gui.LetterScreen
import joshxviii.plantz.client.gui.almanac.AlmanacMainScreen
import joshxviii.plantz.client.gui.MailCollectionBoxScreen
import joshxviii.plantz.client.gui.MailboxScreen
import joshxviii.plantz.client.gui.PlantCondenserScreen
import joshxviii.plantz.client.gui.TimeMachineScreen
import joshxviii.plantz.client.gui.ZombieRaidOverlay
import joshxviii.plantz.pazResource
import joshxviii.plantz.platform.PazClientPlatform

object PazScreens {

    fun registerAll() {
        PazClientPlatform.registerMenuScreen(PazMenus.LETTER_MENU, ::LetterScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.ALMANAC_MENU, ::AlmanacMainScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.MAILBOX_MENU, ::MailboxScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.MAIL_COLLECTION_BOX_MENU, ::MailCollectionBoxScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.TIME_MACHINE_MENU, ::TimeMachineScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.PLANT_CONDENSER_MENU, ::PlantCondenserScreen)

        PazClientPlatform.registerHudElementAfterBossBar(
            pazResource("zombie_raid"),
            ZombieRaidOverlay::extractRenderState
        )
    }

}