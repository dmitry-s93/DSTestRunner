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
 * The scope of a block of steps: the receiver of the lambda of `steps { }`.
 *
 * The scope is the same as [StepScope] and names the receiver of the block of the deprecated
 * syntax: the steps of a composite step are called in its body, so a new test does not use the
 * block.
 */
interface StepsScope : StepScope
