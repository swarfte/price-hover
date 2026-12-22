package xyz.izadi.exploratu.currencies.camera

import android.annotation.SuppressLint
import android.content.Context
import android.widget.Toast
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/** Reads the prices of the camera frames and shows them on the [overlay] */
class OcrAnalyzer(
    private val context: Context,
    private val overlay: GraphicOverlay
) : ImageAnalysis.Analyzer {
    private var mToast: Toast? = null
    private val detector = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val tracker = PriceTracker()
    private var lastLookedAtMs = 0L

    @SuppressLint("UnsafeExperimentalUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        // a frame is looked at twice a second: more often and the labels keep changing
        val lookedAtMs = System.currentTimeMillis()
        if (lookedAtMs - lastLookedAtMs < LOOK_EVERY_MS) {
            imageProxy.close()
            return
        }
        lastLookedAtMs = lookedAtMs

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            val image = InputImage.fromMediaImage(mediaImage, rotationDegrees)
            // places are given in the frame turned upright, the way the screen shows it
            val sideways = rotationDegrees % 180 == 90
            val frameWidth = if (sideways) mediaImage.height else mediaImage.width
            val frameHeight = if (sideways) mediaImage.width else mediaImage.height
            detector.process(image)
                .addOnSuccessListener { result ->
                    overlay.setFrameSize(frameWidth, frameHeight)
                    val shown = tracker.update(
                        readPrices(result.textBlocks),
                        frameWidth.toFloat(),
                        System.currentTimeMillis()
                    )
                    overlay.showPrices(shown)
                    // Close img for next use
                    imageProxy.close()
                }
                .addOnFailureListener { e ->
                    // Task failed with an exception
                    e.printStackTrace()
                    showAToast("Error trying to perform OCR, use the manual mode instead.")

                    // Close img for next use
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    @SuppressLint("ShowToast")
    private fun showAToast(st: String?) {
        mToast?.cancel()
        mToast = Toast.makeText(context, st, Toast.LENGTH_LONG)?.also {
            it.show()
        }
    }

    private fun readPrices(blocks: List<Text.TextBlock>): List<Price> = buildList {
        for (block in blocks) {
            for (line in block.lines) {
                for (element in line.elements) {
                    val amount = PriceParser.amount(element.text) ?: continue
                    val box = element.boundingBox ?: continue
                    add(
                        Price(
                            amount = amount,
                            box = Box(
                                box.left.toFloat(), box.top.toFloat(),
                                box.right.toFloat(), box.bottom.toFloat()
                            )
                        )
                    )
                }
            }
        }
    }

    private companion object {
        const val LOOK_EVERY_MS = 500L
    }
}
