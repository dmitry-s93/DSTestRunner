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

package test

/**
 * The scope of the block of a hook: the receiver of the lambda of `before { }` and `after { }`.
 *
 * A hook is the preparation or the completion of a level of nesting, so another hook inside it
 * does not compile: the declarations of [before] and [after] are deprecated with
 * [DeprecationLevel.ERROR].
 */
interface HookScope : StepScope {
    @Deprecated(
        "A nested hook is not allowed: before and after are the blocks of the level",
        level = DeprecationLevel.ERROR
    )
    override fun before(function: HookScope.() -> Unit)

    @Deprecated(
        "A nested hook is not allowed: before and after are the blocks of the level",
        level = DeprecationLevel.ERROR
    )
    override fun after(function: HookScope.() -> Unit)
}
