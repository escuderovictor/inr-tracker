package io.github.escuderovictor.inrtracker.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Importación / exportación de registros en CSV.
 *
 * Formato de exportación (pensado para abrirse bien en Excel en español):
 *  - Separador ";" y coma decimal (2,6).
 *  - Fecha en formato DD/MM/AAAA "24/11/2026".
 *  - Codificación UTF-8 con BOM para que Excel muestre bien las tildes.
 *  - Cabecera: fecha;inr;dosis_semanal;unidad;notas
 *
 * La importación es más tolerante: acepta ";" o "," como separador, coma o punto decimal,
 * fechas "2026-11-24" o "24/11/2026", y cabecera opcional.
 */
object InrCsv {
    private const val SEP = ';'
    private const val BOM = '﻿'
    val HEADER = listOf("fecha", "inr", "dosis_semanal", "unidad", "notas")

    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE
    private val esDate = DateTimeFormatter.ofPattern("d/M/yyyy")      // para leer: acepta 1/1/2020 y 01/01/2020
    private val exportDate = DateTimeFormatter.ofPattern("dd/MM/yyyy") // para escribir: 24/11/2026

    // ---------- Exportar ----------

    /** Fila de la sección opcional de alimentos (ya descrita en texto, lista para el CSV). */
    data class FoodRow(
        val dateTime: Long,
        val food: String,
        val amount: String,
        val influence: String,
        val reason: String
    )

    /** Marca que abre la sección de alimentos; al importar, todo lo que va detrás se ignora. */
    const val FOODS_SECTION = "# Alimentos con influencia alta en el INR"
    val FOODS_HEADER = listOf("fecha", "alimento", "cantidad", "influencia", "motivo")

    /**
     * Exporta las mediciones de INR y, si se pasan, una segunda tabla con alimentos
     * (separada por una línea en blanco y un título que empieza por "#").
     */
    fun export(
        records: List<InrRecord>,
        foods: List<FoodRow> = emptyList(),
        zone: ZoneId = ZoneId.systemDefault()
    ): String = buildString {
        fun day(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().format(exportDate)
        append(BOM)
        appendRow(HEADER)
        records.sortedBy { it.dateTime }.forEach { r ->
            appendRow(
                listOf(
                    day(r.dateTime),
                    formatNumber(r.value),
                    r.dose?.let(::formatNumber) ?: "",
                    if (r.dose != null) r.doseUnit else "",
                    r.notes ?: ""
                )
            )
        }
        if (foods.isNotEmpty()) {
            append("\r\n")
            appendRow(listOf(FOODS_SECTION))
            appendRow(FOODS_HEADER)
            foods.sortedBy { it.dateTime }.forEach { f ->
                appendRow(listOf(day(f.dateTime), f.food, f.amount, f.influence, f.reason))
            }
        }
    }

    private fun StringBuilder.appendRow(fields: List<String>) {
        fields.joinTo(this, separator = SEP.toString()) { escape(it) }
        append("\r\n")
    }

    /** Entrecomilla si hace falta (separador, comillas o saltos de línea) según RFC 4180. */
    private fun escape(field: String): String =
        if (field.any { it == SEP || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else field

    /** 2.5 → "2,5"; 15.0 → "15". */
    private fun formatNumber(v: Double): String {
        val s = if (v == Math.floor(v)) v.toLong().toString() else v.toBigDecimal().stripTrailingZeros().toPlainString()
        return s.replace('.', ',')
    }

    // ---------- Importar ----------

    /**
     * @param records mediciones de INR leídas.
     * @param foods   filas de la tabla de alimentos, si el archivo la trae (tal cual, sin interpretar).
     */
    data class ParseResult(val records: List<InrRecord>, val invalidRows: Int, val foods: List<FoodRow> = emptyList())

    fun parse(text: String, zone: ZoneId = ZoneId.systemDefault()): ParseResult {
        val content = text.removePrefix(BOM.toString())
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() } ?: return ParseResult(emptyList(), 0)
        val sep = if (firstLine.count { it == ';' } >= firstLine.count { it == ',' } && firstLine.contains(';')) ';' else ','

        // La tabla de INR va hasta la primera sección extra (línea que empieza por "#")
        val allRows = splitRows(content, sep).filter { row -> row.any { it.isNotBlank() } }
        val sectionAt = allRows.indexOfFirst { it.firstOrNull()?.trim()?.startsWith("#") == true }
        val rows = if (sectionAt >= 0) allRows.subList(0, sectionAt) else allRows
        val hasHeader = rows.firstOrNull()?.firstOrNull()?.trim()?.lowercase() == "fecha"
        val dataRows = if (hasHeader) rows.drop(1) else rows

        val records = mutableListOf<InrRecord>()
        var invalid = 0
        for (row in dataRows) {
            val record = parseRow(row, zone)
            if (record != null) records += record else invalid++
        }

        // Sección de alimentos: "# Alimentos…", cabecera "fecha;alimento;cantidad;influencia;motivo" y filas
        val foods = mutableListOf<FoodRow>()
        if (sectionAt >= 0 && allRows[sectionAt].first().trim().startsWith(FOODS_SECTION.take(10))) {
            allRows.drop(sectionAt + 1)
                .filterNot { it.firstOrNull()?.trim()?.lowercase() == "fecha" }
                .forEach { row ->
                    val date = parseDate(row.getOrNull(0)?.trim().orEmpty())
                    val name = row.getOrNull(1)?.trim().orEmpty()
                    if (date == null || name.isEmpty()) { invalid++; return@forEach }
                    foods += FoodRow(
                        dateTime = date.atStartOfDay(zone).toInstant().toEpochMilli(),
                        food = name,
                        amount = row.getOrNull(2)?.trim().orEmpty(),
                        influence = row.getOrNull(3)?.trim().orEmpty(),
                        reason = row.getOrNull(4)?.trim().orEmpty()
                    )
                }
        }
        return ParseResult(records, invalid, foods)
    }

    private fun parseRow(row: List<String>, zone: ZoneId): InrRecord? {
        val date = parseDate(row.getOrNull(0)?.trim().orEmpty()) ?: return null
        val value = parseNumber(row.getOrNull(1)) ?: return null
        if (value < 0.5 || value > 10.0) return null

        val doseText = row.getOrNull(2)?.trim().orEmpty()
        val dose = if (doseText.isEmpty()) null else (parseNumber(doseText)?.takeIf { it > 0 } ?: return null)
        val unit = row.getOrNull(3)?.trim()?.lowercase().let { if (it == "g") "g" else DEFAULT_DOSE_UNIT }
        val notes = row.getOrNull(4)?.trim()?.ifBlank { null }

        return InrRecord(
            dateTime = date.atStartOfDay(zone).toInstant().toEpochMilli(),
            value = value,
            notes = notes,
            dose = dose,
            doseUnit = unit
        )
    }

    private fun parseNumber(s: String?): Double? = s?.trim()?.replace(',', '.')?.toDoubleOrNull()

    private fun parseDate(s: String): LocalDate? =
        try { LocalDate.parse(s, isoDate) } catch (_: DateTimeParseException) {
            try { LocalDate.parse(s, esDate) } catch (_: DateTimeParseException) { null }
        }

    /** Divide el texto en filas y campos respetando comillas (campos con separadores o saltos de línea). */
    private fun splitRows(text: String, sep: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' && text.getOrNull(i + 1) == '"' -> { field.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == sep -> { row.add(field.toString()); field.clear() }
                !inQuotes && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && text.getOrNull(i + 1) == '\n') i++
                    row.add(field.toString()); field.clear()
                    rows.add(row); row = mutableListOf()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }
}
