package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.EmployeeLeaderboardEntry
import com.example.data.model.EmployeeRecapRow
import com.example.data.model.LeaderboardSortMode
import com.example.data.model.ReportPeriodType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAppAppearance
import com.example.ui.theme.MedalBronze
import com.example.ui.theme.MedalBronzeContainer
import com.example.ui.theme.MedalGold
import com.example.ui.theme.MedalGoldContainer
import com.example.ui.theme.MedalSilver
import com.example.ui.theme.MedalSilverContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.util.DateTimeHelper
import com.example.viewmodel.AdminUiState
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AdminRecapTabContent(
  uiState: AdminUiState,
  isAdmin: Boolean,
  recapRows: List<EmployeeRecapRow>,
  onSelectPeriodType: (ReportPeriodType) -> Unit,
  onShiftPeriod: (Int) -> Unit,
  onSelectDepartment: (String?) -> Unit,
  onBuildExcelBytes: (schoolName: String, primaryHexRgb: String) -> ByteArray,
  onExportSuccess: (String) -> Unit,
  onExportError: (String) -> Unit,
  onDeletePeriodAttendances: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val appearance = LocalAppAppearance.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val primaryHex = rememberColorHex(primaryColor)
  var showDeletePeriodDialog by remember { mutableStateOf(false) }

  if (showDeletePeriodDialog) {
    AlertDialog(
      onDismissRequest = { showDeletePeriodDialog = false },
      title = { Text("Hapus Riwayat Periode Ini?") },
      text = {
        Text(
          "Sebanyak ${uiState.reportAttendances.size} riwayat kehadiran untuk periode ${uiState.currentReportPeriodLabel} " +
            "beserta foto buktinya akan dihapus permanen.\n\nDisarankan mengunduh Excel terlebih dahulu sebagai arsip."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeletePeriodDialog = false
            onDeletePeriodAttendances()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("admin_confirm_delete_period_button"),
        ) { Text("Ya, Hapus Periode") }
      },
      dismissButton = {
        TextButton(onClick = { showDeletePeriodDialog = false }) { Text("Batal") }
      },
    )
  }

  val createDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(
      "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      runCatching {
        withContext(Dispatchers.IO) {
          val bytes = onBuildExcelBytes(appearance.schoolName, primaryHex)
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(bytes)
            stream.flush()
          } ?: error("Tidak dapat membuka lokasi penyimpanan file.")
        }
      }.onSuccess {
        onExportSuccess("File Excel berhasil disimpan: ${uiState.suggestedExcelFileName}")
      }.onFailure { err ->
        onExportError(err.localizedMessage ?: "Gagal menyimpan file Excel.")
      }
    }
  }

  val shareExcel: () -> Unit = {
    scope.launch {
      runCatching {
        val shareFile = withContext(Dispatchers.IO) {
          val bytes = onBuildExcelBytes(appearance.schoolName, primaryHex)
          val dir = File(context.cacheDir, "reports").apply { mkdirs() }
          val file = File(dir, uiState.suggestedExcelFileName)
          file.writeBytes(bytes)
          file
        }
        val uri = FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          shareFile,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
          type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, "${appearance.schoolName} — ${uiState.currentReportPeriodLabel}")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Rekap Excel"))
      }.onFailure { err ->
        onExportError(err.localizedMessage ?: "Gagal membagikan file Excel.")
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ReportPeriodType.entries) { period ->
          FilterChip(
            selected = uiState.reportPeriodType == period,
            onClick = { onSelectPeriodType(period) },
            label = { Text(period.label) },
            modifier = Modifier.testTag("admin_recap_period_${period.name.lowercase()}"),
          )
        }
      }
    }

    item {
      PeriodStepperCard(
        label = uiState.currentReportPeriodLabel,
        onPrevious = { onShiftPeriod(-1) },
        onNext = { onShiftPeriod(1) },
        prevTag = "admin_recap_prev_button",
        nextTag = "admin_recap_next_button",
      )
    }

    if (uiState.availableDepartments.isNotEmpty()) {
      item {
        DepartmentFilterRow(
          departments = uiState.availableDepartments,
          selectedDepartment = uiState.selectedDepartmentFilter,
          onSelect = onSelectDepartment,
        )
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.TableChart,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "Ekspor ke Excel (.xlsx)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "2 sheet rapi: Rekap Pegawai & Detail Kehadiran (${recapRows.size} pegawai)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { createDocumentLauncher.launch(uiState.suggestedExcelFileName) },
              enabled = !uiState.isLoadingReport,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("admin_export_excel_button"),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Simpan Excel")
            }

            OutlinedButton(
              onClick = shareExcel,
              enabled = !uiState.isLoadingReport,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("admin_share_excel_button"),
            ) {
              Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Bagikan")
            }
          }
        }
      }
    }

    item {
      SectionHeader(
        title = "Pratinjau Tabel Rekap",
        subtitle = "Geser tabel ke samping untuk melihat semua kolom",
      )
    }

    if (uiState.isLoadingReport) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      }
    } else if (recapRows.isEmpty()) {
      item {
        EmptyStateView(
          icon = Icons.Outlined.TableChart,
          title = "Tidak Ada Data Rekap",
          description = "Belum ada data pegawai atau filter unit tidak cocok.",
        )
      }
    } else {
      item {
        RecapHorizontalTableCard(rows = recapRows)
      }
    }

    if (isAdmin) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Hapus Riwayat Periode (${uiState.reportPeriodType.label})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.error,
            )
            Text(
              text = "Hapus seluruh catatan kehadiran pada ${uiState.currentReportPeriodLabel} (${uiState.reportAttendances.size} catatan). Khusus Admin.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = { showDeletePeriodDialog = true },
              enabled = !uiState.isLoadingReport && uiState.reportAttendances.isNotEmpty(),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_delete_period_button"),
            ) {
              Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Hapus Riwayat Periode Ini")
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun RecapHorizontalTableCard(rows: List<EmployeeRecapRow>) {
  val scrollState = rememberScrollState()
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(scrollState),
    ) {
      // Header row
      Row(
        modifier = Modifier
          .background(MaterialTheme.colorScheme.primary)
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TableCell("No", 36.dp, Color.White, true, TextAlign.Center)
        TableCell("Nama Pegawai", 150.dp, Color.White, true, TextAlign.Start)
        TableCell("Unit", 100.dp, Color.White, true, TextAlign.Start)
        TableCell("Tepat", 56.dp, Color.White, true, TextAlign.Center)
        TableCell("Telat", 56.dp, Color.White, true, TextAlign.Center)
        TableCell("Izin", 56.dp, Color.White, true, TextAlign.Center)
        TableCell("Rata² Masuk", 96.dp, Color.White, true, TextAlign.Center)
        TableCell("Hadir %", 68.dp, Color.White, true, TextAlign.Center)
      }

      rows.forEachIndexed { idx, row ->
        val rowBg = if (idx % 2 == 1) {
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        } else {
          MaterialTheme.colorScheme.surface
        }
        val fg = MaterialTheme.colorScheme.onSurface
        Row(
          modifier = Modifier
            .background(rowBg)
            .padding(horizontal = 12.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TableCell("${idx + 1}", 36.dp, fg, false, TextAlign.Center)
          TableCell(row.profile.fullName.ifBlank { "Tanpa Nama" }, 150.dp, fg, true, TextAlign.Start)
          TableCell(row.profile.department, 100.dp, MaterialTheme.colorScheme.onSurfaceVariant, false, TextAlign.Start)
          TableCell("${row.totalHadirTepat}", 56.dp, StatusSuccess, true, TextAlign.Center)
          TableCell("${row.totalTerlambat}", 56.dp, StatusWarning, true, TextAlign.Center)
          TableCell("${row.totalIzinGabungan}", 56.dp, StatusInfo, true, TextAlign.Center)
          TableCell(DateTimeHelper.formatMinutesAsTime(row.averageClockInMinutes), 96.dp, fg, false, TextAlign.Center)
          TableCell(String.format(Locale.US, "%.0f%%", row.attendanceRatePercent), 68.dp, MaterialTheme.colorScheme.primary, true, TextAlign.Center)
        }
        if (idx < rows.lastIndex) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        }
      }
    }
  }
}

@Composable
private fun TableCell(
  text: String,
  width: androidx.compose.ui.unit.Dp,
  color: Color,
  bold: Boolean,
  align: TextAlign,
) {
  Text(
    text = text,
    color = color,
    style = MaterialTheme.typography.bodySmall,
    fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
    textAlign = align,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier
      .width(width)
      .padding(horizontal = 4.dp),
  )
}

@Composable
fun AdminLeaderboardTabContent(
  uiState: AdminUiState,
  onSelectPeriodType: (ReportPeriodType) -> Unit,
  onShiftPeriod: (Int) -> Unit,
  onSelectDepartment: (String?) -> Unit,
  onSelectSortMode: (LeaderboardSortMode) -> Unit,
) {
  val entries = uiState.leaderboardEntries
  val topThree = entries.take(3)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(ReportPeriodType.BULANAN, ReportPeriodType.SEMESTER).forEach { period ->
          FilterChip(
            selected = uiState.reportPeriodType == period,
            onClick = { onSelectPeriodType(period) },
            label = { Text(period.label) },
            modifier = Modifier.testTag("admin_lb_period_${period.name.lowercase()}"),
          )
        }
      }
    }

    item {
      PeriodStepperCard(
        label = uiState.currentReportPeriodLabel,
        onPrevious = { onShiftPeriod(-1) },
        onNext = { onShiftPeriod(1) },
        prevTag = "admin_lb_prev_button",
        nextTag = "admin_lb_next_button",
      )
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(LeaderboardSortMode.entries) { mode ->
          FilterChip(
            selected = uiState.leaderboardSortMode == mode,
            onClick = { onSelectSortMode(mode) },
            label = { Text(mode.label) },
            modifier = Modifier.testTag("admin_lb_sort_${mode.name.lowercase()}"),
          )
        }
      }
    }

    if (uiState.availableDepartments.isNotEmpty()) {
      item {
        DepartmentFilterRow(
          departments = uiState.availableDepartments,
          selectedDepartment = uiState.selectedDepartmentFilter,
          onSelect = onSelectDepartment,
        )
      }
    }

    if (uiState.isLoadingReport) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      }
    } else if (entries.isEmpty()) {
      item {
        EmptyStateView(
          icon = Icons.Outlined.EmojiEvents,
          title = "Belum Ada Data Peringkat",
          description = "Peringkat kedisiplinan pegawai muncul setelah ada catatan absensi pada periode ini.",
        )
      }
    } else {
      item {
        LeaderboardPodiumCard(topThree = topThree, sortMode = uiState.leaderboardSortMode)
      }

      item {
        SectionHeader(
          title = "Peringkat Lengkap (${entries.size})",
          subtitle = "Diurutkan berdasarkan ${uiState.leaderboardSortMode.label}",
        )
      }

      items(entries, key = { it.profile.id }) { entry ->
        LeaderboardRankRow(entry = entry)
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun LeaderboardPodiumCard(
  topThree: List<EmployeeLeaderboardEntry>,
  sortMode: LeaderboardSortMode,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Outlined.EmojiEvents,
          contentDescription = null,
          tint = MedalGold,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "3 Besar Pegawai Terbaik",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        val second = topThree.getOrNull(1)
        val first = topThree.getOrNull(0)
        val third = topThree.getOrNull(2)

        PodiumSlot(
          entry = second,
          medalBg = MedalSilverContainer,
          medalFg = MedalSilver,
          barHeight = 58.dp,
          sortMode = sortMode,
          modifier = Modifier.weight(1f),
        )
        PodiumSlot(
          entry = first,
          medalBg = MedalGoldContainer,
          medalFg = MedalGold,
          barHeight = 82.dp,
          sortMode = sortMode,
          modifier = Modifier.weight(1f),
        )
        PodiumSlot(
          entry = third,
          medalBg = MedalBronzeContainer,
          medalFg = MedalBronze,
          barHeight = 46.dp,
          sortMode = sortMode,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun PodiumSlot(
  entry: EmployeeLeaderboardEntry?,
  medalBg: Color,
  medalFg: Color,
  barHeight: androidx.compose.ui.unit.Dp,
  sortMode: LeaderboardSortMode,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (entry != null) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(medalBg),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "#${entry.rank}",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = medalFg,
        )
      }
      Text(
        text = entry.profile.fullName.ifBlank { "Tanpa Nama" },
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      val metricLabel = when (sortMode) {
        LeaderboardSortMode.SKOR -> "${entry.disciplineScore.toInt()} pts"
        LeaderboardSortMode.KEHADIRAN -> "${entry.totalHadir} hari"
        LeaderboardSortMode.JAM_MASUK -> DateTimeHelper.formatMinutesAsTime(entry.averageClockInMinutes).replace(" WIB", "")
        LeaderboardSortMode.IZIN -> "${entry.totalIzinDanCuti} izin"
      }
      Text(
        text = metricLabel,
        style = MaterialTheme.typography.labelSmall,
        color = medalFg,
        fontWeight = FontWeight.SemiBold,
      )
    } else {
      Spacer(modifier = Modifier.height(60.dp))
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(barHeight)
        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
        .background(medalBg),
      contentAlignment = Alignment.Center,
    ) {
      entry?.let {
        Text(
          text = "${it.rank}",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = medalFg.copy(alpha = 0.85f),
        )
      }
    }
  }
}

@Composable
private fun LeaderboardRankRow(entry: EmployeeLeaderboardEntry) {
  val (badgeBg, badgeFg) = when (entry.rank) {
    1 -> MedalGoldContainer to MedalGold
    2 -> MedalSilverContainer to MedalSilver
    3 -> MedalBronzeContainer to MedalBronze
    else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(badgeBg),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "#${entry.rank}",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = badgeFg,
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = entry.profile.fullName.ifBlank { "Tanpa Nama" },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = entry.profile.department,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = DateTimeHelper.formatMinutesAsTime(entry.averageClockInMinutes).replace(" WIB", ""),
              style = MaterialTheme.typography.labelSmall,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Group, contentDescription = null, modifier = Modifier.size(13.dp), tint = StatusSuccess)
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "${entry.totalHadir} hadir (${entry.totalHadirTepat} tepat)",
              style = MaterialTheme.typography.labelSmall,
              color = StatusSuccess,
            )
          }
          Text(
            text = "${entry.totalIzinDanCuti} izin",
            style = MaterialTheme.typography.labelSmall,
            color = if (entry.totalIzinDanCuti == 0) StatusSuccess else StatusWarning,
          )
        }
      }

      StatusPill(
        label = "${entry.disciplineScore.toInt()} pts",
        background = MaterialTheme.colorScheme.primaryContainer,
        foreground = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  }
}

@Composable
fun PeriodStepperCard(
  label: String,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  prevTag: String,
  nextTag: String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(16.dp),
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onPrevious, modifier = Modifier.testTag(prevTag)) {
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Periode sebelumnya")
      }
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(1f),
      )
      IconButton(onClick = onNext, modifier = Modifier.testTag(nextTag)) {
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Periode berikutnya")
      }
    }
  }
}

@Composable
fun DepartmentFilterRow(
  departments: List<String>,
  selectedDepartment: String?,
  onSelect: (String?) -> Unit,
) {
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    item {
      FilterChip(
        selected = selectedDepartment == null,
        onClick = { onSelect(null) },
        label = { Text("Semua Unit") },
      )
    }
    items(departments) { dept ->
      FilterChip(
        selected = selectedDepartment == dept,
        onClick = { onSelect(if (selectedDepartment == dept) null else dept) },
        label = { Text(dept) },
      )
    }
  }
}

private fun rememberColorHex(color: Color): String {
  val rgb = color.toArgb() and 0xFFFFFF
  return String.format(Locale.US, "%06X", rgb)
}
