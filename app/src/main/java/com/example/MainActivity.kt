package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.screens.CaseEditorScreen
import com.example.ui.screens.MainDashboard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CaseViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    
    // Core database-backed state coordinator
    val viewModel = CaseViewModel(applicationContext)

    setContent {
      MyApplicationTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          val cases by viewModel.allCases.collectAsState()
          val currentCase by viewModel.currentCase.collectAsState()
          val elements by viewModel.sketchElements.collectAsState()
          val markers by viewModel.personMarkers.collectAsState()
          val lines by viewModel.distanceLines.collectAsState()
          val drawings by viewModel.drawingShapes.collectAsState()
          val signaturePoints by viewModel.signaturePoints.collectAsState()
          val isAiLoading by viewModel.isAiLoading.collectAsState()
          val gpsStatus by viewModel.gpsStatus.collectAsState()
          val pdfFile by viewModel.pdfFile.collectAsState()

          var dashboardLanguage by remember { mutableStateOf("English") }

          if (currentCase == null) {
            MainDashboard(
              cases = cases,
              onCaseSelected = { viewModel.selectCase(it) },
              onCreateCase = { ps, caseNum, gdNum, sections, ioName, ioRank, ioForceNum, dist, div, template, lang ->
                viewModel.createCase(ps, caseNum, gdNum, sections, ioName, ioRank, ioForceNum, dist, div, template, lang)
              },
              defaultLanguage = dashboardLanguage,
              onLanguageToggle = {
                dashboardLanguage = if (dashboardLanguage == "English") "Bengali" else "English"
              }
            )
          } else {
            val activeCase = currentCase!!
            CaseEditorScreen(
              crimeCase = activeCase,
              elements = elements,
              markers = markers,
              lines = lines,
              drawings = drawings,
              signaturePoints = signaturePoints,
              isAiLoading = isAiLoading,
              gpsStatus = gpsStatus,
              pdfFile = pdfFile,
              onDeselected = { viewModel.deselectCase() },
              onLangToggle = { viewModel.toggleLanguage() },
              onUpdateElementPosition = { id, x, y -> viewModel.updateElementPosition(id, x, y) },
              onUpdatePersonPosition = { id, x, y -> viewModel.updatePersonPosition(id, x, y) },
              onManualUpdateElement = { id, nameEn, nameBn, distVal, unit, dir ->
                viewModel.manuallyUpdateElementData(id, nameEn, nameBn, distVal, unit, dir)
              },
              onManualUpdatePerson = { id, nameEn, nameBn ->
                viewModel.manuallyUpdatePersonData(id, nameEn, nameBn)
              },
              onAddElement = { type, nameEn, nameBn -> viewModel.addSketchElement(type, nameEn, nameBn) },
              onAddPerson = { type, nameEn, nameBn -> viewModel.addPersonMarker(type, nameEn, nameBn) },
              onDeleteElement = { id -> viewModel.deleteElement(id) },
              onDeletePerson = { id -> viewModel.deletePerson(id) },
              onAddDistanceLine = { from, to, value, unit -> viewModel.addDistanceLine(from, to, value, unit) },
              onDeleteDistanceLine = { lineId -> viewModel.deleteDistanceLine(lineId) },
              onSaveSignature = { pts -> viewModel.saveSignaturePoints(pts) },
              onClearSignature = { viewModel.clearSignature() },
              onRequestGps = { ctx -> viewModel.requestGpsLocation(ctx) },
              onTriggerVoiceToSketch = { rawText -> viewModel.triggerVoiceToSketchAI(rawText) },
              onTriggerImageToSketch = { bitmap -> viewModel.triggerImageToSketchAI(bitmap) },
              onUpdateReviewStatus = { status, remarks -> viewModel.updateSupervisorStatus(status, remarks) },
              onGeneratePdf = { ctx -> viewModel.generatePdfReport(ctx) },
              onUpdateDrawingShapes = { viewModel.updateDrawingShapes(it) },
              onUpdateElementVisuals = { id, rot, sc, lox, loy, vis, sz, bld, hv ->
                viewModel.updateElementVisuals(id, rot, sc, lox, loy, vis, sz, bld, hv)
              },
              onUpdatePersonVisuals = { id, rot, sc, lox, loy, vis ->
                viewModel.updatePersonVisuals(id, rot, sc, lox, loy, vis)
              },
              onDuplicateElement = { viewModel.duplicateElement(it) },
              onDuplicatePerson = { viewModel.duplicatePerson(it) }
            )
          }
        }
      }
    }
  }
}
