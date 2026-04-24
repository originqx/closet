package com.example.closet.data

import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.example.closet.domain.image.GarmentImagePicker
import com.example.closet.domain.model.GarmentImageSource
import com.example.closet.domain.model.PickedGarmentImage
import com.example.closet.nowMillis
import java.io.File
import kotlinx.coroutines.CompletableDeferred

class AndroidGarmentImagePicker(
    activity: ComponentActivity
) : GarmentImagePicker {

    private val appContext: Context = activity.applicationContext

    private var pendingSource: GarmentImageSource? = null
    private var pendingTimestamp: Long = 0L
    private var pendingCameraUri: Uri? = null
    private var pendingDeferred: CompletableDeferred<PickedGarmentImage?>? = null

    private val takePictureLauncher: ActivityResultLauncher<Uri> =
        activity.registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val deferred = pendingDeferred ?: return@registerForActivityResult
            val uri = pendingCameraUri
            if (success && uri != null) {
                deferred.complete(
                    PickedGarmentImage(
                        source = GarmentImageSource.CAMERA,
                        localUri = uri.toString(),
                        capturedAtMillis = pendingTimestamp
                    )
                )
            } else {
                deferred.complete(null)
            }
            clearPending()
        }

    private val pickContentLauncher: ActivityResultLauncher<String> =
        activity.registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            val deferred = pendingDeferred ?: return@registerForActivityResult
            if (uri != null) {
                deferred.complete(
                    PickedGarmentImage(
                        source = GarmentImageSource.ALBUM,
                        localUri = uri.toString(),
                        capturedAtMillis = pendingTimestamp
                    )
                )
            } else {
                deferred.complete(null)
            }
            clearPending()
        }

    override suspend fun pick(source: GarmentImageSource): PickedGarmentImage? {
        if (pendingDeferred != null) return null

        val now = nowMillis()
        val deferred = CompletableDeferred<PickedGarmentImage?>()
        pendingSource = source
        pendingTimestamp = now
        pendingDeferred = deferred

        when (source) {
            GarmentImageSource.CAMERA -> {
                val outputUri = createTempImageUri(now)
                pendingCameraUri = outputUri
                takePictureLauncher.launch(outputUri)
            }

            GarmentImageSource.ALBUM -> {
                pendingCameraUri = null
                pickContentLauncher.launch("image/*")
            }
        }

        return deferred.await()
    }

    private fun createTempImageUri(timestamp: Long): Uri {
        val imageFile = File(appContext.cacheDir, "camera_$timestamp.jpg")
        return FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            imageFile
        )
    }

    private fun clearPending() {
        pendingSource = null
        pendingTimestamp = 0L
        pendingCameraUri = null
        pendingDeferred = null
    }
}
