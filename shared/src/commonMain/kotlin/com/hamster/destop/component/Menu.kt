package com.hamster.destop.component

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import com.hamster.destop.component.function.interaction.forwardArrow
import com.hamster.destop.component.function.interaction.mirrorForRtl
import com.hamster.destop.component.function.interaction.noRippleClickable
import com.hamster.destop.component.function.navigation.MenuLevel
import com.hamster.destop.component.function.navigation.MenuNavigation
import com.hamster.destop.component.function.popup.*
import com.hamster.destop.component.parameter.*
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val submenuAction: () -> Unit = {}

/** 普通项通过 [onClick] 执行操作，子菜单入口只接受 [children]。空子菜单自动禁用。 */
@ExposedCopyVisibility // 保留已有普通菜单项的 copy 调用。
data class MenuItem private constructor(
    val text: String,
    val icon: Painter?,
    val shortcut: String?,
    val enabled: Boolean,
    val destructive: Boolean,
    val dividerBefore: Boolean,
    val onClick: () -> Unit,
    val children: List<MenuItem>?
) {
    init {
        // copy 也必须遵守两种构造方式的限制。
        if (children != null) {
            require(shortcut == null && !destructive && onClick === submenuAction)
            require(!enabled || children.isNotEmpty())
        }
    }

    constructor(
        text: String,
        icon: Painter? = null,
        shortcut: String? = null,
        enabled: Boolean = true,
        destructive: Boolean = false,
        dividerBefore: Boolean = false,
        onClick: () -> Unit
    ) : this(text, icon, shortcut, enabled, destructive, dividerBefore, onClick, null)

    constructor(
        text: String,
        children: List<MenuItem>,
        icon: Painter? = null,
        enabled: Boolean = true,
        dividerBefore: Boolean = false
    ) : this(text, icon, null, enabled && children.isNotEmpty(), false, dividerBefore, submenuAction, children)
}

/**
 * 在 [content] 上右键打开菜单，或聚焦后按 Shift + F10。
 * 默认向右下展开，Top 优先向上，Left 优先向左。空间不足时按轴独立翻转。
 * 点击或按右方向键进入子菜单，左方向键和 Esc 逐级返回，点击外部关闭整个菜单。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Menu(
    items: List<MenuItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    popupConfig: PopupConfig = PopupConfig(spacing = 4.dp),
    content: @Composable () -> Unit
) {
    ContextMenu(items, modifier, enabled, popupConfig, content = content)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ContextMenu(
    items: List<MenuItem>,
    modifier: Modifier,
    enabled: Boolean = true,
    popupConfig: PopupConfig = PopupConfig(spacing = 4.dp),
    keyboardOpen: Boolean = false,
    onOpened: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val active = enabled && items.isNotEmpty()
    var session by remember { mutableStateOf<MenuNavigation?>(null) }
    if (keyboardOpen) {
        LaunchedEffect(Unit) {
            if (active) session = MenuNavigation(null, items)
            onOpened()
        }
    }
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Box(
        modifier
            .onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) { event ->
                if (active && event.button == PointerButton.Secondary) {
                    val change = event.changes.first()
                    if (!change.isConsumed) {
                        change.consume()
                        session = MenuNavigation(change.position.round(), items)
                    }
                }
            }
            .onPreviewKeyEvent { event ->
                if (active && event.type == KeyEventType.KeyDown && event.isShiftPressed && event.key == Key.F10) {
                    session = MenuNavigation(null, items)
                    true
                } else false
            }
            .focusable(enabled = active),
        propagateMinConstraints = true
    ) {
        content()
        val menu = session ?: return@Box
        val valid = active && menu.level.items(items).isNotEmpty()
        LaunchedEffect(valid) { if (!valid) menu.dismiss() }
        // 两行、上下内边距和分割线，避免只有返回行可见。
        val minHeight = if (items.any { it.enabled && it.children != null }) popupItemMinHeight * 2 + 21.dp else 0.dp
        val provider = key(menu) { rememberMenuPositionProvider(menu.point, popupConfig, minHeight) }
        AnchoredPanel(
            expanded = menu.expanded && valid,
            config = popupConfig,
            defaultSize = PopupSize(220.dp, 320.dp),
            onDismiss = menu::dismiss,
            consumePointerInputOutside = false,
            positionProvider = provider,
            onKey = { menu.onKey(it, items, rtl) }
        ) {
            DisposableEffect(menu) {
                onDispose { if (session === menu) session = null }
            }
            key(menu) { MenuPages(menu, items) }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun MenuPages(menu: MenuNavigation, items: List<MenuItem>) {
    val menuTransitionMillis = componentStyle.duration(ComponentMotion.menu)
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    // 只根据整个面板内的真实鼠标移动切换输入方式，避免滚动和换页抢走键盘高亮。
    AnimatedContent(
        targetState = menu.level,
        modifier = Modifier
            .onPointerEvent(PointerEventType.Enter, PointerEventPass.Initial) { menu.usingMouse = true }
            .onPointerEvent(PointerEventType.Move, PointerEventPass.Initial) { event ->
                if (event.changes.any { it.position != it.previousPosition }) menu.usingMouse = true
            }
            .onPointerEvent(PointerEventType.Scroll, PointerEventPass.Initial) { menu.usingMouse = true },
        transitionSpec = {
            val direction = if ((targetState.depth > initialState.depth) != rtl) 1 else -1
            val enter = slideInHorizontally(tween(menuTransitionMillis)) { direction * it / 4 } +
                fadeIn(tween(menuTransitionMillis))
            val exit = slideOutHorizontally(tween(menuTransitionMillis)) { -direction * it / 4 } +
                fadeOut(tween(menuTransitionMillis))
            (enter togetherWith exit).using(SizeTransform { _, _ ->
                tween(menuTransitionMillis, easing = FastOutSlowInEasing)
            })
        },
        label = "MenuLevel"
    ) { page ->
        // 两页重叠时，不让连续点击穿透到刚滑入的菜单项。
        val interactive = transition.currentState == EnterExitState.Visible && page === menu.level
        MenuPage(menu, page, items, interactive)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun MenuPage(menu: MenuNavigation, page: MenuLevel, root: List<MenuItem>, interactive: Boolean) {
    val items = page.items(root)
    val navigation = remember(page, items, items.size) { page.navigation(items) }
    val highlighted = navigation.current
    val hasBack = page.parent != null
    val reserveIcon = hasBack || items.any { it.icon != null }

    @Composable
    fun Entry(index: Int, item: MenuItem) {
        val hover = {
            if (interactive && menu.usingMouse) navigation.highlight(index.takeIf { item.enabled })
        }
        MenuRow(
            item = item,
            back = index == MenuLevel.Back,
            reserveIcon = reserveIcon,
            highlighted = index == highlighted,
            modifier = Modifier
                .onPointerEvent(PointerEventType.Enter) { hover() }
                .onPointerEvent(PointerEventType.Move) { hover() }
                .onPointerEvent(PointerEventType.Exit) {
                    if (interactive && menu.usingMouse && navigation.current == index) navigation.clear()
                },
            onClick = { if (interactive) menu.choose(page, index, root, keyboard = false) }
        )
    }

    Column {
        if (hasBack) {
            Column(Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp)) {
                Entry(MenuLevel.Back, MenuItem(stringResource(Res.string.back), painterResource(Res.drawable.left_line)) {})
                MenuDivider()
            }
        }
        PopupList(
            highlightedIndex = if (menu.usingMouse || menu.level !== page) -1 else menu.revealIndex,
            list = page.list,
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = if (hasBack) 0.dp else 6.dp, bottom = 6.dp)
        ) {
            itemsIndexed(items) { index, item ->
                if (index > 0 && item.dividerBefore) MenuDivider()
                Entry(index, item)
            }
        }
    }
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(Modifier.padding(vertical = 4.dp), thickness = 1.dp, color = componentStyle.divider)
}

@Composable
private fun MenuRow(
    item: MenuItem,
    back: Boolean,
    reserveIcon: Boolean,
    highlighted: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val color = if (item.destructive) componentStyle.danger else componentStyle.text
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.popupItem(item.enabled, highlighted)
            .focusProperties { canFocus = false }
            .noRippleClickable(enabled = item.enabled, interactionSource = source, onClick = onClick)
            .heightIn(min = popupItemMinHeight)
            .padding(popupItemPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (reserveIcon) {
            Box(Modifier.size(18.dp)) {
                item.icon?.let {
                    Image(it, null, if (back) Modifier.fillMaxSize().mirrorForRtl() else Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(color))
                }
            }
        }
        Text(
            item.text, Modifier.weight(1f), color = color, fontSize = 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        if (item.children != null) {
            Image(
                painterResource(Res.drawable.right_line), contentDescription = stringResource(Res.string.submenu),
                modifier = Modifier.size(18.dp).forwardArrow(source, item.enabled), colorFilter = ColorFilter.tint(color)
            )
        } else if (item.shortcut != null) {
            Shortcut(item.shortcut, backgroundColor = if (highlighted) componentStyle.pressed else componentStyle.track)
        }
    }
}
