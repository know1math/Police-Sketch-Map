package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import com.example.data.model.Case
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboard(
    cases: List<Case>,
    onCaseSelected: (Case) -> Unit,
    onCreateCase: (
        ps: String, caseNum: String, gdNum: String, sections: String,
        ioName: String, ioRank: String, ioForceNum: String,
        dist: String, div: String, template: String, lang: String
    ) -> Unit,
    defaultLanguage: String,
    onLanguageToggle: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Draft", "Submitted", "Approved"
    var showNewCaseDialog by remember { mutableStateOf(false) }

    val isBn = defaultLanguage == "Bengali"

    val filteredCases = cases.filter { case ->
        val matchesQuery = case.caseNumber.contains(searchQuery, ignoreCase = true) ||
                case.gdNumber.contains(searchQuery, ignoreCase = true) ||
                case.policeStation.contains(searchQuery, ignoreCase = true) ||
                case.ioName.contains(searchQuery, ignoreCase = true)
        
        val matchesFilter = when (selectedFilter) {
            "Draft" -> case.status == "Draft"
            "Submitted" -> case.status == "Submitted"
            "Approved" -> case.status == "Approved"
            else -> true
        }
        matchesQuery && matchesFilter
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isBn) "পুলিশ স্কেচ ম্যাপ এআই" else "Police Sketch Map AI",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = if (isBn) "বাংলাদেশ পুলিশ • মাঠ পজিশন ডিভাইস" else "Bangladesh Police • Field Investigation Tool",
                            style = MaterialTheme.typography.labelSmall,
                            color = PoliceGold
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = onLanguageToggle,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PoliceGold,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("language_toggle_button")
                    ) {
                        Text(
                            text = if (isBn) "English" else "বাংলা",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PoliceNavy
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            // --- 1. WELCOME & STATS SECTION ---
            Text(
                text = if (isBn) "তদন্ত ড্যাশবোর্ড" else "Investigation Dashboard",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Stat Cards Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = if (isBn) "মোট মামলা" else "Total Cases",
                    value = cases.size.toString(),
                    icon = Icons.Default.Folder,
                    containerColor = PoliceNavy.copy(alpha = 0.08f),
                    textColor = PoliceNavy
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = if (isBn) "খসড়া ড্রাফট" else "Drafts",
                    value = cases.count { it.status == "Draft" }.toString(),
                    icon = Icons.Default.Edit,
                    containerColor = PoliceGold.copy(alpha = 0.15f),
                    textColor = PoliceGold
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = if (isBn) "অনুমোদিত" else "Approved",
                    value = cases.count { it.status == "Approved" }.toString(),
                    icon = Icons.Default.CheckCircle,
                    containerColor = Color(0xFFE6F4EA),
                    textColor = Color(0xFF137333)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- 2. QUICK ACTIONS DRAWER PALETTE ---
            Text(
                text = if (isBn) "দ্রুত কার্য তালিকা" else "Quick Actions",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showNewCaseDialog = true },
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("new_case_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isBn) "নতুন মামলা তৈরি" else "New Crime Case",
                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    )
                }

                Button(
                    onClick = { showNewCaseDialog = true },
                    modifier = Modifier
                        .weight(0.8f)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PoliceGold),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.Black)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isBn) "খসড়া নকশা" else "Sketch Map",
                        style = TextStyle(fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 13.sp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- 3. SEARCH & ARCHIVE FILTERS ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (isBn) "মামলা, জিডি বা তদন্তকারী খুঁজুন" else "Search cases, GD, or IO") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("search_field"),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PoliceNavy,
                        unfocusedBorderColor = Color.LightGray
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Status filter chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf("All", "Draft", "Submitted", "Approved")
                filters.forEach { filter ->
                    val isSelected = selectedFilter == filter
                    val label = when (filter) {
                        "All" -> if (isBn) "সকল মামলা" else "All Cases"
                        "Draft" -> if (isBn) "খসড়া" else "Drafts"
                        "Submitted" -> if (isBn) "পর্যালোধীন" else "Submitted"
                        "Approved" -> if (isBn) "অনুমোদিত" else "Approved"
                        else -> filter
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PoliceNavy,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // --- 4. SECURE RECORDS LIST ---
            Text(
                text = if (isBn) "সংরক্ষিত মামলার তালিকা" else "Archived Records List",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredCases.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isBn) "কোনো মামলার রেকর্ড পাওয়া যায়নি" else "No matching cases found",
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn) "নতুন রেকর্ড যোগ করতে 'নতুন মামলা' বোতামে চাপুন" else "Create a new case from the actions above",
                            color = Color.LightGray,
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredCases) { crimeCase ->
                        CaseListItem(
                            crimeCase = crimeCase,
                            isBn = isBn,
                            onClick = { onCaseSelected(crimeCase) }
                        )
                    }
                }
            }
        }
    }

    // --- NEW CASE GENERATOR DIALOG FORM ---
    if (showNewCaseDialog) {
        var policeStation by remember { mutableStateOf("") }
        var caseNumber by remember { mutableStateOf("") }
        var gdNumber by remember { mutableStateOf("") }
        var sectionsOfLaw by remember { mutableStateOf("") }
        var ioName by remember { mutableStateOf("") }
        var ioRank by remember { mutableStateOf("") }
        var ioForceNo by remember { mutableStateOf("") }
        var district by remember { mutableStateOf("") }
        var division by remember { mutableStateOf("") }
        var selectedTemplate by remember { mutableStateOf("Murder") }

        val crimeTemplates = listOf("Murder", "Robbery", "Dacoity", "Theft", "Burglary", "Riot", "Arson", "Rape", "Kidnapping", "Accident")

        AlertDialog(
            onDismissRequest = { showNewCaseDialog = false },
            title = {
                Text(
                    text = if (isBn) "নতুন ফৌজদারি মামলা রেকর্ড" else "Record New Criminal Case",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = PoliceNavy
                )
            },
            text = {
                Box(modifier = Modifier.heightIn(max = 400.dp)) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            Text(if (isBn) "অপরাধের ধরন (টেমপ্লেট)" else "Crime Template", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Scrollable template choice chips
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    LazyColumn(
                                        modifier = Modifier.height(95.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Chunk templates for display grid
                                        val chunks = crimeTemplates.chunked(3)
                                        items(chunks) { chunk ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                chunk.forEach { temp ->
                                                    val isSelected = selectedTemplate == temp
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(if (isSelected) PoliceGold else Color(0xFFE2E8F0))
                                                            .clickable { selectedTemplate = temp }
                                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = temp,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSelected) Color.Black else DarkText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = policeStation,
                                onValueChange = { policeStation = it },
                                label = { Text(if (isBn) "থানার নাম (Police Station)" else "Police Station") },
                                modifier = Modifier.fillMaxWidth().testTag("input_ps"),
                                singleLine = true
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = caseNumber,
                                onValueChange = { caseNumber = it },
                                label = { Text(if (isBn) "মামলা নম্বর (Case Number)" else "Case Number") },
                                modifier = Modifier.fillMaxWidth().testTag("input_case_num"),
                                singleLine = true
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = gdNumber,
                                onValueChange = { gdNumber = it },
                                label = { Text(if (isBn) "জিডি নম্বর (GD Number)" else "GD Number") },
                                modifier = Modifier.fillMaxWidth().testTag("input_gd"),
                                singleLine = true
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = sectionsOfLaw,
                                onValueChange = { sectionsOfLaw = it },
                                label = { Text(if (isBn) "আইনের ধারা (Sections of Law)" else "Sections of Law") },
                                modifier = Modifier.fillMaxWidth().testTag("input_sections"),
                                singleLine = true
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = ioName,
                                onValueChange = { ioName = it },
                                label = { Text(if (isBn) "তদন্তকারী কর্মকর্তার নাম" else "I.O. Name") },
                                modifier = Modifier.fillMaxWidth().testTag("input_io_name"),
                                singleLine = true
                            )
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = ioRank,
                                    onValueChange = { ioRank = it },
                                    label = { Text(if (isBn) "পদবি (Rank)" else "Rank") },
                                    modifier = Modifier.weight(1f).testTag("input_io_rank"),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = ioForceNo,
                                    onValueChange = { ioForceNo = it },
                                    label = { Text(if (isBn) "ফোর্স নং" else "Force No") },
                                    modifier = Modifier.weight(1f).testTag("input_io_force"),
                                    singleLine = true
                                )
                            }
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = district,
                                    onValueChange = { district = it },
                                    label = { Text(if (isBn) "জেলা" else "District") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = division,
                                    onValueChange = { division = it },
                                    label = { Text(if (isBn) "বিভাগ" else "Division") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCase(
                            policeStation.ifEmpty { "Dhaka Central" },
                            caseNumber.ifEmpty { "CASE/${System.currentTimeMillis().toString().takeLast(5)}" },
                            gdNumber.ifEmpty { "GD/${System.currentTimeMillis().toString().takeLast(4)}" },
                            sectionsOfLaw.ifEmpty { "302/34 Penal Code" },
                            ioName.ifEmpty { "Inspector S. Rahman" },
                            ioRank.ifEmpty { "Inspector (Investigation)" },
                            ioForceNo.ifEmpty { "IO/3920" },
                            district.ifEmpty { "Dhaka" },
                            division.ifEmpty { "Dhaka" },
                            selectedTemplate,
                            if (isBn) "Bengali" else "English"
                        )
                        showNewCaseDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PoliceNavy),
                    modifier = Modifier.testTag("submit_case_button")
                ) {
                    Text(if (isBn) "ম্যাপ খসড়া করুন" else "Create Sketch Map")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCaseDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    textColor: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = DarkText.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun CaseListItem(
    crimeCase: Case,
    isBn: Boolean,
    onClick: () -> Unit
) {
    val statusColor = when (crimeCase.status) {
        "Approved" -> Color(0xFF137333)
        "Submitted" -> AccentBlue
        else -> PoliceGold
    }

    val statusBg = when (crimeCase.status) {
        "Approved" -> Color(0xFFE6F4EA)
        "Submitted" -> AccentBlue.copy(alpha = 0.15f)
        else -> PoliceGold.copy(alpha = 0.15f)
    }

    val statusLabel = when (crimeCase.status) {
        "Approved" -> if (isBn) "অনুমোদিত" else "Approved"
        "Submitted" -> if (isBn) "পর্যালোধীন" else "Pending Review"
        else -> if (isBn) "খসড়া ড্রাফট" else "Draft"
    }

    val dateLabel = if (isBn) "তারিখ: ${crimeCase.caseDate}" else "Date: ${crimeCase.caseDate}"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("case_item_${crimeCase.id}"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(statusBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Station: ${crimeCase.policeStation}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isBn) "মামলা নম্বর: ${crimeCase.caseNumber}" else "Case Number: ${crimeCase.caseNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Sections: ${crimeCase.sectionsOfLaw}",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = dateLabel,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = "IO: ${crimeCase.ioName} (${crimeCase.ioRank})",
                    fontSize = 11.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = null,
                tint = PoliceNavy,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
