package dev.atlassoftware.libs.cipoflow.core

import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.component.Button
import dev.atlassoftware.libs.cipoflow.core.model.component.Image
import dev.atlassoftware.libs.cipoflow.core.model.component.ImageAlignment
import dev.atlassoftware.libs.cipoflow.core.model.component.Input
import dev.atlassoftware.libs.cipoflow.core.model.component.InputType
import dev.atlassoftware.libs.cipoflow.core.model.component.ScaleType
import dev.atlassoftware.libs.cipoflow.core.model.component.Section
import dev.atlassoftware.libs.cipoflow.core.model.component.Spacer
import dev.atlassoftware.libs.cipoflow.core.model.component.Text
import dev.atlassoftware.libs.cipoflow.core.model.dsl.screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScreenBuilderTest {

    @Test
    fun screenKeepsIdTitleAndComponentOrder() {
        val home = screen("home") {
            title = "Home"
            content {
                text("t1", "Hello")
                spacer("s1", 12)
                button("b1") { text = "Go" }
            }
        }
        assertEquals("home", home.id)
        assertEquals("Home", home.title)
        assertEquals(listOf("t1", "s1", "b1"), home.content.map { it.id })
        assertEquals(Text("t1", "Hello"), home.content[0])
        assertEquals(Spacer("s1", 12), home.content[1])
    }

    @Test
    fun screenDefaultsToEmptyTitleAndContent() {
        val empty = screen("empty") {}
        assertEquals("", empty.title)
        assertTrue(empty.content.isEmpty())
    }

    @Test
    fun callingContentTwiceAppendsComponents() {
        val s = screen("s") {
            content { text("a", "A") }
            content { text("b", "B") }
        }
        assertEquals(listOf("a", "b"), s.content.map { it.id })
    }

    @Test
    fun buttonStoresTextAndAction() {
        val s = screen("s") {
            content {
                button("nav") {
                    text = "Profile"
                    onClick(Action.Navigate("profile"))
                }
                button("noop") { text = "Nothing" }
            }
        }
        assertEquals(Button("nav", "Profile", Action.Navigate("profile")), s.content[0])
        assertNull(assertIs<Button>(s.content[1]).action)
    }

    @Test
    fun sectionNestsItsItems() {
        val s = screen("s") {
            content {
                section("sec") {
                    title = "Group"
                    items {
                        text("inner", "Inside")
                        section("deep") { items { spacer("sp", 4) } }
                    }
                }
            }
        }
        val section = assertIs<Section>(s.content.single())
        assertEquals("Group", section.title)
        assertEquals(listOf("inner", "deep"), section.items.map { it.id })
        assertEquals(Spacer("sp", 4), assertIs<Section>(section.items[1]).items.single())
    }

    @Test
    fun imageUsesDefaultsWhenNotConfigured() {
        val image = assertIs<Image>(screen("s") { content { image("img") { url = "https://x/y.png" } } }.content.single())
        assertEquals(Image(id = "img", url = "https://x/y.png"), image)
        assertEquals(ScaleType.Fit, image.scaleType)
        assertEquals(ImageAlignment.Center, image.alignment)
        assertEquals(0, image.cornerRadius)
        assertNull(image.width)
        assertNull(image.height)
    }

    @Test
    fun imageStoresAllProperties() {
        val image = assertIs<Image>(
            screen("s") {
                content {
                    image("img") {
                        url = "u"
                        contentDescription = "desc"
                        scaleType = ScaleType.CenterCrop
                        cornerRadius = 16
                        width = 120
                        height = 80
                        alignment = ImageAlignment.TopStart
                    }
                }
            }.content.single()
        )
        assertEquals(Image("img", "u", "desc", ScaleType.CenterCrop, 16, 120, 80, ImageAlignment.TopStart), image)
    }

    @Test
    fun inputUsesDefaultsWhenNotConfigured() {
        val input = assertIs<Input>(screen("s") { content { input("in") {} } }.content.single())
        assertEquals(Input(id = "in"), input)
        assertEquals(InputType.Text(), input.inputType)
        assertTrue(input.isEnabled)
    }

    @Test
    fun inputStoresAllProperties() {
        val input = assertIs<Input>(
            screen("s") {
                content {
                    input("in") {
                        label = "Label"
                        placeholder = "Hint"
                        initialValue = "v"
                        isRequired = true
                        isEnabled = false
                        isReadOnly = true
                        errorMessage = "err"
                        helperText = "help"
                        onValueChangeAction = Action.ShowToast("changed")
                    }
                }
            }.content.single()
        )
        assertEquals(
            Input(
                id = "in",
                label = "Label",
                placeholder = "Hint",
                initialValue = "v",
                isRequired = true,
                isEnabled = false,
                isReadOnly = true,
                errorMessage = "err",
                helperText = "help",
                onValueChangeAction = Action.ShowToast("changed"),
            ),
            input
        )
    }

    @Test
    fun inputTypeHelpersSetTheType() {
        val s = screen("s") {
            content {
                input("text") { textType(isSingleLine = false, maxLines = 4, isPassword = true) }
                input("int") { numberType() }
                input("dec") { numberType(isDecimal = true) }
                input("date") { dateType("dd/MM/yyyy") }
                input("defaultDate") { dateType() }
            }
        }
        val types = s.content.map { assertIs<Input>(it).inputType }
        assertEquals(
            listOf(
                InputType.Text(isSingleLine = false, maxLines = 4, isPassword = true),
                InputType.Number(isDecimal = false),
                InputType.Number(isDecimal = true),
                InputType.Date("dd/MM/yyyy"),
                InputType.Date("yyyy-MM-dd"),
            ),
            types
        )
    }

    @Test
    fun lastInputTypeHelperWins() {
        val input = assertIs<Input>(screen("s") { content { input("in") { numberType(); dateType() } } }.content.single())
        assertIs<InputType.Date>(input.inputType)
    }

    @Test
    fun textInputShortcutCreatesTextInput() {
        val input = assertIs<Input>(
            screen("s") { content { textInput("name", label = "Name", placeholder = "Type", initialValue = "Ana") } }
                .content.single()
        )
        assertEquals(Input(id = "name", label = "Name", placeholder = "Type", initialValue = "Ana"), input)
    }

    @Test
    fun builtScreenIsNotAffectedByLaterBuilderCalls() {
        val first = screen("a") { content { text("x", "X") } }
        val second = screen("b") { content { text("y", "Y") } }
        assertEquals(listOf("x"), first.content.map { it.id })
        assertEquals(listOf("y"), second.content.map { it.id })
    }
}
