package me.weishu.kernelsu.data.ksu

import android.content.Context
import android.net.Uri
import android.system.Os
import android.system.OsConstants
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipException
import org.apache.commons.compress.archivers.zip.UnsupportedZipFeatureException
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipFile
import org.apache.commons.compress.archivers.zip.ZipMethod
import org.tukaani.xz.LZMAInputStream

/**
 * Reads a module's `module.prop` out of a module ZIP without trusting anything the archive claims
 * about its own size, and without scanning the whole file for a large `content://` package.
 *
 * Both entry points return a [ModuleZipResult] rather than throwing so callers can keep their own
 * error strings; only genuinely unexpected failures (e.g. a security exception on the URI) escape.
 */
object ModuleZip {

    /** Hard ceiling on bytes read from `module.prop`; the ZIP header's size field is not trusted. */
    const val MAX_PROP_SIZE = 1 * 1024 * 1024

    private const val TAG = "ModuleZip"
    private const val MODULE_PROP = "module.prop"

    // A module.prop is a few KiB. Letting a crafted header make the decoder reserve gigabytes would
    // be an OOM before a single output byte exists, so cap the decoder's own estimate at 64 MiB.
    private const val MAX_LZMA_MEMORY_KIB = 64 * 1024

    // ZIP APPNOTE 5.8.8: for method 14 this general-purpose bit marks an end-of-stream marker instead
    // of a known uncompressed size. GeneralPurposeBit does not model bit 1, so read the raw flag.
    private const val LZMA_EOS_MARKER_FLAG = 0x0002

    fun readModuleProp(file: File, maxBytes: Int = MAX_PROP_SIZE): ModuleZipResult =
        try {
            ZipFile.Builder().setFile(file).get().use { readFrom(it, maxBytes) }
        } catch (e: UnsupportedZipFeatureException) {
            Log.w(TAG, "unsupported compression in $file", e)
            ModuleZipResult.UnsupportedCompression
        } catch (e: IOException) {
            // A malformed central directory and an unknown method both used to surface as a broken
            // archive; keep that one user-facing message instead of leaking the raw exception.
            Log.w(TAG, "cannot read zip $file", e)
            ModuleZipResult.InvalidZip
        }

    fun readModuleProp(context: Context, uri: Uri, maxBytes: Int = MAX_PROP_SIZE): ModuleZipResult =
        try {
            readFromSeekable(context, uri, maxBytes) ?: copyAndRead(context, uri, maxBytes)
        } catch (e: UnsupportedZipFeatureException) {
            Log.w(TAG, "unsupported compression in $uri", e)
            ModuleZipResult.UnsupportedCompression
        } catch (e: IOException) {
            Log.w(TAG, "cannot read zip $uri", e)
            ModuleZipResult.InvalidZip
        } catch (e: SecurityException) {
            Log.w(TAG, "cannot open $uri", e)
            ModuleZipResult.CannotOpen
        }

    /**
     * Reads the archive in place when the provider exposes a seekable regular file, so a large
     * package is not copied to cache first. Returns null when it is not seekable so the caller copies.
     *
     * The `ParcelFileDescriptor` must stay open for as long as the `ZipFile` reads through its
     * channel: closing it (or `detachFd()`, which invalidates the shared `FileDescriptor`) while the
     * channel lives makes every later read fail with "Bad file descriptor".
     */
    private fun readFromSeekable(context: Context, uri: Uri, maxBytes: Int): ModuleZipResult? {
        val pfd = try {
            context.contentResolver.openFileDescriptor(uri, "r")
        } catch (e: Exception) {
            Log.d(TAG, "openFileDescriptor failed, will copy: $uri", e)
            null
        } ?: return null
        try {
            if (!OsConstants.S_ISREG(Os.fstat(pfd.fileDescriptor).st_mode)) {
                Log.d(TAG, "not a regular file, will copy: $uri")
                return null
            }
            val fis = FileInputStream(pfd.fileDescriptor)
            try {
                val zip = try {
                    ZipFile.Builder().setSeekableByteChannel(fis.channel).get()
                } catch (e: IOException) {
                    // A provider can hand back a regular-looking fd whose channel is not truly seekable.
                    Log.w(TAG, "seekable open failed, will copy: $uri", e)
                    return null
                }
                return zip.use { readFrom(it, maxBytes) }
            } finally {
                runCatching { fis.close() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "fd probe failed, will copy: $uri", e)
            return null
        } finally {
            runCatching { pfd.close() }
        }
    }

    private fun copyAndRead(context: Context, uri: Uri, maxBytes: Int): ModuleZipResult {
        val tmp = File.createTempFile("module-", ".zip", context.cacheDir)
        try {
            val input =
                context.contentResolver.openInputStream(uri) ?: return ModuleZipResult.CannotOpen
            input.use { src -> tmp.outputStream().use { dst -> src.copyTo(dst) } }
            ZipFile.Builder().setFile(tmp).get().use { return readFrom(it, maxBytes) }
        } catch (e: UnsupportedZipFeatureException) {
            Log.w(TAG, "unsupported compression in copied $uri", e)
            return ModuleZipResult.UnsupportedCompression
        } catch (e: IOException) {
            Log.w(TAG, "cannot read copied zip $uri", e)
            return ModuleZipResult.InvalidZip
        } finally {
            tmp.delete()
        }
    }

    private fun readFrom(zip: ZipFile, maxBytes: Int): ModuleZipResult {
        val entry = zip.getEntry(MODULE_PROP) ?: return ModuleZipResult.NoProp
        // Method 14 is the one method ZipFile does not dispatch itself; every other supported method
        // (0/8/9/12/95) is decoded for us by getInputStream. Branch before opening rather than trying
        // getInputStream and catching UnsupportedZipFeatureException as normal control flow.
        val stream = if (entry.method == ZipMethod.LZMA.code) {
            openLzmaEntry(zip, entry)
        } else {
            zip.getInputStream(entry)
        }
        stream.use { return readBounded(it, maxBytes) }
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ModuleZipResult {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > maxBytes) return ModuleZipResult.TooLarge
            out.write(buffer, 0, n)
        }
        return ModuleZipResult.Content(out.toByteArray())
    }

    /**
     * LZMA (method 14) payloads carry a short SDK header in front of a raw LZMA1 stream, and the
     * decoder needs the exact uncompressed size unless an EOS marker terminates the stream.
     */
    private fun openLzmaEntry(zip: ZipFile, entry: ZipArchiveEntry): InputStream {
        val raw = zip.getRawInputStream(entry) ?: throw ZipException("no raw stream for LZMA entry")
        try {
            val header = ByteArray(4)
            readFully(raw, header)
            // Bytes 0-1 are the LZMA SDK version and are irrelevant; bytes 2-3 are the properties
            // length, which APPNOTE fixes at 5.
            val propsSize = (header[2].toInt() and 0xFF) or ((header[3].toInt() and 0xFF) shl 8)
            if (propsSize != 5) throw ZipException("bad LZMA properties size: $propsSize")
            val props = ByteArray(5)
            readFully(raw, props)
            val propsByte = props[0]
            val dictSize = (props[1].toInt() and 0xFF) or
                    ((props[2].toInt() and 0xFF) shl 8) or
                    ((props[3].toInt() and 0xFF) shl 16) or
                    ((props[4].toInt() and 0xFF) shl 24)
            val memoryKib = try {
                LZMAInputStream.getMemoryUsage(dictSize, propsByte)
            } catch (e: Exception) {
                throw ZipException("bad LZMA properties: ${e.message}")
            }
            if (memoryKib > MAX_LZMA_MEMORY_KIB) {
                throw ZipException("LZMA dictionary too large: needs $memoryKib KiB")
            }
            val hasEosMarker = (entry.rawFlag and LZMA_EOS_MARKER_FLAG) != 0
            val uncompSize = if (hasEosMarker || entry.size < 0) -1L else entry.size
            return LZMAInputStream(raw, uncompSize, propsByte, dictSize).also { lzma ->
                // Not every producer sets bit 1 consistently with what it wrote. With a known size,
                // accept a trailing EOS marker too; without this a valid entry throws at end of stream.
                if (uncompSize >= 0) lzma.enableRelaxedEndCondition()
            }
        } catch (e: Exception) {
            raw.close()
            throw e
        }
    }

    private fun readFully(input: InputStream, buffer: ByteArray) {
        var offset = 0
        while (offset < buffer.size) {
            val n = input.read(buffer, offset, buffer.size - offset)
            if (n < 0) throw ZipException("truncated LZMA header")
            offset += n
        }
    }
}

/** Outcome of [ModuleZip.readModuleProp]; [Content] is the raw `module.prop` bytes, still to be parsed. */
sealed interface ModuleZipResult {
    class Content(val bytes: ByteArray) : ModuleZipResult
    data object NoProp : ModuleZipResult
    data object InvalidZip : ModuleZipResult
    data object UnsupportedCompression : ModuleZipResult
    data object TooLarge : ModuleZipResult
    data object CannotOpen : ModuleZipResult
}
