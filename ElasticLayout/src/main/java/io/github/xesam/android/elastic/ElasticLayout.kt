package io.github.xesam.android.elastic

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup

/**
 * A custom ViewGroup that manages horizontal space allocation between two logical areas:
 * - Elastic Area: Main content that can be compressed when space is limited
 * - Follower Area: Secondary content that maintains its full width
 *
 * Child identification strategy (in order of priority):
 * 1. XML attributes: `app:layout_elastic="true"` or `app:layout_follower="true"`
 * 2. Fallback to index-based: first child = Elastic, second = Follower
 */
class ElasticLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ViewGroup(context, attrs, defStyleAttr) {

    companion object {
        private const val ELASTIC_ATTR = "layout_elastic"
        private const val FOLLOWER_ATTR = "layout_follower"
    }

    private val childRoles = mutableMapOf<Int, Role>()
    private var elasticChild: View? = null
    private var followerChild: View? = null

    // Track child dimensions after first measurement pass
    private var elasticDesiredWidth = 0
    private var followerDesiredWidth = 0
    private var elasticMeasuredHeight = 0
    private var followerMeasuredHeight = 0

    private enum class Role { ELASTIC, FOLLOWER }

    override fun generateLayoutParams(attrs: AttributeSet?): LayoutParams {
        return LayoutParams(context, attrs)
    }

    override fun generateLayoutParams(p: ViewGroup.LayoutParams): LayoutParams {
        return LayoutParams(p)
    }

    override fun checkLayoutParams(p: ViewGroup.LayoutParams): Boolean {
        return p is LayoutParams
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)

        // Reset child references and recalculate based on current visibility
        updateChildReferences()

        // First pass: measure all children to get desired sizes
        var totalWidth = 0
        var maxChildHeight = 0

        val visibleChildren = mutableListOf<View>()
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue

            visibleChildren.add(child)

            // Measure child with parent's spec to get desired size
            measureChild(child, widthMeasureSpec, heightMeasureSpec)

            totalWidth += child.measuredWidth
            maxChildHeight = maxOf(maxChildHeight, child.measuredHeight)
        }

        // Determine elastic and follower based on visible children
        elasticChild = visibleChildren.firstOrNull { childRoles[it.id] == Role.ELASTIC }
        followerChild = visibleChildren.firstOrNull { childRoles[it.id] == Role.FOLLOWER }

        // Fallback to index-based if not identified by attributes
        if (elasticChild == null && visibleChildren.isNotEmpty()) {
            elasticChild = visibleChildren[0]
        }
        if (followerChild == null && visibleChildren.size > 1) {
            followerChild = visibleChildren[1]
        }

        // Store desired widths from first pass
        elasticChild?.let {
            elasticDesiredWidth = it.measuredWidth
            elasticMeasuredHeight = it.measuredHeight
        }
        followerChild?.let {
            followerDesiredWidth = it.measuredWidth
            followerMeasuredHeight = it.measuredHeight
        }

        // Calculate available width for distribution
        val availableWidth = when (widthMode) {
            MeasureSpec.EXACTLY, MeasureSpec.AT_MOST -> widthSize - paddingLeft - paddingRight
            else -> Int.MAX_VALUE
        }

        // Calculate width distribution based on available space
        val elasticWidth: Int
        val followerWidth: Int

        when {
            followerChild == null || followerChild?.visibility == GONE -> {
                // Follower hidden: Elastic uses all available width
                elasticWidth = if (widthMode == MeasureSpec.UNSPECIFIED) elasticDesiredWidth else availableWidth
                followerWidth = 0
            }
            availableWidth >= elasticDesiredWidth + followerDesiredWidth -> {
                // Space sufficient: Both show at desired widths
                elasticWidth = elasticDesiredWidth
                followerWidth = followerDesiredWidth
            }
            else -> {
                // Space limited: Follower gets full width, Elastic gets remainder
                followerWidth = followerDesiredWidth
                elasticWidth = maxOf(0, availableWidth - followerWidth)
            }
        }

        // Second pass: Re-measure elastic child with exact width if needed
        elasticChild?.let { child ->
            val childWidthSpec = MeasureSpec.makeMeasureSpec(elasticWidth, MeasureSpec.EXACTLY)
            val childHeightSpec = getChildMeasureSpec(heightMeasureSpec, paddingTop + paddingBottom, child.measuredHeight)
            child.measure(childWidthSpec, childHeightSpec)
        }

        // Ensure follower child is measured (already has correct width from first pass)
        followerChild?.let { child ->
            val childWidthSpec = MeasureSpec.makeMeasureSpec(followerWidth, MeasureSpec.EXACTLY)
            val childHeightSpec = getChildMeasureSpec(heightMeasureSpec, paddingTop + paddingBottom, child.measuredHeight)
            child.measure(childWidthSpec, childHeightSpec)
        }

        // Calculate final dimensions
        val finalWidth = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            MeasureSpec.AT_MOST -> minOf(totalWidth, widthSize)
            else -> totalWidth
        }

        val finalHeight = when (heightMode) {
            MeasureSpec.EXACTLY -> heightSize
            MeasureSpec.AT_MOST -> minOf(maxChildHeight + paddingTop + paddingBottom, heightSize)
            else -> maxChildHeight + paddingTop + paddingBottom
        }

        setMeasuredDimension(finalWidth, finalHeight)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val contentWidth = right - left - paddingLeft - paddingRight
        val contentHeight = bottom - top - paddingTop - paddingBottom

        var currentLeft = paddingLeft

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue

            val childRight = currentLeft + child.measuredWidth
            val childBottom = paddingTop + child.measuredHeight

            child.layout(currentLeft, paddingTop, childRight, childBottom)

            currentLeft = childRight
        }
    }

    private fun updateChildReferences() {
        var foundElastic = false
        var foundFollower = false

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue

            val role = childRoles[child.id]
            when (role) {
                Role.ELASTIC -> {
                    elasticChild = child
                    foundElastic = true
                }
                Role.FOLLOWER -> {
                    followerChild = child
                    foundFollower = true
                }
                null -> {
                    // Fallback to index-based assignment
                    if (!foundElastic) {
                        elasticChild = child
                        foundElastic = true
                    } else if (!foundFollower) {
                        followerChild = child
                        foundFollower = true
                    }
                }
            }
        }
    }

    /**
     * Custom LayoutParams for child views.
     * Supports layout_elastic and layout_follower attributes.
     */
    class LayoutParams : ViewGroup.MarginLayoutParams {
        var isElastic = false
            private set
        var isFollower = false
            private set

        constructor(c: Context, attrs: AttributeSet?) : super(c, attrs) {
            val a = c.obtainStyledAttributes(attrs, R.styleable.ElasticLayout_Layout)
            isElastic = a.getBoolean(R.styleable.ElasticLayout_Layout_layout_elastic, false)
            isFollower = a.getBoolean(R.styleable.ElasticLayout_Layout_layout_follower, false)
            a.recycle()
        }

        constructor(width: Int, height: Int) : super(width, height)

        constructor(source: ViewGroup.LayoutParams) : super(source) {
            if (source is LayoutParams) {
                isElastic = source.isElastic
                isFollower = source.isFollower
            }
        }

        constructor(source: ViewGroup.MarginLayoutParams) : super(source) {
            if (source is LayoutParams) {
                isElastic = source.isElastic
                isFollower = source.isFollower
            }
        }
    }
}
