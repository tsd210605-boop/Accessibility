package com.example.androidthingy

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class MyAccessibilityService : AccessibilityService() {

    private var currentState = STATE_IDLE
    private val handler = Handler(Looper.getMainLooper())
    private var lastActionTime = 0L
    private var retryCount = 0
    private val MAX_RETRIES = 10

    companion object {
        private const val TAG = "MyAccessibilityService"
        private const val STATE_IDLE = 0

        // BƯỚC 0: Trạng thái mới để cuộn qua phần đầu trang cá nhân
        private const val STATE_STEP0_SKIP_HEADER = 10

        private const val STATE_STEP1_SCROLL = 1
        private const val STATE_STEP2_LIKE = 2
        private const val STATE_STEP3_COMMENT_ICON = 3
        private const val STATE_STEP4_TYPE = 4
        private const val STATE_STEP5_SEND = 5
        private const val STATE_DONE = 6

        var instance: MyAccessibilityService? = null
            private set
    }

    // Runnable giờ chỉ làm nhiệm vụ backup và vuộn màn hình nếu chờ quá lâu
    private val scanRunnable = object : Runnable {
        override fun run() {
            if (currentState != STATE_IDLE && currentState != STATE_DONE) {
                val root = rootInActiveWindow
                if (root != null) processAutomationStep(root)
                handler.postDelayed(this, 1500) // Đợi 1.5s
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.d(TAG, "SERVICE READY - EVENT DRIVEN ENABLED")
    }

    // BỘ NÃO: Bắt sự kiện giao diện thay đổi tự động
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: ""
        if (packageName.contains("facebook") || packageName.contains("katana")) {

            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {

                if (currentState != STATE_IDLE && currentState != STATE_DONE) {
                    val freshRoot = rootInActiveWindow
                    if (freshRoot != null) {
                        processAutomationStep(freshRoot)
                    }
                }
            }
        }
    }

    private fun processAutomationStep(rootNode: AccessibilityNodeInfo) {
        val currentTime = System.currentTimeMillis()

        when (currentState) {

            // --- BƯỚC 0: VƯỢT QUA BẢN TIN VÀ TIỂU SỬ ---
            // --- BƯỚC 0: VƯỢT QUA BẢN TIN VÀ TIỂU SỬ ---
            STATE_STEP0_SKIP_HEADER -> {
                // Tăng thời gian chờ lên 2 giây (2000ms) để màn hình thực sự cuộn xong và load ảnh
                if (currentTime - lastActionTime < 2000) return

                Log.d(TAG, "B0: Đang cuộn qua phần Bản tin / Đầu trang (Lần ${retryCount + 1})...")
                swipeUp()
                lastActionTime = currentTime
                retryCount++

                // Tăng số lần cuộn từ 2 lên 4 lần để đảm bảo lặn sâu xuống bài viết mới nhất
                if (retryCount >= 4) {
                    Log.d(TAG, ">>> Đã qua phần Bản tin. Chuyển sang B1 tìm bài viết.")
                    currentState = STATE_STEP1_SCROLL
                    retryCount = 0
                }
            }

            // --- BƯỚC 1: TÌM BÀI VIẾT ---
            STATE_STEP1_SCROLL -> {
                val likeNode = findClickableNodeByKeywords(rootNode, listOf("thích", "like", "bày tỏ"))
                if (likeNode != null) {
                    Log.d(TAG, ">>> Thấy bài viết! Sang B2.")
                    currentState = STATE_STEP2_LIKE
                    retryCount = 0
                } else {
                    retryCount++
                    if (retryCount >= 4) {
                        swipeUp()
                        retryCount = 0
                    }
                }
            }

            // --- BƯỚC 2: BẤM LIKE ---
            STATE_STEP2_LIKE -> {
                val likeNode = findClickableNodeByKeywords(rootNode, listOf("thích", "like", "bày tỏ"))
                if (likeNode != null) {
                    val b = Rect()
                    likeNode.getBoundsInScreen(b)
                    clickAt(b.centerX(), b.centerY())
                    Log.d(TAG, ">>> ĐÃ BẤM LIKE. Sang B3.")

                    currentState = STATE_STEP3_COMMENT_ICON
                    lastActionTime = currentTime
                    retryCount = 0
                }
            }

            // --- BƯỚC 3: TÌM VÀ BẤM ICON COMMENT BẰNG TỌA ĐỘ ---
            STATE_STEP3_COMMENT_ICON -> {
                val likeNode = findClickableNodeByKeywords(rootNode, listOf("thích", "like", "bày tỏ", "cảm xúc"))

                if (likeNode != null) {
                    val likeBounds = Rect()
                    likeNode.getBoundsInScreen(likeBounds)

                    val commentX = likeBounds.right + (likeBounds.width() / 2)
                    val commentY = likeBounds.centerY()

                    Log.d(TAG, "B3: Đã tìm thấy tọa độ Like. Bấm mù sang bên phải để Comment.")
                    clickAt(commentX, commentY)

                    currentState = STATE_STEP4_TYPE
                    lastActionTime = currentTime
                    retryCount = 0
                } else {
                    Log.e(TAG, "Không tìm thấy nút Like làm mốc. Thử cuộn màn hình...")
                    retryCount++
                    if (retryCount > MAX_RETRIES) currentState = STATE_STEP1_SCROLL
                }
            }

            // --- BƯỚC 4: NHẬP VĂN BẢN ---
            STATE_STEP4_TYPE -> {
                if (currentTime - lastActionTime < 1000) return

                val inputNode = findNodeByClassName(rootNode, "EditText") ?: findNodeByClassName(rootNode, "AutoCompleteTextView")

                if (inputNode != null) {
                    val args = Bundle()
                    args.putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        "Auto comment 100% thành công không chạm! :)"
                    )
                    if (inputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                        Log.d(TAG, ">>> ĐÃ NHẬP TEXT. Sang B5.")
                        currentState = STATE_STEP5_SEND
                        lastActionTime = currentTime
                        retryCount = 0
                    }
                } else {
                    retryCount++
                    if (retryCount > MAX_RETRIES) currentState = STATE_STEP1_SCROLL
                }
            }

            // --- BƯỚC 5: GỬI COMMENT ---
            STATE_STEP5_SEND -> {
                if (currentTime - lastActionTime < 1000) return

                val isSent = clickByKeywords(rootNode, listOf("gửi", "send", "đăng", "post"))
                if (isSent) {
                    Log.d(TAG, ">>> ĐÃ BẤM GỬI THÀNH CÔNG.")
                    currentState = STATE_DONE
                    handler.post {
                        Toast.makeText(this, "Hoàn tất kịch bản!", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun clickAt(x: Int, y: Int) {
        val p = Path()
        p.moveTo(x.toFloat(), y.toFloat())
        val b = GestureDescription.Builder()
        b.addStroke(GestureDescription.StrokeDescription(p, 0, 100))
        dispatchGesture(b.build(), null, null)
    }

    private fun swipeUp() {
        val m = resources.displayMetrics
        val x = m.widthPixels / 2f
        val p = Path()
        p.moveTo(x, m.heightPixels * 0.8f)
        p.lineTo(x, m.heightPixels * 0.2f)
        val b = GestureDescription.Builder()
        b.addStroke(GestureDescription.StrokeDescription(p, 0, 500))
        dispatchGesture(b.build(), null, null)
    }

    fun startFacebookWorkflow() {
        Log.d(TAG, "Bắt đầu luồng Auto...")

        // ĐÃ SỬA: Ép luồng bắt đầu từ Bước 0 (Cuộn qua Header) thay vì Bước 1
        currentState = STATE_STEP0_SKIP_HEADER

        retryCount = 0
        handler.removeCallbacks(scanRunnable)
        handler.post(scanRunnable)
    }

    private fun findClickableNodeByKeywords(n: AccessibilityNodeInfo?, keys: List<String>): AccessibilityNodeInfo? {
        if (n == null) return null

        val t = n.text?.toString()?.lowercase() ?: ""
        val d = n.contentDescription?.toString()?.lowercase() ?: ""

        for (k in keys) {
            val lowerK = k.lowercase()
            if (t.contains(lowerK) || d.contains(lowerK)) {
                var current: AccessibilityNodeInfo? = n
                while (current != null) {
                    if (current.isClickable) return current
                    current = current.parent
                }
            }
        }

        for (i in 0 until n.childCount) {
            val r = findClickableNodeByKeywords(n.getChild(i), keys)
            if (r != null) return r
        }
        return null
    }

    private fun findNodeByKeywords(n: AccessibilityNodeInfo?, keys: List<String>): AccessibilityNodeInfo? {
        if (n == null) return null
        val t = n.text?.toString()?.lowercase() ?: ""
        val d = n.contentDescription?.toString()?.lowercase() ?: ""

        for (k in keys) {
            val lowerK = k.lowercase()
            if (t.contains(lowerK) || d.contains(lowerK)) return n
        }
        for (i in 0 until n.childCount) {
            val r = findNodeByKeywords(n.getChild(i), keys)
            if (r != null) return r
        }
        return null
    }

    private fun findNodeByClassName(n: AccessibilityNodeInfo?, cls: String): AccessibilityNodeInfo? {
        if (n == null) return null
        if (n.className?.toString()?.contains(cls, true) == true) return n
        for (i in 0 until n.childCount) {
            val r = findNodeByClassName(n.getChild(i), cls)
            if (r != null) return r
        }
        return null
    }

    private fun clickByKeywords(root: AccessibilityNodeInfo?, keys: List<String>): Boolean {
        val node = findNodeByKeywords(root, keys)
        if (node != null) {
            val b = Rect()
            node.getBoundsInScreen(b)
            clickAt(b.centerX(), b.centerY())
            return true
        }
        return false
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(scanRunnable)
        super.onDestroy()
        instance = null
    }
}