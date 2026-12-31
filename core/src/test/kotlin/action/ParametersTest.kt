/* Copyright 2026 DSTestRunner Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package action

import test.element.Locator
import test.element.LocatorType
import test.page.Element
import utils.toStepParameters
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the builder of the parameters of a step: the values keep their own types, a null value and
 * an empty collection are not written, and the objects of the framework are normalized.
 */
class ParametersTest {
    private val element = Element(Locator("//button[@id='login']", LocatorType.XPATH), "Login button")
    private val locator = Locator("//input[@name='user']", LocatorType.XPATH)

    @Test
    fun nullValueIsNotAdded() {
        val parameters = parameters {
            "waitAtMostMillis" to null
            "elementName" to "Login button"
        }

        assertFalse(parameters.containsKey("waitAtMostMillis"))
        assertEquals("Login button", parameters["elementName"])
    }

    @Test
    fun emptyCollectionIsNotAdded() {
        val parameters = parameters {
            "ignoredElements" to emptySet<Locator>()
            "ignoredRectangles" to emptyList<Rectangle>()
            "screenshotAreas" to HashSet<Locator>()
        }

        assertTrue(parameters.isEmpty(), "The parameters must be empty: $parameters")
    }

    @Test
    fun nonEmptyCollectionIsAdded() {
        val rectangles = setOf(Rectangle(0, 0, 10, 10))
        val parameters = parameters {
            "ignoredRectangles" to rectangles
        }

        val value = parameters["ignoredRectangles"]
        assertTrue(value is Collection<*>, "The collection must stay a collection: $value")
        assertEquals(1, (value as Collection<*>).size)
    }

    @Test
    fun typesOfValuesAreKept() {
        val parameters = parameters {
            "waitAtMostMillis" to 1500L
            "maxSize" to 20
            "sequenceMode" to true
            "regexMode" to false
            "value" to "text"
            "distance" to 10.5
        }

        assertEquals(1500L, parameters["waitAtMostMillis"])
        assertEquals(20, parameters["maxSize"])
        assertEquals(true, parameters["sequenceMode"])
        assertEquals(false, parameters["regexMode"])
        assertEquals("text", parameters["value"])
        assertEquals(10.5, parameters["distance"])
    }

    @Test
    fun elementIsNormalizedToItsDisplayName() {
        val parameters = parameters {
            "elementName" to element
        }

        assertEquals("Login button", parameters["elementName"])
    }

    @Test
    fun locatorIsNormalizedToItsValue() {
        val parameters = parameters {
            "elementLocator" to locator
            "pageIdentifier" to Locator("//body[@id='main']", LocatorType.XPATH)
        }

        assertEquals("//input[@name='user']", parameters["elementLocator"])
        assertEquals("//body[@id='main']", parameters["pageIdentifier"])
    }

    @Test
    fun rectangleIsNormalizedToAStructure() {
        val parameters = parameters {
            "ignoredRectangles" to setOf(Rectangle(1, 2, 3, 4))
        }

        val rectangles = parameters["ignoredRectangles"] as Collection<*>
        val rectangle = rectangles.single()
        assertTrue(rectangle is Map<*, *>, "A rectangle must become a structure: $rectangle")
        val fields = rectangle as Map<*, *>
        assertEquals(1, fields["x"])
        assertEquals(2, fields["y"])
        assertEquals(3, fields["width"])
        assertEquals(4, fields["height"])
        assertFalse(fields.toString().contains("java.awt.Rectangle["), "The structure must not keep the object: $fields")
    }

    @Test
    fun enumIsNormalizedToItsName() {
        val parameters = parameters {
            "direction" to DirectionStub.UP
            "networkSpeed" to NetworkSpeedStub.LTE
        }

        assertEquals("UP", parameters["direction"])
        assertEquals("LTE", parameters["networkSpeed"])
    }

    @Test
    fun elementOfCollectionIsNormalized() {
        val parameters = parameters {
            "elements" to setOf(element)
        }

        val elements = parameters["elements"] as Collection<*>
        assertEquals(listOf("Login button"), elements.toList())
    }

    @Test
    fun builderReturnsTheAddedKeysOnly() {
        val parameters = parameters {
            "pageName" to "Login page"
            "pageUrl" to null
        }

        assertEquals(setOf("pageName"), parameters.keys)
        assertNull(parameters["pageUrl"])
    }

    @Test
    fun parametersAreConvertedToTheStringsOfTheStep() {
        val parameters = mapOf<String, Any>(
            "pageName" to "Login page",
            "ignoredElements" to setOf(Locator("//div[@id='menu']", LocatorType.XPATH)),
            "ignoredRectangles" to setOf(Rectangle(0, 0, 10, 10)),
            "networkSpeed" to NetworkSpeedStub.LTE,
            "maxSize" to 20,
            "regexMode" to true,
            "pageUrl" to "https://example.org"
        )

        val converted = toStepParameters(parameters)

        assertEquals("Login page", converted["pageName"])
        assertEquals("[\"//div[@id='menu']\"]", converted["ignoredElements"])
        assertEquals("[{\"x\":0,\"width\":10,\"y\":0,\"height\":10}]", converted["ignoredRectangles"])
        assertEquals("LTE", converted["networkSpeed"])
        assertEquals("20", converted["maxSize"])
        assertEquals("true", converted["regexMode"])
        assertEquals("https://example.org", converted["pageUrl"])
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun nullValueIsNotConvertedToTheStringOfTheStep() {
        val source = hashMapOf<String, Any?>("pageIdentifier" to null, "pageName" to "Login page") as Map<String, Any>

        val converted = toStepParameters(source)

        assertFalse(converted.containsKey("pageIdentifier"), "The null value must not be written: $converted")
        assertEquals("Login page", converted["pageName"])
    }

    private enum class DirectionStub { UP, DOWN }

    private enum class NetworkSpeedStub { LTE, FULL }
}
