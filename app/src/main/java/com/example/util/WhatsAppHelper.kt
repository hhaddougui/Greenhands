package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.OrganizationProfile
import com.example.data.VolunteerSubmission

object WhatsAppHelper {

    fun sanitizePhoneDigits(rawPhone: String): String {
        return rawPhone.filter { it.isDigit() }
    }

    fun formatVolunteerShareMessage(
        submission: VolunteerSubmission,
        organization: OrganizationProfile?
    ): String {
        val orgName = organization?.orgName?.takeIf { it.isNotBlank() } ?: "GreenHands"
        val groupLine = organization?.whatsappGroupName?.takeIf { it.isNotBlank() }
            ?.let { "\nRequested group: $it" } ?: ""
        val skillsLine = if (submission.skills.isNotEmpty()) {
            "\nSkills: ${submission.skills.joinToString(", ")}"
        } else {
            ""
        }
        val notesLine = if (submission.notes.isNotBlank()) {
            "\nNote: ${submission.notes}"
        } else {
            ""
        }

        return buildString {
            append("New Volunteer Signup — $orgName")
            append("\nFirst name: ${submission.firstName}")
            append("\nPhone: ${submission.phoneNumber}")
            append("\nAvailability: ${submission.formattedAvailability}")
            append(skillsLine)
            append(notesLine)
            append(groupLine)
            append("\n\nPlease add me to the volunteer WhatsApp group!")
        }
    }

    fun formatCoordinatorWelcomeMessage(
        submission: VolunteerSubmission,
        organization: OrganizationProfile?
    ): String {
        val orgName = organization?.orgName?.takeIf { it.isNotBlank() } ?: "our community"
        val groupName = organization?.whatsappGroupName?.takeIf { it.isNotBlank() } ?: "our volunteer WhatsApp group"
        return "Hi ${submission.firstName}! Thanks for signing up to volunteer with $orgName. We saw your availability (${submission.formattedAvailability}) and would love to add you to $groupName!"
    }

    /**
     * Launches WhatsApp directly to [targetPhone] via https://wa.me/<digits>?text=... when a valid
     * phone number is supplied, falling back to Android's zero-permission share intent targeting
     * WhatsApp (or generic chooser) if no number is configured or WhatsApp is unavailable.
     *
     * Returns true if an external activity was launched, false if fallback clipboard copy was used.
     */
    fun launchWhatsApp(
        context: Context,
        targetPhone: String?,
        message: String
    ): Boolean {
        val digits = sanitizePhoneDigits(targetPhone.orEmpty())
        val pm = context.packageManager

        // 1. Direct chat via wa.me if phone has enough digits
        if (digits.length >= 7) {
            val encodedText = Uri.encode(message)
            val waUri = Uri.parse("https://wa.me/$digits?text=$encodedText")
            val directIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (directIntent.resolveActivity(pm) != null) {
                context.startActivity(directIntent)
                return true
            }
        }

        // 2. Targeted WhatsApp share intent (personal or Business)
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val waShare = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(pkg)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (waShare.resolveActivity(pm) != null) {
                context.startActivity(waShare)
                return true
            }
        }

        // 3. Generic zero-permission share sheet fallback
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(shareIntent, "Share via").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (shareIntent.resolveActivity(pm) != null) {
            context.startActivity(chooser)
            true
        } else {
            copyToClipboard(context, "Volunteer Details", message)
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
