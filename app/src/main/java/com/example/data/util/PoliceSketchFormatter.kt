package com.example.data.util

import com.example.data.model.SketchElement
import com.example.data.model.PersonMarker

object PoliceSketchFormatter {
    private val ENGLISH_LABELS = listOf(
        "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z"
    )

    private val BENGALI_LABELS = listOf(
        "ক", "খ", "গ", "ঘ", "ঙ", "চ", "ছ", "জ", "ঝ", "ঞ", "ট", "ঠ", "ড", "ঢ", "ণ", "ত", "থ", "দ", "ধ", "ন", "প", "ফ", "ব", "ভ", "ম", "য", "র", "ল", "শ", "ষ", "স", "হ"
    )

    fun getLabel(index: Int, isBengali: Boolean): String {
        val labels = if (isBengali) BENGALI_LABELS else ENGLISH_LABELS
        val safeIndex = index % labels.size
        return labels[safeIndex]
    }

    /**
     * Labels all sketch elements sequentially, keeping the place of occurrence ('poc') as the first item.
     */
    fun assignLabels(elements: List<SketchElement>, isBengali: Boolean): List<SketchElement> {
        val pocElem = elements.firstOrNull { it.type == "poc" }
        val restElems = elements.filter { it.type != "poc" }
        
        val orderedList = mutableListOf<SketchElement>()
        pocElem?.let { orderedList.add(it) }
        orderedList.addAll(restElems)

        return orderedList.mapIndexed { index, element ->
            element.copy(label = getLabel(index, isBengali))
        }
    }

    /**
     * Generates a structural list index (A = Crime Scene...)
     */
    fun generateIndex(labeledElements: List<SketchElement>, isBengali: Boolean): List<String> {
        return labeledElements.map { elem ->
            val name = if (isBengali) {
                if (elem.nameBn.isNotEmpty()) elem.nameBn else translateTypeToBn(elem.type)
            } else {
                if (elem.nameEn.isNotEmpty()) elem.nameEn else translateTypeToEn(elem.type)
            }
            "${elem.label} = $name"
        }
    }

    /**
     * Generates a paragraphs narrative (Sketch Explanation) describing relation from Poc
     */
    fun generateExplanation(labeledElements: List<SketchElement>, isBengali: Boolean): String {
        val poc = labeledElements.firstOrNull { it.type == "poc" } ?: return ""
        val others = labeledElements.filter { it.type != "poc" }

        val builder = java.lang.StringBuilder()
        if (isBengali) {
            val pocName = if (poc.nameBn.isNotEmpty()) poc.nameBn else "ঘটনাস্থল"
            builder.append("${poc.label} $pocName।")
            
            others.forEach { elem ->
                val name = if (elem.nameBn.isNotEmpty()) elem.nameBn else translateTypeToBn(elem.type)
                val directionBn = translateDirectionToBn(elem.directionFromPoc ?: "North")
                val distanceValStr = if (elem.distanceValue != null) "${elem.distanceValue?.toInt()} " else ""
                val unitBn = translateUnitToBn(elem.distanceUnit ?: "Yard")
                
                builder.append(" ${elem.label} একটি $name যা ঘটনাস্থল হতে $distanceValStr$unitBn $directionBn অবস্থিত।")
            }
        } else {
            val pocName = if (poc.nameEn.isNotEmpty()) poc.nameEn else "Place of Occurrence"
            builder.append("${poc.label} is $pocName.")

            others.forEach { elem ->
                val name = if (elem.nameEn.isNotEmpty()) elem.nameEn else translateTypeToEn(elem.type)
                val directionEn = (elem.directionFromPoc ?: "North").lowercase()
                val distanceValStr = if (elem.distanceValue != null) "${elem.distanceValue?.toInt()} " else ""
                val unitEn = (elem.distanceUnit ?: "Yard").lowercase() + "s"
                
                builder.append(" ${elem.label} is a $name situated $distanceValStr$unitEn $directionEn of the place of occurrence.")
            }
        }

        return builder.toString()
    }

    /**
     * Generates explanations for victims and witnesses
     */
    fun generatePeopleExplanation(markers: List<PersonMarker>, isBengali: Boolean): String {
        if (markers.isEmpty()) return ""
        val builder = java.lang.StringBuilder()
        if (isBengali) {
            builder.append("ব্যক্তিবর্গের অবস্থান:")
            markers.forEach { m ->
                val typeBn = when (m.type) {
                    "Witness-1" -> "১ নং সাক্ষী"
                    "Witness-2" -> "২ নং সাক্ষী"
                    "Witness-3" -> "৩ নং সাক্ষী"
                    "Victim" -> "ভিকটিম (ভুক্তভোগী)"
                    "Accused" -> "আসামি"
                    "Deceased" -> "মৃতদেহ"
                    else -> m.type
                }
                val name = if (m.nameBn.isNotEmpty()) " (${m.nameBn})" else ""
                builder.append(" ${m.label} = $typeBn$name।")
            }
        } else {
            builder.append("Positions of Persons:")
            markers.forEach { m ->
                val typeEn = when (m.type) {
                    "Witness-1" -> "Witness-1"
                    "Witness-2" -> "Witness-2"
                    "Witness-3" -> "Witness-3"
                    "Victim" -> "Victim"
                    "Accused" -> "Accused"
                    "Deceased" -> "Deceased"
                    else -> m.type
                }
                val name = if (m.nameEn.isNotEmpty()) " (${m.nameEn})" else ""
                builder.append(" ${m.label} = $typeEn$name;")
            }
        }
        return builder.toString()
    }

    // --- Helper Translations ---

    fun translateTypeToEn(type: String): String {
        return when (type.lowercase()) {
            "poc" -> "Crime Scene"
            "road" -> "Road"
            "house" -> "House"
            "building" -> "Building"
            "tree" -> "Tree"
            "pond" -> "Pond"
            "canal" -> "Canal"
            "river" -> "River"
            "bridge" -> "Bridge"
            "school" -> "School"
            "mosque" -> "Mosque"
            "temple" -> "Temple"
            "market" -> "Market"
            "pole" -> "Electric Pole"
            "railway" -> "Railway Line"
            "wall" -> "Boundary Wall"
            "field" -> "Open Field"
            else -> type.replaceFirstChar { it.uppercase() }
        }
    }

    fun translateTypeToBn(type: String): String {
        return when (type.lowercase()) {
            "poc" -> "ঘটনাস্থল"
            "road" -> "রাস্তা"
            "house" -> "ঘর"
            "building" -> "বিল্ডিং"
            "tree" -> "গাছ"
            "pond" -> "পুকুর"
            "canal" -> "খাল"
            "river" -> "নদী"
            "bridge" -> "ব্রিজ"
            "school" -> "বিদ্যালয়"
            "mosque" -> "মসজিদ"
            "temple" -> "মন্দির"
            "market" -> "বাজার"
            "pole" -> "বৈদ্যুতিক খুঁটি"
            "railway" -> "রেললাইন"
            "wall" -> "সীমানা প্রাচীর"
            "field" -> "খোলা মাঠ"
            else -> type
        }
    }

    private fun translateDirectionToBn(dir: String): String {
        return when (dir.lowercase()) {
            "north" -> "উত্তরে"
            "south" -> "দক্ষিণে"
            "east" -> "পূর্বে"
            "west" -> "পশ্চিমে"
            "north-east", "northeast" -> "উত্তর-পূর্বে"
            "north-west", "northwest" -> "উত্তর-পশ্চিমে"
            "south-east", "southeast" -> "দক্ষিণ-পূর্বে"
            "south-west", "southwest" -> "দক্ষিণ-পশ্চিমে"
            else -> dir
        }
    }

    private fun translateUnitToBn(unit: String): String {
        return when (unit.lowercase()) {
            "meter" -> "মিটার"
            "foot", "feet" -> "ফুট"
            "yard" -> "ইয়ার্ড"
            "gaj" -> "গজ"
            else -> unit
        }
    }
}
