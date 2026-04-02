package io.github.xesam.android.elastic.example

import android.os.Bundle
import android.widget.SeekBar
import android.widget.SeekBar.OnSeekBarChangeListener
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import io.github.xesam.android.elastic.ElasticLayout

class MainActivity : AppCompatActivity() {

    private lateinit var elasticLayout: ElasticLayout
    private lateinit var elasticLayout2: ElasticLayout
    private lateinit var seekBarWidth: SeekBar
    private lateinit var widthValue: TextView
    private lateinit var seekBarElasticChars: SeekBar
    private lateinit var elasticCharsValue: TextView
    private lateinit var seekBarFollowerChars: SeekBar
    private lateinit var followerCharsValue: TextView

    private lateinit var elasticText1: TextView
    private lateinit var followerText1: TextView
    private lateinit var elasticText2: TextView
    private lateinit var elasticText3: TextView
    private lateinit var followerText2: TextView
    private lateinit var followerText3: TextView

    private val baseElasticText1 = "This is elastic text that will be compressed when space is limited."
    private val baseFollowerText1 = "[Follower]"
    private val baseElasticText2 = "This elastic text is quite long and will need to be compressed."
    private val baseFollowerText2 = "[Long Follower Text]"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Layout controls
        elasticLayout = findViewById(R.id.elasticLayout)
        elasticLayout2 = findViewById(R.id.elasticLayout2)
        seekBarWidth = findViewById(R.id.seekBarWidth)
        widthValue = findViewById(R.id.widthValue)

        // Text length controls
        seekBarElasticChars = findViewById(R.id.seekBarElasticChars)
        elasticCharsValue = findViewById(R.id.elasticCharsValue)
        seekBarFollowerChars = findViewById(R.id.seekBarFollowerChars)
        followerCharsValue = findViewById(R.id.followerCharsValue)

        // Text views
        elasticText1 = findViewById(R.id.elasticText)
        followerText1 = findViewById(R.id.followerText)
        elasticText2 = findViewById(R.id.elasticText2)
        elasticText3 = findViewById(R.id.elasticText3)
        followerText2 = findViewById(R.id.followerText2)
        followerText3 = findViewById(R.id.followerText3)

        setupWidthSlider()
        setupElasticTextSlider()
        setupFollowerTextSlider()
    }

    private fun setupWidthSlider() {
        seekBarWidth.max = 100
        seekBarWidth.progress = 100

        seekBarWidth.setOnSeekBarChangeListener(object : OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                // Calculate width based on progress (20% to 100% of parent width)
                val parentView = elasticLayout.parent as? android.view.View
                val parentWidth = parentView?.width ?: resources.displayMetrics.widthPixels
                if (parentWidth > 0) {
                    val percentage = 0.2f + (progress / 100f * 0.8f)
                    val newWidth = (parentWidth * percentage).toInt()
                    elasticLayout.layoutParams.width = newWidth
                    elasticLayout2.layoutParams.width = newWidth
                    elasticLayout.requestLayout()
                    elasticLayout2.requestLayout()
                    widthValue.text = "${newWidth}px (${(percentage * 100).toInt()}%)"
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}

            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
    }

    private fun setupElasticTextSlider() {
        seekBarElasticChars.max = 100
        seekBarElasticChars.progress = 100

        seekBarElasticChars.setOnSeekBarChangeListener(object : OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                val length = (baseElasticText1.length * progress / 100f).toInt()
                elasticCharsValue.text = "${length} chars"
                updateElasticTexts(length)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}

            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
    }

    private fun setupFollowerTextSlider() {
        seekBarFollowerChars.max = 100
        seekBarFollowerChars.progress = 100

        seekBarFollowerChars.setOnSeekBarChangeListener(object : OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                val length = (baseFollowerText2.length * progress / 100f).toInt()
                followerCharsValue.text = "${length} chars"
                updateFollowerTexts(length)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}

            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
    }

    private fun updateElasticTexts(length: Int) {
        val text1 = baseElasticText1.take(length.coerceAtMost(baseElasticText1.length))
        elasticText1.text = text1

        val text2 = baseElasticText2.take(length.coerceAtMost(baseElasticText2.length))
        elasticText2.text = text2
        elasticText3.text = text2
    }

    private fun updateFollowerTexts(length: Int) {
        val text1 = baseFollowerText1.take(length.coerceAtMost(baseFollowerText1.length))
        followerText1.text = text1

        val text2 = baseFollowerText2.take(length.coerceAtMost(baseFollowerText2.length))
        followerText2.text = text2
        followerText3.text = text2
    }
}
