package com.example.videodownloader

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.DecelerateInterpolator
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

data class OpenSourceLicense(
    val name: String,
    val license: String,
    val description: String
)

/**
 * Single source of truth for the information shown on the About screen.
 */
object AboutInfo {
    const val INSTAGRAM_USERNAME = "purshal.ai"
    const val INSTAGRAM_URL = "https://www.instagram.com/purshal.ai/"
    const val INSTAGRAM_PACKAGE = "com.instagram.android"

    /**
     * FreeDown does not currently have a published privacy policy. This stays null so the
     * Privacy Policy row is hidden. Only set a real, verified URL here - never a placeholder.
     */
    val privacyPolicyUrl: String? = null

    val licenses: List<OpenSourceLicense> = listOf(
        OpenSourceLicense(
            name = "yt-dlp",
            license = "Unlicense",
            description = "Command-line video download engine bundled with youtube-dl for Android."
        ),
        OpenSourceLicense(
            name = "youtube-dl for Android",
            license = "GPL-3.0",
            description = "Android library used to run the download engine and its FFmpeg module."
        ),
        OpenSourceLicense(
            name = "FFmpeg",
            license = "GPL-3.0",
            description = "Multimedia framework used to merge and convert downloaded media."
        ),
        OpenSourceLicense(
            name = "AndroidX Core & AppCompat",
            license = "Apache-2.0",
            description = "Jetpack support libraries for Android."
        ),
        OpenSourceLicense(
            name = "Material Components for Android",
            license = "Apache-2.0",
            description = "Material Design UI components."
        )
    )
}

class AboutActivity : AppCompatActivity() {

    private lateinit var backBtn: ImageButton
    private lateinit var topBar: View
    private lateinit var heroCard: View
    private lateinit var developerCard: View
    private lateinit var aboutSection: View
    private lateinit var detailsSection: View
    private lateinit var moreSection: View
    private lateinit var footerCopyright: TextView

    private lateinit var versionPill: TextView
    private lateinit var versionValue: TextView
    private lateinit var packageNameValue: TextView
    private lateinit var instagramBtn: View
    private lateinit var instagramHandle: TextView
    private lateinit var licensesRow: View
    private lateinit var privacyRow: View
    private lateinit var privacyDivider: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        bindViews()
        populateAppInfo()
        setupListeners()
        playEntranceAnimations()
    }

    private fun bindViews() {
        backBtn = findViewById(R.id.backBtn)
        topBar = findViewById(R.id.topBar)
        heroCard = findViewById(R.id.heroCard)
        developerCard = findViewById(R.id.developerCard)
        aboutSection = findViewById(R.id.aboutSection)
        detailsSection = findViewById(R.id.detailsSection)
        moreSection = findViewById(R.id.moreSection)
        footerCopyright = findViewById(R.id.footerCopyright)

        versionPill = findViewById(R.id.versionPill)
        versionValue = findViewById(R.id.versionValue)
        packageNameValue = findViewById(R.id.packageNameValue)
        instagramBtn = findViewById(R.id.instagramBtn)
        instagramHandle = findViewById(R.id.instagramHandle)
        licensesRow = findViewById(R.id.licensesRow)
        privacyRow = findViewById(R.id.privacyRow)
        privacyDivider = findViewById(R.id.privacyDivider)
    }

    private fun populateAppInfo() {
        val versionName = resolveVersionName()
        versionPill.text = getString(R.string.version_format, versionName)
        versionValue.text = versionName
        packageNameValue.text = packageName
        instagramHandle.text = "@${AboutInfo.INSTAGRAM_USERNAME}"

        // Privacy Policy is only listed when an actual policy URL exists.
        val hasPrivacyPolicy = !AboutInfo.privacyPolicyUrl.isNullOrBlank()
        privacyRow.visibility = if (hasPrivacyPolicy) View.VISIBLE else View.GONE
        privacyDivider.visibility = if (hasPrivacyPolicy) View.VISIBLE else View.GONE
    }

    private fun resolveVersionName(): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            packageInfo.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
        } catch (_: PackageManager.NameNotFoundException) {
            "1.0"
        }
    }

    private fun setupListeners() {
        backBtn.setOnClickListener { finish() }

        instagramBtn.setOnClickListener { openInstagramProfile() }
        setupPressAnimation(instagramBtn)

        licensesRow.setOnClickListener { showLicensesDialog() }

        privacyRow.setOnClickListener {
            AboutInfo.privacyPolicyUrl?.takeIf { it.isNotBlank() }?.let { openExternalUrl(it) }
        }
    }

    /**
     * Opens the Instagram profile directly in the Instagram app when it is installed.
     * Falls back to a browser (or any app that can handle the link) otherwise.
     */
    private fun openInstagramProfile() {
        val profileUri = Uri.parse(AboutInfo.INSTAGRAM_URL)
        val appIntents = listOf(
            Intent(Intent.ACTION_VIEW, profileUri).setPackage(AboutInfo.INSTAGRAM_PACKAGE),
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("instagram://user?username=${AboutInfo.INSTAGRAM_USERNAME}")
            ).setPackage(AboutInfo.INSTAGRAM_PACKAGE)
        )

        for (intent in appIntents) {
            if (intent.resolveActivity(packageManager) == null) continue
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }

        // Instagram app is not installed - open the profile in a browser.
        openExternalUrl(AboutInfo.INSTAGRAM_URL)
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app_to_open_link, Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupPressAnimation(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN ->
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90L).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(150L).start()
            }
            false
        }
    }

    private fun playEntranceAnimations() {
        val animatedViews = listOf(
            topBar, heroCard, developerCard, aboutSection, detailsSection, moreSection, footerCopyright
        )
        val offset = dp(16).toFloat()

        animatedViews.forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationY = offset
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(40L + index * 55L)
                .setDuration(380L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private fun showLicensesDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_licenses, null)
        val container = dialogView.findViewById<LinearLayout>(R.id.licensesContainer)
        val itemInflater = LayoutInflater.from(this)

        AboutInfo.licenses.forEachIndexed { index, license ->
            val item = itemInflater.inflate(R.layout.item_license, container, false)
            item.findViewById<TextView>(R.id.licenseName).text = license.name
            item.findViewById<TextView>(R.id.licenseTag).text = license.license
            item.findViewById<TextView>(R.id.licenseDescription).text = license.description
            container.addView(item)

            if (index < AboutInfo.licenses.lastIndex) {
                val divider = View(this)
                divider.layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(1)
                )
                divider.setBackgroundColor(ContextCompat.getColor(this, R.color.divider))
                container.addView(divider)
            }
        }

        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogView)
        dialog.setCanceledOnTouchOutside(true)
        dialog.window?.setWindowAnimations(R.style.FreeDownDialogAnimation)

        dialogView.findViewById<MaterialButton>(R.id.licensesCloseBtn).setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnShowListener {
            dialog.window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setLayout(
                    resources.displayMetrics.widthPixels - dp(40),
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setDimAmount(0.72f)
            }
        }
        dialog.show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
