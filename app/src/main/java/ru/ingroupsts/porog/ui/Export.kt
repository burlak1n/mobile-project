package ru.ingroupsts.porog.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import ru.ingroupsts.porog.R
import java.io.File

/** Кладёт JSON в кэш и открывает системный диалог «Поделиться». Сети не использует. */
fun shareJson(context: Context, json: String) {
    val directory = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(directory, "porog-export.json")
    file.writeText(json)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_chooser)))
}

fun copyJson(context: Context, json: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("porog-export", json))
    Toast.makeText(context, R.string.history_copied, Toast.LENGTH_SHORT).show()
}
