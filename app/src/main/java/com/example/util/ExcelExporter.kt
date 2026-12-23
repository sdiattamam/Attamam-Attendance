package com.example.util

import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.model.EmployeeRecapRow
import com.example.data.model.Profile
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExcelReportMetadata(
  val schoolName: String,
  val reportTitle: String,
  val periodLabel: String,
  val generatedAt: String,
  val primaryHexRgb: String = "0D5C43",
)

object ExcelExporter {

  /**
   * Produces a native OOXML Excel (.xlsx) workbook with 2 styled sheets:
   * 1. "Rekap Pegawai" (summary table + totals footer + freeze panes + auto-filter)
   * 2. "Detail Kehadiran" (chronological attendance records)
   */
  fun buildAttendanceWorkbookBytes(
    meta: ExcelReportMetadata,
    recapRows: List<EmployeeRecapRow>,
    attendances: List<Attendance>,
    profilesById: Map<String, Profile>,
  ): ByteArray {
    val cleanPrimaryHex = meta.primaryHexRgb
      .removePrefix("#")
      .uppercase(Locale.US)
      .takeIf { Regex("^[0-9A-F]{6}$").matches(it) }
      ?: "0D5C43"

    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
      writeEntry(zip, "[Content_Types].xml", contentTypesXml())
      writeEntry(zip, "_rels/.rels", rootRelsXml())
      writeEntry(zip, "xl/workbook.xml", workbookXml())
      writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
      writeEntry(zip, "xl/styles.xml", stylesXml(cleanPrimaryHex))
      writeEntry(zip, "xl/worksheets/sheet1.xml", buildRecapSheetXml(meta, recapRows))
      writeEntry(zip, "xl/worksheets/sheet2.xml", buildDetailSheetXml(meta, attendances, profilesById))
    }
    return out.toByteArray()
  }

  private fun writeEntry(zip: ZipOutputStream, path: String, xml: String) {
    zip.putNextEntry(ZipEntry(path))
    zip.write(xml.toByteArray(Charsets.UTF_8))
    zip.closeEntry()
  }

  private fun buildRecapSheetXml(
    meta: ExcelReportMetadata,
    rows: List<EmployeeRecapRow>,
  ): String {
    val sb = StringBuilder()
    val colWidths = listOf(6, 26, 18, 18, 12, 13, 12, 13, 9, 9, 9, 16, 14)
    val lastColLetter = colName(colWidths.size)

    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
    sb.append("""<sheetViews><sheetView workbookViewId="0">""")
    sb.append("""<pane ySplit="4" topLeftCell="A5" activePane="bottomLeft" state="frozen"/>""")
    sb.append("""</sheetView></sheetViews>""")
    sb.append("""<cols>""")
    colWidths.forEachIndexed { idx, w ->
      sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
    }
    sb.append("""</cols>""")
    sb.append("""<sheetData>""")

    // Row 1: Title banner
    sb.append("""<row r="1" ht="30" customHeight="1">""")
    sb.append(textCell("A1", "${meta.reportTitle} — ${meta.schoolName}", style = 1))
    for (c in 2..colWidths.size) {
      sb.append("""<c r="${colName(c)}1" s="1"/>""")
    }
    sb.append("""</row>""")

    // Row 2: Subtitle / period info
    sb.append("""<row r="2" ht="20" customHeight="1">""")
    sb.append(textCell("A2", "Periode: ${meta.periodLabel}   |   Dicetak: ${meta.generatedAt}", style = 2))
    for (c in 2..colWidths.size) {
      sb.append("""<c r="${colName(c)}2" s="2"/>""")
    }
    sb.append("""</row>""")

    // Row 3: Blank spacer
    sb.append("""<row r="3" ht="8" customHeight="1"/>""")

    // Row 4: Table headers
    val headers = listOf(
      "No",
      "Nama Pegawai",
      "NIP / NIY",
      "Unit / Mapel",
      "Peran",
      "Hadir Tepat",
      "Terlambat",
      "Total Hadir",
      "Izin",
      "Sakit",
      "Cuti",
      "Rata² Jam Masuk",
      "Tingkat Hadir",
    )
    sb.append("""<row r="4" ht="28" customHeight="1">""")
    headers.forEachIndexed { idx, label ->
      sb.append(textCell("${colName(idx + 1)}4", label, style = 3))
    }
    sb.append("""</row>""")

    // Data rows starting at row 5
    var totalTepat = 0
    var totalTerlambat = 0
    var totalHadir = 0
    var totalIzin = 0
    var totalSakit = 0
    var totalCuti = 0
    val clockInAverages = mutableListOf<Double>()

    rows.forEachIndexed { i, row ->
      val r = i + 5
      val isAlt = i % 2 == 1
      val textStyle = if (isAlt) 5 else 4
      val numStyle = if (isAlt) 7 else 6

      totalTepat += row.totalHadirTepat
      totalTerlambat += row.totalTerlambat
      totalHadir += row.totalHariHadir
      totalIzin += row.totalIzin
      totalSakit += row.totalSakit
      totalCuti += row.totalCuti
      row.averageClockInMinutes?.let { clockInAverages.add(it) }

      val avgTimeStr = DateTimeHelper.formatMinutesAsTime(row.averageClockInMinutes)
      val pctStr = String.format(Locale.US, "%.0f%%", row.attendanceRatePercent)

      sb.append("""<row r="$r" ht="22" customHeight="1">""")
      sb.append(numCell("A$r", (i + 1).toDouble(), style = numStyle))
      sb.append(textCell("B$r", row.profile.fullName.ifBlank { "Tanpa Nama" }, style = textStyle))
      sb.append(textCell("C$r", row.profile.nip?.takeIf { it.isNotBlank() } ?: "-", style = numStyle))
      sb.append(textCell("D$r", row.profile.department, style = textStyle))
      sb.append(textCell("E$r", if (row.profile.isAdmin) "Admin" else "Pegawai", style = numStyle))
      sb.append(numCell("F$r", row.totalHadirTepat.toDouble(), style = numStyle))
      sb.append(numCell("G$r", row.totalTerlambat.toDouble(), style = numStyle))
      sb.append(numCell("H$r", row.totalHariHadir.toDouble(), style = numStyle))
      sb.append(numCell("I$r", row.totalIzin.toDouble(), style = numStyle))
      sb.append(numCell("J$r", row.totalSakit.toDouble(), style = numStyle))
      sb.append(numCell("K$r", row.totalCuti.toDouble(), style = numStyle))
      sb.append(textCell("L$r", avgTimeStr, style = numStyle))
      sb.append(textCell("M$r", pctStr, style = numStyle))
      sb.append("""</row>""")
    }

    // Footer totals row
    val footerRow = rows.size + 5
    val overallAvgTime = if (clockInAverages.isNotEmpty()) {
      DateTimeHelper.formatMinutesAsTime(clockInAverages.average())
    } else {
      "--:--"
    }
    val overallRate = if (totalHadir + totalIzin + totalSakit + totalCuti > 0) {
      val denom = (totalHadir + totalIzin + totalSakit + totalCuti).toDouble()
      String.format(Locale.US, "%.0f%%", (totalHadir / denom) * 100.0)
    } else {
      "0%"
    }

    sb.append("""<row r="$footerRow" ht="24" customHeight="1">""")
    sb.append(textCell("A$footerRow", "", style = 8))
    sb.append(textCell("B$footerRow", "TOTAL (${rows.size} Pegawai)", style = 8))
    sb.append(textCell("C$footerRow", "", style = 8))
    sb.append(textCell("D$footerRow", "", style = 8))
    sb.append(textCell("E$footerRow", "", style = 8))
    sb.append(numCell("F$footerRow", totalTepat.toDouble(), style = 9))
    sb.append(numCell("G$footerRow", totalTerlambat.toDouble(), style = 9))
    sb.append(numCell("H$footerRow", totalHadir.toDouble(), style = 9))
    sb.append(numCell("I$footerRow", totalIzin.toDouble(), style = 9))
    sb.append(numCell("J$footerRow", totalSakit.toDouble(), style = 9))
    sb.append(numCell("K$footerRow", totalCuti.toDouble(), style = 9))
    sb.append(textCell("L$footerRow", overallAvgTime, style = 9))
    sb.append(textCell("M$footerRow", overallRate, style = 9))
    sb.append("""</row>""")

    sb.append("""</sheetData>""")

    val lastDataRow = (rows.size + 4).coerceAtLeast(4)
    sb.append("""<autoFilter ref="A4:${lastColLetter}$lastDataRow"/>""")

    sb.append("""<mergeCells count="2">""")
    sb.append("""<mergeCell ref="A1:${lastColLetter}1"/>""")
    sb.append("""<mergeCell ref="A2:${lastColLetter}2"/>""")
    sb.append("""</mergeCells>""")
    sb.append("""<pageMargins left="0.3" right="0.3" top="0.5" bottom="0.5" header="0.3" footer="0.3"/>""")
    sb.append("""</worksheet>""")
    return sb.toString()
  }

  private fun buildDetailSheetXml(
    meta: ExcelReportMetadata,
    attendances: List<Attendance>,
    profilesById: Map<String, Profile>,
  ): String {
    val sb = StringBuilder()
    val colWidths = listOf(6, 14, 26, 18, 18, 14, 14, 15, 13, 28)
    val lastColLetter = colName(colWidths.size)

    sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
    sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
    sb.append("""<sheetViews><sheetView workbookViewId="0">""")
    sb.append("""<pane ySplit="4" topLeftCell="A5" activePane="bottomLeft" state="frozen"/>""")
    sb.append("""</sheetView></sheetViews>""")
    sb.append("""<cols>""")
    colWidths.forEachIndexed { idx, w ->
      sb.append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
    }
    sb.append("""</cols>""")
    sb.append("""<sheetData>""")

    // Row 1: Title
    sb.append("""<row r="1" ht="30" customHeight="1">""")
    sb.append(textCell("A1", "Log Detail Kehadiran — ${meta.schoolName}", style = 1))
    for (c in 2..colWidths.size) {
      sb.append("""<c r="${colName(c)}1" s="1"/>""")
    }
    sb.append("""</row>""")

    // Row 2: Subtitle
    sb.append("""<row r="2" ht="20" customHeight="1">""")
    sb.append(textCell("A2", "Periode: ${meta.periodLabel}   |   Total Baris: ${attendances.size}   |   Dicetak: ${meta.generatedAt}", style = 2))
    for (c in 2..colWidths.size) {
      sb.append("""<c r="${colName(c)}2" s="2"/>""")
    }
    sb.append("""</row>""")

    // Row 3: Blank spacer
    sb.append("""<row r="3" ht="8" customHeight="1"/>""")

    // Row 4: Headers
    val headers = listOf(
      "No",
      "Tanggal",
      "Nama Pegawai",
      "NIP / NIY",
      "Unit / Mapel",
      "Jam Masuk",
      "Jam Pulang",
      "Status",
      "Cocok Wajah",
      "Catatan",
    )
    sb.append("""<row r="4" ht="26" customHeight="1">""")
    headers.forEachIndexed { idx, label ->
      sb.append(textCell("${colName(idx + 1)}4", label, style = 3))
    }
    sb.append("""</row>""")

    attendances.forEachIndexed { i, item ->
      val r = i + 5
      val isAlt = i % 2 == 1
      val textStyle = if (isAlt) 5 else 4
      val numStyle = if (isAlt) 7 else 6
      val profile = profilesById[item.userId]
      val status = AttendanceStatus.fromDbValue(item.status)
      val statusStyle = when (status) {
        AttendanceStatus.HADIR -> 10
        AttendanceStatus.TERLAMBAT -> 11
        AttendanceStatus.IZIN, AttendanceStatus.SAKIT -> 12
      }
      val similarityStr = item.similarityScore?.let {
        "${(it * 100.0).coerceIn(0.0, 100.0).toInt()}%"
      } ?: "-"

      sb.append("""<row r="$r" ht="21" customHeight="1">""")
      sb.append(numCell("A$r", (i + 1).toDouble(), style = numStyle))
      sb.append(textCell("B$r", DateTimeHelper.formatShortDate(item.date), style = numStyle))
      sb.append(textCell("C$r", profile?.fullName?.ifBlank { "Tanpa Nama" } ?: "Pegawai", style = textStyle))
      sb.append(textCell("D$r", profile?.nip?.takeIf { it.isNotBlank() } ?: "-", style = numStyle))
      sb.append(textCell("E$r", profile?.department ?: "-", style = textStyle))
      sb.append(textCell("F$r", DateTimeHelper.formatDisplayTime(item.clockInTime), style = numStyle))
      sb.append(textCell("G$r", DateTimeHelper.formatDisplayTime(item.clockOutTime), style = numStyle))
      sb.append(textCell("H$r", status.label, style = statusStyle))
      sb.append(textCell("I$r", similarityStr, style = numStyle))
      sb.append(textCell("J$r", item.notes?.takeIf { it.isNotBlank() } ?: "-", style = textStyle))
      sb.append("""</row>""")
    }

    sb.append("""</sheetData>""")
    val lastDataRow = (attendances.size + 4).coerceAtLeast(4)
    sb.append("""<autoFilter ref="A4:${lastColLetter}$lastDataRow"/>""")
    sb.append("""<mergeCells count="2">""")
    sb.append("""<mergeCell ref="A1:${lastColLetter}1"/>""")
    sb.append("""<mergeCell ref="A2:${lastColLetter}2"/>""")
    sb.append("""</mergeCells>""")
    sb.append("""<pageMargins left="0.3" right="0.3" top="0.5" bottom="0.5" header="0.3" footer="0.3"/>""")
    sb.append("""</worksheet>""")
    return sb.toString()
  }

  private fun textCell(ref: String, value: String, style: Int): String =
    """<c r="$ref" t="inlineStr" s="$style"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>"""

  private fun numCell(ref: String, value: Double, style: Int): String {
    val formatted = if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)
    return """<c r="$ref" s="$style"><v>$formatted</v></c>"""
  }

  private fun colName(oneBasedIndex: Int): String {
    var n = oneBasedIndex
    val sb = StringBuilder()
    while (n > 0) {
      val rem = (n - 1) % 26
      sb.insert(0, ('A'.code + rem).toChar())
      n = (n - 1) / 26
    }
    return sb.toString()
  }

  private fun escapeXml(raw: String): String {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
      when {
        ch == '&' -> sb.append("&amp;")
        ch == '<' -> sb.append("&lt;")
        ch == '>' -> sb.append("&gt;")
        ch == '"' -> sb.append("&quot;")
        ch == '\'' -> sb.append("&apos;")
        ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r' -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

  private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

  private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Rekap Pegawai" sheetId="1" r:id="rId1"/>
    <sheet name="Detail Kehadiran" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

  private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

  private fun stylesXml(primaryHex: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="8">
    <font><sz val="10"/><name val="Calibri"/><color rgb="FF1A1F1D"/></font>
    <font><b/><sz val="14"/><name val="Calibri"/><color rgb="FFFFFFFF"/></font>
    <font><i/><sz val="9.5"/><name val="Calibri"/><color rgb="FF33403A"/></font>
    <font><b/><sz val="10"/><name val="Calibri"/><color rgb="FFFFFFFF"/></font>
    <font><b/><sz val="10"/><name val="Calibri"/><color rgb="FF102A21"/></font>
    <font><b/><sz val="9.5"/><name val="Calibri"/><color rgb="FF146C43"/></font>
    <font><b/><sz val="9.5"/><name val="Calibri"/><color rgb="FF995A00"/></font>
    <font><b/><sz val="9.5"/><name val="Calibri"/><color rgb="FF155A8A"/></font>
  </fonts>
  <fills count="10">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF$primaryHex"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEAF2EE"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF6F9F7"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD9ECE3"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD5F5E6"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFFECC9"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD6ECFA"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFFDAD6"/></patternFill></fill>
  </fills>
  <borders count="3">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFC4D0CA"/></left>
      <right style="thin"><color rgb="FFC4D0CA"/></right>
      <top style="thin"><color rgb="FFC4D0CA"/></top>
      <bottom style="thin"><color rgb="FFC4D0CA"/></bottom>
      <diagonal/>
    </border>
    <border>
      <left style="thin"><color rgb="FFC4D0CA"/></left>
      <right style="thin"><color rgb="FFC4D0CA"/></right>
      <top style="medium"><color rgb="FF$primaryHex"/></top>
      <bottom style="medium"><color rgb="FF$primaryHex"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="14">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="left" vertical="center" indent="1"/></xf>
    <xf numFmtId="0" fontId="3" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="5" fillId="6" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="6" fillId="7" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="7" fillId="8" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="9" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""
}
