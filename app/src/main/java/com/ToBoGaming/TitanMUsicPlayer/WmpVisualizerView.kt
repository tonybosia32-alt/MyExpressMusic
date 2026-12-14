package com.ToBoGaming.TitanMUsicPlayer

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.*

/**
 * WmpVisualizerView: A high-performance custom View that replicates the classic
 * Windows Media Player "Bars and Waves" visualizations.
 */
class WmpVisualizerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class VisualizerMode {
        MODE_BARS,
        MODE_WAVES
    }

    private var currentMode = VisualizerMode.MODE_BARS

    // --- Configuration Constants ---
    private val NUM_BARS = 32
    private val BAR_DECAY = 0.85f       // Multiplier for bar fall speed
    private val PEAK_HOLD_MS = 600L     // How long the peak dot hangs
    private val PEAK_GRAVITY = 0.05f    // Acceleration for falling peaks
    private val WAVE_SMOOTHING = 0.6f   // Smoothing factor for oscilloscope

    // --- Paint Objects (Pre-allocated) ---
    private val bgPaint = Paint().apply { color = Color.BLACK }
    private val barPaint = Paint().apply { style = Paint.Style.FILL }
    private val peakPaint = Paint().apply { 
        color = Color.CYAN 
        style = Paint.Style.FILL 
    }
    private val wavePaint = Paint().apply {
        color = Color.CYAN
        style = Paint.Style.STROKE
        strokeWidth = 5f
        isAntiAlias = true
        // Neon Glow effect
        setShadowLayer(10f, 0f, 0f, Color.CYAN)
    }

    private val wavePath = Path()

    // --- Logic State ---
    private val barHeights = FloatArray(NUM_BARS)
    private val peakY = FloatArray(NUM_BARS)
    private val peakV = FloatArray(NUM_BARS)
    private val peakLastUpdate = LongArray(NUM_BARS)
    
    private var rawWaveform: ByteArray? = null
    private var lastWaveform: FloatArray? = null

    init {
        // Required for setShadowLayer to work on some hardware
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    /**
     * Update the visualizer with fresh FFT data from android.media.audiofx.Visualizer
     */
    fun updateAudioData(fft: ByteArray) {
        if (currentMode == VisualizerMode.MODE_BARS) {
            processFft(fft)
        } else {
            // For waves, we usually want waveform data, but if only FFT is provided,
            // we simulate a wave or use the raw byte array as a proxy for transients.
            rawWaveform = fft 
        }
        postInvalidateOnAnimation()
    }

    fun setMode(mode: VisualizerMode) {
        currentMode = mode
        invalidate()
    }

    private fun processFft(fft: ByteArray) {
        val n = fft.size
        if (n <= 0) return
        
        // Group FFT bins into NUM_BARS bands
        val binsPerBar = (n / 2) / NUM_BARS
        for (i in 0 until NUM_BARS) {
            var magnitude = 0f
            for (j in 0 until binsPerBar) {
                val index = (i * binsPerBar + j) * 2
                if (index + 1 < n) {
                    val real = fft[index].toFloat()
                    val imag = fft[index + 1].toFloat()
                    val mag = sqrt(real * real + imag * imag)
                    magnitude += mag
                }
            }
            magnitude /= binsPerBar

            // Normalize magnitude (Android FFT values are usually small)
            // Scaling factor adjusted for typical music levels
            val normalized = (magnitude / 128f).coerceIn(0f, 1f)
            
            // Physics: Instant rise
            if (normalized > barHeights[i]) {
                barHeights[i] = normalized
                
                // Peak management
                if (normalized >= (1f - (peakY[i] / height.toFloat()))) {
                    peakY[i] = (1f - normalized) * height
                    peakV[i] = 0f
                    peakLastUpdate[i] = System.currentTimeMillis()
                }
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        
        // Initialize Bar Gradient based on view height
        val gradient = LinearGradient(
            0f, h.toFloat(), 0f, 0f,
            intArrayOf(Color.GREEN, Color.YELLOW, Color.RED),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        barPaint.shader = gradient
        
        lastWaveform = FloatArray(w)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        when (currentMode) {
            VisualizerMode.MODE_BARS -> drawBars(canvas)
            VisualizerMode.MODE_WAVES -> drawWaves(canvas)
        }

        // Keep the animation loop running for smooth decays
        postInvalidateOnAnimation()
    }

    private fun drawBars(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val barWidth = w / NUM_BARS
        val gap = barWidth * 0.1f
        val now = System.currentTimeMillis()

        for (i in 0 until NUM_BARS) {
            // 1. Decay the bar
            barHeights[i] *= BAR_DECAY
            if (barHeights[i] < 0.01f) barHeights[i] = 0f

            // 2. Physics for Peak Dots
            if (now - peakLastUpdate[i] > PEAK_HOLD_MS) {
                peakV[i] += PEAK_GRAVITY * h * 0.01f // Apply gravity
                peakY[i] += peakV[i]
            }

            // Clamp peak to bar or floor
            val barTopY = h - (barHeights[i] * h)
            if (peakY[i] > barTopY) {
                peakY[i] = barTopY
                peakV[i] = 0f
            }
            if (peakY[i] > h) peakY[i] = h

            // 3. Render Bar
            canvas.drawRect(
                i * barWidth + gap,
                barTopY,
                (i + 1) * barWidth - gap,
                h,
                barPaint
            )

            // 4. Render Peak Dot
            if (peakY[i] < h - 2f) {
                canvas.drawRect(
                    i * barWidth + gap,
                    peakY[i],
                    (i + 1) * barWidth - gap,
                    peakY[i] + 4f.dpToPx(),
                    peakPaint
                )
            }
        }
    }

    private fun drawWaves(canvas: Canvas) {
        val h = height.toFloat()
        val w = width.toFloat()
        val centerY = h / 2f
        
        wavePath.reset()
        wavePath.moveTo(0f, centerY)

        val data = rawWaveform
        if (data != null && data.isNotEmpty()) {
            val step = w / (data.size - 1)
            for (i in data.indices) {
                // Map byte (-128 to 127) to screen coordinates
                val x = i * step
                val targetY = centerY + (data[i].toFloat() / 128f) * (h / 2f)
                
                // Smoothing
                val currentY = if (lastWaveform != null && i < lastWaveform!!.size) {
                    lastWaveform!![i] * WAVE_SMOOTHING + targetY * (1f - WAVE_SMOOTHING)
                } else targetY
                
                if (i < (lastWaveform?.size ?: 0)) lastWaveform!![i] = currentY
                
                wavePath.lineTo(x, currentY)
            }
        } else {
            wavePath.lineTo(w, centerY)
        }

        canvas.drawPath(wavePath, wavePaint)
    }

    private fun Float.dpToPx() = this * context.resources.displayMetrics.density
}