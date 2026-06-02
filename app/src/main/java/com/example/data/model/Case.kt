package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PointF(val x: Float, val y: Float)

@JsonClass(generateAdapter = true)
data class DrawingShape(
    val id: String,
    val type: String, // "freehand", "line", "arrow", "rect", "circle", "polygon", "text"
    val color: Int = 0xFF000000.toInt(),
    val strokeWidth: Float = 4f,
    val points: List<PointF> = emptyList(),
    val textLabel: String = "",
    val rotation: Float = 0f,
    val scale: Float = 1f,
    val labelSize: Float = 12f
)

@JsonClass(generateAdapter = true)
data class SketchElement(
    val id: String,
    val type: String, // "poc", "road", "house", "building", "tree", "pond", "canal", "river", "bridge", "school", "mosque", "temple", "market", "pole", "railway", "wall", "field", "vehicle"
    var label: String = "", // e.g. "A", "B", "C" or "ক", "খ", "গ"
    var x: Float = 0.5f,
    var y: Float = 0.5f,
    var nameEn: String = "",
    var nameBn: String = "",
    var distanceValue: Float? = null, // e.g. 30.0f
    var distanceUnit: String? = "Yard", // "Meter", "Foot", "Yard", "Gaj"
    var directionFromPoc: String? = "North", // "North", "South", "East", "West", etc.
    var rotation: Float = 0f,
    var scale: Float = 1f,
    var labelOffsetX: Float = 0f,
    var labelOffsetY: Float = 25f,
    var isLabelVisible: Boolean = true,
    var labelTextSize: Float = 12f,
    var isLabelBold: Boolean = true,
    var isHighVisibility: Boolean = true
)

@JsonClass(generateAdapter = true)
data class PersonMarker(
    val id: String,
    val type: String, // "Witness-1", "Witness-2", "Witness-3", "Victim", "Accused", "Deceased"
    var label: String = "",
    var x: Float = 0.5f,
    var y: Float = 0.5f,
    var nameEn: String = "",
    var nameBn: String = "",
    var rotation: Float = 0f,
    var scale: Float = 1f,
    var labelOffsetX: Float = 0f,
    var labelOffsetY: Float = 25f,
    var isLabelVisible: Boolean = true
)

@JsonClass(generateAdapter = true)
data class DistanceLine(
    val id: String,
    val fromId: String,
    val toId: String,
    val distanceValue: Float,
    val unit: String // "Meter", "Foot", "Yard", "Gaj"
)

@JsonClass(generateAdapter = true)
data class SignaturePoint(
    val x: Float,
    val y: Float,
    val isMoveTo: Boolean = false
)

@Entity(tableName = "cases")
data class Case(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val policeStation: String = "",
    val caseNumber: String = "",
    val gdNumber: String = "",
    val caseDate: String = "",
    val sectionsOfLaw: String = "",
    val ioName: String = "",
    val ioRank: String = "",
    val ioForceNumber: String = "",
    val district: String = "",
    val division: String = "",
    val details: String = "",
    val crimeTemplate: String = "Murder", // e.g., "Murder", "Robbery", "Dacoity", "Theft", "Burglary", "Riot", "Arson", "Rape", "Kidnapping", "Accident"
    
    // GPS Attributes
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val elevation: Double = 0.0,
    val gpsTimestamp: Long = 0L,
    
    // Serialized Lists
    val sketchElementsJson: String = "[]",
    val personMarkersJson: String = "[]",
    val distanceLinesJson: String = "[]",
    val signaturePointsJson: String = "[]",
    
    // Language Preference and workflow state
    val language: String = "English", // "English" or "Bengali"
    var status: String = "Draft", // "Draft", "Submitted", "Approved"
    var supervisorRemarks: String = "",
    val creationTimestamp: Long = System.currentTimeMillis()
)
