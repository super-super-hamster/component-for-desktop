package com.hamster.destop.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.PopupDirection
import com.hamster.destop.component.function.interaction.radioKeys
import com.hamster.destop.component.function.picker.localToday
import com.hamster.destop.component.parameter.CalendarConfig
import com.hamster.destop.component.parameter.ComponentStyle
import com.hamster.destop.component.parameter.LocalComponentStyle
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.parameter.blueLight
import com.hamster.destop.component.parameter.componentStyle
import component.shared.generated.resources.Res
import component.shared.generated.resources.add_line
import component.shared.generated.resources.eraser_line
import component.shared.generated.resources.folder_line
import component.shared.generated.resources.home_4_line
import component.shared.generated.resources.minimize_line
import component.shared.generated.resources.search_line
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val languages = listOf("Kotlin", "Java", "Python", "JavaScript")
private val samplePaths = listOf("首页", "工作区", "设计资源", "插图", "素材", "图标")

private data class ComponentExample(val name: String, val label: String, val category: String)

private val examples = buildList {
    fun group(category: String, vararg entries: Pair<String, String>) {
        for ((name, label) in entries) add(ComponentExample(name, label, category))
    }
    group("按钮", "IconButton" to "图标按钮", "Button" to "普通按钮", "SelectButton" to "单选和多选按钮")
    group("基础输入组件", "Input" to "文本输入框", "InputArea" to "多行文本输入框")
    group("特殊输入组件", "SearchInput" to "搜索输入框", "InputOTP" to "分格验证码输入框", "ShortcutInput" to "快捷键录制",
        "Input（密码）" to "密码输入框", "Input（补全）" to "正则限制与 Tab 补全")
    group("选择控件", "CheckBox" to "复选框", "Switch" to "开关", "Radio" to "单选框",
        "Select" to "下拉选择框", "NumberSelect" to "数字输入框", "Slider" to "滑块")
    group("列表项", "ClickItem" to "可点击列表项", "SwitchItem" to "开关列表项",
        "CheckItem" to "复选列表项", "RadioItem" to "单选列表项", "FoldItem" to "可折叠列表项")
    group("提示与导航", "Tooltip" to "悬停提示", "Breadcrumb" to "面包屑导航", "Menu" to "右键菜单",
        "Tabs（等宽）" to "等宽文字标签", "Tabs（自适应）" to "自适应图文标签", "Popover" to "悬浮面板",
        "FileTree" to "文件树")
    group("日期选择", "Calendar" to "日历", "DatePicker" to "日期选择器", "DateRangePicker" to "日期区间选择器",
        "TimePicker" to "时间选择器")
    group("进度与加载", "LinearProgress" to "横向进度条", "CircularProgress" to "环形进度条",
        "ImageSkeleton" to "图片骨架屏", "TextSkeleton" to "文字骨架屏")
}

@Composable
@Preview
fun App() {
    val defaults = LocalComponentStyle.current ?: ComponentStyle(dark = isSystemInDarkTheme())
    var style by remember(defaults) { mutableStateOf(defaults) }
    CompositionLocalProvider(LocalComponentStyle provides style) {
        Showcase(style) { style = it }
    }
}

@Composable
private fun Showcase(style: ComponentStyle, onStyleChange: (ComponentStyle) -> Unit) {
    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var language by remember { mutableStateOf("Kotlin") }
    var selectedLanguages by remember { mutableStateOf(setOf("Kotlin", "Java")) }
    var checked by remember { mutableStateOf(true) }
    var switchOn by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf(true) }
    var channels by remember { mutableStateOf(setOf("邮件")) }
    val availableChannels = listOf("邮件", "桌面", "声音")
    var advancedMenu by remember { mutableStateOf(false) }
    var filterDraft by remember { mutableStateOf("") }
    var homeExpanded by remember { mutableStateOf(false) }
    var showRecent by remember { mutableStateOf(true) }
    val skeletonState = rememberSkeletonState()
    var imageLoading by remember { mutableStateOf(true) }
    var textLoading by remember { mutableStateOf(true) }
    var projectName by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("Example") }
    var verificationCode by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("中") }
    var sortOrder by remember { mutableStateOf("按名称") }
    var volume by remember { mutableStateOf(40f) }
    var savedVolume by remember { mutableStateOf(40f) }
    var city by remember { mutableStateOf<String?>(null) }
    var zoom by remember { mutableStateOf(1.0) }
    var notes by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var searchState by remember { mutableStateOf<SearchState<ComponentExample>>(SearchState.Idle) }
    fun search(keyword: String) {
        val term = keyword.trim()
        searchState = if (term.isEmpty()) SearchState.Idle else SearchState.Results(term, examples.filter {
            it.name.contains(term, ignoreCase = true) || it.label.contains(term)
        })
    }
    var statusTab by remember { mutableIntStateOf(0) }
    var sectionTab by remember { mutableIntStateOf(0) }
    var menuCount by remember { mutableStateOf(3) }
    var showHiddenFiles by remember { mutableStateOf(false) }
    var shortcut by remember { mutableStateOf("Ctrl+Shift+S") }
    val tree = rememberFileTreeState(setOf("apps", "api", "src", "tests", "services"))
    var openedFile by remember { mutableStateOf<String?>(null) }
    var calendarDay by remember { mutableStateOf<LocalDate?>(null) }
    var taskTime by remember { mutableStateOf<LocalTime?>(LocalTime(14, 30, 25)) }
    var editTime by remember { mutableStateOf(false) }
    var editDate by remember { mutableStateOf(false) }
    var editRange by remember { mutableStateOf(false) }
    var dueDate by remember { mutableStateOf<LocalDate?>(null) }
    var reportDates by remember { mutableStateOf<DateRange?>(null) }
    var presetsOpen by remember { mutableStateOf(true) }
    val reportPresets = remember {
        listOf(DatePresets.lastDays(7), DatePresets.lastDays(30),
            DatePresets.thisMonth(), DatePresets.lastMonth())
    }
    var clickedPath by remember { mutableStateOf<Int?>(null) }
    MaterialTheme(colorScheme = if (style.dark) darkColorScheme() else lightColorScheme()) {
        val focus = LocalFocusManager.current
        Surface(
            modifier = Modifier.fillMaxSize().pointerInput(focus) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        if (event.type == PointerEventType.Press && event.changes.none { it.isConsumed }) {
                            focus.clearFocus()
                        }
                    }
                }
            }
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = grid,
                modifier = Modifier.safeContentPadding(),
                contentPadding = PaddingValues(20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ComponentCard("IconButton") {
                        HomeIconButton()
                    }
                }
                item {
                    ComponentCard("Button") {
                        Popover(showArrow = true, anchor = { open ->
                            Button(onClick = open, prominent = true) { Text("外观设置") }
                        }) {
                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                SwitchItem("深色模式", style.dark, { onStyleChange(style.copy(dark = it)) })
                                SwitchItem("增强对比度", style.highContrast, { onStyleChange(style.copy(highContrast = it)) })
                                SwitchItem("减少动态效果", style.reduceMotion, { onStyleChange(style.copy(reduceMotion = it)) })
                                SwitchItem("减少透明效果", style.reduceTransparency, { onStyleChange(style.copy(reduceTransparency = it)) })
                            }
                        }
                    }
                }
                item {
                    ComponentCard("Tooltip") {
                        Tooltip(text = "首页", direction = PopupDirection.Top) {
                            HomeIconButton()
                        }
                    }
                }
                item {
                    ComponentCard("SelectButton（单选）") {
                        SelectButton(
                            options = languages,
                            selectedOption = language,
                            onSelectionChange = { language = it }
                        ) {
                            Text(language)
                        }
                    }
                }
                item {
                    ComponentCard("SelectButton（多选）") {
                        SelectButton(
                            options = languages,
                            selectedOptions = selectedLanguages,
                            onSelectionChange = { selectedLanguages = it }
                        ) {
                            Text("已选择 ${selectedLanguages.size} 项")
                        }
                    }
                }
                item {
                    ComponentCard("CheckBox") {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            CheckBox(
                                checked = checked,
                                onCheckedChange = { checked = it }
                            )
                            CheckBox(
                                checked = true,
                                onCheckedChange = {},
                                readOnly = true
                            )
                        }
                    }
                }
                item {
                    ComponentCard("Switch", minContentHeight = 112.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Switch(
                                checked = switchOn,
                                onCheckedChange = { switchOn = it }
                            )
                            Switch(
                                checked = true,
                                onCheckedChange = {},
                                readOnly = true
                            )
                        }
                    }
                }
                item {
                    ComponentCard("ClickItem", minContentHeight = 112.dp) {
                        ClickItem(
                            title = "返回顶部",
                            icon = painterResource(Res.drawable.home_4_line),
                            iconFilter = style.iconFilter,
                            description = "回到组件列表开头",
                            onClick = { scope.launch { if (style.reduceMotion) grid.scrollToItem(0) else grid.animateScrollToItem(0) } }
                        )
                    }
                }
                item {
                    ComponentCard("SwitchItem", minContentHeight = 112.dp) {
                        SwitchItem(
                            title = "消息通知",
                            description = "接收新消息提醒",
                            checked = notifications,
                            onCheckedChange = { notifications = it }
                        )
                    }
                }
                item {
                    ComponentCard("CheckItem", minContentHeight = 112.dp) {
                        Column {
                            val all = when (channels.size) {
                                0 -> ToggleableState.Off
                                availableChannels.size -> ToggleableState.On
                                else -> ToggleableState.Indeterminate
                            }
                            CheckItem("全部通知方式", all, {
                                channels = if (it) availableChannels.toSet() else emptySet()
                            }, readOnly = !notifications, description = if (!notifications) "请先开启消息通知" else null)
                            for (channel in availableChannels) {
                                CheckItem(channel, channel in channels, {
                                    channels = if (it) channels + channel else channels - channel
                                }, modifier = Modifier.padding(start = 16.dp), readOnly = !notifications)
                            }
                        }
                    }
                }
                item {
                    ComponentCard("Input", minContentHeight = 112.dp) {
                        Input(
                            value = projectName,
                            onValueChange = { projectName = it },
                            title = "项目名称",
                            hint = "请输入名称",
                            maxLength = 32,
                            showCounter = true,
                            errorText = if ('/' in projectName) "名称不能包含 /" else null
                        )
                    }
                }
                item {
                    ComponentCard("Select", minContentHeight = 112.dp) {
                        Select(
                            options = listOf("北京", "上海", "广州", "深圳", "杭州", "成都", "南京", "武汉"),
                            selectedOption = city,
                            onSelectionChange = { city = it },
                            title = "所在城市",
                            hint = "请选择城市",
                            supportingText = "可使用方向键选择"
                        )
                    }
                }
                item {
                    ComponentCard("NumberSelect", minContentHeight = 168.dp) {
                        NumberSelect(
                            value = zoom,
                            onValueChange = { zoom = it },
                            title = "缩放比例",
                            range = 0.25..4.0,
                            step = 0.05,
                            supportingText = "双击数字可直接编辑"
                        )
                    }
                }
                item {
                    ComponentCard("InputArea", minContentHeight = 168.dp) {
                        InputArea(
                            value = notes,
                            onValueChange = { notes = it },
                            title = "备注",
                            hint = "可输入多行文本",
                            size = DpSize(360.dp, 96.dp),
                            maxLength = 2000,
                            maxLines = 50,
                            showCounter = true
                        )
                    }
                }
                item {
                    ComponentCard("SearchInput", minContentHeight = 168.dp) {
                        SearchInput(
                            query = query,
                            onQueryChange = { query = it; search(it) },
                            state = searchState,
                            onSearch = ::search,
                            onResultSelected = {
                                query = it.name
                                searchState = SearchState.Idle
                            },
                            title = "查找组件",
                            hint = "试试 Input",
                            supportingText = "↑↓ 选择，回车确认",
                            resultKey = { it.name },
                            resultLabel = { it.name },
                            resultGroup = { it.category },
                            resultContent = { item, _ -> SearchResultItem(item.name, subtitle = item.label) },
                            popupConfig = PopupConfig(size = PopupSize(width = 260.dp, maxHeight = 260.dp))
                        )
                    }
                }
                item {
                    ComponentCard("Breadcrumb") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Breadcrumb(
                                paths = samplePaths,
                                maxVisibleItems = 3,
                                onPathClick = { clickedPath = it }
                            )
                            Text(
                                text = clickedPath?.let { "${samplePaths[samplePaths.size - it]} · 倒数第 ${it} 项" }
                                    ?: "点击路径查看倒数位置",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                item {
                    ComponentCard("Input（密码）") {
                        var password by remember { mutableStateOf("") }
                        Input(
                            value = password,
                            onValueChange = { password = it },
                            hint = "请输入示例密码",
                            isPassword = true
                        )
                    }
                }
                item {
                    ComponentCard("Input（补全）") {
                        Input(
                            value = fileName,
                            onValueChange = { fileName = it },
                            title = "文件名",
                            hint = "请输入文件名",
                            inputRegex = "[\\p{L}\\p{N}_.-]*",
                            supplementaryText = if (fileName.endsWith(".kt")) "" else ".kt",
                            maxLength = 24,
                            showCounter = true,
                            supportingText = "按 Tab 补全扩展名"
                        )
                    }
                }
                item {
                    ComponentCard("InputOTP") {
                        InputOTP(
                            value = verificationCode,
                            onValueChange = { verificationCode = it },
                            length = 6,
                            inputType = OTPInputType.Digits,
                            cellSize = 36.dp,
                            spacing = 6.dp
                        )
                    }
                }
                item {
                    ComponentCard("Radio", minContentHeight = 132.dp) {
                        Row(
                            modifier = Modifier.selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            val levels = listOf("低", "中", "高")
                            val targets = remember { List(levels.size) { FocusRequester() } }
                            for ((i, level) in levels.withIndex()) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Radio(
                                        selected = priority == level,
                                        onClick = { priority = level },
                                        modifier = Modifier.radioKeys(i, targets) { priority = levels[it] }
                                            .semantics { contentDescription = "${level}优先级" }
                                    )
                                    Text(level, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                item {
                    ComponentCard("RadioItem", minContentHeight = 132.dp) {
                        Column(Modifier.selectableGroup()) {
                            val options = listOf("按名称", "按修改时间")
                            val targets = remember { List(options.size) { FocusRequester() } }
                            for ((i, option) in options.withIndex()) {
                                RadioItem(
                                    title = option,
                                    modifier = Modifier.radioKeys(i, targets) { sortOrder = options[it] },
                                    selected = sortOrder == option,
                                    onClick = { sortOrder = option }
                                )
                            }
                        }
                    }
                }
                item {
                    ComponentCard("Slider", minContentHeight = 132.dp) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Slider(
                                value = volume,
                                onValueChange = { volume = it },
                                modifier = Modifier.semantics { contentDescription = "音量" },
                                valueRange = 0f..100f,
                                step = 10f,
                                showStepDots = true,
                                showTooltip = true,
                                valueFormatter = { "${it.roundToInt()}%" },
                                onValueChangeFinished = { savedVolume = it }
                            )
                            Text(
                                "当前 ${volume.roundToInt()}%   ·   已确认 ${savedVolume.roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                item {
                    ComponentCard("LinearProgress", minContentHeight = 132.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            LinearProgress(progress = volume, valueRange = 0f..100f)
                            LinearProgress(
                                progress = volume,
                                valueRange = 0f..100f,
                                bufferProgress = volume + 25f
                            )
                            LinearProgress()
                        }
                    }
                }
                item {
                    ComponentCard("CircularProgress", minContentHeight = 132.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            CircularProgress(
                                progress = volume,
                                valueRange = 0f..100f,
                                bufferProgress = volume + 25f
                            )
                            CircularProgress()
                        }
                    }
                }
                item {
                    ComponentCard("FoldItem") {
                        FoldItem(
                            title = "首页设置",
                            description = "管理首页显示内容",
                            icon = painterResource(Res.drawable.home_4_line),
                            iconFilter = style.iconFilter,
                            expanded = homeExpanded,
                            onExpandedChange = { homeExpanded = it }
                        ) {
                            SwitchItem(
                                title = "显示最近访问",
                                checked = showRecent,
                                onCheckedChange = { showRecent = it }
                            )
                        }
                    }
                }
                item {
                    ComponentCard("ImageSkeleton") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ImageSkeleton(
                                loading = imageLoading,
                                state = skeletonState,
                                size = DpSize(160.dp, 80.dp)
                            ) {
                                Image(
                                    painterResource(Res.drawable.home_4_line),
                                    contentDescription = "首页图标",
                                    colorFilter = style.iconFilter,
                                    modifier = Modifier.fillMaxSize()
                                        .background(blueLight.copy(alpha = 0.12f)).padding(16.dp)
                                )
                            }
                            SwitchItem("图片加载中", imageLoading, { imageLoading = it })
                        }
                    }
                }
                item {
                    ComponentCard("TextSkeleton") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.height(80.dp), contentAlignment = Alignment.CenterStart) {
                                TextSkeleton(loading = textLoading, state = skeletonState, lines = 4) {
                                    Text(
                                        "图片和文字共用一道流光。关闭任一加载开关，另一个骨架屏仍会继续播放。",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            SwitchItem("文字加载中", textLoading, { textLoading = it })
                        }
                    }
                }
                item {
                    ComponentCard("Menu") {
                        val larger = listOf(20, 50, 100).map { count -> MenuItem("$count 项") { menuCount = count } }
                        val amounts = listOf(MenuItem("5 项") { menuCount = 5 }, MenuItem("10 项") { menuCount = 10 })
                        val commands = listOfNotNull(
                            MenuItem("增加一项", painterResource(Res.drawable.add_line),
                                if (advancedMenu) "Ctrl++" else null) { menuCount++ },
                            if (menuCount > 0) MenuItem("减少一项", painterResource(Res.drawable.minimize_line),
                                if (advancedMenu) "Ctrl+-" else null) { menuCount-- } else null,
                            MenuItem("设置数量", children = if (advancedMenu) amounts + MenuItem("更多数量", larger)
                                else amounts + larger),
                            if (menuCount != 3) MenuItem("恢复默认") { menuCount = 3 } else null,
                            if (menuCount > 0) MenuItem("清空", painterResource(Res.drawable.eraser_line),
                                if (advancedMenu) "Delete" else null, destructive = true, dividerBefore = true
                            ) { menuCount = 0 } else null
                        )
                        Menu(items = commands) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("当前 $menuCount 项", style = MaterialTheme.typography.titleMedium)
                                Text("右键调整数量", style = MaterialTheme.typography.bodySmall)
                                SwitchItem("演示多级菜单", advancedMenu, { advancedMenu = it })
                            }
                        }
                    }
                }
                item {
                    ComponentCard("Tabs（等宽）") {
                        Tabs(
                            selectedIndex = statusTab,
                            onTabSelected = { statusTab = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            tab { Text("全部") }
                            tab { Text("进行中") }
                            tab { Text("已完成") }
                        }
                    }
                }
                item {
                    ComponentCard("Tabs（自适应）") {
                        Tabs(
                            selectedIndex = sectionTab,
                            onTabSelected = { sectionTab = it },
                            equalWidth = false
                        ) {
                            tab { TabLabel(Res.drawable.home_4_line, "主页") }
                            tab { TabLabel(Res.drawable.search_line, "搜索") }
                            tab { TabLabel(Res.drawable.folder_line, "文件") }
                        }
                    }
                }
                item {
                    ComponentCard("Popover") {
                        Popover(anchor = { open ->
                            Button(onClick = open) { Text("显示选项") }
                        }) {
                            Input(filterDraft, { filterDraft = it }, hint = "筛选草稿", modifier = Modifier.fillMaxWidth())
                            SwitchItem("显示隐藏文件", showHiddenFiles, { showHiddenFiles = it })
                            Button(onClick = dismiss, modifier = Modifier.fillMaxWidth()) { Text("完成") }
                        }
                    }
                }
                item {
                    ComponentCard("ShortcutInput") {
                        ShortcutInput(
                            value = shortcut,
                            onValueChange = { shortcut = it },
                            supportingText = "点击录制，按 Esc 取消"
                        )
                    }
                }
                item {
                    ComponentCard("FileTree") {
                        Column {
                            FileTree(
                                nodes = sampleTree,
                                state = tree,
                                modifier = Modifier.fillMaxWidth().height(288.dp),
                                onDoubleClick = { openedFile = it.name },
                                menuItems = { node ->
                                    listOf(
                                        if (node.children == null) {
                                            MenuItem("打开") { openedFile = node.name }
                                        } else {
                                            val expanded = node.id in tree.expandedIds
                                            MenuItem(if (expanded) "折叠" else "展开") { tree.toggle(node.id) }
                                        },
                                        MenuItem("全部展开", dividerBefore = true) { tree.expandAll() },
                                        MenuItem("全部折叠") { tree.collapseAll() }
                                    )
                                }
                            )
                            Text(
                                openedFile?.let { "已打开 $it" } ?: "双击文件打开，右键查看更多操作",
                                modifier = Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                item {
                    ComponentCard("Calendar") {
                        val unavailable = remember { localToday().let { LocalDate(it.year, it.month, 17) } }
                        Calendar(
                            selectedDate = calendarDay,
                            onDateSelected = { calendarDay = it },
                            validateDate = { if (it == unavailable) "这一天已约满，请选择其他日期" else null },
                            selectionHint = { if (it == null) "点击 ${unavailable.month.number} 月 17 日查看不可选提示" else null },
                            calendarConfig = CalendarConfig(showWeekNumbers = true)
                        ) {
                            if (date == unavailable) {
                                DayNumber(
                                    Modifier.semantics { contentDescription = "预约已满" },
                                    underlineColor = componentStyle.danger
                                )
                            } else {
                                DayNumber()
                            }
                        }
                    }
                }
                item {
                    ComponentCard("DatePicker") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DatePicker(
                                value = dueDate,
                                onValueChange = { dueDate = it },
                                title = "截止日期",
                                allowTextInput = editDate,
                                supportingText = if (editDate) "输入 20261207，回车确认" else "点击年月可快速跳转"
                            )
                            SwitchItem("手动输入日期", editDate, { editDate = it })
                        }
                    }
                }
                item {
                    ComponentCard("DateRangePicker") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DateRangePicker(
                                value = reportDates,
                                onValueChange = { reportDates = it },
                                title = "报表日期",
                                presets = reportPresets,
                                presetsExpanded = presetsOpen,
                                onPresetsExpandedChange = { presetsOpen = it },
                                selectionHint = { start, end ->
                                    if (start != null && end == null) "已选 $start，请选择另一端" else null
                                },
                                validateRange = { if (it.days > 31) "报表日期不能超过 31 天" else null },
                                allowTextInput = editRange,
                                supportingText = if (editRange) "可粘贴 2026-12-01 至 2026-12-07，回车确认" else "可跨月选择，最多 31 天"
                            )
                            SwitchItem("手动输入区间", editRange, { editRange = it })
                        }
                    }
                }
                item {
                    ComponentCard("TimePicker") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TimePicker(
                                value = taskTime,
                                onValueChange = { taskTime = it },
                                title = "定时提醒",
                                allowTextInput = editTime,
                                supportingText = if (editTime) "输入 14:30:25，回车确认" else "滚动或拖动选择时、分、秒",
                                presets = listOf(
                                    DatePreset("早晨") { LocalTime(8, 0) },
                                    DatePreset("午间") { LocalTime(12, 30) },
                                    DatePreset("傍晚") { LocalTime(18, 0) }
                                )
                            )
                            SwitchItem("手动输入时间", editTime, { editTime = it })
                        }
                    }
                }
            }
        }
    }
}

private val sampleTree = run {
    fun file(name: String) = FileTreeNode(name, name)
    fun folder(name: String, vararg children: FileTreeNode) = FileTreeNode(name, name, children.toList())
    val tests = folder(
        "tests",
        folder("services", file("projectService.spec.ts")),
        folder("middlewares", file("cliAuthMiddleware.spec.ts")),
        folder("utils", file("email.spec.ts"))
    )
    val src = folder(
        "src", folder("lib", file("client.ts")), folder("routes", file("license.ts")),
        tests, file("auth.ts"), file("index.ts"), file("openapi.ts")
    )
    listOf(folder("apps", folder("api", src)), file("README.md"))
}

@Composable
private fun TabLabel(icon: DrawableResource, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp), colorFilter = componentStyle.iconFilter)
        Text(text)
    }
}

@Composable
private fun HomeIconButton() {
    IconButton(
        icon = painterResource(Res.drawable.home_4_line),
        onClick = {},
        contentDescription = "首页",
        tint = componentStyle.text
    )
}

@Composable
private fun ComponentCard(name: String, minContentHeight: Dp = 84.dp, content: @Composable () -> Unit) {
    ContentColumnCard(outerPadding = PaddingValues(0.dp)) {
        Text(
            text = name,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleSmall
        )
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = minContentHeight).padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
