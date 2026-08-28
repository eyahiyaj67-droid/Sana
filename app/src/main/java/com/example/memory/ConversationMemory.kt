package com.example.memory

import com.example.data.ContactMatch

class ConversationMemory {
    var lastMentionedContact: ContactMatch? = null
        private set
    var lastMentionedApp: String? = null
        private set
    var lastQuerySubject: String? = null
        private set
    var lastActionName: String? = null
        private set
    var lastLanguageDetected: String = "Bengali"

    fun rememberContact(contact: ContactMatch) {
        lastMentionedContact = contact
    }

    fun rememberApp(appName: String) {
        lastMentionedApp = appName
    }

    fun rememberQuery(subject: String) {
        lastQuerySubject = subject
    }

    fun rememberAction(actionName: String) {
        lastActionName = actionName
    }

    fun updateLanguage(lang: String) {
        lastLanguageDetected = lang
    }

    fun clear() {
        lastMentionedContact = null
        lastMentionedApp = null
        lastQuerySubject = null
        lastActionName = null
    }

    fun getContextSummary(): String {
        val parts = mutableListOf<String>()
        lastMentionedContact?.let {
            parts.add("Previous contact in conversation: '${it.name}' (Phone: ${it.phoneNumber})")
        }
        lastMentionedApp?.let {
            parts.add("Previous app in conversation: '$it'")
        }
        lastQuerySubject?.let {
            parts.add("Previous topic: '$it'")
        }
        return if (parts.isEmpty()) "No prior context." else parts.joinToString("; ")
    }
}
