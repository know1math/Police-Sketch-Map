package com.example.data.util

import com.example.data.model.SketchElement
import com.example.data.model.PersonMarker
import com.example.data.model.DistanceLine
import com.example.data.model.SignaturePoint
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object JsonHelper {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun serializeSketchElements(elements: List<SketchElement>): String {
        val type = Types.newParameterizedType(List::class.java, SketchElement::class.java)
        val adapter = moshi.adapter<List<SketchElement>>(type)
        return adapter.toJson(elements)
    }

    fun deserializeSketchElements(json: String?): List<SketchElement> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = Types.newParameterizedType(List::class.java, SketchElement::class.java)
            val adapter = moshi.adapter<List<SketchElement>>(type)
            adapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun serializePersonMarkers(markers: List<PersonMarker>): String {
        val type = Types.newParameterizedType(List::class.java, PersonMarker::class.java)
        val adapter = moshi.adapter<List<PersonMarker>>(type)
        return adapter.toJson(markers)
    }

    fun deserializePersonMarkers(json: String?): List<PersonMarker> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = Types.newParameterizedType(List::class.java, PersonMarker::class.java)
            val adapter = moshi.adapter<List<PersonMarker>>(type)
            adapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun serializeDistanceLines(lines: List<DistanceLine>): String {
        val type = Types.newParameterizedType(List::class.java, DistanceLine::class.java)
        val adapter = moshi.adapter<List<DistanceLine>>(type)
        return adapter.toJson(lines)
    }

    fun deserializeDistanceLines(json: String?): List<DistanceLine> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = Types.newParameterizedType(List::class.java, DistanceLine::class.java)
            val adapter = moshi.adapter<List<DistanceLine>>(type)
            adapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun serializeSignaturePoints(points: List<SignaturePoint>): String {
        val type = Types.newParameterizedType(List::class.java, SignaturePoint::class.java)
        val adapter = moshi.adapter<List<SignaturePoint>>(type)
        return adapter.toJson(points)
    }

    fun deserializeSignaturePoints(json: String?): List<SignaturePoint> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = Types.newParameterizedType(List::class.java, SignaturePoint::class.java)
            val adapter = moshi.adapter<List<SignaturePoint>>(type)
            adapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun serializeDrawingShapes(shapes: List<com.example.data.model.DrawingShape>): String {
        val type = Types.newParameterizedType(List::class.java, com.example.data.model.DrawingShape::class.java)
        val adapter = moshi.adapter<List<com.example.data.model.DrawingShape>>(type)
        return adapter.toJson(shapes)
    }

    fun deserializeDrawingShapes(json: String?): List<com.example.data.model.DrawingShape> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val type = Types.newParameterizedType(List::class.java, com.example.data.model.DrawingShape::class.java)
            val adapter = moshi.adapter<List<com.example.data.model.DrawingShape>>(type)
            adapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
