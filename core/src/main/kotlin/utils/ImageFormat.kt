/* Copyright 2024 DSTestRunner Contributors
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

package utils

/**
 * Formats an error screenshot can be stored in.
 *
 * [fileExtension] and [mimeType] describe the encoded bytes, so reporters name the files and the
 * attachments after the format that was actually written, including the PNG used when the
 * selected format cannot be encoded.
 */
enum class ImageFormat(val imageIoFormatName: String, val fileExtension: String, val mimeType: String) {
    JPEG("jpeg", "jpg", "image/jpeg"),
    PNG("png", "png", "image/png"),
    WebP("webp", "webp", "image/webp");

    companion object {
        /**
         * Returns the format with the given name, ignoring the case, or null when the name does not
         * match any supported format.
         */
        fun fromName(name: String): ImageFormat? {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        }
    }
}
