package io.github.escuderovictor.inrtracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class InrCsvTest {
    private val zone = ZoneId.of("Europe/Madrid")
    private fun millis(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun exportThenImport_keepsAllFields() {
        val original = listOf(
            InrRecord(dateTime = millis(2026, 11, 24), value = 2.6, dose = 15.0, doseUnit = "mg", notes = "Cambio de pauta; revisar \"jueves\""),
            InrRecord(dateTime = millis(2026, 9, 20), value = 3.0, dose = 1.25, doseUnit = "g"),
            InrRecord(dateTime = millis(2020, 1, 1), value = 6.0, notes = "línea 1\nlínea 2 con tildes áéíóú ñ")
        )

        val csv = InrCsv.export(original, zone = zone)
        val parsed = InrCsv.parse(csv, zone)

        assertEquals(0, parsed.invalidRows)
        fun InrRecord.key() = listOf(dateTime, value, dose, doseUnit, notes)
        assertEquals(original.map { it.key() }.toSet(), parsed.records.map { it.key() }.toSet())
    }

    @Test
    fun export_usesSemicolonAndDecimalComma() {
        val csv = InrCsv.export(listOf(InrRecord(dateTime = millis(2026, 11, 24), value = 2.6, dose = 17.5)), zone = zone)
        val lines = csv.removePrefix("﻿").trim().lines()
        assertEquals("fecha;inr;dosis_semanal;unidad;notas", lines[0])
        assertEquals("24/11/2026;2,6;17,5;mg;", lines[1])
    }

    @Test
    fun foodsSection_isExportedAndIgnoredOnImport() {
        val records = listOf(InrRecord(dateTime = millis(2026, 11, 24), value = 2.6))
        val foods = listOf(
            InrCsv.FoodRow(millis(2026, 11, 24), "Espinacas", "150 g", "alta", "vitamina K"),
            InrCsv.FoodRow(millis(2026, 11, 23), "Vino", "3 UBE", "alta", "alcohol")
        )
        val csv = InrCsv.export(records, foods, zone)
        val lines = csv.removePrefix("﻿").trim().lines()
        assertTrue(lines.contains(InrCsv.FOODS_SECTION))
        assertTrue(lines.contains("fecha;alimento;cantidad;influencia;motivo"))
        assertTrue(lines.contains("23/11/2026;Vino;3 UBE;alta;alcohol"))       // ordenado por fecha
        assertTrue(lines.indexOf("23/11/2026;Vino;3 UBE;alta;alcohol") < lines.indexOf("24/11/2026;Espinacas;150 g;alta;vitamina K"))

        // Al importar ese mismo archivo solo se leen las mediciones, sin filas "no válidas"
        val parsed = InrCsv.parse(csv, zone)
        assertEquals(1, parsed.records.size)
        assertEquals(0, parsed.invalidRows)
    }

    @Test
    fun export_withoutFoods_hasNoFoodsSection() {
        val csv = InrCsv.export(listOf(InrRecord(dateTime = millis(2026, 11, 24), value = 2.6)), emptyList(), zone)
        assertTrue(!csv.contains("#"))
    }

    @Test
    fun export_padsDayAndMonth() {
        val csv = InrCsv.export(listOf(InrRecord(dateTime = millis(2020, 1, 1), value = 6.0)), zone = zone)
        assertTrue(csv.contains("\n01/01/2020;6;"))
    }

    @Test
    fun import_stillAcceptsIsoDates() {
        val parsed = InrCsv.parse("fecha;inr\n2026-11-24;2,6", zone)
        assertEquals(millis(2026, 11, 24), parsed.records.single().dateTime)
    }

    @Test
    fun import_acceptsCommaSeparatedSpanishDatesAndSkipsBadRows() {
        val text = """
            fecha,inr,dosis_semanal,unidad,notas
            24/11/2026,2.8,15,mg,ok
            no-es-fecha,2.8,,,
            25/11/2026,99,,,
            26/11/2026,3.1,,,
        """.trimIndent()

        val parsed = InrCsv.parse(text, zone)

        assertEquals(2, parsed.records.size)
        assertEquals(2, parsed.invalidRows)
        assertTrue(parsed.records.any { it.value == 2.8 && it.dose == 15.0 && it.notes == "ok" })
    }
}
