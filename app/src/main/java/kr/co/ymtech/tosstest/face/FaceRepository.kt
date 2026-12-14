package kr.co.ymtech.tosstest.face

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 로컬에 저장되는 등록 사용자 얼굴 정보
 */
data class RegisteredFace(
    val name: String,
    val embedding: FloatArray,
    val registeredAt: String
)

/**
 * 실시간 얼굴 매칭 결과 모델
 */
data class FaceMatchResult(
    val name: String,
    val similarity: Float,
    val isRecognized: Boolean
)

/**
 * 등록된 얼굴 특징 벡터를 SharedPreferences에 JSON 형태로 저장/조회/삭제하는 저장소
 *
 * @author 윤명준 (MJ Yune)
 */
class FaceRepository(context: Context) {

    private val prefs = context.getSharedPreferences("toss_face_store", Context.MODE_PRIVATE)
    private val keyFaces = "registered_faces_json"
    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.KOREA)

    /**
     * 저장된 모든 얼굴 목록을 불러옵니다.
     */
    fun getAllFaces(): List<RegisteredFace> {
        val raw = prefs.getString(keyFaces, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<RegisteredFace>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val embArr = obj.getJSONArray("embedding")
                val emb = FloatArray(embArr.length()) { idx -> embArr.getDouble(idx).toFloat() }
                list.add(
                    RegisteredFace(
                        name = obj.getString("name"),
                        embedding = emb,
                        registeredAt = obj.optString("registeredAt", "-")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * 새로운 얼굴을 저장합니다. 동일 이름이 이미 있으면 최신 특징 벡터로 덮어씁니다.
     */
    fun saveFace(name: String, embedding: FloatArray): List<RegisteredFace> {
        val current = getAllFaces().filterNot { it.name == name.trim() }.toMutableList()
        current.add(
            0,
            RegisteredFace(
                name = name.trim(),
                embedding = embedding,
                registeredAt = timeFormat.format(Date())
            )
        )
        persist(current)
        return current
    }

    /**
     * 특정 이름의 등록 얼굴을 삭제합니다.
     */
    fun deleteFace(name: String): List<RegisteredFace> {
        val updated = getAllFaces().filterNot { it.name == name }
        persist(updated)
        return updated
    }

    /**
     * 등록된 모든 얼굴을 초기화합니다.
     */
    fun clearAll(): List<RegisteredFace> {
        prefs.remove(keyFaces)
        return emptyList()
    }

    /**
     * 입력된 얼굴 특징 벡터와 저장된 얼굴들을 비교하여 가장 유사한 사용자를 찾습니다.
     */
    fun findBestMatch(embedding: FloatArray, threshold: Float): FaceMatchResult? {
        val faces = getAllFaces()
        if (faces.isEmpty()) return null

        var bestName = "미등록 사용자"
        var bestSim = -1f
        for (face in faces) {
            val sim = FaceEmbedder.cosineSimilarity(embedding, face.embedding)
            if (sim > bestSim) {
                bestSim = sim
                bestName = face.name
            }
        }
        val recognized = bestSim >= threshold
        return FaceMatchResult(
            name = if (recognized) bestName else "미등록 사용자",
            similarity = bestSim.coerceAtLeast(0f),
            isRecognized = recognized
        )
    }

    private fun persist(faces: List<RegisteredFace>) {
        val arr = JSONArray()
        for (face in faces) {
            val obj = JSONObject()
            obj.put("name", face.name)
            obj.put("registeredAt", face.registeredAt)
            val embArr = JSONArray()
            for (v in face.embedding) {
                embArr.put(v.toDouble())
            }
            obj.put("embedding", embArr)
            arr.put(obj)
        }
        prefs.edit().putString(keyFaces, arr.toString()).apply()
    }

    private fun android.content.SharedPreferences.remove(key: String) {
        edit().remove(key).apply()
    }
}
