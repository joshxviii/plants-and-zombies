package joshxviii.plantz.client.gui.almanac

import joshxviii.plantz.info.AlmanacInfo
import joshxviii.plantz.info.InfoBlock
import joshxviii.plantz.info.InfoEntry
import joshxviii.plantz.info.InfoIcon
import joshxviii.plantz.inventory.AlmanacMenu
import joshxviii.plantz.item.component.AlmanacTab
import joshxviii.plantz.pazResource
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.util.FormattedCharSequence
import kotlin.math.max

class AlmanacInfoView(private val menu: AlmanacMenu) {
    companion object {
        const val LEFT_X = 14
        const val WIDTH = 158
        const val VIEW_TOP = 13
        const val VIEW_HEIGHT = 113
        const val SCROLLBAR_X = 178

        private const val LINE = 9
        private const val ICON = 16
        private const val BULLET_TEXT = WIDTH - ICON - 3
        private const val ENTRY_ROW = 24
        private const val SCROLL_THUMB_WIDTH = 6
        private const val SCROLL_THUMB_HEIGHT = 12
        private const val PLUS_GAP = 9
        private const val ARROW_GAP = 19
        private const val OFFSCREEN = -100000

        private const val TEXT = 0xFF3F2A14.toInt()
        private const val MUTED = 0xFF8A7658.toInt()
        private const val HEADING = 0xFF7A3B0E.toInt()
        private const val RULE = 0x66705020
        private const val FAINT_RULE = 0x2E705020
        private const val HOVER = 0x40A0662F
        private const val BOX = 0x2A8A5A20
        private const val ACCENT = 0xFFB57038.toInt()

        private val LOCK = pazResource("textures/gui/almanac/info_lock.png")
        private val NEW_MARK = pazResource("textures/gui/almanac/info_new.png")
        private val ARROW = pazResource("textures/gui/almanac/info_arrow.png")
        private val SCROLL_THUMB = pazResource("textures/gui/almanac/scroll_thumb.png")
    }

    private class Context(val graphics: GuiGraphicsExtractor, val font: Font, val mouseX: Int, val mouseY: Int)

    private abstract class Piece {
        abstract val height: Int
        abstract fun draw(ctx: Context, x: Int, y: Int)
        open fun target(): Int? = null
    }

    private class Placed(val y: Int, val piece: Piece)

    private class Layout(val mask: Int, val pieces: List<Placed>, val height: Int)

    private val layouts = HashMap<Int, Layout>()
    private val font: Font get() = Minecraft.getInstance().font

    private var scroll = 0f
    private var contentsScroll = 0f
    private var lastEntry = Int.MIN_VALUE
    private var contentHeight = 0
    private var viewLeft = 0
    private var viewTop = 0
    private var scrollbarX = 0

    val entryIndex: Int
        get() = if (menu.tab == AlmanacTab.INFO.ordinal) AlmanacInfo.entryOfPage(menu.page).takeIf { it in AlmanacInfo.entries.indices } ?: -1 else -1

    private val maxScroll: Float get() = max(0, contentHeight - VIEW_HEIGHT).toFloat()

    fun extract(graphics: GuiGraphicsExtractor, originX: Int, originY: Int, mouseX: Int, mouseY: Int) {
        val index = entryIndex
        if (index != lastEntry) {
            if (lastEntry == -1) contentsScroll = scroll
            scroll = if (index == -1) contentsScroll else 0f
            lastEntry = index
        }
        val layout = currentLayout()
        contentHeight = layout.height
        scroll = scroll.coerceIn(0f, maxScroll)
        viewLeft = originX + LEFT_X
        viewTop = originY + VIEW_TOP
        scrollbarX = originX + SCROLLBAR_X

        val inside = overView(mouseX.toDouble(), mouseY.toDouble())
        val ctx = Context(graphics, font, if (inside) mouseX else OFFSCREEN, if (inside) mouseY else OFFSCREEN)
        graphics.enableScissor(viewLeft, viewTop, viewLeft + WIDTH, viewTop + VIEW_HEIGHT)
        layout.pieces.forEach {
            val y = viewTop + it.y - scroll.toInt()
            if (y + it.piece.height > viewTop && y < viewTop + VIEW_HEIGHT) it.piece.draw(ctx, viewLeft, y)
        }
        graphics.disableScissor()
        extractScrollbar(graphics)
    }

    private fun extractScrollbar(graphics: GuiGraphicsExtractor) {
        if (maxScroll <= 0f) return
        val x = scrollbarX
        graphics.fill(x + 2, viewTop, x + 4, viewTop + VIEW_HEIGHT, RULE)
        val travel = VIEW_HEIGHT - SCROLL_THUMB_HEIGHT
        val thumbY = viewTop + (travel * (scroll / maxScroll)).toInt()
        graphics.blit(RenderPipelines.GUI_TEXTURED, SCROLL_THUMB, x, thumbY, 0f, 0f, SCROLL_THUMB_WIDTH, SCROLL_THUMB_HEIGHT, SCROLL_THUMB_WIDTH, SCROLL_THUMB_HEIGHT)
    }

    fun overView(mouseX: Double, mouseY: Double): Boolean =
        mouseX >= viewLeft && mouseX < viewLeft + WIDTH && mouseY >= viewTop && mouseY < viewTop + VIEW_HEIGHT

    fun overScrollbar(mouseX: Double, mouseY: Double): Boolean =
        maxScroll > 0f && mouseX >= scrollbarX && mouseX < scrollbarX + SCROLL_THUMB_WIDTH &&
            mouseY >= viewTop && mouseY < viewTop + VIEW_HEIGHT

    fun scrollBy(amount: Float) {
        scroll = (scroll + amount).coerceIn(0f, maxScroll)
    }

    fun scrollToMouse(mouseY: Double) {
        if (maxScroll <= 0f) return
        val travel = (VIEW_HEIGHT - SCROLL_THUMB_HEIGHT).coerceAtLeast(1)
        scroll = (((mouseY - viewTop - SCROLL_THUMB_HEIGHT / 2) / travel).toFloat() * maxScroll).coerceIn(0f, maxScroll)
    }

    fun click(mouseX: Double, mouseY: Double): Int? {
        if (entryIndex >= 0 || !overView(mouseX, mouseY)) return null
        val local = mouseY.toInt() - viewTop + scroll.toInt()
        return currentLayout().pieces.firstOrNull { local >= it.y && local < it.y + it.piece.height }?.piece?.target()
    }

    private fun currentLayout(): Layout {
        val index = entryIndex
        val mask = menu.infoUnlockMask
        val cached = layouts[index]
        if (cached != null && cached.mask == mask) return cached
        val entry = AlmanacInfo.entries.getOrNull(index)
        val pieces = if (entry == null) contentsPieces() else entryPieces(entry, mask)
        var y = 0
        val placed = pieces.map { piece -> Placed(y, piece).also { y += piece.height } }
        return Layout(mask, placed, y + 4).also { layouts[index] = it }
    }

    private fun contentsPieces(): List<Piece> {
        val pieces = ArrayList<Piece>()
        pieces += ContentsHeader()
        var group: String? = null
        AlmanacInfo.entries.forEachIndexed { index, entry ->
            if (entry.group != group) {
                group = entry.group
                pieces += GroupHeader(entry.groupTitle)
            }
            pieces += EntryRow(index)
        }
        return pieces
    }

    private fun entryPieces(entry: InfoEntry, mask: Int): List<Piece> {
        val pieces = ArrayList<Piece>()
        pieces += TitlePiece(entry)
        if (AlmanacInfo.isEntryLocked(entry, mask)) {
            pieces += LockedPiece(null, lockHints(entry, mask))
            return pieces
        }
        entry.sections.forEach { section ->
            if (AlmanacInfo.isSectionLocked(entry, section, mask)) {
                pieces += LockedPiece(section.title, listOfNotNull(section.unlock))
            } else {
                section.blocks().forEach { pieces += piecesOf(it) }
            }
        }
        return pieces
    }

    private fun lockHints(entry: InfoEntry, mask: Int): List<Identifier> {
        val entryGate = entry.unlock?.takeUnless { AlmanacInfo.isUnlocked(it, mask) }
        if (entryGate != null) return listOf(entryGate)
        return entry.sections.mapNotNull { it.unlock }.filterNot { AlmanacInfo.isUnlocked(it, mask) }.distinct().take(1)
    }

    private fun piecesOf(block: InfoBlock): List<Piece> = when (block) {
        is InfoBlock.Heading -> listOf(HeadingPiece(block.text))
        is InfoBlock.Paragraph -> listOf(ParagraphPiece(block.text))
        is InfoBlock.Bullet -> listOf(BulletPiece(block.icon, block.text, block.prefix))
        is InfoBlock.Tip -> listOf(TipPiece(block.text))
        is InfoBlock.Recipe -> listOf(RecipePiece(block.inputs.map { InfoIcon.OfItem(it) }, InfoIcon.OfItem(block.output)))
        is InfoBlock.Icons -> listOf(IconsPiece(block.icons))
        is InfoBlock.Rows -> block.rows.map { RowPiece(it) }
        is InfoBlock.Flow -> listOf(FlowPiece(block))
        InfoBlock.Gap -> listOf(GapPiece())
    }

    private fun drawIcon(ctx: Context, icon: InfoIcon, x: Int, y: Int) {
        when (icon) {
            is InfoIcon.OfItem -> {
                ctx.graphics.item(icon.stack, x, y)
                ctx.graphics.itemDecorations(ctx.font, icon.stack, x, y)
            }
            is InfoIcon.OfTexture -> ctx.graphics.blit(
                RenderPipelines.GUI_TEXTURED, icon.texture,
                x + (ICON - icon.width) / 2, y + (ICON - icon.height) / 2, 0f, 0f, icon.width, icon.height, icon.width, icon.height,
            )
        }
        if (ctx.mouseX - x !in 0 until ICON || ctx.mouseY - y !in 0 until ICON) return
        val label = icon.label
        when {
            label != null -> ctx.graphics.setTooltipForNextFrame(ctx.font, label, ctx.mouseX, ctx.mouseY)
            icon is InfoIcon.OfItem -> ctx.graphics.setTooltipForNextFrame(ctx.font, icon.stack, ctx.mouseX, ctx.mouseY)
        }
    }

    private fun drawLines(ctx: Context, lines: List<FormattedCharSequence>, x: Int, y: Int, color: Int) {
        lines.forEachIndexed { i, line -> ctx.graphics.text(ctx.font, line, x, y + i * LINE, color, false) }
    }

    private fun hovered(ctx: Context, x: Int, y: Int, height: Int) =
        ctx.mouseX - x in 0 until WIDTH && ctx.mouseY - y in 0 until height

    private inner class ContentsHeader : Piece() {
        override val height = 18
        override fun draw(ctx: Context, x: Int, y: Int) {
            val title = Component.translatable("gui.plantz.almanac.info.contents").withStyle(ChatFormatting.BOLD)
            ctx.graphics.text(ctx.font, title, x, y + 1, HEADING, false)
            val progress = Component.translatable("gui.plantz.almanac.info.progress", AlmanacInfo.unlockedGateCount(menu.infoUnlockMask), AlmanacInfo.gates.size)
            ctx.graphics.text(ctx.font, progress, x + WIDTH - ctx.font.width(progress), y + 1, MUTED, false)
            ctx.graphics.fill(x, y + 12, x + WIDTH, y + 13, RULE)
        }
    }

    private inner class GroupHeader(private val title: Component) : Piece() {
        override val height = 17
        override fun draw(ctx: Context, x: Int, y: Int) {
            ctx.graphics.text(ctx.font, title.copy().withStyle(ChatFormatting.BOLD), x + 1, y + 7, MUTED, false)
        }
    }

    private inner class EntryRow(private val index: Int) : Piece() {
        private val entry = AlmanacInfo.entries[index]
        override val height = ENTRY_ROW

        override fun target(): Int? =
            if (AlmanacInfo.isEntryLocked(entry, menu.infoUnlockMask)) null else AlmanacInfo.pageOf(index)

        override fun draw(ctx: Context, x: Int, y: Int) {
            val graphics = ctx.graphics
            val mask = menu.infoUnlockMask
            val locked = AlmanacInfo.isEntryLocked(entry, mask)
            val hover = hovered(ctx, x, y, height)
            if (hover && !locked) graphics.fill(x, y, x + WIDTH, y + height - 1, HOVER)
            graphics.fill(x, y + height - 1, x + WIDTH, y + height, FAINT_RULE)
            if (locked) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, LOCK, x + 3, y + 7, 0f, 0f, 10, 10, 10, 10)
                graphics.text(ctx.font, "???", x + ICON + 3, y + 8, MUTED, false)
                if (hover) lockTooltip(ctx, mask)
                return
            }
            drawIcon(ctx, entry.icon, x, y + 4)
            graphics.text(ctx.font, entry.title.copy().withStyle(ChatFormatting.BOLD), x + ICON + 3, y + 8, TEXT, false)
            if (unseen(mask)) graphics.blit(RenderPipelines.GUI_TEXTURED, NEW_MARK, x + WIDTH - 9, y + 6, 0f, 0f, 6, 11, 6, 11)
        }

        private fun unseen(mask: Int): Boolean {
            val seen = menu.infoSeenMask
            return AlmanacInfo.entryGates(entry).any {
                val bit = AlmanacInfo.gates.indexOf(it)
                bit >= 0 && mask and (1 shl bit) != 0 && seen and (1 shl bit) == 0
            }
        }

        private fun lockTooltip(ctx: Context, mask: Int) {
            val lines = mutableListOf<Component>(Component.translatable("gui.plantz.almanac.info.locked").withStyle(ChatFormatting.GRAY))
            lockHints(entry, mask).forEach {
                lines += Component.translatable("gui.plantz.almanac.info.unlock", AlmanacInfo.hintFor(it)).withStyle(ChatFormatting.DARK_GRAY)
            }
            ctx.graphics.setComponentTooltipForNextFrame(ctx.font, lines, ctx.mouseX, ctx.mouseY)
        }
    }

    private inner class TitlePiece(private val entry: InfoEntry) : Piece() {
        override val height = 26
        override fun draw(ctx: Context, x: Int, y: Int) {
            drawIcon(ctx, entry.icon, x, y)
            ctx.graphics.text(ctx.font, entry.title.copy().withStyle(ChatFormatting.BOLD), x + ICON + 4, y + 1, HEADING, false)
            ctx.graphics.text(ctx.font, entry.summary, x + ICON + 4, y + 10, MUTED, false)
            ctx.graphics.fill(x, y + ICON + 4, x + WIDTH, y + ICON + 5, RULE)
        }
    }

    private inner class HeadingPiece(text: Component) : Piece() {
        private val lines = font.split(text.copy().withStyle(ChatFormatting.BOLD), WIDTH)
        override val height = 7 + lines.size * LINE + 5
        override fun draw(ctx: Context, x: Int, y: Int) {
            drawLines(ctx, lines, x, y + 7, HEADING)
            val rule = y + 7 + lines.size * LINE + 1
            ctx.graphics.fill(x, rule, x + WIDTH, rule + 1, FAINT_RULE)
        }
    }

    private inner class ParagraphPiece(text: Component) : Piece() {
        private val lines = font.split(text, WIDTH)
        override val height = lines.size * LINE + 5
        override fun draw(ctx: Context, x: Int, y: Int) = drawLines(ctx, lines, x, y, TEXT)
    }

    private inner class GapPiece : Piece() {
        override val height = 5
        override fun draw(ctx: Context, x: Int, y: Int) {}
    }

    private inner class BulletPiece(private val icon: InfoIcon?, text: Component, private val prefix: String?) : Piece() {
        private val prefixWidth = prefix?.let { font.width(it) + 4 } ?: 0
        private val indent = if (icon == null) 0 else ICON + 3
        private val lines = font.split(text, WIDTH - indent - prefixWidth)
        private val rowHeight = max(icon?.let { ICON } ?: 0, lines.size * LINE)
        override val height = rowHeight + 4
        override fun draw(ctx: Context, x: Int, y: Int) {
            icon?.let { drawIcon(ctx, it, x, y + (rowHeight - ICON) / 2) }
            val textY = y + (rowHeight - lines.size * LINE) / 2
            val textX = x + indent
            if (prefix != null) ctx.graphics.text(font, prefix, textX, textY, TEXT, false)
            drawLines(ctx, lines, textX + prefixWidth, textY, TEXT)
        }
    }

    private inner class TipPiece(text: Component) : Piece() {
        private val lines = font.split(text, WIDTH - 10)
        override val height = lines.size * LINE + 6 + 6
        override fun draw(ctx: Context, x: Int, y: Int) {
            val bottom = y + lines.size * LINE + 6
            ctx.graphics.fill(x, y, x + WIDTH, bottom, BOX)
            ctx.graphics.fill(x, y, x + 2, bottom, ACCENT)
            drawLines(ctx, lines, x + 6, y + 3, TEXT)
        }
    }

    private inner class LockedPiece(title: Component?, gates: List<Identifier>) : Piece() {
        private val heading = font.split((title ?: Component.translatable("gui.plantz.almanac.info.locked")).copy().withStyle(ChatFormatting.BOLD), WIDTH - 20)
        private val hints = gates.map {
            font.split(Component.translatable("gui.plantz.almanac.info.unlock", AlmanacInfo.hintFor(it)), WIDTH - 10)
        }
        private val boxHeight = 6 + maxOf(heading.size * LINE, 10) + 3 + hints.sumOf { it.size * LINE + 2 } + 2
        override val height = boxHeight + 6
        override fun draw(ctx: Context, x: Int, y: Int) {
            ctx.graphics.fill(x, y, x + WIDTH, y + boxHeight, BOX)
            ctx.graphics.blit(RenderPipelines.GUI_TEXTURED, LOCK, x + 4, y + 4, 0f, 0f, 10, 10, 10, 10)
            drawLines(ctx, heading, x + 18, y + 5, MUTED)
            var cursor = y + 6 + maxOf(heading.size * LINE, 10) + 3
            hints.forEach { lines ->
                drawLines(ctx, lines, x + 5, cursor, MUTED)
                cursor += lines.size * LINE + 2
            }
        }
    }

    private inner class IconsPiece(private val icons: List<InfoIcon>) : Piece() {
        private val perRow = WIDTH / 20
        private val rows = (icons.size + perRow - 1) / perRow
        override val height = rows * 20 + 3
        override fun draw(ctx: Context, x: Int, y: Int) {
            icons.forEachIndexed { i, icon -> drawIcon(ctx, icon, x + i % perRow * 20 + 2, y + i / perRow * 20) }
        }
    }

    private inner class RowPiece(private val row: InfoBlock.Row) : Piece() {
        private val iconWidth = if (row.icon != null) ICON + 3 else 0
        private val rightWidth = if (row.stacked) 0 else font.width(row.right)
        private val lines = font.split(row.left, WIDTH - iconWidth - if (row.stacked) 0 else rightWidth + 3).take(2)
        private val textHeight = (lines.size + if (row.stacked) 1 else 0) * LINE
        private val rowHeight = max(if (row.icon != null) ICON else 0, textHeight)
        override val height = rowHeight + 4
        override fun draw(ctx: Context, x: Int, y: Int) {
            row.icon?.let { drawIcon(ctx, it, x, y + (rowHeight - ICON) / 2) }
            val top = y + (rowHeight - textHeight) / 2
            drawLines(ctx, lines, x + iconWidth, top, TEXT)
            if (row.stacked) {
                ctx.graphics.text(ctx.font, row.right, x + iconWidth, top + lines.size * LINE, MUTED, false)
            } else {
                ctx.graphics.text(ctx.font, row.right, x + WIDTH - rightWidth, top, TEXT, false)
            }
        }
    }

    private inner class FlowPiece(private val block: InfoBlock.Flow) : Piece() {
        private val condition = block.condition?.let { font.split(it, WIDTH - 58).firstOrNull() }
        override val height = ICON + 5
        override fun draw(ctx: Context, x: Int, y: Int) {
            drawIcon(ctx, block.from, x + 2, y)
            ctx.graphics.blit(RenderPipelines.GUI_TEXTURED, ARROW, x + 22, y + (ICON - 7) / 2, 0f, 0f, 11, 7, 11, 7)
            drawIcon(ctx, block.to, x + 37, y)
            val noteY = if (condition == null) y + (ICON - LINE) / 2 + 1 else y
            ctx.graphics.text(ctx.font, block.note.copy().withStyle(ChatFormatting.BOLD), x + 60, noteY, TEXT, false)
            condition?.let { ctx.graphics.text(ctx.font, it, x + 60, y + LINE, MUTED, false) }
        }
    }

    private inner class RecipePiece(private val inputs: List<InfoIcon>, private val output: InfoIcon) : Piece() {
        private val showPlus = inputs.size < 4
        private val inputsWidth = inputs.size * ICON + (inputs.size - 1) * if (showPlus) PLUS_GAP else 2
        private val totalWidth = inputsWidth + ARROW_GAP + ICON
        override val height = ICON + 6

        override fun draw(ctx: Context, x: Int, y: Int) {
            val left = x + (WIDTH - totalWidth) / 2
            val step = ICON + if (showPlus) PLUS_GAP else 2
            inputs.forEachIndexed { i, icon ->
                drawIcon(ctx, icon, left + i * step, y)
                if (showPlus && i < inputs.lastIndex) {
                    ctx.graphics.text(ctx.font, "+", left + i * step + ICON + (PLUS_GAP - ctx.font.width("+")) / 2, y + (ICON - LINE) / 2 + 1, MUTED, false)
                }
            }
            ctx.graphics.blit(RenderPipelines.GUI_TEXTURED, ARROW, left + inputsWidth + 4, y + (ICON - 7) / 2, 0f, 0f, 11, 7, 11, 7)
            drawIcon(ctx, output, left + inputsWidth + ARROW_GAP, y)
        }
    }
}
