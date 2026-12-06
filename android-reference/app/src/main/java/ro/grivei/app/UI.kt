package ro.grivei.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

object UI {
    val BG = Color.parseColor("#F7F3EC")
    val CARD = Color.WHITE
    val INK = Color.parseColor("#1F1B16")
    val MUTED = Color.parseColor("#6E655A")
    val LINE = Color.parseColor("#E7DFD3")
    val ACCENT = Color.parseColor("#C2410C")
    val RED = Color.parseColor("#B42318")
    val AMBER = Color.parseColor("#B54708")
    val GREEN = Color.parseColor("#067647")

    val SERIF: Typeface = Typeface.create("serif", Typeface.BOLD)

    fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    fun colorOf(verdict: String) = when (verdict) {
        "frauda" -> RED
        "suspect" -> AMBER
        "legitim" -> GREEN
        else -> MUTED
    }

    fun titleOf(verdict: String) = when (verdict) {
        "frauda" -> "Este o înșelătorie"
        "suspect" -> "Fiți atenți"
        "legitim" -> "Pare în regulă"
        else -> "Nu știm sigur"
    }

    fun symbolOf(verdict: String) = when (verdict) {
        "frauda" -> "!"
        "suspect" -> "?"
        "legitim" -> "✓"
        else -> "i"
    }

    fun tint(color: Int, alpha: Int) = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    fun rounded(c: Context, fill: Int, radius: Int = 18, stroke: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = c.dp(radius).toFloat()
        if (stroke != null) setStroke(c.dp(1), stroke)
    }

    fun column(c: Context, pad: Int = 0) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(c.dp(pad), c.dp(pad), c.dp(pad), c.dp(pad))
    }

    fun row(c: Context) = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun card(c: Context, fill: Int = CARD, stroke: Int? = LINE) = column(c, 18).apply {
        background = rounded(c, fill, 20, stroke)
        elevation = c.dp(1).toFloat()
    }

    fun text(c: Context, s: CharSequence, size: Float = 17f, color: Int = INK, bold: Boolean = false) = TextView(c).apply {
        text = s
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setTextColor(color)
        setLineSpacing(0f, 1.18f)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    fun heading(c: Context, s: String, size: Float = 24f) = text(c, s, size).apply { typeface = SERIF }

    fun label(c: Context, s: String) = text(c, s.uppercase(), 13f, MUTED, true).apply {
        letterSpacing = 0.08f
        setPadding(c.dp(4), c.dp(26), 0, c.dp(10))
    }

    fun button(c: Context, s: String, primary: Boolean = true, color: Int = ACCENT, onClick: () -> Unit) = Button(c).apply {
        text = s
        isAllCaps = false
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(if (primary) Color.WHITE else color)
        minHeight = c.dp(58)
        stateListAnimator = null
        background = RippleDrawable(
            ColorStateList.valueOf(tint(if (primary) Color.WHITE else color, 60)),
            rounded(c, if (primary) color else tint(color, 22), 16), null
        )
        setOnClickListener { onClick() }
        pressable(this)
    }

    fun input(c: Context, hint: String, lines: Int = 4, phone: Boolean = false) = EditText(c).apply {
        this.hint = hint
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        setTextColor(INK)
        setHintTextColor(MUTED)
        background = rounded(c, CARD, 16, LINE)
        setPadding(c.dp(16), c.dp(14), c.dp(16), c.dp(14))
        gravity = Gravity.TOP or Gravity.START
        if (phone) {
            inputType = InputType.TYPE_CLASS_PHONE
            minLines = 1
        } else {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = lines
        }
    }

    fun badge(c: Context, verdict: String, size: Int = 56) = TextView(c).apply {
        text = symbolOf(verdict)
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size / 2.2f)
        typeface = SERIF
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(colorOf(verdict))
        }
        layoutParams = LinearLayout.LayoutParams(c.dp(size), c.dp(size))
    }

    fun gap(c: Context, h: Int) = View(c).apply { layoutParams = LinearLayout.LayoutParams(1, c.dp(h)) }

    fun full() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    fun weight() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)

    fun pressable(v: View) {
        v.setOnTouchListener { view, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
            }
            false
        }
    }

    fun enter(parent: ViewGroup) {
        for (i in 0 until parent.childCount) {
            val v = parent.getChildAt(i)
            v.alpha = 0f
            v.translationY = parent.context.dp(14).toFloat()
            v.animate().alpha(1f).translationY(0f).setStartDelay(40L * i).setDuration(320)
                .setInterpolator(DecelerateInterpolator()).start()
        }
    }

    fun hop(v: View) {
        v.animate().translationY(-v.context.dp(10).toFloat()).setDuration(110).withEndAction {
            v.animate().translationY(0f).setDuration(140).withEndAction {
                v.animate().translationY(-v.context.dp(8).toFloat()).setDuration(110).withEndAction {
                    v.animate().translationY(0f).setDuration(160).start()
                }.start()
            }.start()
        }.start()
    }
}
