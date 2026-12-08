package joshxviii.plantz

import joshxviii.plantz.gui.LetterScreen
import joshxviii.plantz.gui.almanac.AlmanacMainScreen
import joshxviii.plantz.gui.MailCollectionBoxScreen
import joshxviii.plantz.gui.MailboxScreen
import joshxviii.plantz.gui.TimeMachineScreen
import joshxviii.plantz.gui.ZombieRaidOverlay
import joshxviii.plantz.platform.PazClientPlatform

object PazScreens {

    fun registerAll() {
        PazClientPlatform.registerMenuScreen(PazMenus.LETTER_MENU, ::LetterScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.ALMANAC_MENU, ::AlmanacMainScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.MAILBOX_MENU, ::MailboxScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.MAIL_COLLECTION_BOX_MENU, ::MailCollectionBoxScreen)
        PazClientPlatform.registerMenuScreen(PazMenus.TIME_MACHINE_MENU, ::TimeMachineScreen)

        PazClientPlatform.registerHudElementAfterBossBar(
            pazResource("zombie_raid"),
            ZombieRaidOverlay::extractRenderState
        )
    }

}