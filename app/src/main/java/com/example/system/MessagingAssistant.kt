package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.model.ContactMatch
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Safe messaging assistant using official Android intents.
 * Never sends WhatsApp or SMS messages silently — always opens the target
 * chat/composer with the prepared text for user review and approval.
 */
class MessagingAssistant(private val context: Context) {

    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun searchContacts(query: String): Result<List<ContactMatch>> {
        if (!hasContactsPermission()) {
            return Result.failure(SecurityException("Contacts permission is required to search your contacts."))
        }

        val cleaned = query.trim()
        val results = mutableListOf<ContactMatch>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val selection = if (cleaned.isNotBlank()) {
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        } else null
        val selectionArgs = if (cleaned.isNotBlank()) {
            arrayOf("%$cleaned%", "%$cleaned%")
        } else null

        return runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && results.size < 40) {
                    val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                    if (name.isNotBlank() && num.isNotBlank()) {
                        results.add(ContactMatch(id = id, name = name, phoneNumber = num.trim()))
                    }
                }
            }
            results.distinctBy { "${it.name.lowercase()}-${normalizeDigits(it.phoneNumber)}" }
        }
    }

    fun openWhatsAppDraft(phoneNumber: String, message: String): Result<String> {
        val digits = normalizeDigits(phoneNumber)
        val encodedText = URLEncoder.encode(message.trim(), StandardCharsets.UTF_8.name())
        val pm = context.packageManager

        val whatsAppPackage = when {
            isPackageInstalled(pm, "com.whatsapp") -> "com.whatsapp"
            isPackageInstalled(pm, "com.whatsapp.w4b") -> "com.whatsapp.w4b"
            else -> null
        }

        val url = if (digits.isNotBlank()) {
            "https://api.whatsapp.com/send?phone=$digits&text=$encodedText"
        } else {
            "https://api.whatsapp.com/send?text=$encodedText"
        }

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            if (whatsAppPackage != null) {
                setPackage(whatsAppPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(intent)
            if (whatsAppPackage != null) {
                "Opened WhatsApp with your draft ready to review and send."
            } else {
                "WhatsApp app not found; opened official WhatsApp link for your review."
            }
        }.recoverCatching {
            throw IllegalStateException("Could not open WhatsApp on this device.")
        }
    }

    fun openSmsComposer(phoneNumber: String, message: String): Result<String> {
        val sanitized = phoneNumber.replace(Regex("""[^+\d]"""), "")
        val uri = Uri.parse(if (sanitized.isNotBlank()) "smsto:$sanitized" else "smsto:")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message.trim())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            "Opened your SMS app with the draft ready for review and manual sending."
        }.recoverCatching {
            throw IllegalStateException("No SMS messaging app found on this device.")
        }
    }

    private fun normalizeDigits(phone: String): String {
        return phone.replace(Regex("""[^\d]"""), "")
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return runCatching {
            pm.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)
    }
}
