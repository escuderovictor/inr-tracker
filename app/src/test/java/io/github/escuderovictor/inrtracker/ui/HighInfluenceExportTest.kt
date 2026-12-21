package io.github.escuderovictor.inrtracker.ui

import io.github.escuderovictor.inrtracker.data.FoodEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class HighInfluenceExportTest {
    private val zone = ZoneId.of("Europe/Madrid")
    private fun day(d: Int) = LocalDate.of(2026, 12, d).atStartOfDay(zone).toInstant().toEpochMilli()
    private fun entry(d: Int, name: String, grams: Double) =
        FoodEntry(dateTime = day(d), foodName = name, grams = grams, vitaminK = 0.0, sourceText = "")

    @Test
    fun onlyHighInfluenceFoodsAreExported() {
        val rows = highInfluenceFoods(
            listOf(
                entry(9, "Espinacas", 150.0),   // alta (vitamina K)
                entry(9, "Kiwi", 75.0),         // media → no
                entry(9, "Arroz", 200.0),       // baja → no
                entry(9, "Cerveza", 200.0)      // 1 UBE ese día → no
            ),
            zone
        )
        assertEquals(listOf("Espinacas"), rows.map { it.food })
        assertEquals("150 g", rows.single().amount)
        assertEquals("vitamina K", rows.single().reason)
    }

    @Test
    fun exportThenImport_bringsTheFoodsBack() {
        val diary = listOf(
            entry(8, "Cerveza", 200.0),
            entry(8, "Vino", 100.0),
            entry(8, "Cubata / destilado", 50.0),     // día 8: 4 UBE → las tres son influencia alta
            entry(9, "Espinacas", 150.0),
            entry(9, "Acelgas", 200.0),
            entry(9, "Arroz", 200.0)                  // baja → no se exporta
        )
        val records = listOf(io.github.escuderovictor.inrtracker.data.InrRecord(dateTime = day(9), value = 2.6))
        val csv = io.github.escuderovictor.inrtracker.data.InrCsv.export(records, highInfluenceFoods(diary, zone), zone)

        val parsed = io.github.escuderovictor.inrtracker.data.InrCsv.parse(csv, zone)
        assertEquals(1, parsed.records.size)
        assertEquals(0, parsed.invalidRows)

        val imported = foodEntriesFromCsv(parsed.foods)
        assertEquals(0, imported.unknown)
        // Mismos alimentos, días y cantidades que en el diario (salvo el arroz, de influencia baja)
        fun FoodEntry.key() = Triple(dateTime, foodName, Math.round(grams))
        assertEquals(
            diary.filter { it.foodName != "Arroz" }.map { it.key() }.toSet(),
            imported.entries.map { it.key() }.toSet()
        )
        // La vitamina K se recalcula con la tabla (las espinacas siguen siendo de influencia alta)
        assertEquals(735.0, imported.entries.first { it.foodName == "Espinacas" }.vitaminK, 0.5)
    }

    @Test
    fun unknownFoodNamesAreCountedNotImported() {
        val rows = listOf(
            io.github.escuderovictor.inrtracker.data.InrCsv.FoodRow(day(9), "Algo raro", "100 g", "alta", "vitamina K"),
            io.github.escuderovictor.inrtracker.data.InrCsv.FoodRow(day(9), "Perejil", "5 g", "alta", "vitamina K")
        )
        val imported = foodEntriesFromCsv(rows)
        assertEquals(1, imported.unknown)
        assertEquals(listOf("Perejil"), imported.entries.map { it.foodName })
    }

    @Test
    fun alcoholCountsWhenTheDayReachesThreeUbe() {
        val rows = highInfluenceFoods(
            listOf(
                entry(8, "Cerveza", 200.0),     // día 8: 1 + 1 + 1 = 3 UBE → las tres salen
                entry(8, "Vino", 100.0),
                entry(8, "Chupito / licor", 30.0),
                entry(9, "Vino", 100.0)         // día 9: 1 UBE → no
            ),
            zone
        )
        assertEquals(3, rows.size)
        assertEquals(setOf("Cerveza", "Vino", "Chupito / licor"), rows.map { it.food }.toSet())
        assertEquals("1 UBE", rows.first { it.food == "Vino" }.amount)
        assertEquals("alcohol", rows.first().reason)
    }
}
