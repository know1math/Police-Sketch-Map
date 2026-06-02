package com.example.data.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import com.example.data.model.Case
import com.example.data.model.DistanceLine
import com.example.data.model.PersonMarker
import com.example.data.model.SketchElement
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    /**
     * Generates a printable A4 PDF (595 x 842 points) of the Crime Scene Map and report.
     * Saves the PDF to the app's cache directory or external files and returns the File.
     */
    fun generateCourtReadyPdf(
        context: Context,
        case: Case,
        elements: List<SketchElement>,
        markers: List<PersonMarker>,
        lines: List<DistanceLine>
    ): File {
        val pdfDocument = PdfDocument()
        
        // A4 Paper Size in Pixels at 72 DPI is 595 x 842
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val isBn = case.language == "Bengali"
        val labeledElems = PoliceSketchFormatter.assignLabels(elements, isBn)
        val indexList = PoliceSketchFormatter.generateIndex(labeledElems, isBn)
        val explanationText = PoliceSketchFormatter.generateExplanation(labeledElems, isBn)
        val peopleExplanationStr = PoliceSketchFormatter.generatePeopleExplanation(markers, isBn)

        // Paints
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            isAntiAlias = true
        }
        
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val subHeaderPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 9f
            isAntiAlias = true
            isFakeBoldText = true
        }

        // Draw Border
        val borderPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(20f, 20f, 575f, 822f, borderPaint)

        // --- 1. CASE DETAILS HEADER ---
        canvas.drawText(
            if (isBn) "বাংলাদেশ পুলিশ - ফৌজদারি মামলার মানচিত্র" else "BANGLADESH POLICE - CRIME SCENE SKETCH MAP",
            40f, 40f, headerPaint
        )
        
        // Horizontal separator line
        canvas.drawLine(40f, 48f, 555f, 48f, borderPaint)

        // Case Info Grid (Two column text layout)
        val row1Y = 65f
        val col1X = 40f
        val col2X = 300f
        
        canvas.drawText(
            if (isBn) "থানা: ${case.policeStation.ifEmpty { "N/A" }}" else "Police Station: ${case.policeStation.ifEmpty { "N/A" }}",
            col1X, row1Y, textPaint
        )
        canvas.drawText(
            if (isBn) "মামলা নম্বর: ${case.caseNumber.ifEmpty { "N/A" }}" else "Case Number: ${case.caseNumber.ifEmpty { "N/A" }}",
            col2X, row1Y, textPaint
        )

        val row2Y = 80f
        canvas.drawText(
            if (isBn) "জিডি নম্বর: ${case.gdNumber.ifEmpty { "N/A" }}" else "General Diary (GD) No: ${case.gdNumber.ifEmpty { "N/A" }}",
            col1X, row2Y, textPaint
        )
        canvas.drawText(
            if (isBn) "মামলার তারিখ: ${case.caseDate.ifEmpty { "N/A" }}" else "Case Date: ${case.caseDate.ifEmpty { "N/A" }}",
            col2X, row2Y, textPaint
        )

        val row3Y = 95f
        canvas.drawText(
            if (isBn) "আইনের ধারা: ${case.sectionsOfLaw.ifEmpty { "N/A" }}" else "Sections of Law: ${case.sectionsOfLaw.ifEmpty { "N/A" }}",
            col1X, row3Y, textPaint
        )
        canvas.drawText(
            if (isBn) "অপরাধের ধরন: ${case.crimeTemplate}" else "Crime Type: ${case.crimeTemplate}",
            col2X, row3Y, textPaint
        )

        val row4Y = 110f
        canvas.drawText(
            if (isBn) "তদন্তকারী কর্মকর্তা: ${case.ioName} (${case.ioRank}, নম্বর: ${case.ioForceNumber})" 
            else "Investigating Officer: ${case.ioName} (${case.ioRank}, No: ${case.ioForceNumber})",
            col1X, row4Y, textPaint
        )
        canvas.drawText(
            if (isBn) "জেলা: ${case.district.ifEmpty { "N/A" }} (${case.division})" 
            else "District: ${case.district.ifEmpty { "N/A" }} (${case.division})",
            col2X, row4Y, textPaint
        )

        // GPS info row
        val row5Y = 125f
        canvas.drawText(
            if (isBn) "জিপিএস অবস্থান - অক্ষাংশ: ${case.latitude}, দ্রাঘিমাংশ: ${case.longitude}, উচ্চতা: ${case.elevation} মি"
            else "GPS Location - Lat: ${case.latitude}, Lng: ${case.longitude}, Elev: ${case.elevation}m",
            col1X, row5Y, subHeaderPaint
        )

        // Canvas Block Border for Sketch Map
        canvas.drawLine(40f, 135f, 555f, 135f, borderPaint)

        // --- 2. SKETCH PLOT CANVAS (Rect: 40f, 145f -> 555f, 445f (Height 300px)) ---
        val sketchLeft = 40f
        val sketchTop = 145f
        val sketchWidth = 515f
        val sketchHeight = 300f
        val sketchRight = sketchLeft + sketchWidth
        val sketchBottom = sketchTop + sketchHeight

        val sketchGridPaint = Paint().apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 0.5f
        }
        
        // Draw map frame
        canvas.drawRect(sketchLeft, sketchTop, sketchRight, sketchBottom, borderPaint)
        
        // Draw grid lines inside
        for (i in 1..4) {
            val y = sketchTop + (sketchHeight / 5) * i
            canvas.drawLine(sketchLeft, y, sketchRight, y, sketchGridPaint)
        }
        for (i in 1..4) {
            val x = sketchLeft + (sketchWidth / 5) * i
            canvas.drawLine(x, sketchTop, x, sketchBottom, sketchGridPaint)
        }

        // --- DRAW ELEMENTS ON MAP CANVAS ---
        val fillPaint = Paint().apply {
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        
        val strokePaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }

        labeledElems.forEach { elem ->
            val px = sketchLeft + elem.x * sketchWidth
            val py = sketchTop + elem.y * sketchHeight

            // Skip drawing if outside bounding box safely
            if (px < sketchLeft || px > sketchRight || py < sketchTop || py > sketchBottom) return@forEach

            canvas.save()
            // Scale and rotate the landmark around its anchor point (px, py)
            canvas.scale(elem.scale, elem.scale, px, py)
            canvas.rotate(elem.rotation, px, py)

            // Visual representation depending on element type
            when (elem.type.lowercase()) {
                "poc" -> {
                    // Crime Scene - Drastic Target Circle
                    fillPaint.color = Color.RED
                    canvas.drawCircle(px, py, 10f, fillPaint)
                    strokePaint.color = Color.WHITE
                    canvas.drawCircle(px, py, 6f, strokePaint)
                }
                "road" -> {
                    // Gray Banner
                    fillPaint.color = Color.argb(120, 128, 128, 128)
                    canvas.drawRect(px - 25f, py - 10f, px + 25f, py + 10f, fillPaint)
                    strokePaint.color = Color.BLACK
                    canvas.drawRect(px - 25f, py - 10f, px + 25f, py + 10f, strokePaint)
                }
                "house", "building" -> {
                    // House Icon Rectangle/Triangle
                    fillPaint.color = Color.argb(120, 139, 69, 19)
                    canvas.drawRect(px - 14f, py - 7f, px + 14f, py + 14f, fillPaint)
                    strokePaint.color = Color.BLACK
                    canvas.drawRect(px - 14f, py - 7f, px + 14f, py + 14f, strokePaint)
                    
                    // Roof
                    val path = Path().apply {
                        moveTo(px - 16f, py - 7f)
                        lineTo(px + 16f, py - 7f)
                        lineTo(px, py - 18f)
                        close()
                    }
                    fillPaint.color = Color.argb(200, 205, 92, 92)
                    canvas.drawPath(path, fillPaint)
                    canvas.drawPath(path, strokePaint)
                }
                "tree" -> {
                    // Tree trunk and green leaves
                    fillPaint.color = Color.argb(200, 34, 139, 34)
                    canvas.drawCircle(px, py - 6f, 10f, fillPaint)
                    fillPaint.color = Color.argb(255, 139, 69, 19)
                    canvas.drawRect(px - 2.5f, py + 4f, px + 2.5f, py + 12f, fillPaint)
                    strokePaint.color = Color.BLACK
                    canvas.drawCircle(px, py - 6f, 10f, strokePaint)
                }
                "pond", "river", "canal" -> {
                    // Water Body Blue Oval
                    fillPaint.color = Color.argb(120, 30, 144, 255)
                    canvas.drawOval(android.graphics.RectF(px - 20f, py - 12f, px + 20f, py + 12f), fillPaint)
                    strokePaint.color = Color.BLUE
                    canvas.drawOval(android.graphics.RectF(px - 20f, py - 12f, px + 20f, py + 12f), strokePaint)
                }
                "north_arrow" -> {
                    // Draggable compass symbol inside canvas
                    val compassPaint = Paint().apply {
                        color = Color.rgb(0, 51, 102)
                        strokeWidth = 2f
                        style = Paint.Style.STROKE
                        isAntiAlias = true
                    }
                    canvas.drawCircle(px, py, 14f, compassPaint)
                    val arrowPath = Path().apply {
                        moveTo(px, py - 11f)
                        lineTo(px - 4f, py + 7f)
                        lineTo(px, py + 2f)
                        lineTo(px + 4f, py + 7f)
                        close()
                    }
                    val fillC = Paint().apply {
                        color = Color.rgb(0, 51, 102)
                        style = Paint.Style.FILL
                        isAntiAlias = true
                    }
                    canvas.drawPath(arrowPath, fillC)
                    val cpText = Paint().apply {
                        color = Color.rgb(0, 51, 102)
                        textSize = 8f
                        isFakeBoldText = true
                        isAntiAlias = true
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText(if (isBn) "উ" else "N", px, py - 14f, cpText)
                }
                "vehicle" -> {
                    // Police style vehicle representation box
                    fillPaint.color = Color.argb(180, 46, 64, 83)
                    canvas.drawRect(px - 18f, py - 9f, px + 18f, py + 9f, fillPaint)
                    strokePaint.color = Color.BLACK
                    canvas.drawRect(px - 18f, py - 9f, px + 18f, py + 9f, strokePaint)
                    // Wheels
                    fillPaint.color = Color.BLACK
                    canvas.drawRect(px - 12f, py - 11f, px - 6f, py - 9f, fillPaint)
                    canvas.drawRect(px + 6f, py - 11f, px + 12f, py - 9f, fillPaint)
                    canvas.drawRect(px - 12f, py + 9f, px - 6f, py + 11f, fillPaint)
                    canvas.drawRect(px + 6f, py + 9f, px + 12f, py + 11f, fillPaint)
                }
                else -> {
                    // Default marker representation (Diamond)
                    fillPaint.color = Color.argb(120, 70, 130, 180)
                    val path = Path().apply {
                        moveTo(px, py - 12f)
                        lineTo(px + 12f, py)
                        lineTo(px, py + 12f)
                        lineTo(px - 12f, py)
                        close()
                    }
                    canvas.drawPath(path, fillPaint)
                    strokePaint.color = Color.BLACK
                    canvas.drawPath(path, strokePaint)
                }
            }

            canvas.restore()

            // Draw alphabetical Map Label outside the scale/rotation block so text reads horizontally
            if (elem.isLabelVisible) {
                val lx = px + elem.labelOffsetX
                val ly = py + elem.labelOffsetY

                if (elem.isHighVisibility) {
                    val labelBgPaint = Paint().apply {
                        color = Color.WHITE
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(lx - 12f, ly - elem.labelTextSize + 2f, lx + 12f, ly + 2f, labelBgPaint)
                    val labelBorderPaint = Paint().apply {
                        color = Color.LTGRAY
                        strokeWidth = 0.5f
                        style = Paint.Style.STROKE
                    }
                    canvas.drawRect(lx - 12f, ly - elem.labelTextSize + 2f, lx + 12f, ly + 2f, labelBorderPaint)
                }

                val labelPaint = Paint().apply {
                    color = Color.BLACK
                    textSize = elem.labelTextSize
                    isFakeBoldText = elem.isLabelBold
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(elem.label, lx, ly, labelPaint)
            }
        }

        // Draw Person Markers
        markers.forEach { m ->
            val px = sketchLeft + m.x * sketchWidth
            val py = sketchTop + m.y * sketchHeight
            if (px < sketchLeft || px > sketchRight || py < sketchTop || py > sketchBottom) return@forEach

            canvas.save()
            canvas.scale(m.scale, m.scale, px, py)
            canvas.rotate(m.rotation, px, py)

            // Yellowish Circle with Black Label
            fillPaint.color = Color.argb(230, 255, 215, 0)
            canvas.drawCircle(px, py, 9f, fillPaint)
            strokePaint.color = Color.BLACK
            canvas.drawCircle(px, py, 9f, strokePaint)

            canvas.restore()

            if (m.isLabelVisible) {
                val lx = px + m.labelOffsetX
                val ly = py + m.labelOffsetY

                val pLabelPaint = Paint().apply {
                    color = Color.BLACK
                    textSize = 8f
                    isFakeBoldText = true
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(m.label, lx, ly, pLabelPaint)
            }
        }

        // --- DRAW ADVANCED VECTOR DRAWINGS / ANNOTATIONS SHAPES ---
        val drawingShapes = JsonHelper.deserializeDrawingShapes(case.details)
        drawingShapes.forEach { shape ->
            val dPaint = Paint().apply {
                color = shape.color
                strokeWidth = shape.strokeWidth
                style = if (shape.type.lowercase() == "text") Paint.Style.FILL else Paint.Style.STROKE
                isAntiAlias = true
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            when (shape.type.lowercase()) {
                "freehand" -> {
                    if (shape.points.size >= 2) {
                        val path = Path()
                        path.moveTo(sketchLeft + shape.points[0].x * sketchWidth, sketchTop + shape.points[0].y * sketchHeight)
                        shape.points.drop(1).forEach { pt ->
                            path.lineTo(sketchLeft + pt.x * sketchWidth, sketchTop + pt.y * sketchHeight)
                        }
                        canvas.drawPath(path, dPaint)
                    }
                }
                "polyline", "polygon" -> {
                    if (shape.points.size >= 2) {
                        val path = Path()
                        path.moveTo(sketchLeft + shape.points[0].x * sketchWidth, sketchTop + shape.points[0].y * sketchHeight)
                        shape.points.drop(1).forEach { pt ->
                            path.lineTo(sketchLeft + pt.x * sketchWidth, sketchTop + pt.y * sketchHeight)
                        }
                        if (shape.type.lowercase() == "polygon") {
                            path.close()
                        }
                        canvas.drawPath(path, dPaint)
                    }
                }
                "line" -> {
                    if (shape.points.size >= 2) {
                        val p1 = shape.points[0]
                        val p2 = shape.points[1]
                        canvas.drawLine(
                            sketchLeft + p1.x * sketchWidth,
                            sketchTop + p1.y * sketchHeight,
                            sketchLeft + p2.x * sketchWidth,
                            sketchTop + p2.y * sketchHeight,
                            dPaint
                        )
                    }
                }
                "arrow" -> {
                    if (shape.points.size >= 2) {
                        val p1 = shape.points[0]
                        val p2 = shape.points[1]
                        val x1 = sketchLeft + p1.x * sketchWidth
                        val y1 = sketchTop + p1.y * sketchHeight
                        val x2 = sketchLeft + p2.x * sketchWidth
                        val y2 = sketchTop + p2.y * sketchHeight

                        canvas.drawLine(x1, y1, x2, y2, dPaint)

                        // Draw arrow head
                        val angle = Math.atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
                        val arrowLength = 8f
                        val arrowAngle = Math.PI / 6
                        val headPath = Path().apply {
                            moveTo(x2, y2)
                            lineTo(
                                (x2 - arrowLength * Math.cos(angle - arrowAngle)).toFloat(),
                                (y2 - arrowLength * Math.sin(angle - arrowAngle)).toFloat()
                            )
                            lineTo(
                                (x2 - arrowLength * Math.cos(angle + arrowAngle)).toFloat(),
                                (y2 - arrowLength * Math.sin(angle + arrowAngle)).toFloat()
                            )
                            close()
                        }
                        val fillHead = Paint().apply {
                            color = shape.color
                            style = Paint.Style.FILL
                            isAntiAlias = true
                        }
                        canvas.drawPath(headPath, fillHead)
                    }
                }
                "rect" -> {
                    if (shape.points.size >= 2) {
                        val p1 = shape.points[0]
                        val p2 = shape.points[1]
                        val lx = sketchLeft + p1.x * sketchWidth
                        val ly = sketchTop + p1.y * sketchHeight
                        val rx = sketchLeft + p2.x * sketchWidth
                        val ry = sketchTop + p2.y * sketchHeight
                        canvas.drawRect(
                            Math.min(lx, rx), Math.min(ly, ry),
                            Math.max(lx, rx), Math.max(ly, ry),
                            dPaint
                        )
                    }
                }
                "circle" -> {
                    if (shape.points.size >= 2) {
                        val p1 = shape.points[0]
                        val p2 = shape.points[1]
                        val cx = sketchLeft + p1.x * sketchWidth
                        val cy = sketchTop + p1.y * sketchHeight
                        val px = sketchLeft + p2.x * sketchWidth
                        val py = sketchTop + p2.y * sketchHeight
                        val radius = Math.sqrt(((px - cx) * (px - cx) + (py - cy) * (py - cy)).toDouble()).toFloat()
                        canvas.drawCircle(cx, cy, radius, dPaint)
                    }
                }
                "text" -> {
                    if (shape.points.isNotEmpty()) {
                        val p = shape.points[0]
                        val textPaint = Paint().apply {
                            color = shape.color
                            textSize = shape.labelSize
                            isAntiAlias = true
                        }
                        canvas.drawText(
                            shape.textLabel,
                            sketchLeft + p.x * sketchWidth,
                            sketchTop + p.y * sketchHeight,
                            textPaint
                        )
                    }
                }
            }
        }

        // Draw Custom Distance Lines
        lines.forEach { line ->
            val fromNode = labeledElems.firstOrNull { it.id == line.fromId } ?: markers.firstOrNull { it.id == line.fromId }
            val toNode = labeledElems.firstOrNull { it.id == line.toId } ?: markers.firstOrNull { it.id == line.toId }

            if (fromNode != null && toNode != null) {
                val fX = when (fromNode) {
                    is SketchElement -> fromNode.x
                    is PersonMarker -> fromNode.x
                    else -> 0.5f
                }
                val fY = when (fromNode) {
                    is SketchElement -> fromNode.y
                    is PersonMarker -> fromNode.y
                    else -> 0.5f
                }
                val tX = when (toNode) {
                    is SketchElement -> toNode.x
                    is PersonMarker -> toNode.x
                    else -> 0.5f
                }
                val tY = when (toNode) {
                    is SketchElement -> toNode.y
                    is PersonMarker -> toNode.y
                    else -> 0.5f
                }

                val x1 = sketchLeft + fX * sketchWidth
                val y1 = sketchTop + fY * sketchHeight
                val x2 = sketchLeft + tX * sketchWidth
                val y2 = sketchTop + tY * sketchHeight

                val linePaint = Paint().apply {
                    color = Color.BLUE
                    strokeWidth = 1f
                    style = Paint.Style.STROKE
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f, 5f), 0f)
                }
                canvas.drawLine(x1, y1, x2, y2, linePaint)

                // Label center offset of the dotted line
                val mX = (x1 + x2) / 2
                val mY = (y1 + y2) / 2
                val dstStr = "${line.distanceValue.toInt()} ${if (isBn) translateUnitBn(line.unit) else line.unit.lowercase()}"
                
                val textBgPaint = Paint().apply { color = Color.WHITE }
                canvas.drawRect(mX - 18f, mY - 6f, mX + 18f, mY + 6f, textBgPaint)
                
                val measurePaint = Paint().apply {
                    color = Color.BLUE
                    textSize = 7f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(dstStr, mX, mY + 2.5f, measurePaint)
            }
        }

        // --- DRAW NORTH ARROW INSIDE CANVAS FRAME (Top Right) ---
        val arrowX = sketchRight - 28f
        val arrowY = sketchTop + 28f
        
        val arrowPaint = Paint().apply {
            color = Color.rgb(0, 51, 102) // Police Blue
            strokeWidth = 2f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        // North direction label Text
        val arrowTextPaint = Paint().apply {
            color = Color.rgb(0, 51, 102)
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        
        canvas.drawCircle(arrowX, arrowY, 15f, arrowPaint)
        
        val arrowPath = Path().apply {
            moveTo(arrowX, arrowY - 12f) // Tip
            lineTo(arrowX - 4f, arrowY + 8f)  // Left wing
            lineTo(arrowX, arrowY + 3f)   // Center groove
            lineTo(arrowX + 4f, arrowY + 8f)   // Right wing
            close()
        }
        val fillArrowPaint = Paint().apply {
            color = Color.rgb(0, 51, 102)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawPath(arrowPath, fillArrowPaint)
        canvas.drawText(if (isBn) "উ" else "N", arrowX, arrowY - 14f, arrowTextPaint)

        // --- 3. AUTO INDEX TABLE (Left pane, Y range: 455f -> 615f (Height 160px)) ---
        val indexTop = 455f
        val textCol1 = 40f
        val textCol2 = 300f
        
        canvas.drawText(
            if (isBn) "খসড়া সূচিপত্র (Auto Index):" else "Index of Map Landmarks:",
            textCol1, indexTop, subHeaderPaint
        )
        
        var currentY = indexTop + 14f
        // Draw column 1 of Index list
        val maxRows = 8
        indexList.take(maxRows).forEachIndexed { i, idxStr ->
            canvas.drawText(idxStr, textCol1 + 10f, currentY + (i * 12f), textPaint)
        }
        
        // Draw column 2 of Index list if long
        if (indexList.size > maxRows) {
            indexList.drop(maxRows).take(maxRows).forEachIndexed { i, idxStr ->
                canvas.drawText(idxStr, textCol2, currentY + (i * 12f), textPaint)
            }
        }

        // Separation border
        canvas.drawLine(40f, 565f, 555f, 565f, borderPaint)

        // --- 4. AUTO NARRATIVE SKETCH EXPLANATION (Y range: 575f -> 695f) ---
        val expTop = 575f
        canvas.drawText(
            if (isBn) "ঘটনাস্থলের খসড়া বিবরণ (Narrative Explanation):" else "Court Narrative Sketch Explanation:",
            textCol1, expTop, subHeaderPaint
        )

        // Word wrap long narrative descriptions
        val words = (explanationText + " " + peopleExplanationStr).split(" ")
        var lineBuilder = StringBuilder()
        var expY = expTop + 16f
        
        words.forEach { word ->
            val tempLine = if (lineBuilder.isEmpty()) word else "${lineBuilder} $word"
            val width = textPaint.measureText(tempLine)
            if (width > 500f) {
                canvas.drawText(lineBuilder.toString(), textCol1, expY, textPaint)
                expY += 12f
                lineBuilder = java.lang.StringBuilder(word)
            } else {
                lineBuilder = java.lang.StringBuilder(tempLine)
            }
        }
        if (lineBuilder.isNotEmpty()) {
            canvas.drawText(lineBuilder.toString(), textCol1, expY, textPaint)
            expY += 12f
        }

        // Separation border
        canvas.drawLine(40f, 695f, 555f, 695f, borderPaint)

        // --- 5. ENDORSEMENTS & DIGITAL SIGNATURE (Y range: 705f -> 805f) ---
        val signTop = 705f
        canvas.drawText(
            if (isBn) "তদন্তকারী কর্মকর্তার দস্তখত (Officer Endorsement):" else "Signature of Investigating Officer (Endorsement):",
            textCol1, signTop, subHeaderPaint
        )

        // Render vector points signature
        val sigPoints = JsonHelper.deserializeSignaturePoints(case.signaturePointsJson)
        if (sigPoints.isNotEmpty()) {
            // Draw into a bounded signature square
            val sigBoxLeft = 380f
            val sigBoxTop = 715f
            val sigBoxWidth = 140f
            val sigBoxHeight = 65f
            
            // Signature Box Frame
            val sPaint = Paint().apply {
                color = Color.LTGRAY
                style = Paint.Style.STROKE
                strokeWidth = 0.5f
            }
            canvas.drawRect(sigBoxLeft, sigBoxTop, sigBoxLeft + sigBoxWidth, sigBoxTop + sigBoxHeight, sPaint)
            
            val signaturePath = Path()
            var isFirst = true
            sigPoints.forEach { point ->
                // Coordinates mapped from percent to bounding box coordinates
                val sx = sigBoxLeft + point.x * sigBoxWidth
                val sy = sigBoxTop + point.y * sigBoxHeight
                if (isFirst || point.isMoveTo) {
                    signaturePath.moveTo(sx, sy)
                    isFirst = false
                } else {
                    signaturePath.lineTo(sx, sy)
                }
            }

            val sigPaint = Paint().apply {
                color = Color.BLUE
                style = Paint.Style.STROKE
                strokeWidth = 2f
                isAntiAlias = true
            }
            canvas.drawPath(signaturePath, sigPaint)
        }

        // Officer Designation Details Name & Date on the left of Signature
        val labelY = 730f
        canvas.drawText(
            if (isBn) "তদন্তকারী কর্মকর্তা: ${case.ioName}" else "IO Name: ${case.ioName}",
            textCol1, labelY, textPaint
        )
        canvas.drawText(
            if (isBn) "পদবি / ফোর্স নং: ${case.ioRank} / ${case.ioForceNumber}" else "Rank / Force No: ${case.ioRank} / ${case.ioForceNumber}",
            textCol1, labelY + 14f, textPaint
        )
        canvas.drawText(
            if (isBn) "তারিখ ও সময়: ${case.caseDate}" else "Timestamp: ${case.caseDate}",
            textCol1, labelY + 28f, textPaint
        )

        // Finish writing PDF
        pdfDocument.finishPage(page)

        // Save PDF to file and return
        val path = File(context.cacheDir, "PSM_Case_${case.id}.pdf")
        val outputStream = FileOutputStream(path)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.flush()
        outputStream.close()

        return path
    }

    private fun translateUnitBn(unit: String): String {
        return when (unit.lowercase()) {
            "meter" -> "মিটার"
            "foot", "feet" -> "ফুট"
            "yard" -> "ইয়ার্ড"
            "gaj" -> "গজ"
            else -> "গজ"
        }
    }
}
