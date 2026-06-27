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
        if (childCount == 0) {
            setMeasuredDimension(0, 0)
            return
        }

        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)

        // Gather visible children
        val visibleChildren = mutableListOf<View>()
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility != GONE) {
                visibleChildren.add(child)
            }
        }

        // Determine roles directly from LayoutParams
        var foundElastic = false
        var foundFollower = false
        var elasticChild: View? = null
        var followerChild: View? = null

        for (child in visibleChildren) {
            val lp = child.layoutParams as LayoutParams
            when {
                lp.isElastic && !foundElastic -> {
                    elasticChild = child
                    foundElastic = true
                }
                lp.isFollower && !foundFollower -> {
                    followerChild = child
                    foundFollower = true
                }
                else -> {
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

        // First pass: measure all children to get desired sizes
        for (child in visibleChildren) {
            measureChild(child, widthMeasureSpec, heightMeasureSpec)
        }

        var maxChildHeight = 0
        var totalWidth = 0
        for (child in visibleChildren) {
            totalWidth += child.measuredWidth
            maxChildHeight = maxOf(maxChildHeight, child.measuredHeight)
        }

        val elasticDesiredWidth = elasticChild?.measuredWidth ?: 0
        val followerDesiredWidth = followerChild?.measuredWidth ?: 0

        val availableWidth = when (widthMode) {
            MeasureSpec.EXACTLY, MeasureSpec.AT_MOST -> widthSize - paddingLeft - paddingRight
            else -> Int.MAX_VALUE
        }

        // Width distribution
        val elasticWidth: Int
        val followerWidth: Int

        when {
            followerChild == null -> {
                elasticWidth = if (widthMode == MeasureSpec.UNSPECIFIED)
                    elasticDesiredWidth else availableWidth
                followerWidth = 0
            }
            availableWidth >= elasticDesiredWidth + followerDesiredWidth -> {
                elasticWidth = elasticDesiredWidth
                followerWidth = followerDesiredWidth
            }
            else -> {
                followerWidth = followerDesiredWidth
                elasticWidth = maxOf(0, availableWidth - followerWidth)
            }
        }

        // Second pass: remeasure with exact widths
        elasticChild?.let { child ->
            val wSpec = MeasureSpec.makeMeasureSpec(elasticWidth, MeasureSpec.EXACTLY)
            val hSpec = getChildMeasureSpec(
                heightMeasureSpec,
                paddingTop + paddingBottom,
                child.layoutParams.height
            )
            child.measure(wSpec, hSpec)
        }

        followerChild?.let { child ->
            val wSpec = MeasureSpec.makeMeasureSpec(followerWidth, MeasureSpec.EXACTLY)
            val hSpec = getChildMeasureSpec(
                heightMeasureSpec,
                paddingTop + paddingBottom,
                child.layoutParams.height
            )
            child.measure(wSpec, hSpec)
        }

        // Recompute totalWidth after second pass (elastic may have shrunk)
        totalWidth = (elasticChild?.measuredWidth ?: 0) +
                (followerChild?.measuredWidth ?: 0) +
                paddingLeft + paddingRight

        val finalWidth = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            MeasureSpec.AT_MOST -> minOf(totalWidth, widthSize)
            else -> totalWidth
        }

        val finalHeight = when (heightMode) {
            MeasureSpec.EXACTLY -> heightSize
            MeasureSpec.AT_MOST -> minOf(
                maxChildHeight + paddingTop + paddingBottom, heightSize
            )
            else -> maxChildHeight + paddingTop + paddingBottom
        }

        setMeasuredDimension(finalWidth, finalHeight)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        if (childCount == 0) return

        val isRtl = layoutDirection == LAYOUT_DIRECTION_RTL

        if (isRtl) {
            var currentRight = right - left - paddingRight
            for (i in (childCount - 1) downTo 0) {
                val child = getChildAt(i)
                if (child.visibility == GONE) continue
                val lp = child.layoutParams as MarginLayoutParams
                currentRight -= lp.marginEnd
                val childLeft = currentRight - child.measuredWidth
                val childTop = paddingTop + lp.topMargin
                child.layout(
                    childLeft, childTop,
                    currentRight, childTop + child.measuredHeight
                )
                currentRight = childLeft - lp.marginStart
            }
        } else {
            var currentLeft = paddingLeft
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                if (child.visibility == GONE) continue
                val lp = child.layoutParams as MarginLayoutParams
                currentLeft += lp.marginStart
                val childTop = paddingTop + lp.topMargin
                child.layout(
                    currentLeft, childTop,
                    currentLeft + child.measuredWidth,
                    childTop + child.measuredHeight
                )
                currentLeft += child.measuredWidth + lp.marginEnd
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
            isElastic = a.getBoolean(
                R.styleable.ElasticLayout_Layout_layout_elastic, false
            )
            isFollower = a.getBoolean(
                R.styleable.ElasticLayout_Layout_layout_follower, false
            )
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
