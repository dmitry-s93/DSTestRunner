/* Copyright 2027 DSTestRunner Contributors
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

package reporter.allure

/**
 * The metadata of the Allure report of a test.
 *
 * The annotation is read by [AllureReporter] when the metadata of the test reaches it. The core of
 * the framework does not know the fields of the annotation: the class of the test travels with the
 * metadata of the test, and the reporter reads the annotation of that class itself.
 *
 * Every parameter is optional. An empty string means "not set": an empty value gives neither a
 * label nor a link.
 *
 * The levels of the hierarchy of the test are declared by the annotation `@TestSuite` of the core,
 * not here. When all three parameters [epic], [feature] and [story] are empty, the reporter takes
 * them from the first three levels of the suite of the test. If at least one of the three is set,
 * the suite is not used for the labels at all: the labels are exactly the values written here, so a
 * partial merge of the two sources never happens. A level that stays empty adds no label.
 *
 * The [severity] defaults to [SeverityLevel.NORMAL], so every test carries the severity label; the
 * value is the one Allure itself assumes for a test without the label.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Allure(
    /** The identifier of the test in the test management system, the label `AS_ID`. */
    val id: String = "",
    /** The top level of the Allure hierarchy. */
    val epic: String = "",
    /** The middle level of the Allure hierarchy. */
    val feature: String = "",
    /** The bottom level of the Allure hierarchy. */
    val story: String = "",
    /** The description of the test in the report. */
    val description: String = "",
    /** The severity of the test; the default is the severity Allure assumes for a test without one. */
    val severity: SeverityLevel = SeverityLevel.NORMAL,
    /** The value of the link to the test management system; empty gives no link. */
    val tmsLink: String = "",
    /** The value of the link to the issue of the defect tracker; empty gives no link. */
    val issue: String = "",
    /** The links of the report; an empty list gives no link. */
    vararg val link: AllureLink
)

/**
 * A link of the Allure report of a test.
 *
 * The link is a part of [Allure]: the parameter [type] names the kind of the link the way Allure
 * does, an empty type gives the type `custom`.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class AllureLink(
    /** The name of the link. */
    val name: String,
    /** The address of the link; empty gives a link without an address. */
    val url: String = "",
    /** The kind of the link; empty gives `custom`. */
    val type: String = "custom"
)
