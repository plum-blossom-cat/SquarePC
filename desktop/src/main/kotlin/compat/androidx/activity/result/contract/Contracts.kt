package androidx.activity.result.contract

import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResult
import androidx.activity.result.PickVisualMediaRequest
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser

abstract class ActivityResultContract<I, O> {
    /** The desktop's way to produce the result (a file dialog, or nothing to ask). */
    internal abstract fun runOnDesktop(input: I): O
}

private fun openFile(title: String, filter: ((String) -> Boolean)? = null): File? {
    val d = FileDialog(null as Frame?, title, FileDialog.LOAD)
    if (filter != null) d.setFilenameFilter { _, name -> filter(name.lowercase()) }
    d.isVisible = true
    return d.file?.let { File(d.directory, it) }
}

private fun saveFile(title: String, suggested: String): File? {
    val d = FileDialog(null as Frame?, title, FileDialog.SAVE)
    d.file = suggested
    d.isVisible = true
    return d.file?.let { File(d.directory, it) }
}

private val IMAGE = Regex(".*\\.(png|jpe?g|webp|gif|bmp)$")

private const val AUDIO = "*.mp3;*.m4a;*.m4b;*.aac;*.flac;*.wav;*.ogg;*.oga;*.opus"

object ActivityResultContracts {
    class PickVisualMedia : ActivityResultContract<PickVisualMediaRequest, Uri?>() {
        override fun runOnDesktop(input: PickVisualMediaRequest): Uri? =
            openFile("Choose an image") { IMAGE.matches(it) }?.let { Uri.fromFile(it) }
        object ImageOnly
        object VideoOnly
        object ImageAndVideo
        companion object {
            @JvmStatic fun isPhotoPickerAvailable(): Boolean = true
        }
    }

    class GetContent : ActivityResultContract<String, Uri?>() {
        override fun runOnDesktop(input: String): Uri? = openFile("Open")?.let { Uri.fromFile(it) }
    }

    class OpenDocument : ActivityResultContract<Array<String>, Uri?>() {
        override fun runOnDesktop(input: Array<String>): Uri? = openFile("Open")?.let { Uri.fromFile(it) }
    }

    /** Several files at once. Asked for audio, the dialog shows the audio files. */
    class OpenMultipleDocuments : ActivityResultContract<Array<String>, List<@JvmSuppressWildcards Uri>>() {
        override fun runOnDesktop(input: Array<String>): List<Uri> {
            val d = FileDialog(null as Frame?, "Open", FileDialog.LOAD)
            d.isMultipleMode = true
            // Windows takes its filter from the name given; a FilenameFilter does nothing there.
            if (input.isNotEmpty() && input.all { it.startsWith("audio/") }) d.file = AUDIO
            d.isVisible = true
            return d.files.filter { it.isFile }.map { Uri.fromFile(it) }
        }
    }

    class OpenDocumentTree : ActivityResultContract<Uri?, Uri?>() {
        override fun runOnDesktop(input: Uri?): Uri? {
            val c = JFileChooser().apply {
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                dialogTitle = "Choose a folder"
                currentDirectory = File(System.getProperty("user.home"), "Music").takeIf { it.isDirectory }
            }
            return if (c.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) Uri.fromFile(c.selectedFile) else null
        }
    }

    open class CreateDocument(private val mimeType: String) : ActivityResultContract<String, Uri?>() {
        override fun runOnDesktop(input: String): Uri? = saveFile("Save", input)?.let { Uri.fromFile(it) }
    }

    class RequestPermission : ActivityResultContract<String, Boolean>() {
        override fun runOnDesktop(input: String): Boolean = true
    }

    class RequestMultiplePermissions : ActivityResultContract<Array<String>, Map<String, Boolean>>() {
        override fun runOnDesktop(input: Array<String>): Map<String, Boolean> = input.associateWith { true }
    }

    class StartActivityForResult : ActivityResultContract<Intent, ActivityResult>() {
        override fun runOnDesktop(input: Intent): ActivityResult {
            dev.lelonio.square.desktop.compat.DesktopIntents.start(input)
            return ActivityResult(android.app.Activity.RESULT_CANCELED, null)
        }
    }
}
