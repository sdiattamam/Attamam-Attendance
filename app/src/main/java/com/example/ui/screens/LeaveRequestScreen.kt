package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.LeaveType
import com.example.ui.components.BannerTone
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.LeaveStatusBadge
import com.example.ui.components.SectionHeader
import com.example.util.DateTimeHelper
import com.example.util.UiState
import com.example.util.isLoading
import com.example.viewmodel.LeaveUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveRequestScreen(
  isAdmin: Boolean,
  currentUserId: String?,
  uiState: LeaveUiState,
  onSubmitLeave: (type: LeaveType, startDate: String, endDate: String, reason: String) -> Unit,
  onCancelPending: (requestId: String) -> Unit,
  onAdminReview: (requestId: String, newStatus: LeaveStatus) -> Unit,
  onClearMessage: () -> Unit,
) {
  var selectedType by rememberSaveable { mutableStateOf(LeaveType.IZIN) }
  var startDate by rememberSaveable { mutableStateOf(DateTimeHelper.todayIsoDate()) }
  var endDate by rememberSaveable { mutableStateOf(DateTimeHelper.todayIsoDate()) }
  var reason by rememberSaveable { mutableStateOf("") }
  var activeDatePickerTarget by rememberSaveable { mutableStateOf<String?>(null) }

  androidx.compose.runtime.LaunchedEffect(uiState.submitState) {
    if (uiState.submitState is UiState.Success) {
      reason = ""
    }
  }

  if (activeDatePickerTarget != null) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { activeDatePickerTarget = null },
      confirmButton = {
        TextButton(
          onClick = {
            val selectedMillis = datePickerState.selectedDateMillis
            if (selectedMillis != null) {
              val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
              }
              val formatted = formatter.format(Date(selectedMillis))
              if (activeDatePickerTarget == "start") {
                startDate = formatted
                if (endDate < formatted) endDate = formatted
              } else {
                endDate = formatted
              }
            }
            activeDatePickerTarget = null
          }
        ) { Text("Pilih") }
      },
      dismissButton = {
        TextButton(onClick = { activeDatePickerTarget = null }) { Text("Batal") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp)
        .statusBarsPadding(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "Pengajuan Izin & Cuti",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Form Pengajuan Baru",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            when (val state = uiState.submitState) {
              is UiState.Error -> InlineStatusBanner(message = state.message, tone = BannerTone.ERROR)
              is UiState.Success -> InlineStatusBanner(message = state.data, tone = BannerTone.SUCCESS)
              else -> Unit
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LeaveType.entries.forEach { type ->
                FilterChip(
                  selected = selectedType == type,
                  onClick = {
                    selectedType = type
                    onClearMessage()
                  },
                  label = { Text(type.label) },
                  modifier = Modifier.testTag("leave_type_${type.dbValue}"),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = { activeDatePickerTarget = "start" },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("leave_start_date_button"),
              ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(startDate, style = MaterialTheme.typography.bodySmall)
              }
              OutlinedButton(
                onClick = { activeDatePickerTarget = "end" },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("leave_end_date_button"),
              ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(endDate, style = MaterialTheme.typography.bodySmall)
              }
            }

            OutlinedTextField(
              value = reason,
              onValueChange = {
                reason = it
                if (uiState.submitState !is UiState.Idle) onClearMessage()
              },
              label = { Text("Alasan / Keterangan") },
              placeholder = { Text("Jelaskan alasan izin, sakit, atau cuti...") },
              minLines = 3,
              maxLines = 5,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("leave_reason_input"),
            )

            Button(
              onClick = {
                onSubmitLeave(selectedType, startDate, endDate, reason)
              },
              enabled = !uiState.submitState.isLoading,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("leave_submit_button"),
            ) {
              if (uiState.submitState.isLoading) {
                CircularProgressIndicator(
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp),
                )
              } else {
                Text("Kirim Pengajuan", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }

      item {
        SectionHeader(
          title = if (isAdmin) "Semua Pengajuan Pegawai" else "Riwayat Pengajuan Saya",
        )
      }

      when (val state = uiState.requestsState) {
        is UiState.Loading -> {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp),
              contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
          }
        }
        is UiState.Error -> {
          item { InlineStatusBanner(message = state.message, tone = BannerTone.ERROR) }
        }
        is UiState.Success -> {
          if (state.data.isEmpty()) {
            item {
              EmptyStateView(
                icon = Icons.Outlined.EventNote,
                title = "Belum Ada Pengajuan",
                description = "Daftar pengajuan izin, sakit, atau cuti Anda akan tampil di sini.",
              )
            }
          } else {
            items(state.data, key = { it.id }) { req ->
              LeaveRequestCard(
                request = req,
                isAdmin = isAdmin,
                isOwner = req.userId == currentUserId,
                onCancel = { onCancelPending(req.id) },
                onApprove = { onAdminReview(req.id, LeaveStatus.APPROVED) },
                onReject = { onAdminReview(req.id, LeaveStatus.REJECTED) },
              )
            }
          }
        }
        is UiState.Idle -> Unit
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun LeaveRequestCard(
  request: LeaveRequest,
  isAdmin: Boolean,
  isOwner: Boolean,
  onCancel: () -> Unit,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  val status = LeaveStatus.fromDbValue(request.status)
  val type = LeaveType.fromDbValue(request.leaveType)

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = type.label,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
        LeaveStatusBadge(status = status)
      }

      Text(
        text = "${DateTimeHelper.formatDisplayDate(request.startDate)} — ${DateTimeHelper.formatDisplayDate(request.endDate)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Text(
        text = request.reason,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (status == LeaveStatus.PENDING) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (isOwner) {
            OutlinedButton(
              onClick = onCancel,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("leave_cancel_button_${request.id}"),
            ) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Batalkan")
            }
          }
          if (isAdmin) {
            Button(
              onClick = onApprove,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("leave_approve_button_${request.id}"),
            ) {
              Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Setujui")
            }
            OutlinedButton(
              onClick = onReject,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("leave_reject_button_${request.id}"),
            ) {
              Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Tolak")
            }
          }
        }
      }
    }
  }
}
