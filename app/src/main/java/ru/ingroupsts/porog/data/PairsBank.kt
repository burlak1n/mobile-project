package ru.ingroupsts.porog.data

import android.content.Context
import org.json.JSONObject
import ru.ingroupsts.porog.domain.Axis
import ru.ingroupsts.porog.domain.Dose
import ru.ingroupsts.porog.domain.EditedSide
import ru.ingroupsts.porog.domain.TextPair

/** Разбор банка пар из assets/pairs.json. */
object PairsBank {
    const val ASSET_NAME = "pairs.json"

    fun load(context: Context): List<TextPair> =
        context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { parse(it.readText()) }

    fun parse(json: String): List<TextPair> {
        val root = JSONObject(json)
        val array = root.getJSONArray("pairs")
        val seen = HashSet<String>()
        val pairs = ArrayList<TextPair>(array.length())
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val id = item.getString("id").trim()
            require(id.isNotEmpty()) { "pair #$index has empty id" }
            require(seen.add(id)) { "duplicate pair id: $id" }

            val textA = item.getString("textA").trim()
            val textB = item.getString("textB").trim()
            require(textA.isNotEmpty()) { "pair $id has empty textA" }
            require(textB.isNotEmpty()) { "pair $id has empty textB" }
            require(textA != textB) { "pair $id has identical texts" }

            val doseValue = item.getInt("dose")
            require(doseValue in Dose.MIN..Dose.MAX) { "pair $id has dose $doseValue" }

            pairs.add(
                TextPair(
                    id = id,
                    axis = Axis.valueOf(item.getString("axis")),
                    dose = Dose.of(doseValue),
                    episodeId = item.getString("episodeId").trim(),
                    textA = textA,
                    textB = textB,
                    editedSide = EditedSide.valueOf(item.getString("editedSide")),
                )
            )
        }
        return pairs
    }
}
