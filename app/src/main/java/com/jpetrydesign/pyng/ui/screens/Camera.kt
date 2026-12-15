package com.jpetrydesign.pyng.ui.screens

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import com.jpetrydesign.pyng.data.Repo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Opens the phone's own camera app as usual (not its quick capture mode), so photos and videos get all of its
 * modes and processing: Night, Portrait, every lens. What you shoot there comes back into the message.
 */
fun phoneCameraIntent() = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)

/** Photos and videos added since [sinceMs] (what you just shot in the phone's camera), oldest first. */
suspend fun Repo.newestShots(ctx: Context, sinceMs: Long): List<Uri> = withContext(Dispatchers.IO) {
    val out = mutableListOf<Pair<Long, Uri>>()
    val since = (sinceMs / 1000 - 3).toString()
    listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaStore.Video.Media.EXTERNAL_CONTENT_URI).forEach { base ->
        runCatching {
            ctx.contentResolver.query(base, arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED), "${MediaStore.MediaColumns.DATE_ADDED} >= ?", arrayOf(since), "${MediaStore.MediaColumns.DATE_ADDED} DESC")
                ?.use { c -> while (c.moveToNext()) out += c.getLong(1) to ContentUris.withAppendedId(base, c.getLong(0)) }
        }
    }
    out.sortedByDescending { it.first }.take(10).reversed().map { it.second }
}
