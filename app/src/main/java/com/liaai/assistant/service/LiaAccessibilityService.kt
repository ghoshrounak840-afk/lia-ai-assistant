package com.liaai.assistant.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.liaai.assistant.core.AssistantStateHub

/**
 * Optional user-enabled AccessibilityService to tap WhatsApp's "Send" button
 * only when the user explicitly triggers a scheduled or voice WhatsApp send.
 */
class LiaAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg == "com.whatsapp" && AssistantStateHub.pendingWhatsAppSend.value) {
            val root = rootInActiveWindow ?: return
            val sendNodes = root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/send")
            val clicked = sendNodes.firstOrNull { it.isClickable }?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
            if (clicked) {
                AssistantStateHub.setPendingWhatsAppSend(false)
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }
}
