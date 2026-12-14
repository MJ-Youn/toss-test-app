package kr.co.ymtech.tosstest.face

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * 얼굴 영역으로부터 특징 벡터(임베딩)를 추출하고 유사도를 계산하는 유틸리티
 *
 * 참고: 별도 .tflite 모델 파일 없이 즉시 테스트할 수 있도록
 * [정규화된 얼굴 패치 픽셀 벡터 + ML Kit 랜드마크 기하학 비율] 하이브리드 특징 벡터를 사용합니다.
 * 추후 정밀한 상용 수준 인식이 필요할 경우 MobileFaceNet(.tflite) 모델로 교체하기 쉽도록 분리되어 있습니다.
 *
 * @author 윤명준 (MJ Yune)
 */
object FaceEmbedder {

    private const val PATCH_SIZE = 24

    /**
     * 검출된 얼굴(Face)과 원본 비트맵에서 L2 정규화된 특징 벡터를 추출합니다.
     */
    fun extractEmbedding(sourceBitmap: Bitmap, face: Face): FloatArray? {
        val box = clampRect(face.boundingBox, sourceBitmap.width, sourceBitmap.height)
        if (box.width() < 20 || box.height() < 20) return null

        val cropped = Bitmap.createBitmap(sourceBitmap, box.left, box.top, box.width(), box.height())
        val scaled = Bitmap.createScaledBitmap(cropped, PATCH_SIZE, PATCH_SIZE, true)
        if (cropped != sourceBitmap) cropped.recycle()

        // 1. 조명 변화에 둔감하도록 그레이스케일 패치의 평균=0, 표준편차=1 정규화 수행
        val pixelCount = PATCH_SIZE * PATCH_SIZE
        val grayPixels = FloatArray(pixelCount)
        var sum = 0.0
        for (y in 0 until PATCH_SIZE) {
            for (x in 0 until PATCH_SIZE) {
                val pixel = scaled.getPixel(x, y)
                val lum = 0.299f * Color.red(pixel) + 0.587f * Color.green(pixel) + 0.114f * Color.blue(pixel)
                grayPixels[y * PATCH_SIZE + x] = lum
                sum += lum
            }
        }
        scaled.recycle()

        val mean = (sum / pixelCount).toFloat()
        var varianceSum = 0.0
        for (v in grayPixels) {
            val diff = v - mean
            varianceSum += diff * diff
        }
        val std = sqrt((varianceSum / pixelCount).coerceAtLeast(1.0)).toFloat()

        // 2. ML Kit 랜드마크 기반 기하학적 비율 특징 추출 (가중치 적용)
        val geoFeatures = extractLandmarkRatios(face, box)

        val combined = FloatArray(pixelCount + geoFeatures.size)
        for (i in 0 until pixelCount) {
            combined[i] = (grayPixels[i] - mean) / std
        }
        val geoWeight = 4.0f
        for (j in geoFeatures.indices) {
            combined[pixelCount + j] = geoFeatures[j] * geoWeight
        }

        return l2Normalize(combined)
    }

    /**
     * 두 L2 정규화 벡터 간의 코사인 유사도(-1.0 ~ 1.0)를 계산합니다.
     */
    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
        }
        return dot.coerceIn(-1f, 1f)
    }

    private fun extractLandmarkRatios(face: Face, box: Rect): FloatArray {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position

        val w = box.width().toFloat().coerceAtLeast(1f)
        val h = box.height().toFloat().coerceAtLeast(1f)

        val eyeDist = if (leftEye != null && rightEye != null) {
            hypot(rightEye.x - leftEye.x, rightEye.y - leftEye.y) / w
        } else 0.4f

        val eyeToNose = if (leftEye != null && rightEye != null && nose != null) {
            val midEyeY = (leftEye.y + rightEye.y) / 2f
            (nose.y - midEyeY) / h
        } else 0.25f

        val mouthWidth = if (mouthLeft != null && mouthRight != null) {
            hypot(mouthRight.x - mouthLeft.x, mouthRight.y - mouthLeft.y) / w
        } else 0.35f

        val noseToMouth = if (nose != null && mouthLeft != null && mouthRight != null) {
            val midMouthY = (mouthLeft.y + mouthRight.y) / 2f
            (midMouthY - nose.y) / h
        } else 0.2f

        val aspectRatio = w / h

        return floatArrayOf(eyeDist, eyeToNose, mouthWidth, noseToMouth, aspectRatio)
    }

    private fun l2Normalize(vec: FloatArray): FloatArray {
        var normSq = 0.0
        for (v in vec) normSq += v * v
        val norm = sqrt(normSq.coerceAtLeast(1e-12)).toFloat()
        return FloatArray(vec.size) { vec[it] / norm }
    }

    private fun clampRect(rect: Rect, maxW: Int, maxH: Int): Rect {
        val left = rect.left.coerceIn(0, (maxW - 1).coerceAtLeast(0))
        val top = rect.top.coerceIn(0, (maxH - 1).coerceAtLeast(0))
        val right = rect.right.coerceIn(left, maxW)
        val bottom = rect.bottom.coerceIn(top, maxH)
        return Rect(left, top, right, bottom)
    }
}
