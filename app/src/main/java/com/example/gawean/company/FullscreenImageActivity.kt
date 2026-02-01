package com.example.gawean.company

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.example.gawean.R

class FullscreenImageActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_IMAGE_URL = "extra_image_url"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fullscreen_image)

        val img = findViewById<ImageView>(R.id.imgFullscreen)
        val url = intent?.getStringExtra(EXTRA_IMAGE_URL)

        // simple load with Coil; placeholder already provided in layout
        if (!url.isNullOrBlank()) {
            img.load(url) {
                placeholder(R.drawable.ic_file)
                error(R.drawable.ic_file)
            }
        }

        // close on tap
        img.setOnClickListener {
            finish()
        }

        // also close when clicking background
        val root = findViewById<View>(R.id.rootFullscreen)
        root.setOnClickListener { finish() }
    }
}
