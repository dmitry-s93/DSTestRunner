/* Copyright 2023 DSTestRunner Contributors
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

import com.luciad.imageio.webp.CompressionType
import com.luciad.imageio.webp.WebPWriteParam
import logger.Logger
import pazone.ashot.coordinates.Coords
import java.awt.Color
import java.awt.Rectangle
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.*
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.stream.MemoryCacheImageOutputStream
import kotlin.math.roundToInt


/**
 * Bytes of an encoded image together with the format they are actually in, so the caller names the
 * file and the attachment after the bytes that were really written.
 */
class EncodedImage(val bytes: ByteArray, val format: ImageFormat)

class ImageUtils {
    /**
     * Writes [bufferedImage] into [output] as PNG without loss. Used for screenshots that are
     * compared pixel by pixel, where a lossy format is not acceptable.
     */
    fun saveImage(bufferedImage: BufferedImage, output: File) {
        Files.createDirectories(output.toPath())
        ImageIO.write(bufferedImage, ImageFormat.PNG.imageIoFormatName, output)
    }

    /**
     * Encodes an error screenshot into the bytes to store and reports what was actually written.
     *
     * [format] and [quality] come from the caller, so screenshots that must stay lossless are not
     * affected by the configured error screenshot format. [quality] is a percentage of the
     * compressor scale: 100 keeps the maximum quality of the format. It is ignored for PNG.
     *
     * JPEG and WebP have no transparency, therefore the image is flattened onto a white background
     * before encoding; otherwise an image with an alpha channel produces no bytes at all in JPEG.
     *
     * A single encoding is attempted in the requested format. When it fails, the same image is
     * encoded as PNG without loss, and a warning naming [stepId] is logged. When PNG fails as well,
     * an error naming [stepId] is logged and null is returned: the caller stores the step without a
     * screenshot.
     *
     * @return the encoded bytes and the format they are actually in, or null when nothing could be
     * encoded.
     */
    fun encodeErrorScreenshot(
        bufferedImage: BufferedImage,
        format: ImageFormat,
        quality: Int,
        stepId: String
    ): EncodedImage? {
        if (format == ImageFormat.PNG) {
            val png = encodeOrLogFailure(bufferedImage, ImageFormat.PNG, quality, stepId, pngFallback = false)
            return png?.let { logEncoded(stepId, ImageFormat.PNG, it) }
        }

        val image = flattenToRgb(bufferedImage)
        val encoded = encodeOrLogFailure(image, format, quality, stepId, pngFallback = true)
        if (encoded != null)
            return logEncoded(stepId, format, encoded)

        val png = encodeOrLogFailure(bufferedImage, ImageFormat.PNG, quality, stepId, pngFallback = false)
        return png?.let { logEncoded(stepId, ImageFormat.PNG, it) }
    }

    private fun logEncoded(stepId: String, format: ImageFormat, bytes: ByteArray): EncodedImage {
        Logger.debug(
            "Error screenshot of step $stepId encoded as ${format.name}, ${bytes.size} bytes",
            "ImageUtils"
        )
        return EncodedImage(bytes, format)
    }

    /**
     * Encodes [image] and returns the bytes, or null after logging why the encoding failed.
     *
     * A failure of the selected format is a warning when [pngFallback] is true, because the image is
     * then encoded as PNG. A failure of the PNG itself is an error: the step is saved without a
     * screenshot.
     */
    private fun encodeOrLogFailure(
        image: BufferedImage,
        format: ImageFormat,
        quality: Int,
        stepId: String,
        pngFallback: Boolean
    ): ByteArray? {
        val reason = try {
            val bytes = encode(image, format, quality)
            if (bytes != null)
                return bytes
            "the encoder of the format is not available"
        } catch (e: Exception) {
            "${e.javaClass.simpleName}: ${e.message}"
        }
        if (pngFallback)
            Logger.warning(
                "Failed to encode the error screenshot of step $stepId as ${format.name}: $reason. " +
                        "The screenshot is encoded as ${ImageFormat.PNG.name}",
                "ImageUtils"
            )
        else
            Logger.error(
                "Failed to encode the error screenshot of step $stepId as ${format.name}: $reason. " +
                        "The step is saved without a screenshot",
                "ImageUtils"
            )
        return null
    }

    /**
     * Encodes [image] into [format] and returns the bytes, or null when the encoder of the format
     * produced no bytes.
     *
     * The writers are obtained from the default ImageIO registry, which contains the WebP writer
     * registered by the webp-imageio service provider.
     */
    private fun encode(image: BufferedImage, format: ImageFormat, quality: Int): ByteArray? {
        val writer = ImageIO.getImageWritersByFormatName(format.imageIoFormatName).let {
            if (it.hasNext()) it.next() else null
        } ?: return null
        try {
            val writeParam = writer.defaultWriteParam
            when (format) {
                ImageFormat.PNG -> Unit
                ImageFormat.JPEG -> {
                    writeParam.compressionMode = ImageWriteParam.MODE_EXPLICIT
                    writeParam.compressionQuality = quality.toFloat() / 100f
                }
                ImageFormat.WebP -> {
                    writeParam as WebPWriteParam
                    writeParam.compressionMode = ImageWriteParam.MODE_EXPLICIT
                    writeParam.compressionType = CompressionType.Lossy
                    writeParam.compressionQuality = quality.toFloat() / 100f
                    // The library default of 4 spends much more time for a few percent of size.
                    writeParam.method = WEBP_METHOD
                }
            }
            val output = ByteArrayOutputStream()
            MemoryCacheImageOutputStream(output).use { imageOutput ->
                writer.output = imageOutput
                writer.write(null, IIOImage(image, null, null), writeParam)
            }
            return output.toByteArray().takeIf { it.isNotEmpty() }
        } finally {
            writer.dispose()
        }
    }

    /**
     * Draws [image] onto a white RGB canvas of the same size: every pixel that was transparent
     * becomes white, because JPEG and WebP store no transparency.
     */
    private fun flattenToRgb(image: BufferedImage): BufferedImage {
        val rgbImage = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        val graphics = rgbImage.createGraphics()
        try {
            graphics.color = Color.WHITE
            graphics.fillRect(0, 0, rgbImage.width, rgbImage.height)
            graphics.drawImage(image, 0, 0, null)
        } finally {
            graphics.dispose()
        }
        return rgbImage
    }

    /**
     * Writes bytes produced by [encodeErrorScreenshot] into [output].
     */
    fun saveEncodedImage(encodedImage: EncodedImage, output: File) {
        output.toPath().parent?.let { Files.createDirectories(it) }
        Files.write(output.toPath(), encodedImage.bytes)
    }

    companion object {
        /** Compression effort of the WebP encoder: 0 trades a few percent of size for speed. */
        private const val WEBP_METHOD = 0
    }

    fun cropImage(image: BufferedImage, coords: Coords): BufferedImage {
        val x = coords.x
        val y = coords.y
        var width = coords.width
        var height = coords.height

        if (x + width > image.width)
            width = image.width - x
        if (y + height > image.height)
            height = image.height - y

        return image.getSubimage(x, y, width, height)
    }

    fun concatImageList(imageList: LinkedList<BufferedImage>): BufferedImage {
        var currHeight = 0
        var totalHeight = 0
        imageList.forEach { totalHeight += it.height }
        val concatImage = BufferedImage(imageList.first().width, totalHeight, BufferedImage.TYPE_INT_RGB)
        val g2d = concatImage.createGraphics()
        imageList.forEach {
            g2d.drawImage(it, 0, currHeight, null)
            currHeight += it.height
        }
        g2d.dispose()
        return concatImage
    }

    fun recognizeScrollSize(currImage: BufferedImage, prevImage: BufferedImage, prevImagePosition: Int, ignoredAreas: Set<Rectangle>): Int {
        val subImageHeight = (prevImage.height * 0.25).roundToInt()
        val prevSubimage = prevImage.getSubimage(0, prevImage.height - subImageHeight, prevImage.width, subImageHeight)
        val subImagePos = findSubImageYPosition(
            largeImage = currImage,
            smallImage = prevSubimage,
            tolerance = 1,
            ignoredRects = ignoredAreas.toList()
        )
        if (subImagePos != -1) {
            return prevImagePosition + prevImage.height - subImageHeight - subImagePos
        }
        return -1
    }

    fun findSubImageYPosition(
        largeImage: BufferedImage,
        smallImage: BufferedImage,
        tolerance: Int = 0,
        ignoredRects:  List<Rectangle> = emptyList()
    ): Int {
        val largeWidth = largeImage.width
        val largeHeight = largeImage.height
        val smallHeight = smallImage.height

        if (smallHeight > largeHeight) {
            return -1
        }

        val smallImageData = Array(smallHeight) { y ->
            Array(largeWidth) { x ->
                smallImage.getRGB(x, y)
            }
        }

        if (tolerance == 0) {
            for (startY in 0..largeHeight - smallHeight) {
                var match = true
                for (smallY in 0 until smallHeight) {
                    val largeY = startY + smallY
                    for (x in 0 until largeWidth) {
                        var ignored = false
                        for (rect in ignoredRects) {
                            if (rect.contains(x, largeY)) {
                                ignored = true
                                break
                            }
                        }
                        if (ignored) continue

                        if (largeImage.getRGB(x, largeY) != smallImageData[smallY][x]) {
                            match = false
                            break
                        }
                    }
                    if (!match) break
                }
                if (match) {
                    return startY
                }
            }
        } else {
            val toleranceSquared = tolerance * tolerance
            fun comparePixels(pixel1: Int, pixel2: Int): Boolean {
                if (pixel1 == pixel2) return true

                val a1 = (pixel1 shr 24) and 0xFF
                val r1 = (pixel1 shr 16) and 0xFF
                val g1 = (pixel1 shr 8) and 0xFF
                val b1 = pixel1 and 0xFF

                val a2 = (pixel2 shr 24) and 0xFF
                val r2 = (pixel2 shr 16) and 0xFF
                val g2 = (pixel2 shr 8) and 0xFF
                val b2 = pixel2 and 0xFF

                val diffR = r1 - r2
                val diffG = g1 - g2
                val diffB = b1 - b2
                val diffA = a1 - a2

                return (diffR * diffR <= toleranceSquared &&
                        diffG * diffG <= toleranceSquared &&
                        diffB * diffB <= toleranceSquared &&
                        diffA * diffA <= toleranceSquared)
            }

            for (startY in 0..largeHeight - smallHeight) {
                var match = true
                for (smallY in 0 until smallHeight) {
                    val largeY = startY + smallY
                    for (x in 0 until largeWidth) {
                        var ignored = false
                        for (rect in ignoredRects) {
                            if (rect.contains(x, largeY)) {
                                ignored = true
                                break
                            }
                        }
                        if (ignored) continue
                        if (!comparePixels(largeImage.getRGB(x, largeY), smallImageData[smallY][x])) {
                            match = false
                            break
                        }
                    }
                    if (!match) break
                }
                if (match) {
                    return startY
                }
            }
        }
        return -1
    }
}