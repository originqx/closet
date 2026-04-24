package com.example.closet.data

import com.example.closet.domain.image.GarmentImagePicker
import com.example.closet.domain.model.GarmentImageSource
import com.example.closet.domain.model.PickedGarmentImage
import com.example.closet.nowMillis
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CompletableDeferred
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
class IOSGarmentImagePicker : GarmentImagePicker {

    private var pendingSource: GarmentImageSource? = null
    private var pendingTimestamp: Long = 0L
    private var pendingDeferred: CompletableDeferred<PickedGarmentImage?>? = null

    private val delegate = PickerDelegate(
        onCancel = { picker ->
            pendingDeferred?.complete(null)
            picker.dismissViewControllerAnimated(true, completion = null)
            clearPending()
        },
        onFinish = { picker, info ->
            val deferred = pendingDeferred
            if (deferred == null) {
                picker.dismissViewControllerAnimated(true, completion = null)
                clearPending()
                return@PickerDelegate
            }

            val image = info[UIImagePickerControllerOriginalImage] as? UIImage
            val source = pendingSource
            val localUri = image?.let { persistImage(it, pendingTimestamp) }
            val result = if (localUri != null && source != null) {
                PickedGarmentImage(
                    source = source,
                    localUri = localUri,
                    capturedAtMillis = pendingTimestamp
                )
            } else {
                null
            }

            deferred.complete(result)
            picker.dismissViewControllerAnimated(true, completion = null)
            clearPending()
        }
    )

    override suspend fun pick(source: GarmentImageSource): PickedGarmentImage? {
        if (pendingDeferred != null) return null

        val cameraSourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        val albumSourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
        if (source == GarmentImageSource.CAMERA && !UIImagePickerController.isSourceTypeAvailable(cameraSourceType)) {
            return null
        }

        val presenter = topViewController() ?: return null
        val now = nowMillis()
        val deferred = CompletableDeferred<PickedGarmentImage?>()

        pendingSource = source
        pendingTimestamp = now
        pendingDeferred = deferred

        val picker = UIImagePickerController().apply {
            delegate = this@IOSGarmentImagePicker.delegate
            allowsEditing = false
            sourceType = if (source == GarmentImageSource.CAMERA) cameraSourceType else albumSourceType
        }

        presenter.presentViewController(picker, animated = true, completion = null)
        return deferred.await()
    }

    private fun persistImage(image: UIImage, timestamp: Long): String? {
        val data = UIImageJPEGRepresentation(image, 0.9) ?: return null
        val tempDir = NSTemporaryDirectory()
        val path = "$tempDir/garment_$timestamp.jpg"
        val writeSuccess = NSFileManager.defaultManager.createFileAtPath(
            path = path,
            contents = data,
            attributes = null
        )
        if (!writeSuccess) return null
        return NSURL.fileURLWithPath(path).absoluteString
    }

    private fun topViewController(): UIViewController? {
        val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
        var top = root
        while (top.presentedViewController != null) {
            top = top.presentedViewController!!
        }
        return top
    }

    private fun clearPending() {
        pendingSource = null
        pendingTimestamp = 0L
        pendingDeferred = null
    }
}

@OptIn(ExperimentalForeignApi::class)
private class PickerDelegate(
    private val onCancel: (UIImagePickerController) -> Unit,
    private val onFinish: (UIImagePickerController, Map<Any?, *>) -> Unit
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        onCancel(picker)
    }

    override fun imagePickerController(
        picker: UIImagePickerController,
        didFinishPickingMediaWithInfo: Map<Any?, *>
    ) {
        onFinish(picker, didFinishPickingMediaWithInfo)
    }
}
