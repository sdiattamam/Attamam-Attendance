package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.OfficeLocation
import com.example.data.model.Profile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.util.LocationHelper
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun AdminEmployeesTabContent(
  currentAdminId: String?,
  profiles: List<Profile>,
  searchQuery: String,
  roleFilter: com.example.data.model.RoleFilter,
  availableDepartments: List<String>,
  selectedDepartmentFilter: String?,
  onSearchQueryChange: (String) -> Unit,
  onRoleFilterChange: (com.example.data.model.RoleFilter) -> Unit,
  onDepartmentFilterChange: (String?) -> Unit,
  onUpdateRole: (targetUserId: String, newRole: String) -> Unit,
  onEditEmployee: (targetUserId: String, fullName: String, nip: String?, department: String, role: String) -> Unit,
  onDeleteEmployee: (targetUserId: String) -> Unit,
) {
  var roleTargetProfile by remember { mutableStateOf<Profile?>(null) }
  var editTargetProfile by remember { mutableStateOf<Profile?>(null) }
  var deleteTargetProfile by remember { mutableStateOf<Profile?>(null) }

  val filteredProfiles = remember(profiles, searchQuery, roleFilter, selectedDepartmentFilter) {
    val q = searchQuery.trim()
    profiles.filter { p ->
      val roleOk = when (roleFilter) {
        com.example.data.model.RoleFilter.SEMUA -> true
        com.example.data.model.RoleFilter.ADMIN -> p.isAdmin
        com.example.data.model.RoleFilter.PEGAWAI -> !p.isAdmin
      }
      val deptOk = selectedDepartmentFilter.isNullOrBlank() ||
        p.department.equals(selectedDepartmentFilter, ignoreCase = true)
      val qOk = q.isBlank() ||
        p.fullName.contains(q, ignoreCase = true) ||
        p.department.contains(q, ignoreCase = true) ||
        (p.nip?.contains(q, ignoreCase = true) == true)
      roleOk && deptOk && qOk
    }
  }

  roleTargetProfile?.let { target ->
    val promoteToAdmin = !target.isAdmin
    AlertDialog(
      onDismissRequest = { roleTargetProfile = null },
      title = {
        Text(if (promoteToAdmin) "Jadikan Admin?" else "Ubah ke Pegawai?")
      },
      text = {
        Text(
          if (promoteToAdmin) {
            "Berikan akses Dashboard Admin penuh kepada ${target.fullName}?"
          } else {
            "Cabut hak akses Admin dari ${target.fullName} dan ubah menjadi Guru/Pegawai biasa?"
          }
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateRole(target.id, if (promoteToAdmin) "admin" else "employee")
            roleTargetProfile = null
          },
          modifier = Modifier.testTag("admin_confirm_role_change_button"),
        ) { Text("Ya, Ubah") }
      },
      dismissButton = {
        TextButton(onClick = { roleTargetProfile = null }) { Text("Batal") }
      },
    )
  }

  editTargetProfile?.let { target ->
    EmployeeEditorDialog(
      profile = target,
      isSelf = target.id == currentAdminId,
      onDismiss = { editTargetProfile = null },
      onSave = { name, nip, dept, role ->
        onEditEmployee(target.id, name, nip, dept, role)
        editTargetProfile = null
      },
    )
  }

  deleteTargetProfile?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTargetProfile = null },
      title = { Text("Hapus Pegawai?") },
      text = {
        Text(
          "Data profil, riwayat absensi, dan pengajuan izin milik \"${target.fullName}\" akan dihapus dari aplikasi. " +
            "Catatan: untuk menghapus akun login email sepenuhnya, hapus juga di Supabase Dashboard → Authentication."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteEmployee(target.id)
            deleteTargetProfile = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("admin_confirm_delete_employee_button"),
        ) { Text("Hapus") }
      },
      dismissButton = {
        TextButton(onClick = { deleteTargetProfile = null }) { Text("Batal") }
      },
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchQueryChange,
      label = { Text("Cari nama, NIP, atau unit...") },
      leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 6.dp)
        .testTag("admin_employee_search_input"),
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      com.example.data.model.RoleFilter.entries.forEach { rf ->
        androidx.compose.material3.FilterChip(
          selected = roleFilter == rf,
          onClick = { onRoleFilterChange(rf) },
          label = { Text(rf.label) },
          modifier = Modifier.testTag("admin_emp_role_${rf.name.lowercase()}"),
        )
      }
    }

    if (availableDepartments.isNotEmpty()) {
      androidx.compose.foundation.layout.Box(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
      ) {
        DepartmentFilterRow(
          departments = availableDepartments,
          selectedDepartment = selectedDepartmentFilter,
          onSelect = onDepartmentFilterChange,
        )
      }
    }

    if (filteredProfiles.isEmpty()) {
      EmptyStateView(
        icon = Icons.Outlined.Group,
        title = "Pegawai Tidak Ditemukan",
        description = "Tidak ada data guru atau staf yang cocok dengan filter atau pencarian Anda.",
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filteredProfiles, key = { it.id }) { profile ->
          val isSelf = profile.id == currentAdminId
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = profile.fullName.ifBlank { "Tanpa Nama" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${profile.department} • NIP: ${profile.nip?.ifBlank { "-" } ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                StatusPill(
                  label = if (profile.isAdmin) "Admin" else "Pegawai",
                  background = if (profile.isAdmin) {
                    MaterialTheme.colorScheme.secondaryContainer
                  } else {
                    MaterialTheme.colorScheme.primaryContainer
                  },
                  foreground = if (profile.isAdmin) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  },
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.Face,
                    contentDescription = null,
                    tint = if (profile.hasFaceEnrolled) StatusSuccess else StatusWarning,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (profile.hasFaceEnrolled) "Wajah Terdaftar" else "Belum Rekam Wajah",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (profile.hasFaceEnrolled) StatusSuccess else StatusWarning,
                  )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { editTargetProfile = profile },
                    modifier = Modifier.testTag("admin_edit_employee_${profile.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Edit,
                      contentDescription = "Edit pegawai ${profile.fullName}",
                    )
                  }
                  if (!isSelf) {
                    IconButton(
                      onClick = { roleTargetProfile = profile },
                      modifier = Modifier.testTag("admin_toggle_role_${profile.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = if (profile.isAdmin) "Ubah ke pegawai" else "Jadikan admin",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                    IconButton(
                      onClick = { deleteTargetProfile = profile },
                      modifier = Modifier.testTag("admin_delete_employee_${profile.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus pegawai ${profile.fullName}",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
              }
            }
          }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }
}

@Composable
private fun EmployeeEditorDialog(
  profile: Profile,
  isSelf: Boolean,
  onDismiss: () -> Unit,
  onSave: (fullName: String, nip: String?, department: String, role: String) -> Unit,
) {
  var fullName by rememberSaveable(profile.id) { mutableStateOf(profile.fullName) }
  var nip by rememberSaveable(profile.id) { mutableStateOf(profile.nip.orEmpty()) }
  var department by rememberSaveable(profile.id) { mutableStateOf(profile.department) }
  var isAdminRole by rememberSaveable(profile.id) { mutableStateOf(profile.isAdmin) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit Data Pegawai") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Nama Lengkap") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_edit_emp_name_input"),
        )
        OutlinedTextField(
          value = nip,
          onValueChange = { nip = it },
          label = { Text("NIP / NIY") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_edit_emp_nip_input"),
        )
        OutlinedTextField(
          value = department,
          onValueChange = { department = it },
          label = { Text("Unit / Mata Pelajaran") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_edit_emp_dept_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Akses Admin", style = MaterialTheme.typography.bodyMedium)
            if (isSelf) {
              Text(
                text = "Akun sendiri tidak dapat diturunkan",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = isAdminRole,
            enabled = !isSelf,
            onCheckedChange = { isAdminRole = it },
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            fullName,
            nip.takeIf { it.isNotBlank() },
            department,
            if (isAdminRole) "admin" else "employee",
          )
        },
        modifier = Modifier.testTag("admin_save_employee_button"),
      ) { Text("Simpan") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@Composable
fun AdminLocationsTabContent(
  locations: List<OfficeLocation>,
  onSaveLocation: (existingId: String?, name: String, lat: String, lng: String, radius: String, isActive: Boolean) -> Unit,
  onDeleteLocation: (locationId: String) -> Unit,
  onCaptureCurrentGps: suspend (LocationHelper) -> Result<Pair<Double, Double>>,
) {
  var editingLocation by remember { mutableStateOf<OfficeLocation?>(null) }
  var showLocationDialog by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<OfficeLocation?>(null) }

  if (showLocationDialog) {
    LocationEditorDialog(
      initial = editingLocation,
      onCaptureCurrentGps = onCaptureCurrentGps,
      onDismiss = {
        showLocationDialog = false
        editingLocation = null
      },
      onSave = { name, lat, lng, radius, active ->
        onSaveLocation(editingLocation?.id, name, lat, lng, radius, active)
        showLocationDialog = false
        editingLocation = null
      },
    )
  }

  deleteTarget?.let { loc ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Hapus Lokasi Sekolah?") },
      text = { Text("Lokasi \"${loc.name}\" akan dihapus dari daftar geofencing absensi.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteLocation(loc.id)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Hapus") }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
      },
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Button(
        onClick = {
          editingLocation = null
          showLocationDialog = true
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("admin_add_location_button"),
      ) {
        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Tambah Titik Lokasi Sekolah", fontWeight = FontWeight.SemiBold)
      }
    }

    if (locations.isEmpty()) {
      item {
        EmptyStateView(
          icon = Icons.Outlined.LocationOn,
          title = "Belum Ada Lokasi Sekolah",
          description = "Tambahkan koordinat GPS SD Islam At-Tamam untuk validasi jarak absensi.",
        )
      }
    } else {
      items(locations, key = { it.id }) { loc ->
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
                text = loc.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
              )
              StatusPill(
                label = if (loc.isActive) "Aktif" else "Nonaktif",
                background = if (loc.isActive) StatusSuccessContainer else StatusWarningContainer,
                foreground = if (loc.isActive) StatusSuccess else StatusWarning,
              )
            }

            Text(
              text = String.format(Locale.US, "Koordinat: %.6f, %.6f", loc.latitude, loc.longitude),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "Radius geofencing: ${loc.radiusMeters} meter",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              IconButton(
                onClick = {
                  editingLocation = loc
                  showLocationDialog = true
                },
                modifier = Modifier.testTag("admin_edit_location_${loc.id}"),
              ) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit lokasi ${loc.name}")
              }
              IconButton(
                onClick = { deleteTarget = loc },
                modifier = Modifier.testTag("admin_delete_location_${loc.id}"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.DeleteOutline,
                  contentDescription = "Hapus lokasi ${loc.name}",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun LocationEditorDialog(
  initial: OfficeLocation?,
  onCaptureCurrentGps: suspend (LocationHelper) -> Result<Pair<Double, Double>>,
  onDismiss: () -> Unit,
  onSave: (name: String, lat: String, lng: String, radius: String, isActive: Boolean) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val locationHelper = remember(context) { LocationHelper(context) }

  var name by rememberSaveable { mutableStateOf(initial?.name ?: "SD Islam At-Tamam") }
  var latText by rememberSaveable { mutableStateOf(initial?.latitude?.toString() ?: "") }
  var lngText by rememberSaveable { mutableStateOf(initial?.longitude?.toString() ?: "") }
  var radiusText by rememberSaveable { mutableStateOf(initial?.radiusMeters?.toString() ?: "100") }
  var isActive by rememberSaveable { mutableStateOf(initial?.isActive ?: true) }
  var gpsNote by remember { mutableStateOf<String?>(null) }

  val readGpsNow: () -> Unit = {
    scope.launch {
      gpsNote = "Mengambil koordinat GPS..."
      val result = onCaptureCurrentGps(locationHelper)
      result.onSuccess { (lat, lng) ->
        latText = String.format(Locale.US, "%.6f", lat)
        lngText = String.format(Locale.US, "%.6f", lng)
        gpsNote = "Koordinat berhasil diambil dari GPS perangkat."
      }.onFailure { err ->
        gpsNote = err.localizedMessage ?: "Gagal mengambil koordinat GPS."
      }
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { grants ->
    val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (ok) readGpsNow() else gpsNote = "Izin lokasi ditolak."
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(if (initial == null) "Tambah Lokasi Sekolah" else "Edit Lokasi Sekolah")
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Nama Lokasi") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = latText,
          onValueChange = { latText = it },
          label = { Text("Latitude") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = lngText,
          onValueChange = { lngText = it },
          label = { Text("Longitude") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
          onClick = {
            val granted = ContextCompat.checkSelfPermission(
              context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
              readGpsNow()
            } else {
              permissionLauncher.launch(
                arrayOf(
                  Manifest.permission.ACCESS_FINE_LOCATION,
                  Manifest.permission.ACCESS_COARSE_LOCATION,
                )
              )
            }
          },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("admin_use_current_gps_button"),
        ) {
          Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Gunakan GPS Saat Ini")
        }
        if (!gpsNote.isNullOrBlank()) {
          Text(
            text = gpsNote.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        OutlinedTextField(
          value = radiusText,
          onValueChange = { radiusText = it },
          label = { Text("Radius (meter)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Status Aktif", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isActive, onCheckedChange = { isActive = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, latText, lngText, radiusText, isActive) },
        modifier = Modifier.testTag("admin_save_location_button"),
      ) { Text("Simpan") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}
