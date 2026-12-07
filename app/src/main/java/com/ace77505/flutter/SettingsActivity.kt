package com.ace77505.flutter

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsActivity : AppCompatActivity() {

    private lateinit var btnOutputDir: MaterialButton
    private lateinit var tvOutputDirStatus: TextView
    private lateinit var switchZipCompress: SwitchMaterial
    private lateinit var analyzer: FlutterAnalyzer

    // 用 StartActivityForResult + 自建 intent，确保启动时带 PERSISTABLE flag，
    // 才能让 takePersistableUriPermission 在本会话内真正授权（官方 require 的用法）。
    private val outputDirLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { setOutputDir(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_settings)
        applyWindowInsets()

        analyzer = FlutterAnalyzer(this)

        btnOutputDir = findViewById(R.id.btnOutputDir)
        tvOutputDirStatus = findViewById(R.id.tvOutputDirStatus)
        switchZipCompress = findViewById(R.id.switchZipCompress)

        findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
            .setNavigationOnClickListener { finish() }

        btnOutputDir.setOnClickListener {
            // 官方要求：启动 intent 必须带 PERSISTABLE flag，返回的 URI 才可被持久化授权。
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                )
            }
            outputDirLauncher.launch(intent)
        }
        switchZipCompress.setOnCheckedChangeListener { _, checked ->
            analyzer.setZipCompression(checked)
        }

        restoreState()
    }

    /** 同 MainActivity：edge-to-edge 下把系统栏 inset 转成根布局 padding。 */
    private fun applyWindowInsets() {
        val root = findViewById<View>(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun restoreState() {
        val outUri = analyzer.getOutputDirUri()
        tvOutputDirStatus.text = if (outUri != null)
            "📂 ${analyzer.extractDisplayPath(Uri.parse(outUri))}" else "未配置"
        switchZipCompress.isChecked = analyzer.isZipCompressionEnabled()
    }

    private fun setOutputDir(uri: Uri) {
        val displayPath = analyzer.extractDisplayPath(uri)
        analyzer.persistOutputDirUri(uri)
        analyzer.saveOutputDirPrefs(uri.toString(), displayPath)
        tvOutputDirStatus.text = "📂 $displayPath"
    }
}
