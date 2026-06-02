package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.data.util.PoliceSketchFormatter
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.io.InputStream

enum class CanvasTool {
    Select, Freehand, Line, Arrow, Rectangle, Circle, Polygon
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseEditorScreen(
    crimeCase: Case,
    elements: List<SketchElement>,
    markers: List<PersonMarker>,
    lines: List<DistanceLine>,
    drawings: List<DrawingShape>,
    signaturePoints: List<SignaturePoint>,
    isAiLoading: Boolean,
    gpsStatus: String,
    pdfFile: java.io.File?,
    onDeselected: () -> Unit,
    onLangToggle: () -> Unit,
    onUpdateElementPosition: (id: String, x: Float, y: Float) -> Unit,
    onUpdatePersonPosition: (id: String, x: Float, y: Float) -> Unit,
    onManualUpdateElement: (id: String, nameEn: String, nameBn: String, distVal: Float?, unit: String, dir: String) -> Unit,
    onManualUpdatePerson: (id: String, nameEn: String, nameBn: String) -> Unit,
    onAddElement: (type: String, nameEn: String, nameBn: String) -> Unit,
    onAddPerson: (type: String, nameEn: String, nameBn: String) -> Unit,
    onDeleteElement: (id: String) -> Unit,
    onDeletePerson: (id: String) -> Unit,
    onAddDistanceLine: (fromId: String, toId: String, distVal: Float, unit: String) -> Unit,
    onDeleteDistanceLine: (lineId: String) -> Unit,
    onSaveSignature: (List<SignaturePoint>) -> Unit,
    onClearSignature: () -> Unit,
    onRequestGps: (Context) -> Unit,
    onTriggerVoiceToSketch: (String) -> Unit,
    onTriggerImageToSketch: (Bitmap) -> Unit,
    onUpdateReviewStatus: (status: String, remarks: String) -> Unit,
    onGeneratePdf: (Context) -> Unit,
    onUpdateDrawingShapes: (List<DrawingShape>) -> Unit,
    onUpdateElementVisuals: (id: String, rotation: Float, scale: Float, labelOffsetX: Float, labelOffsetY: Float, isLabelVisible: Boolean, labelTextSize: Float, isLabelBold: Boolean, isHighVisibility: Boolean) -> Unit,
    onUpdatePersonVisuals: (id: String, rotation: Float, scale: Float, labelOffsetX: Float, labelOffsetY: Float, isLabelVisible: Boolean) -> Unit,
    onDuplicateElement: (SketchElement) -> Unit,
    onDuplicatePerson: (PersonMarker) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(1) } // Default to Sketch Map tool (Tab 1)
    
    // Auth role system emulation for testing
    var currentRole by remember { mutableStateOf("Officer") } // "Officer", "Supervisor", "Administrator"

    val isBn = crimeCase.language == "Bengali"

    val tabTitles = if (isBn) {
        listOf("তথ্য ও জিপিএস", "খসড়া স্কেচ ম্যাপ", "এআই ও সূচিপত্র", "দস্তখত ও যাচাই", "পিডিএফ ডাউনলোড")
    } else {
        listOf("Info & GPS", "Sketch Canvas", "AI & Index", "Sign & Review", "Court PDF")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${if (isBn) "মামলা:" else "Case:"} ${crimeCase.caseNumber}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = "${if (isBn) "ধারা:" else "Sections:"} ${crimeCase.sectionsOfLaw}",
                            fontSize = 11.sp,
                            color = PoliceGold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onDeselected,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    // Quick Language Switcher
                    Button(
                        onClick = onLangToggle,
                        colors = ButtonDefaults.buttonColors(containerColor = PoliceGold, contentColor = Color.Black),
                        modifier = Modifier.padding(end = 4.dp).height(38.dp)
                    ) {
                        Text(if (isBn) "English" else "বাংলা", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Simulated secure user shift
                    Box {
                        var expandedRoleMenu by remember { mutableStateOf(false) }
                        Button(
                            onClick = { expandedRoleMenu = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text(currentRole, fontSize = 11.sp)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(
                            expanded = expandedRoleMenu,
                            onDismissRequest = { expandedRoleMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Investigating Officer") },
                                onClick = { currentRole = "Officer"; expandedRoleMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Reviewer Supervisor") },
                                onClick = { currentRole = "Supervisor"; expandedRoleMenu = false }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PoliceNavy)
            )
        },
        bottomBar = {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = PoliceNavy,
                edgePadding = 8.dp
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (selectedTab) {
                0 -> InfoAndGpsTab(
                    crimeCase = crimeCase,
                    gpsStatus = gpsStatus,
                    onRequestGps = { onRequestGps(context) },
                    isBn = isBn
                )
                1 -> SketchCanvasTab(
                    crimeCase = crimeCase,
                    elements = elements,
                    markers = markers,
                    lines = lines,
                    drawings = drawings,
                    onUpdateElementPosition = onUpdateElementPosition,
                    onUpdatePersonPosition = onUpdatePersonPosition,
                    onManualUpdateElement = onManualUpdateElement,
                    onManualUpdatePerson = onManualUpdatePerson,
                    onAddElement = onAddElement,
                    onAddPerson = onAddPerson,
                    onDeleteElement = onDeleteElement,
                    onDeletePerson = onDeletePerson,
                    onAddDistanceLine = onAddDistanceLine,
                    onDeleteDistanceLine = onDeleteDistanceLine,
                    onUpdateDrawingShapes = onUpdateDrawingShapes,
                    onUpdateElementVisuals = onUpdateElementVisuals,
                    onUpdatePersonVisuals = onUpdatePersonVisuals,
                    onDuplicateElement = onDuplicateElement,
                    onDuplicatePerson = onDuplicatePerson,
                    isBn = isBn
                )
                2 -> AiAssistantAndIndexTab(
                    crimeCase = crimeCase,
                    elements = elements,
                    markers = markers,
                    isAiLoading = isAiLoading,
                    gpsStatus = gpsStatus,
                    onTriggerVoiceToSketch = onTriggerVoiceToSketch,
                    onTriggerImageToSketch = onTriggerImageToSketch,
                    isBn = isBn
                )
                3 -> DigitalSignatureTab(
                    crimeCase = crimeCase,
                    signaturePoints = signaturePoints,
                    onSaveSignature = onSaveSignature,
                    onClearSignature = onClearSignature,
                    currentRole = currentRole,
                    onUpdateReviewStatus = onUpdateReviewStatus,
                    isBn = isBn
                )
                4 -> PdfGeneratorTab(
                    crimeCase = crimeCase,
                    pdfFile = pdfFile,
                    onGeneratePdf = { onGeneratePdf(context) },
                    isBn = isBn
                )
            }
        }
    }
}

// ==========================================
// TAB 0: DETAILED INFORMATION & GPS PINS
// ==========================================
@Composable
fun InfoAndGpsTab(
    crimeCase: Case,
    gpsStatus: String,
    onRequestGps: () -> Unit,
    isBn: Boolean
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isBn) "ফৌজদারি থানার মামলার বিবরণ" else "Criminal Case Records Descriptor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    ReadOnlyField(if (isBn) "থানা (Police Station)" else "Police Station", crimeCase.policeStation)
                    ReadOnlyField(if (isBn) "মামলা নং (Case Number)" else "Case Number", crimeCase.caseNumber)
                    ReadOnlyField(if (isBn) "জিডি নম্বর (GD Number)" else "GD Number", crimeCase.gdNumber)
                    ReadOnlyField(if (isBn) "ধারা (Sections of Law)" else "Sections of Law", crimeCase.sectionsOfLaw)
                    ReadOnlyField(if (isBn) "অপরাধের ধরন (Template)" else "Crime Type", crimeCase.crimeTemplate)
                    ReadOnlyField(if (isBn) "তদন্তকারী কর্মকর্তা" else "Investigating Officer", "${crimeCase.ioName} (${crimeCase.ioRank} No: ${crimeCase.ioForceNumber})")
                    ReadOnlyField(if (isBn) "জেলা ও বিভাগ" else "District & Division", "${crimeCase.district}, ${crimeCase.division}")
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isBn) "জিপিএস অবস্থান প্রমাণীকরণ" else "GPS Signal Capture Proof",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isBn) "আদালতে সাক্ষ্য প্রমাণ করার সুবিধার্থে প্রতিটি স্কেচ ম্যাপের সাথে অপরাধের ঘটনাস্থলের অক্ষাংশ, দ্রাঘিমাংশ এবং উচ্চতা যুক্ত মেটাডাটা সংরক্ষণ করা বাধ্যতামূলক।"
                        else "To establish legal validity in court, latitude, longitude, and elevation telemetry are recorded automatically with the rough diagram directly from the scene.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onRequestGps,
                            colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy),
                            modifier = Modifier.testTag("gps_capture_button")
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "জিপিএস অবস্থান পিন করুন" else "Capture GPS Offline")
                        }

                        if (gpsStatus.isNotEmpty()) {
                            Text(
                                text = gpsStatus,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (gpsStatus.contains("Pin") || gpsStatus.contains("Succ")) Color(0xFF137333) else PoliceGold,
                                modifier = Modifier.weight(1f).padding(start = 12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isBn) "অক্ষাংশ (Latitude)" else "Latitude", fontWeight = FontWeight.Medium, fontSize = 11.sp)
                            Text(
                                text = if (crimeCase.latitude == 0.0) "Not Captured" else String.format("%.5f", crimeCase.latitude),
                                fontWeight = FontWeight.Bold,
                                color = if (crimeCase.latitude == 0.0) Color.LightGray else DarkText,
                                fontSize = 15.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isBn) "দ্রাঘিমাংশ (Longitude)" else "Longitude", fontWeight = FontWeight.Medium, fontSize = 11.sp)
                            Text(
                                text = if (crimeCase.longitude == 0.0) "Not Captured" else String.format("%.5f", crimeCase.longitude),
                                fontWeight = FontWeight.Bold,
                                color = if (crimeCase.longitude == 0.0) Color.LightGray else DarkText,
                                fontSize = 15.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isBn) "উচ্চতা (Elevation)" else "Elevation", fontWeight = FontWeight.Medium, fontSize = 11.sp)
                            Text(
                                text = if (crimeCase.elevation == 0.0) "N/A" else String.format("%.1f m", crimeCase.elevation),
                                fontWeight = FontWeight.Bold,
                                color = if (crimeCase.elevation == 0.0) Color.LightGray else DarkText,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReadOnlyField(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = label, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = Color.Gray)
        Text(text = value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DarkText)
        Divider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(top = 4.dp))
    }
}


// ==========================================
// TAB 1: INTERACTIVE SKETCH CANVAS WORKSPACE
// ==========================================
@Composable
fun SketchCanvasTab(
    crimeCase: Case,
    elements: List<SketchElement>,
    markers: List<PersonMarker>,
    lines: List<DistanceLine>,
    drawings: List<DrawingShape>,
    onUpdateElementPosition: (id: String, x: Float, y: Float) -> Unit,
    onUpdatePersonPosition: (id: String, x: Float, y: Float) -> Unit,
    onManualUpdateElement: (id: String, nameEn: String, nameBn: String, distVal: Float?, unit: String, dir: String) -> Unit,
    onManualUpdatePerson: (id: String, nameEn: String, nameBn: String) -> Unit,
    onAddElement: (type: String, nameEn: String, nameBn: String) -> Unit,
    onAddPerson: (type: String, nameEn: String, nameBn: String) -> Unit,
    onDeleteElement: (id: String) -> Unit,
    onDeletePerson: (id: String) -> Unit,
    onAddDistanceLine: (fromId: String, toId: String, distVal: Float, unit: String) -> Unit,
    onDeleteDistanceLine: (lineId: String) -> Unit,
    onUpdateDrawingShapes: (List<DrawingShape>) -> Unit,
    onUpdateElementVisuals: (id: String, rotation: Float, scale: Float, labelOffsetX: Float, labelOffsetY: Float, isLabelVisible: Boolean, labelTextSize: Float, isLabelBold: Boolean, isHighVisibility: Boolean) -> Unit,
    onUpdatePersonVisuals: (id: String, rotation: Float, scale: Float, labelOffsetX: Float, labelOffsetY: Float, isLabelVisible: Boolean) -> Unit,
    onDuplicateElement: (SketchElement) -> Unit,
    onDuplicatePerson: (PersonMarker) -> Unit,
    isBn: Boolean
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedItemForEdit by remember { mutableStateOf<Any?>(null) } // SketchElement or PersonMarker

    // Canvas tools, zoom, grid and history
    var selectedTool by remember { mutableStateOf(CanvasTool.Select) }
    var zoomScale by remember { mutableStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var isGridViewEnabled by remember { mutableStateOf(true) }
    var isSnapToGridOn by remember { mutableStateOf(true) }

    // Drawing options
    var selectedColor by remember { mutableStateOf(0xFF000000.toInt()) }
    var selectedThickness by remember { mutableStateOf(4f) }
    val activePoints = remember { mutableStateListOf<PointF>() }

    // Sequential alphabetical or lexical label format configuration support
    var labelFormat by remember { mutableStateOf(if (isBn) "Bengali" else "English") }

    // Active undo and redo stack histories
    val undoStack = remember { mutableStateListOf<List<DrawingShape>>() }
    val redoStack = remember { mutableStateListOf<List<DrawingShape>>() }

    fun updateDrawingsWithHistory(newDrawings: List<DrawingShape>) {
        undoStack.add(drawings.toList())
        redoStack.clear()
        onUpdateDrawingShapes(newDrawings)
    }

    // Assign labels dynamically based on format chosen (Bengali, English, Numeric)
    fun getLabelString(index: Int, format: String): String {
        return when (format) {
            "Bengali" -> {
                val labels = listOf("ক", "খ", "গ", "ঘ", "ঙ", "চ", "ছ", "জ", "ঝ", "ঞ", "ট", "ঠ", "ড", "ঢ", "ণ", "ত", "থ", "দ", "ধ", "ন", "প", "ফ", "ব", "ভ", "ম", "য", "র", "ল", "শ", "ষ", "স", "হ")
                labels[index % labels.size]
            }
            "Numeric" -> (index + 1).toString()
            else -> {
                val labels = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z")
                labels[index % labels.size]
            }
        }
    }

    val finalElements = remember(elements, labelFormat) {
        elements.mapIndexed { index, elem ->
            elem.copy(label = getLabelString(index, labelFormat))
        }
    }

    val finalMarkers = remember(markers, labelFormat) {
        markers.mapIndexed { index, m ->
            m.copy(label = if (labelFormat == "Bengali") "ব-${index + 1}" else "P-${index + 1}")
        }
    }

    // Helper to snap a relative float relative to a step multiplier (0.05f corresponds to grid boxes)
    fun snap(value: Float, step: Float = 0.05f): Float {
        return (kotlin.math.round(value / step) * step).coerceIn(0.02f, 0.98f)
    }

    // Catalog of symbols for collapsed dock bar
    val physicalSymbols = listOf(
        "road" to ("Road" to "রাস্তা"),
        "house" to ("House" to "ঘর"),
        "building" to ("Building" to "বিল্ডিং"),
        "tree" to ("Tree" to "গাছ"),
        "pond" to ("Pond" to "পুকুর"),
        "canal" to ("Canal" to "খাল"),
        "river" to ("River" to "নদী"),
        "bridge" to ("Bridge" to "ব্রিজ"),
        "mosque" to ("Mosque" to "মসজিদ"),
        "school" to ("School" to "বিদ্যালয়"),
        "market" to ("Market" to "বাজার"),
        "wall" to ("Boundary Wall" to "সীমানা প্রাচীর"),
        "pole" to ("Electric Pole" to "বৈদ্যুতিক খুঁটি"),
        "railway" to ("Railway" to "রেললাইন"),
        "field" to ("Open Field" to "খোলা মাঠ"),
        "north_arrow" to ("North Arrow" to "উত্তর দিক")
    )

    val peopleSymbols = listOf(
        "Witness-1" to ("Witness 1" to "১ নং সাক্ষী"),
        "Witness-2" to ("Witness 2" to "২ নং সাক্ষী"),
        "Witness-3" to ("Witness 3" to "৩ নং সাক্ষী"),
        "Victim" to ("Victim" to "ভিকটিম"),
        "Accused" to ("Accused" to "আসামি"),
        "Deceased" to ("Deceased Body" to "মৃতদেহ"),
        "vehicle" to ("Vehicle Icon" to "যানবাহন")
    )

    var isSymbolTrayExpanded by remember { mutableStateOf(true) }
    var showDistanceLineSheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(6.dp)) {

        // --- SECTION 1: COLLAPSIBLE DOCK ARROW / SYMBOLS DRAWER PANEL ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "ট্যাপ করে অবজেক্ট ম্যাপে যুক্ত করুন" else "Tap Symbols to Instantly Insert",
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy,
                        fontSize = 11.sp
                    )
                    IconButton(
                        onClick = { isSymbolTrayExpanded = !isSymbolTrayExpanded },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (isSymbolTrayExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = PoliceNavy
                        )
                    }
                }

                if (isSymbolTrayExpanded) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(if (isBn) "অবকাঠামো ও ভৌগোলিক উপাদান:" else "Infrastructure & Physical Symbols:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(physicalSymbols) { (type, names) ->
                            val (en, bn) = names
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        onAddElement(type, en, bn)
                                    }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFF1F5F9))
                                        .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (type) {
                                            "road" -> Icons.Default.AddRoad
                                            "house" -> Icons.Default.Home
                                            "building" -> Icons.Default.Apartment
                                            "tree" -> Icons.Default.Park
                                            "pond", "canal", "river" -> Icons.Default.Water
                                            "school" -> Icons.Default.School
                                            "mosque", "temple" -> Icons.Default.Place
                                            "market" -> Icons.Default.Storefront
                                            "pole" -> Icons.Default.FlashOn
                                            "north_arrow" -> Icons.Default.Navigation
                                            else -> Icons.Default.CropLandscape
                                        },
                                        contentDescription = en,
                                        tint = PoliceNavy,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(if (isBn) bn.take(4) else en.take(6), fontSize = 8.sp, fontWeight = FontWeight.Medium, color = Color.DarkGray)
                            }
                        }
                    }

                    Text(if (isBn) "ব্যক্তি ও যানবাহন চিহ্নিতকারী:" else "Persons & Tactical Elements:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(peopleSymbols) { (type, names) ->
                            val (en, bn) = names
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        if (type == "vehicle") {
                                            onAddElement("vehicle", "Vehicle", "যানবাহন")
                                        } else {
                                            onAddPerson(type, en, bn)
                                        }
                                    }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (type == "vehicle") Color(0xFFF1F5F9) else PoliceGold)
                                        .border(1.dp, Color.Black, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (type == "vehicle") Icons.Default.DirectionsCar else Icons.Default.Person,
                                        contentDescription = en,
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(if (isBn) bn.take(4) else en.take(6), fontSize = 8.sp, fontWeight = FontWeight.Medium, color = Color.DarkGray)
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 2: CANVASTOOLS & VECTOR PEN PROPERTIES PANEL ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                // Tool selection chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val tools = listOf(
                        CanvasTool.Select to (Icons.Default.TouchApp to (if (isBn) "নির্বাচন" else "Select")),
                        CanvasTool.Freehand to (Icons.Default.Edit to (if (isBn) "মুক্তহস্ত" else "Free")),
                        CanvasTool.Line to (Icons.Default.Minimize to (if (isBn) "রেখা" else "Line")),
                        CanvasTool.Arrow to (Icons.Default.Navigation to (if (isBn) "তীর" else "Arrow")),
                        CanvasTool.Rectangle to (Icons.Default.CropSquare to (if (isBn) "চতুর্ভুজ" else "Rect")),
                        CanvasTool.Circle to (Icons.Default.RadioButtonUnchecked to (if (isBn) "বৃত্ত" else "Circle")),
                        CanvasTool.Polygon to (Icons.Default.Category to (if (isBn) "বহুভুজ" else "Multi"))
                    )
                    items(tools) { (tool, tuple) ->
                        val (icon, label) = tuple
                        FilterChip(
                            selected = selectedTool == tool,
                            onClick = {
                                selectedTool = tool
                                activePoints.clear()
                            },
                            label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PoliceNavy,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            )
                        )
                    }
                }

                // If drawing shape tool is active, display color picker and thickness slider
                if (selectedTool != CanvasTool.Select) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = if (isBn) "রঙ:" else "Color:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                            listOf(0xFF000000, 0xFF0055FF, 0xFFE02424, 0xFF057A55, 0xFFD5A004).forEach { colHex ->
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(colHex))
                                        .border(
                                            width = if (selectedColor == colHex.toInt()) 2.dp else 0.dp,
                                            color = if (selectedColor == colHex.toInt()) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = colHex.toInt() }
                                )
                            }
                        }

                        // Done / Complete Polygon button
                        if (selectedTool == CanvasTool.Polygon) {
                            Button(
                                onClick = {
                                    if (activePoints.size >= 2) {
                                        val newShape = DrawingShape(
                                            id = "shape_${System.currentTimeMillis()}",
                                            type = "polygon",
                                            color = selectedColor,
                                            strokeWidth = selectedThickness,
                                            points = activePoints.toList()
                                        )
                                        updateDrawingsWithHistory(drawings + newShape)
                                    }
                                    activePoints.clear()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF137333)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(if (isBn) "বহুভুজ সম্পন্ন" else "Close Poly", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Pen Thickness Selector Chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(2f to "Thin", 4f to "Med", 8f to "Thick").forEach { (v, lbl) ->
                                AssistChip(
                                    onClick = { selectedThickness = v },
                                    label = { Text(lbl, fontSize = 9.sp) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (selectedThickness == v) Color.White else Color.Transparent
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 3: VIEWPORT HUD & GRID CONTROLS BAR ABOVE CANVAS ---
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Undo, Redo, Distance measurement tools
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            val last = undoStack.removeAt(undoStack.size - 1)
                            redoStack.add(drawings.toList())
                            onUpdateDrawingShapes(last)
                            selectedItemForEdit = null
                        }
                    },
                    enabled = undoStack.isNotEmpty(),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Undo, contentDescription = "Undo", tint = if (undoStack.isNotEmpty()) PoliceNavy else Color.LightGray)
                }

                IconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            val last = redoStack.removeAt(redoStack.size - 1)
                            undoStack.add(drawings.toList())
                            onUpdateDrawingShapes(last)
                            selectedItemForEdit = null
                        }
                    },
                    enabled = redoStack.isNotEmpty(),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Redo, contentDescription = "Redo", tint = if (redoStack.isNotEmpty()) PoliceNavy else Color.LightGray)
                }

                Button(
                    onClick = { showDistanceLineSheet = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.Straighten, contentDescription = null, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isBn) "পরিমাপক রেখা" else "Measure Node", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Zoom, Pan, Grid togglers HUD
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Zoom out
                IconButton(onClick = { zoomScale = (zoomScale / 1.25f).coerceIn(0.5f, 4.0f) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", modifier = Modifier.size(16.dp))
                }
                // Zoom indicator Reset
                Text(
                    text = "${(zoomScale * 100).toInt()}%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { zoomScale = 1.0f; panOffset = Offset.Zero }
                )
                // Zoom in
                IconButton(onClick = { zoomScale = (zoomScale * 1.25f).coerceIn(0.5f, 4.0f) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", modifier = Modifier.size(16.dp))
                }

                // Grid lines toggle
                Icon(
                    imageVector = Icons.Default.GridOn,
                    contentDescription = "Grid Toggle",
                    tint = if (isGridViewEnabled) PoliceNavy else Color.LightGray,
                    modifier = Modifier.size(20.dp).clickable { isGridViewEnabled = !isGridViewEnabled }
                )
                // Snaps toggle
                Icon(
                    imageVector = Icons.Default.CenterFocusStrong,
                    contentDescription = "Snaps Toggle",
                    tint = if (isSnapToGridOn) PoliceNavy else Color.LightGray,
                    modifier = Modifier.size(20.dp).clickable { isSnapToGridOn = !isSnapToGridOn }
                )

                // Alphabetic switches picker
                var isExpandedFormat by remember { mutableStateOf(false) }
                Box {
                    Button(
                        onClick = { isExpandedFormat = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray, contentColor = Color.Black),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(labelFormat, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(expanded = isExpandedFormat, onDismissRequest = { isExpandedFormat = false }) {
                        listOf("English", "Bengali", "Numeric").forEach { format ->
                            DropdownMenuItem(
                                text = { Text(format, fontSize = 11.sp) },
                                onClick = { labelFormat = format; isExpandedFormat = false }
                            )
                        }
                    }
                }
            }
        }

        // --- SECTION 4: INTERACTIVE CANVAS MAP DIAGRAM BOARD ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(2.dp, PoliceNavyLight, RoundedCornerShape(8.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(selectedTool, zoomScale, panOffset, isSnapToGridOn, canvasSize) {
                    val widthPx = canvasSize.width.toFloat()
                    val heightPx = canvasSize.height.toFloat()
                    if (widthPx <= 0 || heightPx <= 0) return@pointerInput

                    detectDragGestures(
                        onDragStart = { offset ->
                            if (selectedTool == CanvasTool.Select) {
                                // Select background clicks or allow panning empty canvas spots
                            } else {
                                // Draw point math relative to zoom/pan bounds
                                val normX = (offset.x - panOffset.x) / (widthPx * zoomScale)
                                val normY = (offset.y - panOffset.y) / (heightPx * zoomScale)
                                
                                val pt = if (isSnapToGridOn) PointF(snap(normX), snap(normY)) else PointF(normX.coerceIn(0.01f, 0.99f), normY.coerceIn(0.01f, 0.99f))
                                activePoints.clear()
                                activePoints.add(pt)
                                if (selectedTool != CanvasTool.Freehand && selectedTool != CanvasTool.Polygon) {
                                    activePoints.add(pt) // Hold endpoints dynamically
                                }
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (selectedTool == CanvasTool.Select) {
                                panOffset += dragAmount
                            } else {
                                val normX = (change.position.x - panOffset.x) / (widthPx * zoomScale)
                                val normY = (change.position.y - panOffset.y) / (heightPx * zoomScale)
                                
                                val pt = if (isSnapToGridOn) PointF(snap(normX), snap(normY)) else PointF(normX.coerceIn(0.01f, 0.99f), normY.coerceIn(0.01f, 0.99f))
                                if (selectedTool == CanvasTool.Freehand) {
                                    activePoints.add(pt)
                                } else if (selectedTool != CanvasTool.Polygon) {
                                    if (activePoints.size >= 2) {
                                        activePoints[1] = pt
                                    }
                                }
                            }
                        },
                        onDragEnd = {
                            if (selectedTool != CanvasTool.Select && selectedTool != CanvasTool.Polygon && activePoints.isNotEmpty()) {
                                val finalShape = DrawingShape(
                                    id = "shape_${System.currentTimeMillis()}",
                                    type = when (selectedTool) {
                                        CanvasTool.Freehand -> "freehand"
                                        CanvasTool.Line -> "line"
                                        CanvasTool.Arrow -> "arrow"
                                        CanvasTool.Rectangle -> "rect"
                                        CanvasTool.Circle -> "circle"
                                        else -> "freehand"
                                    },
                                    color = selectedColor,
                                    strokeWidth = selectedThickness,
                                    points = activePoints.toList()
                                )
                                updateDrawingsWithHistory(drawings + finalShape)
                                activePoints.clear()
                            }
                        }
                    )
                }
                .testTag("sketch_canvas_box")
        ) {
            val widthPx = canvasSize.width.toFloat()
            val heightPx = canvasSize.height.toFloat()

            // Dynamic Box container scaling and translating based on Pan and Zoom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoomScale,
                        scaleY = zoomScale,
                        translationX = panOffset.x,
                        translationY = panOffset.y
                    )
            ) {
                // 1. Grid Undersheet draw background
                if (isGridViewEnabled) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridBoxes = 20
                        val stepX = size.width / gridBoxes
                        val stepY = size.height / gridBoxes
                        for (i in 1 until gridBoxes) {
                            drawLine(Color(0xFFE2E8F0), Offset(stepX * i, 0f), Offset(stepX * i, size.height), strokeWidth = 0.5f)
                            drawLine(Color(0xFFE2E8F0), Offset(0f, stepY * i), Offset(size.width, stepY * i), strokeWidth = 0.5f)
                        }
                        // Target center grid crosshairs representing POC reference coordinate frame
                        drawCircle(
                            color = PoliceNavyLight,
                            radius = size.width / 15f,
                            center = Offset(size.width / 2, size.height / 2),
                            style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                        )
                    }
                }

                // 2. Render Committed Distance Measuring Lines between nodes
                lines.forEach { line ->
                    val fromNode = finalElements.firstOrNull { it.id == line.fromId } ?: finalMarkers.firstOrNull { it.id == line.fromId }
                    val toNode = finalElements.firstOrNull { it.id == line.toId } ?: finalMarkers.firstOrNull { it.id == line.toId }

                    if (fromNode != null && toNode != null) {
                        val fx = if (fromNode is SketchElement) fromNode.x else (fromNode as PersonMarker).x
                        val fy = if (fromNode is SketchElement) fromNode.y else (fromNode as PersonMarker).y
                        val tx = if (toNode is SketchElement) toNode.x else (toNode as PersonMarker).x
                        val ty = if (toNode is SketchElement) toNode.y else (toNode as PersonMarker).y

                        val start = Offset(fx * widthPx, fy * heightPx)
                        val end = Offset(tx * widthPx, ty * heightPx)

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawLine(
                                color = AccentBlue,
                                start = start,
                                end = end,
                                strokeWidth = 2.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            )
                        }

                        val midPoint = Offset((start.x + end.x) / 2, (start.y + end.y) / 2)
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = (midPoint.x).dp / 3f - 20.dp,
                                    y = (midPoint.y).dp / 3f - 10.dp
                                )
                                .background(Color.White.copy(alpha = 0.95f), RoundedCornerShape(4.dp))
                                .border(1.dp, AccentBlue, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${line.distanceValue.toInt()} ${if (isBn) "গজ" else line.unit.lowercase()}",
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentBlue
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete measurement line",
                                    tint = AlertRed,
                                    modifier = Modifier.size(8.dp).clickable { onDeleteDistanceLine(line.id) }
                                )
                            }
                        }
                    }
                }

                // 3. Render Committed Drawings Shapes Vector Layers (Lines, Arrows, Rectangles, Circles, Freehand paths)
                drawings.forEach { shape ->
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val paintColor = Color(shape.color)
                        val sW = shape.strokeWidth

                        when (shape.type) {
                            "freehand" -> {
                                if (shape.points.size >= 2) {
                                    val path = Path()
                                    path.moveTo(shape.points[0].x * size.width, shape.points[0].y * size.height)
                                    shape.points.drop(1).forEach { pt ->
                                        path.lineTo(pt.x * size.width, pt.y * size.height)
                                    }
                                    drawPath(path, paintColor, style = Stroke(width = sW, cap = StrokeCap.Round))
                                }
                            }
                            "polygon" -> {
                                if (shape.points.size >= 2) {
                                    val path = Path()
                                    path.moveTo(shape.points[0].x * size.width, shape.points[0].y * size.height)
                                    shape.points.drop(1).forEach { pt ->
                                        path.lineTo(pt.x * size.width, pt.y * size.height)
                                    }
                                    path.close()
                                    drawPath(path, paintColor, style = Stroke(width = sW))
                                }
                            }
                            "line" -> {
                                if (shape.points.size >= 2) {
                                    drawLine(
                                        color = paintColor,
                                        start = Offset(shape.points[0].x * size.width, shape.points[0].y * size.height),
                                        end = Offset(shape.points[1].x * size.width, shape.points[1].y * size.height),
                                        strokeWidth = sW
                                    )
                                }
                            }
                            "arrow" -> {
                                if (shape.points.size >= 2) {
                                    val x1 = shape.points[0].x * size.width
                                    val y1 = shape.points[0].y * size.height
                                    val x2 = shape.points[1].x * size.width
                                    val y2 = shape.points[1].y * size.height
                                    drawLine(paintColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = sW)
                                    // Arrowhead wings
                                    val angle = Math.atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
                                    val hL = 10f
                                    val wingAngle = Math.PI / 6
                                    val pathHead = Path().apply {
                                        moveTo(x2, y2)
                                        lineTo(
                                            (x2 - hL * Math.cos(angle - wingAngle)).toFloat(),
                                            (y2 - hL * Math.sin(angle - wingAngle)).toFloat()
                                        )
                                        lineTo(
                                            (x2 - hL * Math.cos(angle + wingAngle)).toFloat(),
                                            (y2 - hL * Math.sin(angle + wingAngle)).toFloat()
                                        )
                                        close()
                                    }
                                    drawPath(pathHead, paintColor)
                                }
                            }
                            "rect" -> {
                                if (shape.points.size >= 2) {
                                    val lx = shape.points[0].x * size.width
                                    val ly = shape.points[0].y * size.height
                                    val rx = shape.points[1].x * size.width
                                    val ry = shape.points[1].y * size.height
                                    drawRect(
                                        color = paintColor,
                                        topLeft = Offset(Math.min(lx, rx), Math.min(ly, ry)),
                                        size = androidx.compose.ui.geometry.Size(Math.abs(rx - lx), Math.abs(ry - ly)),
                                        style = Stroke(width = sW)
                                    )
                                }
                            }
                            "circle" -> {
                                if (shape.points.size >= 2) {
                                    val cx = shape.points[0].x * size.width
                                    val cy = shape.points[0].y * size.height
                                    val px = shape.points[1].x * size.width
                                    val py = shape.points[1].y * size.height
                                    val radius = Math.sqrt(((px - cx) * (px - cx) + (py - cy) * (py - cy)).toDouble()).toFloat()
                                    drawCircle(paintColor, radius, Offset(cx, cy), style = Stroke(width = sW))
                                }
                            }
                        }
                    }
                }

                // 4. Render and Drag Custom Physical Elements (respect scale, rotation, label properties)
                finalElements.forEach { elem ->
                    var itemX by remember(elem.id) { mutableStateOf(elem.x * widthPx) }
                    var itemY by remember(elem.id) { mutableStateOf(elem.y * heightPx) }

                    Box(
                        modifier = Modifier
                            .offset(
                                x = (elem.x * widthPx).dp / 3f - 24.dp,
                                y = (elem.y * heightPx).dp / 3f - 24.dp
                            )
                            .size(48.dp)
                            .pointerInput(elem.id, zoomScale, isSnapToGridOn, canvasSize) {
                                detectDragGestures(
                                    onDragStart = {
                                        itemX = elem.x * widthPx
                                        itemY = elem.y * heightPx
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        itemX += dragAmount.x / zoomScale
                                        itemY += dragAmount.y / zoomScale

                                        val relX = (itemX / widthPx).coerceIn(0.01f, 0.99f)
                                        val relY = (itemY / heightPx).coerceIn(0.01f, 0.99f)

                                        val finalX = if (isSnapToGridOn) snap(relX) else relX
                                        val finalY = if (isSnapToGridOn) snap(relY) else relY

                                        onUpdateElementPosition(elem.id, finalX, finalY)
                                    }
                                )
                            }
                            .clickable { selectedItemForEdit = elem }
                            .testTag("element_${elem.label}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Graphics block respecting scale & rotation
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer(
                                        rotationZ = elem.rotation,
                                        scaleX = elem.scale,
                                        scaleY = elem.scale
                                    )
                                    .clip(if (elem.type == "poc") CircleShape else RoundedCornerShape(4.dp))
                                    .background(
                                        when (elem.type) {
                                            "poc" -> AlertRed
                                            "road" -> Color.Gray
                                            "house", "building" -> Color(0xFF8B4513)
                                            "tree" -> Color(0xFF228B22)
                                            "pond", "canal", "river" -> Color(0xFF1E90FF)
                                            "north_arrow" -> Color(0xFF1B2631)
                                            "vehicle" -> Color(0xFF2E4053)
                                            else -> PoliceNavyLight
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (elem.type) {
                                        "poc" -> Icons.Default.LocationOn
                                        "road" -> Icons.Default.AddRoad
                                        "house" -> Icons.Default.Home
                                        "building" -> Icons.Default.Apartment
                                        "tree" -> Icons.Default.Park
                                        "pond" -> Icons.Default.Water
                                        "mosque" -> Icons.Default.Place
                                        "school" -> Icons.Default.School
                                        "pole" -> Icons.Default.FlashOn
                                        "north_arrow" -> Icons.Default.Navigation
                                        "vehicle" -> Icons.Default.DirectionsCar
                                        else -> Icons.Default.Place
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            // Alphabetical indicator vector text
                            if (elem.isLabelVisible) {
                                Box(
                                    modifier = Modifier
                                        .offset(elem.labelOffsetX.dp, elem.labelOffsetY.dp)
                                        .background(
                                            color = if (elem.isHighVisibility) Color.White.copy(alpha = 0.9f) else Color.Transparent,
                                            shape = RoundedCornerShape(2.dp)
                                        )
                                        .padding(horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = elem.label,
                                        fontSize = elem.labelTextSize.sp,
                                        fontWeight = if (elem.isLabelBold) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.Black,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Render Witnesses and Victims Pins
                finalMarkers.forEach { pm ->
                    Box(
                        modifier = Modifier
                            .offset(
                                x = (pm.x * widthPx).dp / 3f - 18.dp,
                                y = (pm.y * heightPx).dp / 3f - 18.dp
                            )
                            .size(36.dp)
                            .pointerInput(pm.id, zoomScale, isSnapToGridOn, canvasSize) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val curX = pm.x * widthPx + dragAmount.x / zoomScale
                                        val curY = pm.y * heightPx + dragAmount.y / zoomScale

                                        val relX = (curX / widthPx).coerceIn(0.01f, 0.99f)
                                        val relY = (curY / heightPx).coerceIn(0.01f, 0.99f)

                                        val finalX = if (isSnapToGridOn) snap(relX) else relX
                                        val finalY = if (isSnapToGridOn) snap(relY) else relY

                                        onUpdatePersonPosition(pm.id, finalX, finalY)
                                    }
                                )
                            }
                            .clickable { selectedItemForEdit = pm }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer(
                                        rotationZ = pm.rotation,
                                        scaleX = pm.scale,
                                        scaleY = pm.scale
                                    )
                                    .clip(CircleShape)
                                    .background(PoliceGold)
                                    .border(1.dp, Color.Black, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color.Black, modifier = Modifier.size(11.dp))
                            }

                            if (pm.isLabelVisible) {
                                Box(
                                    modifier = Modifier
                                        .offset(pm.labelOffsetX.dp, pm.labelOffsetY.dp)
                                        .background(Color.White.copy(alpha = 0.8f))
                                ) {
                                    Text(
                                        text = pm.label,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Draw temporary active points path (preview of current drawing)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (activePoints.isNotEmpty()) {
                        val col = Color(selectedColor)
                        val sW = selectedThickness

                        when (selectedTool) {
                            CanvasTool.Freehand, CanvasTool.Polygon -> {
                                val path = Path()
                                path.moveTo(activePoints[0].x * size.width, activePoints[0].y * size.height)
                                activePoints.drop(1).forEach { pt ->
                                    path.lineTo(pt.x * size.width, pt.y * size.height)
                                }
                                drawPath(path, col, style = Stroke(width = sW, cap = StrokeCap.Round))
                            }
                            CanvasTool.Line, CanvasTool.Arrow -> {
                                if (activePoints.size >= 2) {
                                    val start = Offset(activePoints[0].x * size.width, activePoints[0].y * size.height)
                                    val end = Offset(activePoints[1].x * size.width, activePoints[1].y * size.height)
                                    drawLine(col, start, end, strokeWidth = sW)
                                    if (selectedTool == CanvasTool.Arrow) {
                                        val angle = Math.atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                                        val length = 8f
                                        val wAngle = Math.PI / 6
                                        val pHead = Path().apply {
                                            moveTo(end.x, end.y)
                                            lineTo(
                                                (end.x - length * Math.cos(angle - wAngle)).toFloat(),
                                                (end.y - length * Math.sin(angle - wAngle)).toFloat()
                                            )
                                            lineTo(
                                                (end.x - length * Math.cos(angle + wAngle)).toFloat(),
                                                (end.y - length * Math.sin(angle + wAngle)).toFloat()
                                            )
                                            close()
                                        }
                                        drawPath(pHead, col)
                                    }
                                }
                            }
                            CanvasTool.Rectangle -> {
                                if (activePoints.size >= 2) {
                                    val p1 = activePoints[0]
                                    val p2 = activePoints[1]
                                    val left = Math.min(p1.x, p2.x) * size.width
                                    val top = Math.min(p1.y, p2.y) * size.height
                                    val right = Math.max(p1.x, p2.x) * size.width
                                    val bottom = Math.max(p1.y, p2.y) * size.height
                                    drawRect(
                                        color = col,
                                        topLeft = Offset(left, top),
                                        size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                                        style = Stroke(width = sW)
                                    )
                                }
                            }
                            CanvasTool.Circle -> {
                                if (activePoints.size >= 2) {
                                    val p1 = activePoints[0]
                                    val p2 = activePoints[1]
                                    val cx = p1.x * size.width
                                    val cy = p1.y * size.height
                                    val px = p2.x * size.width
                                    val py = p2.y * size.height
                                    val radius = Math.sqrt(((px - cx) * (px - cx) + (py - cy) * (py - cy)).toDouble()).toFloat()
                                    drawCircle(col, radius, Offset(cx, cy), style = Stroke(width = sW))
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }

            // Canvas coordinate snap label info badge
            if (isSnapToGridOn) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(if (isBn) "স্ন্যাপ-টু-গ্রিড চালু" else "Snap Activated (0.05)", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = PoliceNavy)
                }
            }
        }

        // Mini informative note on foot
        Text(
            text = if (isBn) "* আলামত সরাতে বা নতুন করে আঁকতে টুলগুলো ব্যবহার করুন। সমন্বয়ের জন্য আলামতে ট্যাপ করুন।"
            else "* Choose a canvas tool above. Tap on placed items or shapes to configure rotations, label sizes & offsets, or duplicate elements.",
            fontSize = 9.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        )
    }

    // --- SECTION 5: MODAL CONTEXTUAL PROPERTIES CONFIGURATION SHEET ---
    if (selectedItemForEdit != null) {
        val item = selectedItemForEdit!!
        if (item is SketchElement) {
            var nameEn by remember { mutableStateOf(item.nameEn) }
            var nameBn by remember { mutableStateOf(item.nameBn) }
            var distanceVal by remember { mutableStateOf(item.distanceValue?.toString() ?: "") }
            var distanceUnit by remember { mutableStateOf(item.distanceUnit ?: "Yard") }
            var direction by remember { mutableStateOf(item.directionFromPoc ?: "North") }

            // Dynamic rotation & scale from SketchElement variables
            var rotation by remember { mutableStateOf(item.rotation) }
            var scale by remember { mutableStateOf(item.scale) }
            var labelOffsetX by remember { mutableStateOf(item.labelOffsetX) }
            var labelOffsetY by remember { mutableStateOf(item.labelOffsetY) }
            var isLabelVisible by remember { mutableStateOf(item.isLabelVisible) }
            var labelTextSize by remember { mutableStateOf(item.labelTextSize) }
            var isLabelBold by remember { mutableStateOf(item.isLabelBold) }
            var isHighVisibility by remember { mutableStateOf(item.isHighVisibility) }

            AlertDialog(
                onDismissRequest = { selectedItemForEdit = null },
                title = { Text("${if (isBn) "আলামত মেটাডাটা ও দৃশ্যমানতা সম্পাদনা" else "Element Styling & Attributes"}") },
                text = {
                    Box(modifier = Modifier.heightIn(max = 350.dp)) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                OutlinedTextField(
                                    value = nameEn,
                                    onValueChange = { nameEn = it },
                                    label = { Text("Name (English)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            item {
                                OutlinedTextField(
                                    value = nameBn,
                                    onValueChange = { nameBn = it },
                                    label = { Text("নাম (বাংলা)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = distanceVal,
                                        onValueChange = { distanceVal = it },
                                        label = { Text(if (isBn) "দূরত্ব" else "Distance") },
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    
                                    var expUnit by remember { mutableStateOf(false) }
                                    Box(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                                        Button(
                                            onClick = { expUnit = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray, contentColor = Color.Black)
                                        ) {
                                            Text(distanceUnit, fontSize = 10.sp)
                                        }
                                        DropdownMenu(expanded = expUnit, onDismissRequest = { expUnit = false }) {
                                            listOf("Meter", "Foot", "Yard", "Gaj").forEach { u ->
                                                DropdownMenuItem(
                                                    text = { Text(u) },
                                                    onClick = { distanceUnit = u; expUnit = false }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                OutlinedTextField(
                                    value = direction,
                                    onValueChange = { direction = it },
                                    label = { Text(if (isBn) "ঘটনাস্থল হতে অভিমুখ দিক" else "Direction from POC") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // ADVANCED PROPERTIES SLIDERS
                            item {
                                Text("Rotation / ঘূর্ণন: ${rotation.toInt()}°", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PoliceNavy)
                                Slider(
                                    value = rotation,
                                    onValueChange = { rotation = it },
                                    valueRange = 0f..360f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            item {
                                Text("Scale / আকার সাইজ: ${String.format("%.2f", scale)}x", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PoliceNavy)
                                Slider(
                                    value = scale,
                                    onValueChange = { scale = it },
                                    valueRange = 0.5f..2.5f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Independent label position displacement offsets
                            item {
                                Text("Label Offset X / লেবেল স্থানান্তর ডানে-বামে: ${labelOffsetX.toInt()} dp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                Slider(
                                    value = labelOffsetX,
                                    onValueChange = { labelOffsetX = it },
                                    valueRange = -50f..50f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            item {
                                Text("Label Offset Y / লেবেল স্থানান্তর উপরে-নিচে: ${labelOffsetY.toInt()} dp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                Slider(
                                    value = labelOffsetY,
                                    onValueChange = { labelOffsetY = it },
                                    valueRange = -50f..50f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            item {
                                Text("Label Text Size / হরফের আকার: ${labelTextSize.toInt()} sp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                Slider(
                                    value = labelTextSize,
                                    onValueChange = { labelTextSize = it },
                                    valueRange = 8f..24f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            item {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = isLabelVisible, onCheckedChange = { isLabelVisible = it })
                                    Text("Show Label / লেবেল প্রদর্শন করুন", fontSize = 11.sp)
                                }
                            }

                            item {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = isLabelBold, onCheckedChange = { isLabelBold = it })
                                    Text("Bold font / লেবেল মোটা বোল্ড করুন", fontSize = 11.sp)
                                }
                            }

                            item {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = isHighVisibility, onCheckedChange = { isHighVisibility = it })
                                    Text("Eye-Friendly Contrast Border (লেবেল ঘিরে সাদা বক্স)", fontSize = 10.sp, color = PoliceNavy)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(
                                onClick = {
                                    onDeleteElement(item.id)
                                    selectedItemForEdit = null
                                }
                            ) {
                                Text(if (isBn) "মুছে ফেলুন" else "Delete", color = AlertRed)
                            }

                            Button(
                                onClick = {
                                    onDuplicateElement(item)
                                    selectedItemForEdit = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                            ) {
                                Icon(Icons.Default.CopyAll, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isBn) "কপি করুন" else "Duplicate")
                            }

                            Button(
                                onClick = {
                                    onManualUpdateElement(
                                        item.id, nameEn, nameBn,
                                        distanceVal.toFloatOrNull(), distanceUnit, direction
                                    )
                                    onUpdateElementVisuals(
                                        item.id, rotation, scale, labelOffsetX, labelOffsetY,
                                        isLabelVisible, labelTextSize, isLabelBold, isHighVisibility
                                    )
                                    selectedItemForEdit = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy)
                            ) {
                                Text(if (isBn) "সংরক্ষণ" else "Save Changes")
                            }
                        }
                    }
                }
            )
        } else if (item is PersonMarker) {
            var nameEn by remember { mutableStateOf(item.nameEn) }
            var nameBn by remember { mutableStateOf(item.nameBn) }
            var rotation by remember { mutableStateOf(item.rotation) }
            var scale by remember { mutableStateOf(item.scale) }
            var labelOffsetX by remember { mutableStateOf(item.labelOffsetX) }
            var labelOffsetY by remember { mutableStateOf(item.labelOffsetY) }
            var isLabelVisible by remember { mutableStateOf(item.isLabelVisible) }

            AlertDialog(
                onDismissRequest = { selectedItemForEdit = null },
                title = { Text(if (isBn) "ব্যক্তিবর্গ দৃশ্যমানতা সম্পাদনা" else "Tactical Marker Settings") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nameEn,
                            onValueChange = { nameEn = it },
                            label = { Text("Name (English)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nameBn,
                            onValueChange = { nameBn = it },
                            label = { Text("নাম (বাংলা)") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Rotation angle / ঘূর্ণন: ${rotation.toInt()}°", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(value = rotation, onValueChange = { rotation = it }, valueRange = 0f..360f)

                        Text("Scale scale / আকার সাইজ: ${String.format("%.2f", scale)}x", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.5f..2.5f)

                        Text("Label Y Offset: ${labelOffsetY.toInt()} dp", fontSize = 11.sp)
                        Slider(value = labelOffsetY, onValueChange = { labelOffsetY = it }, valueRange = -50f..50f)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isLabelVisible, onCheckedChange = { isLabelVisible = it })
                            Text("Show label / লেবেল প্রদর্শন করুন", fontSize = 11.sp)
                        }
                    }
                },
                confirmButton = {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(
                            onClick = {
                                onDeletePerson(item.id)
                                selectedItemForEdit = null
                            }
                        ) {
                            Text(if (isBn) "মুছুন" else "Delete", color = AlertRed)
                        }

                        Button(
                            onClick = {
                                onDuplicatePerson(item)
                                selectedItemForEdit = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                        ) {
                            Text(if (isBn) "কপি" else "Duplicate")
                        }

                        Button(
                            onClick = {
                                onManualUpdatePerson(item.id, nameEn, nameBn)
                                onUpdatePersonVisuals(item.id, rotation, scale, labelOffsetX, labelOffsetY, isLabelVisible)
                                selectedItemForEdit = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy)
                        ) {
                            Text(if (isBn) "দাখিল" else "Save")
                        }
                    }
                }
            )
        }
    }

    // --- SECTION 6: CONVERT / WIRE TWO NODES MEASUREMENT CONFIGURATION ---
    if (showDistanceLineSheet) {
        val nodes = finalElements.map { it.id to "${it.label} - (${if (isBn) it.nameBn else it.nameEn})" } +
                    finalMarkers.map { it.id to "${it.label} - (${if (isBn) it.nameBn else it.nameEn})" }
        var selectedFromId by remember { mutableStateOf(nodes.firstOrNull()?.first ?: "") }
        var selectedToId by remember { mutableStateOf(nodes.getOrNull(1)?.first ?: nodes.firstOrNull()?.first ?: "") }
        var distInput by remember { mutableStateOf("15") }
        var unitInput by remember { mutableStateOf("Yard") }

        AlertDialog(
            onDismissRequest = { showDistanceLineSheet = false },
            title = { Text(if (isBn) "দুটি বিন্দুর রৈখিক দূরত্ব পরিমাপক রেখা প্রস্তুত" else "Place Measurement Line") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isBn) "বিন্দু ১ (Node 1) নির্বাচন করুন:" else "Select Origin Node 1:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    var expFrom by remember { mutableStateOf(false) }
                    Box {
                        Button(onClick = { expFrom = true }, colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray, contentColor = Color.Black)) {
                            val activeVal = nodes.firstOrNull { it.first == selectedFromId }?.second ?: "Select Node"
                            Text(activeVal, fontSize = 12.sp)
                        }
                        DropdownMenu(expanded = expFrom, onDismissRequest = { expFrom = false }) {
                            nodes.forEach { (id, labelStr) ->
                                DropdownMenuItem(text = { Text(labelStr) }, onClick = { selectedFromId = id; expFrom = false })
                            }
                        }
                    }

                    Text(if (isBn) "বিন্দু ২ (Node 2) নির্বাচন করুন:" else "Select Destination Node 2:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    var expTo by remember { mutableStateOf(false) }
                    Box {
                        Button(onClick = { expTo = true }, colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray, contentColor = Color.Black)) {
                            val activeVal = nodes.firstOrNull { it.first == selectedToId }?.second ?: "Select Node"
                            Text(activeVal, fontSize = 12.sp)
                        }
                        DropdownMenu(expanded = expTo, onDismissRequest = { expTo = false }) {
                            nodes.forEach { (id, labelStr) ->
                                DropdownMenuItem(text = { Text(labelStr) }, onClick = { selectedToId = id; expTo = false })
                            }
                        }
                    }

                    OutlinedTextField(
                        value = distInput,
                        onValueChange = { distInput = it },
                        label = { Text(if (isBn) "দূরত্ব পরিমাণ সংখ্যা" else "Measured Distance Length") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = if (isBn) "একক পরিমাপ:" else "Unit scale:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        listOf("Meter", "Foot", "Yard", "Gaj").forEach { u ->
                            FilterChip(
                                selected = unitInput == u,
                                onClick = { unitInput = u },
                                label = { Text(u, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { showDistanceLineSheet = false }) {
                        Text(if (isBn) "বাতিল" else "Cancel")
                    }
                    Button(
                        onClick = {
                            val dVal = distInput.toFloatOrNull() ?: 10f
                            onAddDistanceLine(selectedFromId, selectedToId, dVal, unitInput)
                            showDistanceLineSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy),
                        enabled = selectedFromId.isNotEmpty() && selectedToId.isNotEmpty() && selectedFromId != selectedToId
                    ) {
                        Text(if (isBn) "গঠন করুন" else "Add Line")
                    }
                }
            }
        )
    }
}


// ==========================================
// TAB 2: AI RECOGNITION & AUTOMATED INDEX
// ==========================================
@Composable
fun AiAssistantAndIndexTab(
    crimeCase: Case,
    elements: List<SketchElement>,
    markers: List<PersonMarker>,
    isAiLoading: Boolean,
    gpsStatus: String,
    onTriggerVoiceToSketch: (String) -> Unit,
    onTriggerImageToSketch: (Bitmap) -> Unit,
    isBn: Boolean
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var rawTextVoice by remember { mutableStateOf("") }
    
    val labeledElems = PoliceSketchFormatter.assignLabels(elements, isBn)
    val indexLines = PoliceSketchFormatter.generateIndex(labeledElems, isBn)
    val narrativeExp = PoliceSketchFormatter.generateExplanation(labeledElems, isBn)
    val peopleExp = PoliceSketchFormatter.generatePeopleExplanation(markers, isBn)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        // --- VOICE TO SKETCH ASSIST ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isBn) "১. এআই ভয়েস / বিবরণ হতে নকশা" else "1. AI Voice-to-Sketch / Text Parser",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) "মাঠ পর্যায়ে তদন্তকালে মুখে বর্ণিত বিবরণ হতে এআই স্বয়ংক্রিয়ভাবে ম্যাপের নকশা ও লেবেল নির্ধারণ করতে পারে।"
                        else "Describe the crime scene landmarks audibly or type their relations. AI extracts and plots them onto the schematic canvas instantly.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = rawTextVoice,
                        onValueChange = { rawTextVoice = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("voice_text_input"),
                        placeholder = { 
                            Text(
                                if (isBn) "যেমন: ঘটনাস্থলের ৩০ গজ উত্তরে একটি রাস্তা আছে। পূর্বে একটি পুকুর আছে।" 
                                else "e.g. There is a pond east of the crime scene, a road north of it, and a house south of it."
                            ) 
                        },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PoliceNavy)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // PRESET DESCRIPTION BUTTONS
                    Text(if (isBn) "উদাহরণ টেস্ট করুন:" else "Test Presets:", fontSize = 10.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { 
                                rawTextVoice = if (isBn) "ঘটনাস্থলের ৩০ গজ উত্তরে একটি রাস্তা আছে। পূর্বে একটি পুকুর আছে। দক্ষিণে একটি ঘর আছে।"
                                else "There is a pond east of the crime scene, a road north of it, and a house south of it."
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SoftGray, contentColor = DarkText),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(if (isBn) "নমুনা বিবরণ ১" else "Preset description", fontSize = 10.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { onTriggerVoiceToSketch(rawTextVoice) },
                        colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isAiLoading && rawTextVoice.trim().isNotEmpty()
                    ) {
                        if (isAiLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Default.Mic, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "এআই বিবরণ রূপান্তর করুন" else "Convert Narration with Gemini")
                        }
                    }
                }
            }
        }

        // --- IMAGE TO SKETCH ASSIST ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isBn) "২. এআই ফটো-টু-স্কেচ ম্যাপার" else "2. AI Image-to-Sketch Conversion",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) "ঘটনাস্থলের বাস্তব আলোকচিত্র বিশ্লেষণ করে চারপাশের রাস্তা, ঘরবাড়ি ও গাছপালার অবস্থান ম্যাপে রূপান্তর করে।"
                        else "Upload a crime scene photo. Gemini AI identifies topological features and translates the photographic scene into simplified 2D rough sketch coordinates.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    // ASSORTED PHOTO PRESETS (No empty state placeholder)
                    Text(if (isBn) "তদন্তের জন্য একটি ছবি নির্বাচন করুন:" else "Select a Crime Photo Preset to analyze:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("Rural Scene" to "ic_launcher_foreground", "Street View" to "ic_launcher_background").forEach { (title, resName) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .border(1.dp, PoliceGold)
                                    .clickable {
                                        // Retrieve local drawable asset bitmap and convert
                                        val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
                                        if (resId != 0) {
                                            val b = BitmapFactory.decodeResource(context.resources, resId)
                                            if (b != null) {
                                                onTriggerImageToSketch(b)
                                                Toast.makeText(context, "AI vision active", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = PoliceNavy)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- COURT REPORT INDEX GENERATOR ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isBn) "৩. খসড়া সূচিপত্র (Auto Index)" else "3. Dynamic Court Index Table",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) "ম্যাপ পরিবর্তনের সাথে সাথে বর্ণমালার ক্রমানুযায়ী খসড়া সূচিপত্র স্বয়ংক্রিয়ভাবে আপডেট হয়।"
                        else "Table indexes update and recalibrate in real-time as coordinates are aligned.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color.LightGray, RoundedCornerShape(6.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        indexLines.forEach { line ->
                            Text(text = line, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkText)
                        }
                    }
                }
            }
        }

        // --- COURT REPORT NARRATIVE GENERATOR ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isBn) "৪. খসড়া বিবরণী (Auto Explanation)" else "4. Auto-Generated Narrative Explanation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) "তদন্ত আইনের বাধ্যবাধকতা অনুযায়ী মানচিত্রের আপেক্ষিক দিক ও দূরত্বের বিবরণী স্বয়ংক্রিয়ভাবে লিখিত আকারে প্রস্তুত হয়।"
                        else "The prosecution report narrative describes exact spatial bounds, tape distances, and bearings from the POC for legal court files.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF1F5F9))
                            .border(1.dp, Color.LightGray, RoundedCornerShape(6.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = narrativeExp,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp,
                            color = DarkText
                        )
                        if (peopleExp.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = peopleExp,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PoliceNavyLight
                            )
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// TAB 3: DIGITAL SIGNATURE & SUPERVISORY REVIEW
// ==========================================
@Composable
fun DigitalSignatureTab(
    crimeCase: Case,
    signaturePoints: List<SignaturePoint>,
    onSaveSignature: (List<SignaturePoint>) -> Unit,
    onClearSignature: () -> Unit,
    currentRole: String,
    onUpdateReviewStatus: (status: String, remarks: String) -> Unit,
    isBn: Boolean
) {
    var pointsList = remember { mutableStateListOf<SignaturePoint>() }
    
    // Convert signature JSON into points list initially
    LaunchedEffect(signaturePoints) {
        pointsList.clear()
        pointsList.addAll(signaturePoints)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        // --- SIGNATURE CAPTURING AREA ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isBn) "তদন্তকারী কর্মকর্তার ডিজিটাল দস্তখত" else "Investigating Officer Digital Signature",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) "আদালতে পেশ করার পূর্বে আইও (IO) নিজ আঙ্গুল বা স্টাইলাস পেন দিয়ে স্বাক্ষর করে পিডিএফ-এ সংযুক্ত করতে পারেন।"
                        else "Affix finger-drawn verification signature here. It is permanently burned into the final printable A4 court-exhibit PDF.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // SIGNING BOX BOARD
                    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.5.dp, PoliceNavy, RoundedCornerShape(6.dp))
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val rx = offset.x / canvasSize.width
                                        val ry = offset.y / canvasSize.height
                                        val p = SignaturePoint(rx, ry, isMoveTo = true)
                                        pointsList.add(p)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        // Accumulate points relative to size
                                        val size = canvasSize
                                        if (size.width > 0 && size.height > 0) {
                                            val last = pointsList.lastOrNull()
                                            val cx = if (last != null && !last.isMoveTo) {
                                                last.x * size.width + dragAmount.x
                                            } else {
                                                change.position.x
                                            }
                                            val cy = if (last != null && !last.isMoveTo) {
                                                last.y * size.height + dragAmount.y
                                            } else {
                                                change.position.y
                                            }
                                            
                                            val rx = (cx / size.width).coerceIn(0f, 1f)
                                            val ry = (cy / size.height).coerceIn(0f, 1f)
                                            pointsList.add(SignaturePoint(rx, ry, isMoveTo = false))
                                        }
                                    },
                                    onDragEnd = {
                                        onSaveSignature(pointsList.toList())
                                    }
                                )
                            }
                            .testTag("signature_canvas")
                    ) {
                        val size = canvasSize
                        if (size.width > 0 && size.height > 0) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (pointsList.isNotEmpty()) {
                                    val drawPath = Path()
                                    var isFirst = true
                                    pointsList.forEach { p ->
                                        val ax = p.x * size.width
                                        val ay = p.y * size.height
                                        if (isFirst || p.isMoveTo) {
                                            drawPath.moveTo(ax, ay)
                                            isFirst = false
                                        } else {
                                            drawPath.lineTo(ax, ay)
                                        }
                                    }
                                    drawPath(
                                        path = drawPath,
                                        color = AccentBlue,
                                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }

                        if (pointsList.isEmpty()) {
                            Text(
                                text = if (isBn) "এখানে আপনার স্বাক্ষর আঁকুন" else "Sign your endorsement here",
                                modifier = Modifier.align(Alignment.Center),
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { 
                                pointsList.clear()
                                onClearSignature()
                            }
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = null, tint = AlertRed)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "মুছে ফেলুন" else "Clear Signature", color = AlertRed)
                        }
                    }
                }
            }
        }

        // --- SUPERVISOR REVIEW ACTIONS PANEL ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isBn) "সুপারভাইজার যাচাই ও অনুমোদন প্যানেল" else "Supervisory Review & Verification Gate",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) "মামলার খসড়া চূড়ান্ত করার পূর্বে এসি/এএসপি পদমর্যাদার কর্মকর্তা স্কেচ ম্যাপটি যাচাই করে মন্তব্য করতে পারেন এবং অনুমোদন দিতে পারেন।"
                        else "Verify compliance and PRB standard accuracy. Superior officers can add remarks and approve maps for court proceedings.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    ReadOnlyField(if (isBn) "বর্তমান অনুমোদনের অবস্থা" else "Current Verification Status", crimeCase.status)

                    if (crimeCase.supervisorRemarks.isNotEmpty()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(if (isBn) "পূর্ববর্তী নির্দেশনা/মন্তব্য" else "Previous Supervisor Remarks", fontWeight = FontWeight.Medium, fontSize = 11.sp, color = Color.Gray)
                            Text(crimeCase.supervisorRemarks, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AlertRed)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Allow editing remarks online/offline in testing mode
                    var remarksInput by remember { mutableStateOf(crimeCase.supervisorRemarks) }
                    OutlinedTextField(
                        value = remarksInput,
                        onValueChange = { remarksInput = it },
                        label = { Text(if (isBn) "সুপারভাইজার মন্তব্য (Remarks)" else "Add Supervisor Remarks / Adjustments Needed") },
                        modifier = Modifier.fillMaxWidth().testTag("supervisor_remarks_input"),
                        singleLine = false
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onUpdateReviewStatus("Approved", remarksInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF137333)),
                            modifier = Modifier.weight(1f).testTag("approve_btn")
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "ম্যাপ অনুমোদন দিন" else "Approve sketch")
                        }

                        Button(
                            onClick = { onUpdateReviewStatus("Submitted", remarksInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                            modifier = Modifier.weight(1f).testTag("revision_btn")
                        ) {
                            Icon(Icons.Default.AssignmentLate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "সংশোধন পাঠান" else "Request adjustments")
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// TAB 4: COURT-READY PDF DRAFT PRINT/EXPORT
// ==========================================
@Composable
fun PdfGeneratorTab(
    crimeCase: Case,
    pdfFile: java.io.File?,
    onGeneratePdf: () -> Unit,
    isBn: Boolean
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = AlertRed,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isBn) "আদালত পঠনযোগ্য এ-৪ সাইজ পিডিএফ" else "Printable Court A4 PDF Binder",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PoliceNavy,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isBn) "সংরক্ষিত ম্যাপ স্কেচ, জিপিএস স্থানাঙ্ক, লেবেল সূচিপত্র ও তদন্ত বিবরণ একত্র করে ফৌজদারি আদালতে জমাদানের জন্য আইনিভাবে বৈধ ম্যাপ কপি তৈরি করা হবে।"
                        else "Assembles all vector landmarks, distance calculations, the physical signature, and the narrative index explanation into a standardized PDF, formatted for direct A4 ledger print.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onGeneratePdf,
                        colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_pdf_button")
                    ) {
                        Icon(Icons.Default.DownloadForOffline, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isBn) "ভ্যালিড পিডিএফ প্রস্তুত করুন" else "Compile legal Court-Ready PDF")
                    }
                }
            }
        }

        if (pdfFile != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE6F4EA)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF137333))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBn) "পিডিএফ সফলভাবে কম্পাইল হয়েছে!" else "PDF successfully generated!",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF137333),
                                fontSize = 14.sp
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${if (isBn) "ফাইল লোকেশন (Cache):" else "Saved Cache Directory:"}\n${pdfFile.absolutePath}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.DarkGray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "* File is optimized for instant printing or sharing in police networks.",
                            fontSize = 9.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}
