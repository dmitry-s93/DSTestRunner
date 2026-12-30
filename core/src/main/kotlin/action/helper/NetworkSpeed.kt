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

package action.helper

/**
 * Throughput of the network connection of an Android device or emulator.
 *
 * The names repeat the constants of the Appium `NetworkSpeed` enumeration, so a mode is passed to
 * Appium as the same constant and the string form of the mode is built by the library. The
 * throughput of every mode is taken from the `-netspeed` parameter of the Android Emulator.
 */
enum class NetworkSpeed {
    /**
     * GSM/CSD (up: 14.4 kbps, down: 14.4 kbps).
     */
    GSM,

    /**
     * HSCSD (up: 14.4 kbps, down: 57.6 kbps).
     */
    SCSD,

    /**
     * GPRS (up: 28.8 kbps, down: 57.6 kbps).
     */
    GPRS,

    /**
     * EDGE/EGPRS (up: 473.6 kbps, down: 473.6 kbps).
     */
    EDGE,

    /**
     * UMTS/3G (up: 384.0 kbps, down: 384.0 kbps).
     */
    UMTS,

    /**
     * HSDPA (up: 5760.0 kbps, down: 13,980.0 kbps).
     */
    HSDPA,

    /**
     * LTE (up: 58,000 kbps, down: 173,000 kbps).
     */
    LTE,

    /**
     * EVDO (up: 75,000 kbps, down: 280,000 kbps).
     */
    EVDO,

    /**
     * No limit, the default mode.
     */
    FULL
}
