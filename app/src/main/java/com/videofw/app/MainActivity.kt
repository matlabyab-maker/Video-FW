package com.videofw.app

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

class MainActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var playButton: Button
    private var importedCount = 0

    private val pickVideos = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            val uris = mutableListOf<Uri>()
            data.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
            } ?: data.data?.let { uris.add(it) }

            if (uris.isNotEmpty()) {
                val permissionFlags = data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
                uris.forEach { uri ->
                    try {
                        contentResolver.takePersistableUriPermission(uri, permissionFlags)
                    } catch (_: SecurityException) {
                        // Some document providers grant temporary access only.
                    } catch (_: IllegalArgumentException) {
                        // Provider does not support persistable URI permissions.
                    }
                }
                val items = uris.map { MediaItem.fromUri(it) }
                val exo = player ?: return@registerForActivityResult
                exo.setMediaItems(items)
                exo.prepare()
                exo.pause()
                importedCount = uris.size
                playButton.text = "Play"
                Toast.makeText(this, "$importedCount video(s) imported", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(20, 35, 61)
        window.navigationBarColor = Color.rgb(20, 35, 61)
        buildScreen()
        player = ExoPlayer.Builder(this).build().also {
            playerView.player = it
            it.repeatMode = Player.REPEAT_MODE_OFF
            it.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playButton.text = if (isPlaying) "Pause" else "Play"
                }
            })
        }
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(226, 229, 232))
        }

        val top = horizontalRow()
        listOf("Import\nVideos", "Export\nVideos", "Delete", "On Video\nText Videos",
            "Make By\nNoise Blur", "Edit\nColor Light", "ReDo", "UnDo", "Tracks",
            "Crop", "Merge").forEachIndexed { index, label ->
            val b = makeButton(label, index == 0)
            if (index == 0) b.setOnClickListener { openVideoPicker() }
            top.addView(b, LinearLayout.LayoutParams(0, dp(68), 1f))
        }
        page.addView(top)

        val middle = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }
        listOf("REST", "Forward\nPlay", "Repeat\nA to B", "Back\nPlay", "Next\nVideo", "Next\nSlide", "Cover\nFrame", "Video\nInfo")
            .forEach { left.addView(makeButton(it, false), LinearLayout.LayoutParams(dp(68), 0, 1f)) }
        middle.addView(left, LinearLayout.LayoutParams(dp(68), dp(286)))

        playerView = PlayerView(this).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            setBackgroundColor(Color.BLACK)
        }
        middle.addView(playerView, LinearLayout.LayoutParams(0, dp(286), 1f))

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }
        playButton = makeButton("Play", true).apply {
            textSize = 24f
            setOnClickListener { togglePlayback() }
        }
        right.addView(playButton, LinearLayout.LayoutParams(dp(104), dp(70)))
        listOf("Speed", "Delete\nOutside Frames", "Frame\nDelete").forEach {
            right.addView(makeButton(it, false), LinearLayout.LayoutParams(dp(104), 0, 1f))
        }
        middle.addView(right)
        page.addView(middle)

        val tools = horizontalRow()
        listOf(".Up Between\n.Down", "Search By\nPhoto", "Lines\nNumbers", "Time\nLines",
            "Select\nAll", "Inverse\nSelected", "Unselect\nAll", "All\nVideos", "All\nView")
            .forEach { tools.addView(makeButton(it, false), LinearLayout.LayoutParams(0, dp(54), 1f)) }
        page.addView(tools)

        val storyboard = GridLayout(this).apply {
            columnCount = 5
            setBackgroundColor(Color.rgb(16, 31, 55))
            useDefaultMargins = false
        }
        for (i in 1..30) {
            val cell = TextView(this).apply {
                text = "▶\n$i"
                gravity = Gravity.CENTER
                textSize = 24f
                setTextColor(Color.rgb(150, 184, 226))
                setBackgroundColor(Color.rgb(21, 39, 69))
                setPadding(2, dp(10), 2, dp(10))
                setOnClickListener { /* storyboard cells are placeholders in v1 */ }
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(94)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(1, 1, 1, 1)
            }
            storyboard.addView(cell, params)
        }
        val scroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            addView(storyboard)
        }
        page.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(page)
    }

    private fun openVideoPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        pickVideos.launch(intent)
    }

    private fun togglePlayback() {
        val exo = player ?: return
        if (exo.mediaItemCount == 0) {
            Toast.makeText(this, "Import videos first", Toast.LENGTH_SHORT).show()
            return
        }
        if (exo.isPlaying) exo.pause() else exo.play()
    }

    private fun horizontalRow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setBackgroundColor(Color.BLACK)
    }

    private fun makeButton(label: String, enabled: Boolean): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setTextColor(if (enabled) Color.rgb(158, 91, 30) else Color.rgb(166, 112, 65))
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(244, 244, 240)))
            isEnabled = enabled
            isClickable = enabled
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
