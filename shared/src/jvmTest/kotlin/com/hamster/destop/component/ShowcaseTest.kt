package com.hamster.destop.component

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ShowcaseTest {
    private val showcaseGrid = hasScrollToIndexAction() and !hasAnyAncestor(hasScrollToIndexAction())

    @Test
    fun fileTreeExampleOpensFilesAndCollapsesFromMenu() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("FileTree"))
        onNodeWithText("projectService.spec.ts").performScrollTo().performMouseInput { doubleClick() }
        onNodeWithText("已打开 projectService.spec.ts").performScrollTo().assertIsDisplayed()
        onNodeWithText("services").performScrollTo().performMouseInput { rightClick() }
        onNodeWithText("全部折叠").performClick()
        onNodeWithText("api").assertDoesNotExist()
        onNodeWithText("apps").performScrollTo().performClick()
        onNodeWithText("api").assertIsDisplayed()
    }

    @Test
    fun appearanceCanChangeWithoutClosingThePopover() = runComposeUiTest {
        setContent { App() }
        val trigger = onNodeWithText("外观设置")
        trigger.performClick()
        val dark = onNodeWithText("深色模式")
        dark.performClick()
        onNodeWithText("减少动态效果").performClick().assertIsOn()
        onNodeWithText("增强对比度").performClick().assertIsOn()
        onNodeWithText("减少透明效果").performClick().assertIsOn()
        dark.performKeyInput { pressKey(Key.Escape) }
        dark.assertDoesNotExist()
        trigger.performClick()
        onNodeWithText("减少动态效果").assertIsOn()
    }

    @Test
    fun popoverAndShortcutExamplesAreInteractive() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("Popover"))
        val anchor = onNodeWithText("显示选项").performScrollTo()
        anchor.performClick()
        onNode(hasSetTextAction() and hasAnyAncestor(isPopup())).performTextInput("*.kt")
        onNodeWithText("*.kt").performKeyInput { pressKey(Key.Escape) }
        // 第一次 Esc 退出输入，第二次再收起外层面板。
        onNodeWithText("*.kt").assertIsNotFocused().performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("*.kt").assertDoesNotExist()
        anchor.performClick()
        onNodeWithText("*.kt").assertIsDisplayed()
        onNodeWithText("显示隐藏文件").performClick().assertIsOn()
        onNodeWithText("完成").performClick()
        onNodeWithText("显示隐藏文件").assertDoesNotExist()
        onNodeWithText("Ctrl+Shift+S").performScrollTo().performMouseInput { click() }
        onNodeWithText("请按下快捷键").performKeyInput { pressKey(Key.F7) }
        onNodeWithText("F7").assertIsDisplayed()
    }

    @Test
    fun tabExamplesSwitchIndependently() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("Tabs（等宽）"))
        onNodeWithText("全部").assertIsSelected()
        onNodeWithText("进行中").performMouseInput { click() }
        onNodeWithText("主页").assertIsSelected()
        onNodeWithText("搜索").performMouseInput { click() }
        onNodeWithText("进行中").assertIsSelected()
        onNodeWithText("搜索").assertIsSelected()
    }

    @Test
    fun menuExampleUpdatesTheCount() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("Menu"))
        val target = onNodeWithText("右键调整数量").performScrollTo()
        target.performMouseInput { rightClick() }
        onNodeWithText("清空").performMouseInput { click() }
        onNodeWithText("当前 0 项").assertIsDisplayed()
        target.performMouseInput { rightClick() }
        onNodeWithText("减少一项").assertDoesNotExist()
        onNodeWithText("恢复默认").performClick()
        onNodeWithText("当前 3 项").assertIsDisplayed()
        onNodeWithText("演示多级菜单").performClick()
        target.performMouseInput { rightClick() }
        onNodeWithText("设置数量").performClick()
        onNodeWithText("更多数量").performClick()
        onNodeWithText("50 项").performClick()
        onNodeWithText("当前 50 项").assertIsDisplayed()
        onNodeWithText("返回").assertDoesNotExist()
    }

    @Test
    fun skeletonExamplesCanFinishAndRestartIndependently() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("ImageSkeleton"))
        val image = onNodeWithText("图片加载中").performScrollTo()
        val text = onNodeWithText("文字加载中").performScrollTo()
        val icon = onNodeWithContentDescription("首页图标")
        val paragraph = onNodeWithText("图片和文字共用一道流光", substring = true)
        icon.assertDoesNotExist()
        paragraph.assertDoesNotExist()
        image.assertIsOn().performClick()
        icon.assertIsDisplayed()
        paragraph.assertDoesNotExist()
        text.assertIsOn().performClick()
        paragraph.assertIsDisplayed()
        image.performClick()
        icon.assertDoesNotExist()
        paragraph.assertIsDisplayed()
    }

    @Test
    fun foldItemKeepsChildSwitchIndependentAcrossExpansions() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("FoldItem"))
        val header = onNodeWithText("首页设置")
        val child = onNodeWithText("显示最近访问")
        child.assertDoesNotExist()
        header.performScrollTo().performClick()
        child.performScrollTo().assertIsOn().performMouseInput { click() }
        child.assertIsOff()
        header.performClick()
        child.assertDoesNotExist()
        header.performClick()
        child.performScrollTo().assertIsOff()
    }

    @Test
    fun sliderShowsLiveAndCommittedValuesAndDrivesBothProgressCards() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("Slider"))
        val volume = onNodeWithContentDescription("音量").performScrollTo()
        onNodeWithText("LinearProgress").assertIsDisplayed()
        onNodeWithText("CircularProgress").assertIsDisplayed()
        val progressCard = hasAnySibling(hasText("LinearProgress") or hasText("CircularProgress"))
        fun progressNodes(info: ProgressBarRangeInfo) = onAllNodes(
            progressCard and SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, info)
        )
        progressNodes(ProgressBarRangeInfo.Indeterminate).assertCountEquals(2)
        progressNodes(ProgressBarRangeInfo(40f, 0f..100f)).assertCountEquals(3)
        volume.performMouseInput {
            moveTo(center)
            press()
            moveTo(percentOffset(0.67f, 0.5f))
        }
        onNodeWithText("当前 67%   ·   已确认 40%").assertExists()
        volume.performMouseInput { release() }
        onNodeWithText("当前 70%   ·   已确认 70%").assertExists()
        progressNodes(ProgressBarRangeInfo(70f, 0f..100f)).assertCountEquals(3)
    }

    @Test
    fun radioExamplesSelectIndependently() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("RadioItem"))
        onNodeWithContentDescription("高优先级").performScrollTo().performClick()
        onNodeWithContentDescription("中优先级").assertIsNotSelected()
        onNodeWithText("按修改时间").performScrollTo().performClick()
        onNodeWithText("按名称").assertIsNotSelected()
        onNodeWithText("按修改时间").assertIsSelected()
        onNodeWithContentDescription("高优先级").assertIsSelected()
    }

    @Test
    fun breadcrumbReportsPositionForHiddenAndVisiblePaths() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("Breadcrumb"))
        onNodeWithText("Breadcrumb").assertIsDisplayed()
        onNodeWithText("…").performScrollTo().performClick()
        onNodeWithText("设计资源").performClick()
        onNodeWithText("设计资源 · 倒数第 4 项").assertExists()
        onNodeWithText("图标").performScrollTo().performClick()
        onNodeWithText("图标 · 倒数第 1 项").assertExists()
    }

    @Test
    fun clickingAwayFromTextFieldsClearsFocus() = runComposeUiTest {
        setContent { App() }
        for (hint in listOf("请输入名称", "可输入多行文本", "试试 Input")) {
            val editor = onNodeWithText(hint)
            editor.performScrollTo().performMouseInput { click() }
            onNode(isFocused() and hasSetTextAction()).assertExists()
            onRoot().performMouseInput { click(topLeft) }
            onNode(isFocused() and hasSetTextAction()).assertDoesNotExist()
        }
    }

    @Test
    fun inputSearchShowsBasicAndSpecialGroups() = runComposeUiTest {
        setContent { App() }
        onNode(showcaseGrid).performScrollToNode(hasText("SearchInput"))
        onNodeWithText("试试 Input").performScrollTo().performClick()
        onNode(isFocused() and hasSetTextAction()).performTextInput("Input")
        onNodeWithContentDescription("搜索").performClick()
        onNodeWithText("基础输入组件").assertIsDisplayed()
        onNodeWithText("特殊输入组件").assertIsDisplayed()
        onNodeWithText("多行文本输入框").performClick()
        onNodeWithText("特殊输入组件").assertDoesNotExist()
        onNode(hasSetTextAction() and hasText("InputArea")).assertExists()
    }

    @Test
    fun showAllFieldsAndSearchLocalComponents() = runComposeUiTest {
        setContent { App() }
        for (name in listOf("ClickItem", "SwitchItem", "CheckItem", "Input", "Select", "NumberSelect", "InputArea", "SearchInput")) {
            onNodeWithText(name).performScrollTo().assertIsDisplayed()
        }
        onNodeWithText("试试 Input").performScrollTo().performClick()
        onNode(isFocused() and hasSetTextAction()).performTextInput("按钮")
        onNodeWithContentDescription("搜索").performClick()
        onNodeWithText("单选和多选按钮").assertExists()
    }
}
