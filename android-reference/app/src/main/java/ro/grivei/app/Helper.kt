package ro.grivei.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class Helper : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
