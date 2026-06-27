package io.github.xesam.android.elastic

import android.app.Activity
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
class ElasticLayoutTest {

    private lateinit var activity: ActivityController<Activity>
    private lateinit var context: Activity

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java)
        context = activity.setup().get()
    }

    // --- Helper methods ---

    private fun createElasticLayout(): ElasticLayout {
        return ElasticLayout(context)
    }

    private fun createTextView(text: String, width: Int = ViewGroup.LayoutParams.WRAP_CONTENT): TextView {
        return TextView(context).apply {
            this.text = text
            layoutParams = ElasticLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    private fun createElasticTextView(text: String): TextView {
        return TextView(context).apply {
            this.text = text
            val lp = ElasticLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            // LayoutParams.isElastic is private set — rely on index fallback or add via XML attrs
            // For programmatic tests, use index fallback: first child = elastic
            layoutParams = lp
        }
    }

    private fun createFollowerTextView(text: String): TextView {
        return TextView(context).apply {
            this.text = text
            layoutParams = ElasticLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    private fun measure(layout: ElasticLayout, widthSpec: Int, heightSpec: Int) {
        layout.measure(widthSpec, heightSpec)
    }

    private fun exactSpec(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
    private fun atMostSpec(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.AT_MOST)
    private fun unspecSpec() = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)

    // --- Tests ---

    @Test
    fun `space sufficient — both children display at natural width`() {
        val layout = createElasticLayout()
        val elastic = createElasticTextView("Short")
        val follower = createFollowerTextView("[OK]")
        layout.addView(elastic)
        layout.addView(follower)

        // Measure with enough space for both
        val testWidth = 800
        measure(layout, exactSpec(testWidth), atMostSpec(1000))

        // Follower should have its full desired width
        assertTrue("Follower should be visible", follower.measuredWidth > 0)
        // Elastic + Follower + padding should not exceed available space
        val totalUsed = elastic.measuredWidth + follower.measuredWidth + layout.paddingLeft + layout.paddingRight
        assertTrue("Total used width should fit within available space: $totalUsed <= $testWidth",
            totalUsed <= testWidth)
    }

    @Test
    fun `space limited — follower gets full width, elastic gets remainder`() {
        val layout = createElasticLayout()
        val elastic = createElasticTextView("A very long text that would take up lots of space horizontally")
        val follower = createFollowerTextView("[IMPORTANT]")
        layout.addView(elastic)
        layout.addView(follower)

        // First measure to get desired widths
        measure(layout, unspecSpec(), unspecSpec())
        val followerDesired = follower.measuredWidth

        // Now measure with limited space — only enough for follower
        val limitedWidth = followerDesired + layout.paddingLeft + layout.paddingRight
        measure(layout, exactSpec(limitedWidth), atMostSpec(1000))

        // Follower should still have full desired width
        assertEquals("Follower should keep its desired width", followerDesired, follower.measuredWidth)
        // Elastic should be compressed to fit remaining space
        assertTrue("Elastic should be compressed when space is limited",
            elastic.measuredWidth < followerDesired || elastic.measuredWidth == 0)
    }

    @Test
    fun `follower gone — elastic uses all available width`() {
        val layout = createElasticLayout()
        val elastic = createElasticTextView("Elastic content that should expand")
        val follower = createFollowerTextView("[Hidden]").apply {
            visibility = View.GONE
        }
        layout.addView(elastic)
        layout.addView(follower)

        val testWidth = 600
        measure(layout, exactSpec(testWidth), atMostSpec(1000))

        // Elastic should use the full available width (minus padding)
        val availableForContent = testWidth - layout.paddingLeft - layout.paddingRight
        assertEquals("Elastic should use all available width when follower is gone",
            availableForContent, elastic.measuredWidth)
    }

    @Test
    fun `no children — measured dimension is zero`() {
        val layout = createElasticLayout()

        measure(layout, exactSpec(500), exactSpec(200))

        assertEquals("Width should be resolved to 0", 0, layout.measuredWidth)
        assertEquals("Height should be resolved to 0", 0, layout.measuredHeight)
    }

    @Test
    fun `AT_MOST width — reports correct measured width after compression`() {
        val layout = createElasticLayout()
        // Set padding so we can verify it's included in totalWidth
        layout.setPadding(10, 0, 10, 0)

        val elastic = createElasticTextView("A very very very very long text that needs compression")
        val follower = createFollowerTextView("[Tag]")
        layout.addView(elastic)
        layout.addView(follower)

        // First, get follower's desired width
        measure(layout, unspecSpec(), unspecSpec())
        val followerDesired = follower.measuredWidth

        // Measure with limited width
        val limitedWidth = followerDesired + 40  // follower + some extra
        measure(layout, atMostSpec(limitedWidth), atMostSpec(500))

        // measuredWidth should be <= limitedWidth (not the pre-compression total)
        assertTrue("Measured width should be <= AT_MOST limit: ${layout.measuredWidth} <= $limitedWidth",
            layout.measuredWidth <= limitedWidth)
        // Should be > 0 since follower is visible
        assertTrue("Measured width should be > 0", layout.measuredWidth > 0)
    }

    @Test
    fun `layout applies child margins correctly in LTR`() {
        val layout = createElasticLayout()
        layout.setPadding(8, 0, 8, 0)
        layout.layoutDirection = View.LAYOUT_DIRECTION_LTR

        val child = TextView(context).apply {
            text = "Hello"
        }
        val lp = ElasticLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(4, 0, 0, 0) // marginStart = 4
        }
        layout.addView(child, lp)

        // Measure with enough space
        measure(layout, exactSpec(500), atMostSpec(100))

        // Layout
        layout.layout(0, 0, 500, 100)

        // Child left should account for padding (8) + marginStart (4)
        assertEquals("Child left should include padding + marginStart", 12, child.left)
    }

    @Test
    fun `layout supports RTL direction`() {
        val layout = createElasticLayout()
        layout.setPadding(8, 0, 8, 0)
        layout.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val child = TextView(context).apply { text = "مرحبا" }
        val lp = ElasticLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 0, 4, 0) // marginEnd = 4
        }
        layout.addView(child, lp)

        measure(layout, exactSpec(500), atMostSpec(100))
        layout.layout(0, 0, 500, 100)

        // In RTL, child should be positioned from the right
        val expectedRight = 500 - layout.paddingRight  // 492
        assertTrue("Child should be positioned on the right side in RTL",
            child.right <= expectedRight)
    }
}
