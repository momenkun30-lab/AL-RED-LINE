package com.example.engine

import com.example.model.BiText

sealed class DocumentValidationResult {
    data class Safe(val sanitizedReference: String, val detectedFormat: String = "TEXT_REF") : DocumentValidationResult()
    data class Rejected(val reason: BiText) : DocumentValidationResult()

    val isSafe: Boolean get() = this is Safe
}

/**
 * Security validator for uploaded images, evidence documents, and verification references.
 * Enforces:
 * - Zero XSS / script injection / dangerous URI schemes (javascript:, data:, file:, vbscript:)
 * - Zero path traversal sequences (../, ..\, null bytes)
 * - Strict binary magic-byte inspection (JPEG, PNG, WebP, PDF) and 5 MB upload ceiling
 */
object DocumentSafetyValidator {

    const val MAX_UPLOAD_BYTES: Long = 5L * 1024L * 1024L // 5 MB
    const val MAX_REFERENCE_LENGTH: Int = 240

    private val DANGEROUS_SCHEMES = listOf(
        "javascript:", "vbscript:", "data:", "file://", "intent:", "content://"
    )

    private val INJECTION_PATTERNS = listOf(
        "<script", "</script", "onerror=", "onload=", "onclick=",
        "../", "..\\", "\u0000", "\${", "\$gt", "\$ne", "\$where",
        "; drop table", "-- ", "union select"
    )

    private val ALLOWED_EXTENSION_BLOCKLIST = listOf(
        ".apk", ".dex", ".jar", ".so", ".exe", ".sh", ".bat", ".js", ".html", ".htm", ".svg", ".php"
    )

    fun validateDocumentReference(raw: String): DocumentValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return DocumentValidationResult.Rejected(
                BiText("مرجع المستند فارغ.", "Document reference cannot be empty.")
            )
        }
        if (trimmed.length > MAX_REFERENCE_LENGTH) {
            return DocumentValidationResult.Rejected(
                BiText(
                    "مرجع المستند يتجاوز الحد المسموح ($MAX_REFERENCE_LENGTH حرفاً).",
                    "Document reference exceeds max allowed length ($MAX_REFERENCE_LENGTH chars)."
                )
            )
        }

        val lower = trimmed.lowercase()
        if (DANGEROUS_SCHEMES.any { lower.startsWith(it) || lower.contains(" $it") }) {
            return DocumentValidationResult.Rejected(
                BiText(
                    "تم رفض المستند: بروتوكول الرابط غير آمن أو محظور.",
                    "Document rejected: unsafe or prohibited URI scheme detected."
                )
            )
        }
        if (INJECTION_PATTERNS.any { lower.contains(it) }) {
            return DocumentValidationResult.Rejected(
                BiText(
                    "تم رفض المستند: يحتوي على محارف خطرة أو محاولة اختراق مسار.",
                    "Document rejected: unsafe injection or path-traversal sequence detected."
                )
            )
        }
        if (ALLOWED_EXTENSION_BLOCKLIST.any { lower.endsWith(it) || lower.contains("$it?") }) {
            return DocumentValidationResult.Rejected(
                BiText(
                    "تم رفض المستند: امتداد ملف تنفيذي أو نصي غير مسموح به.",
                    "Document rejected: executable or script file extension is prohibited."
                )
            )
        }

        // If it looks like a URL, enforce https:// only
        if (lower.contains("://") && !lower.startsWith("https://")) {
            return DocumentValidationResult.Rejected(
                BiText(
                    "يُسمح فقط بروابط HTTPS الموثّقة لمراجع الوثائق.",
                    "Only encrypted HTTPS links are permitted for document references."
                )
            )
        }

        return DocumentValidationResult.Safe(sanitizedReference = trimmed)
    }

    fun validateDocumentList(references: List<String>): DocumentValidationResult {
        for (ref in references) {
            val res = validateDocumentReference(ref)
            if (res is DocumentValidationResult.Rejected) return res
        }
        return DocumentValidationResult.Safe(
            sanitizedReference = references.joinToString(", ") { it.trim() }
        )
    }

    /**
     * Validates uploaded file header magic bytes and total size before decoding or persisting.
     * Supports JPEG, PNG, WebP, and PDF (when [allowPdf] is true).
     */
    fun validateUploadedBinary(
        headerBytes: ByteArray,
        totalSizeBytes: Long,
        allowPdf: Boolean = true
    ): DocumentValidationResult {
        if (totalSizeBytes <= 0L) {
            return DocumentValidationResult.Rejected(
                BiText("الملف المرفوع فارغ أو تالف.", "Uploaded file is empty or unreadable.")
            )
        }
        if (totalSizeBytes > MAX_UPLOAD_BYTES) {
            return DocumentValidationResult.Rejected(
                BiText(
                    "يتجاوز حجم الملف المرفوع الحد الأقصى الآمن (5 ميجابايت).",
                    "Uploaded file exceeds the 5 MB security size limit."
                )
            )
        }
        if (headerBytes.size < 4) {
            return DocumentValidationResult.Rejected(
                BiText("ترويسة الملف غير صالحة.", "Invalid file header bytes.")
            )
        }

        val isJpeg = headerBytes.size >= 3 &&
            headerBytes[0] == 0xFF.toByte() &&
            headerBytes[1] == 0xD8.toByte() &&
            headerBytes[2] == 0xFF.toByte()

        val isPng = headerBytes.size >= 8 &&
            headerBytes[0] == 0x89.toByte() &&
            headerBytes[1] == 0x50.toByte() &&
            headerBytes[2] == 0x4E.toByte() &&
            headerBytes[3] == 0x47.toByte() &&
            headerBytes[4] == 0x0D.toByte() &&
            headerBytes[5] == 0x0A.toByte() &&
            headerBytes[6] == 0x1A.toByte() &&
            headerBytes[7] == 0x0A.toByte()

        val isWebp = headerBytes.size >= 12 &&
            headerBytes[0] == 'R'.code.toByte() &&
            headerBytes[1] == 'I'.code.toByte() &&
            headerBytes[2] == 'F'.code.toByte() &&
            headerBytes[3] == 'F'.code.toByte() &&
            headerBytes[8] == 'W'.code.toByte() &&
            headerBytes[9] == 'E'.code.toByte() &&
            headerBytes[10] == 'B'.code.toByte() &&
            headerBytes[11] == 'P'.code.toByte()

        val isPdf = allowPdf && headerBytes.size >= 5 &&
            headerBytes[0] == '%'.code.toByte() &&
            headerBytes[1] == 'P'.code.toByte() &&
            headerBytes[2] == 'D'.code.toByte() &&
            headerBytes[3] == 'F'.code.toByte() &&
            headerBytes[4] == '-'.code.toByte()

        return when {
            isJpeg -> DocumentValidationResult.Safe("JPEG", "IMAGE_JPEG")
            isPng -> DocumentValidationResult.Safe("PNG", "IMAGE_PNG")
            isWebp -> DocumentValidationResult.Safe("WEBP", "IMAGE_WEBP")
            isPdf -> DocumentValidationResult.Safe("PDF", "DOC_PDF")
            else -> DocumentValidationResult.Rejected(
                BiText(
                    "تم رفض الملف: الصيغة الحقيقية للملف غير مدعومة أو مزوّرة.",
                    "File rejected: unsupported or spoofed binary file signature."
                )
            )
        }
    }

    /**
     * Validates a relative local path to ensure strict directory confinement.
     */
    fun isSafeRelativeSubpath(relativePath: String, expectedRootDir: String): Boolean {
        val trimmed = relativePath.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.contains("..") || trimmed.contains("\\") || trimmed.contains("\u0000")) return false
        if (trimmed.startsWith("/")) return false
        return trimmed.startsWith("$expectedRootDir/") && trimmed.length <= 260
    }
}
