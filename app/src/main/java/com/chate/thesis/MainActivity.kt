package com.chate.thesis

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.Editable
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.chate.thesis.ui.HeaderSurfaceView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.google.android.material.switchmaterial.SwitchMaterial
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random

class MainActivity : AppCompatActivity() {
    private lateinit var themePreferences: ThemePreferences
    private lateinit var headerEffectView: HeaderSurfaceView

    // Navigation & Main Containers (4 destinations)
    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var dashboardView: View
    private lateinit var enrollmentView: View
    private lateinit var settingsView: View
    private lateinit var eventLogView: View

    // 1. HOME TAB UI ELEMENTS
    private lateinit var heroTitleText: TextView
    private lateinit var heroSubtitleText: TextView
    private lateinit var actionText: TextView
    private lateinit var compositeScoreText: TextView
    private lateinit var ocsvmScoreText: TextView
    private lateinit var mahalScoreText: TextView

    // Onboarding Guide Card ("Are you new here?")
    private lateinit var cardNewUserGuide: MaterialCardView
    private lateinit var guideTagText: TextView
    private lateinit var guideStatusIcon: ImageView
    private lateinit var guideTitleText: TextView
    private lateinit var guideDescriptionText: TextView
    private lateinit var guideStepsContainer: View
    private lateinit var btnGuideStartEnrollment: MaterialButton

    // Security Control Cards (Live Verifier & Enforcer Policy)
    private lateinit var cardLiveVerifier: MaterialCardView
    private lateinit var verifierIconContainer: View
    private lateinit var verifierIcon: ImageView
    private lateinit var verifierTitleText: TextView
    private lateinit var verifierStatusSubtitle: TextView
    private lateinit var btnChangePauseDuration: TextView
    private lateinit var verifierStateBadge: TextView
    private lateinit var btnVerifierPrimaryAction: MaterialButton
    private lateinit var btnGridPolicy: View
    private lateinit var gridPolicyStatusText: TextView
    private lateinit var verifierPreferences: VerifierPreferences
    private val pauseCountdownHandler = Handler(Looper.getMainLooper())
    private var pauseCountdownRunnable: Runnable? = null

    // Sandbox
    private lateinit var testInput: EditText
    private lateinit var clearTextButton: Button

    // Recent Activity timeline
    private lateinit var timelineEvent1Title: TextView
    private lateinit var timelineEvent1Details: TextView
    private lateinit var timelineEvent2Title: TextView
    private lateinit var timelineEvent2Details: TextView
    private lateinit var btnViewMoreLogs: Button

    // 2. ENROLLMENT TAB UI ELEMENTS
    private lateinit var stepDot1: TextView
    private lateinit var stepDot2: TextView
    private lateinit var stepDot3: TextView
    private lateinit var stepDot4: TextView
    private lateinit var stepLine1: View
    private lateinit var stepLine2: View
    private lateinit var stepLine3: View

    // Step 1
    private lateinit var enrollStep1Welcome: View
    private lateinit var btnStep1Next: Button

    // Step 2
    private lateinit var enrollStep2Setup: View
    private lateinit var step2KeyboardStatusLabel: TextView
    private lateinit var btnStep2Keyboard: Button
    private lateinit var step2AdminStatusLabel: TextView
    private lateinit var btnStep2Admin: Button
    private lateinit var btnStep2Back: Button
    private lateinit var btnStep2Next: Button

    // Step 3: MONKEYTYPE WORD TYPING ARENA
    private lateinit var enrollStep3Typing: View
    private lateinit var enrollRoundHeaderCard: View
    private lateinit var enrollRoundBadge: TextView
    private lateinit var enrollRoundInstruction: TextView
    private lateinit var monkeytypeArenaCard: View
    private lateinit var enrollRoundTransitionCard: View
    private lateinit var enrollTransitionTitle: TextView
    private lateinit var enrollTransitionNextPace: TextView
    private lateinit var enrollTransitionNextInstruction: TextView
    private lateinit var btnStartNextRound: Button
    private lateinit var enrollLanguageChipGroup: ChipGroup
    private lateinit var monkeytypeWordCountText: TextView
    private lateinit var btnMonkeytypeRestart: Button
    private lateinit var monkeytypeWordsDisplay: TextView
    private lateinit var monkeytypeInput: EditText
    private lateinit var btnMonkeytypeClear: Button
    private lateinit var enrollTelemetryPercent: TextView
    private lateinit var enrollTelemetryProgressBar: ProgressBar
    private lateinit var enrollKeystrokeCounter: TextView
    private lateinit var enrollVectorCounter: TextView
    private lateinit var enrollRhythmStatus: TextView
    private lateinit var btnStep3Back: Button

    // Step 4
    private lateinit var enrollStep4Complete: View
    private lateinit var btnLaunchMonitor: Button

    // 3. SETTINGS TAB UI ELEMENTS (All buttons relocated here)
    private lateinit var settingsKeyboardStatusLabel: TextView
    private lateinit var settingsAdminStatusLabel: TextView
    private lateinit var profileStatusText: TextView
    private lateinit var keystrokeCountText: TextView
    private lateinit var enrollmentPercentText: TextView
    private lateinit var enrollmentProgress: ProgressBar
    private lateinit var enableKeyboardButton: Button
    private lateinit var deviceAdminButton: Button
    private lateinit var enrollButton: Button
    private lateinit var resetButton: Button

    // Keyboard Customization Fields
    private lateinit var settingsKeyboardHeightLabel: TextView
    private lateinit var sliderKeyboardHeight: Slider
    private lateinit var btnSettingsHeightCompact: MaterialButton
    private lateinit var btnSettingsHeightShort: MaterialButton
    private lateinit var btnSettingsHeightNormal: MaterialButton
    private lateinit var btnSettingsHeightTall: MaterialButton
    private lateinit var btnSettingsHeightXtall: MaterialButton
    private lateinit var rgLongPressMode: RadioGroup
    private lateinit var rbModeVariants: RadioButton
    private lateinit var rbModeRapidFire: RadioButton
    private lateinit var settingsDelayLabel: TextView
    private lateinit var sliderLongPressDelay: Slider
    private lateinit var switchKeyHints: SwitchMaterial
    private lateinit var switchNumberRow: SwitchMaterial
    private lateinit var switchTouchSensitivity: SwitchMaterial
    private lateinit var switchVibration: SwitchMaterial
    private lateinit var layoutVibrationStrength: View
    private lateinit var settingsVibrationLabel: TextView
    private lateinit var sliderVibrationDuration: Slider
    private lateinit var switchSound: SwitchMaterial
    private lateinit var keyboardPreferences: KeyboardPreferences
    private lateinit var privacyConsentPreferences: PrivacyConsentPreferences
    private lateinit var tvPrivacyConsentStatus: TextView
    private lateinit var btnViewPrivacyAgreement: MaterialButton

    // Enhanced Theming & IME Settings UI
    private lateinit var themeModeToggleGroup: MaterialButtonToggleGroup
    private lateinit var btnThemeAuto: MaterialButton
    private lateinit var btnThemeLight: MaterialButton
    private lateinit var btnThemeDark: MaterialButton
    private lateinit var switchAmoledBlack: SwitchMaterial
    private lateinit var paletteChipGroup: ChipGroup
    private lateinit var effectChipGroup: ChipGroup
    private lateinit var switchPromptKeyboardSwitch: SwitchMaterial
    private lateinit var btnSwitchKeyboardManual: MaterialButton

    // 4. LOGS TAB UI ELEMENTS
    private lateinit var logCountText: TextView
    private lateinit var logSearchInput: EditText
    private lateinit var logFilterChipGroup: ChipGroup
    private lateinit var chipFilterAll: Chip
    private lateinit var chipFilterAllow: Chip
    private lateinit var chipFilterWarn: Chip
    private lateinit var chipFilterStepUp: Chip
    private lateinit var chipFilterBlock: Chip
    private lateinit var eventLogRecyclerView: RecyclerView
    private lateinit var eventLogEmptyView: View
    private lateinit var eventLogEmptyText: TextView
    private lateinit var eventLogAdapter: EventLogAdapter

    // Core Managers & Engines
    private lateinit var profileManager: ProfileManager
    private lateinit var securityLogger: SecurityLogger
    private var allLogs: List<LogEntry> = emptyList()
    private var currentFilter: String = "ALL"
    private var currentSearchQuery: String = ""

    // MONKEYTYPE ENGINE STATE
    private var currentEnrollmentLanguage: EnrollmentLanguage = EnrollmentLanguage.ENGLISH
    private val targetWords = mutableListOf<String>()
    private var currentWordIndex = 0
    private var currentTypedWord = ""
    private val wordResults = mutableListOf<Boolean>()

    companion object {
        const val ACTION_RISK_UPDATE = "com.chate.thesis.RISK_UPDATE"
        const val ACTION_ENROLLMENT_UPDATE = "com.chate.thesis.ENROLLMENT_UPDATE"
        const val DEFAULT_USER_ID = "default_user"
    }

    private val riskUpdateReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                intent ?: return
                when (intent.action) {
                    ACTION_RISK_UPDATE -> {
                        val composite = intent.getDoubleExtra("composite_score", 0.0)
                        val ocsvm = intent.getDoubleExtra("ocsvm_score", 0.0)
                        val mahal = intent.getDoubleExtra("mahal_score", 0.0)
                        val action = intent.getStringExtra("action") ?: "ALLOW"
                        val keystrokeCount = intent.getIntExtra("keystroke_count", 0)
                        updateRiskDisplay(composite, ocsvm, mahal, action, keystrokeCount)
                        if (eventLogView.visibility == View.VISIBLE) {
                            loadEventLogs()
                        }
                    }
                    ACTION_ENROLLMENT_UPDATE -> {
                        val keystrokeCount = intent.getIntExtra("keystroke_count", 0)
                        val progress = intent.getDoubleExtra("progress_pct", 0.0)
                        val status = intent.getStringExtra("status") ?: "PENDING"
                        val currentRound = intent.getIntExtra("current_round", 1)
                        val roundKeystrokes = intent.getIntExtra("round_keystrokes", keystrokeCount)
                        val awaitingNextRound = intent.getBooleanExtra("awaiting_next_round", false)
                        updateEnrollmentDisplay(
                            keystrokeCount = keystrokeCount,
                            progress = progress,
                            status = status,
                            currentRound = currentRound,
                            roundKeystrokes = roundKeystrokes,
                            awaitingNextRound = awaitingNextRound,
                        )
                    }
                    VerifierPreferences.ACTION_VERIFIER_STATE_CHANGED -> {
                        renderVerifierCard()
                    }
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        themePreferences = ThemePreferences(this)
        if (themePreferences.palette == ColorPalette.MONET) {
            DynamicColors.applyToActivityIfAvailable(this)
        } else {
            setTheme(themePreferences.palette.getThemeResId())
        }
        if (themePreferences.isAmoledBlackEnabled) {
            val isDark =
                when (themePreferences.themeMode) {
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                    ThemeMode.SYSTEM -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
                }
            if (isDark) {
                theme.applyStyle(R.style.Theme_Thesis_Amoled, true)
            }
        }

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        profileManager = ProfileManager(this)
        securityLogger = SecurityLogger(this)
        keyboardPreferences = KeyboardPreferences(this)
        verifierPreferences = VerifierPreferences(this)
        privacyConsentPreferences = PrivacyConsentPreferences(this)

        initViews()
        setupNavigation(savedInstanceState)
        setupHomeTab()
        setupOnboardingFlow()
        setupMonkeytypeEngine()
        setupSettingsTab()
        setupLogsTab()

        heroSubtitleText.text = "commit: ${BuildConfig.GIT_COMMIT_HASH}"

        refreshProfileDisplay()
        checkKeyboardState()
        checkDeviceAdminState()
        updateRecentActivityTimeline()
        updatePrivacyConsentStatusUI()

        if (!privacyConsentPreferences.hasAcceptedConsent()) {
            showPrivacyAgreementDialog(isMandatory = true)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::headerEffectView.isInitialized) {
            headerEffectView.resumeAnimation()
        }
        val filter =
            IntentFilter().apply {
                addAction(ACTION_RISK_UPDATE)
                addAction(ACTION_ENROLLMENT_UPDATE)
                addAction(VerifierPreferences.ACTION_VERIFIER_STATE_CHANGED)
            }
        LocalBroadcastManager.getInstance(this).registerReceiver(riskUpdateReceiver, filter)
        refreshProfileDisplay()
        checkKeyboardState()
        checkDeviceAdminState()
        updateRecentActivityTimeline()
    }

    override fun onPause() {
        super.onPause()
        stopPauseCountdown()
        if (::headerEffectView.isInitialized) {
            headerEffectView.pauseAnimation()
        }
        LocalBroadcastManager.getInstance(this).unregisterReceiver(riskUpdateReceiver)
    }

    private fun initViews() {
        // Navigation & Tab Containers
        bottomNavigation = findViewById(R.id.bottomNavigation)
        dashboardView = findViewById(R.id.dashboardView)
        enrollmentView = findViewById(R.id.enrollmentView)
        settingsView = findViewById(R.id.settingsView)
        eventLogView = findViewById(R.id.eventLogView)

        // Header Effect Surface
        headerEffectView = findViewById(R.id.headerEffectView)
        headerEffectView.setEffect(themePreferences.headerEffect)

        // Home Tab
        heroTitleText = findViewById(R.id.heroTitleText)
        heroSubtitleText = findViewById(R.id.heroSubtitleText)
        actionText = findViewById(R.id.actionText)
        compositeScoreText = findViewById(R.id.compositeScoreText)
        ocsvmScoreText = findViewById(R.id.ocsvmScoreText)
        mahalScoreText = findViewById(R.id.mahalScoreText)

        cardNewUserGuide = findViewById(R.id.cardNewUserGuide)
        guideTagText = findViewById(R.id.guideTagText)
        guideStatusIcon = findViewById(R.id.guideStatusIcon)
        guideTitleText = findViewById(R.id.guideTitleText)
        guideDescriptionText = findViewById(R.id.guideDescriptionText)
        guideStepsContainer = findViewById(R.id.guideStepsContainer)
        btnGuideStartEnrollment = findViewById(R.id.btnGuideStartEnrollment)

        cardLiveVerifier = findViewById(R.id.cardLiveVerifier)
        verifierIconContainer = findViewById(R.id.verifierIconContainer)
        verifierIcon = findViewById(R.id.verifierIcon)
        verifierTitleText = findViewById(R.id.verifierTitleText)
        verifierStatusSubtitle = findViewById(R.id.verifierStatusSubtitle)
        btnChangePauseDuration = findViewById(R.id.btnChangePauseDuration)
        verifierStateBadge = findViewById(R.id.verifierStateBadge)
        btnVerifierPrimaryAction = findViewById(R.id.btnVerifierPrimaryAction)
        btnGridPolicy = findViewById(R.id.btnGridPolicy)
        gridPolicyStatusText = findViewById(R.id.gridPolicyStatusText)

        testInput = findViewById(R.id.testInput)
        clearTextButton = findViewById(R.id.clearTextButton)

        timelineEvent1Title = findViewById(R.id.timelineEvent1Title)
        timelineEvent1Details = findViewById(R.id.timelineEvent1Details)
        timelineEvent2Title = findViewById(R.id.timelineEvent2Title)
        timelineEvent2Details = findViewById(R.id.timelineEvent2Details)
        btnViewMoreLogs = findViewById(R.id.btnViewMoreLogs)

        // Enrollment Stepper
        stepDot1 = findViewById(R.id.stepDot1)
        stepDot2 = findViewById(R.id.stepDot2)
        stepDot3 = findViewById(R.id.stepDot3)
        stepDot4 = findViewById(R.id.stepDot4)
        stepLine1 = findViewById(R.id.stepLine1)
        stepLine2 = findViewById(R.id.stepLine2)
        stepLine3 = findViewById(R.id.stepLine3)

        // Step 1
        enrollStep1Welcome = findViewById(R.id.enrollStep1Welcome)
        btnStep1Next = findViewById(R.id.btnStep1Next)

        // Step 2
        enrollStep2Setup = findViewById(R.id.enrollStep2Setup)
        step2KeyboardStatusLabel = findViewById(R.id.step2KeyboardStatusLabel)
        btnStep2Keyboard = findViewById(R.id.btnStep2Keyboard)
        step2AdminStatusLabel = findViewById(R.id.step2AdminStatusLabel)
        btnStep2Admin = findViewById(R.id.btnStep2Admin)
        btnStep2Back = findViewById(R.id.btnStep2Back)
        btnStep2Next = findViewById(R.id.btnStep2Next)

        // Step 3 Monkeytype
        enrollStep3Typing = findViewById(R.id.enrollStep3Typing)
        enrollRoundHeaderCard = findViewById(R.id.enrollRoundHeaderCard)
        enrollRoundBadge = findViewById(R.id.enrollRoundBadge)
        enrollRoundInstruction = findViewById(R.id.enrollRoundInstruction)
        monkeytypeArenaCard = findViewById(R.id.monkeytypeArenaCard)
        enrollRoundTransitionCard = findViewById(R.id.enrollRoundTransitionCard)
        enrollTransitionTitle = findViewById(R.id.enrollTransitionTitle)
        enrollTransitionNextPace = findViewById(R.id.enrollTransitionNextPace)
        enrollTransitionNextInstruction = findViewById(R.id.enrollTransitionNextInstruction)
        btnStartNextRound = findViewById(R.id.btnStartNextRound)
        enrollLanguageChipGroup = findViewById(R.id.enrollLanguageChipGroup)
        monkeytypeWordCountText = findViewById(R.id.monkeytypeWordCountText)
        btnMonkeytypeRestart = findViewById(R.id.btnMonkeytypeRestart)
        monkeytypeWordsDisplay = findViewById(R.id.monkeytypeWordsDisplay)
        monkeytypeInput = findViewById(R.id.monkeytypeInput)
        btnMonkeytypeClear = findViewById(R.id.btnMonkeytypeClear)
        enrollTelemetryPercent = findViewById(R.id.enrollTelemetryPercent)
        enrollTelemetryProgressBar = findViewById(R.id.enrollTelemetryProgressBar)
        enrollKeystrokeCounter = findViewById(R.id.enrollKeystrokeCounter)
        enrollVectorCounter = findViewById(R.id.enrollVectorCounter)
        enrollRhythmStatus = findViewById(R.id.enrollRhythmStatus)
        btnStep3Back = findViewById(R.id.btnStep3Back)

        // Step 4
        enrollStep4Complete = findViewById(R.id.enrollStep4Complete)
        btnLaunchMonitor = findViewById(R.id.btnLaunchMonitor)

        // Settings Tab
        settingsKeyboardStatusLabel = findViewById(R.id.settingsKeyboardStatusLabel)
        settingsAdminStatusLabel = findViewById(R.id.settingsAdminStatusLabel)
        profileStatusText = findViewById(R.id.profileStatusText)
        keystrokeCountText = findViewById(R.id.keystrokeCountText)
        enrollmentPercentText = findViewById(R.id.enrollmentPercentText)
        enrollmentProgress = findViewById(R.id.enrollmentProgress)
        enableKeyboardButton = findViewById(R.id.enableKeyboardButton)
        deviceAdminButton = findViewById(R.id.deviceAdminButton)
        enrollButton = findViewById(R.id.enrollButton)
        resetButton = findViewById(R.id.resetButton)

        // Keyboard Customization
        settingsKeyboardHeightLabel = findViewById(R.id.settingsKeyboardHeightLabel)
        sliderKeyboardHeight = findViewById(R.id.sliderKeyboardHeight)
        btnSettingsHeightCompact = findViewById(R.id.btnSettingsHeightCompact)
        btnSettingsHeightShort = findViewById(R.id.btnSettingsHeightShort)
        btnSettingsHeightNormal = findViewById(R.id.btnSettingsHeightNormal)
        btnSettingsHeightTall = findViewById(R.id.btnSettingsHeightTall)
        btnSettingsHeightXtall = findViewById(R.id.btnSettingsHeightXtall)
        rgLongPressMode = findViewById(R.id.rgLongPressMode)
        rbModeVariants = findViewById(R.id.rbModeVariants)
        rbModeRapidFire = findViewById(R.id.rbModeRapidFire)
        settingsDelayLabel = findViewById(R.id.settingsDelayLabel)
        sliderLongPressDelay = findViewById(R.id.sliderLongPressDelay)
        switchKeyHints = findViewById(R.id.switchKeyHints)
        switchNumberRow = findViewById(R.id.switchNumberRow)
        switchTouchSensitivity = findViewById(R.id.switchTouchSensitivity)
        switchVibration = findViewById(R.id.switchVibration)
        layoutVibrationStrength = findViewById(R.id.layoutVibrationStrength)
        settingsVibrationLabel = findViewById(R.id.settingsVibrationLabel)
        sliderVibrationDuration = findViewById(R.id.sliderVibrationDuration)
        switchSound = findViewById(R.id.switchSound)
        tvPrivacyConsentStatus = findViewById(R.id.tvPrivacyConsentStatus)
        btnViewPrivacyAgreement = findViewById(R.id.btnViewPrivacyAgreement)

        themeModeToggleGroup = findViewById(R.id.themeModeToggleGroup)
        btnThemeAuto = findViewById(R.id.btnThemeAuto)
        btnThemeLight = findViewById(R.id.btnThemeLight)
        btnThemeDark = findViewById(R.id.btnThemeDark)
        switchAmoledBlack = findViewById(R.id.switchAmoledBlack)
        paletteChipGroup = findViewById(R.id.paletteChipGroup)
        effectChipGroup = findViewById(R.id.effectChipGroup)
        switchPromptKeyboardSwitch = findViewById(R.id.switchPromptKeyboardSwitch)
        btnSwitchKeyboardManual = findViewById(R.id.btnSwitchKeyboardManual)

        // Logs Tab
        logCountText = findViewById(R.id.logCountText)
        logSearchInput = findViewById(R.id.logSearchInput)
        logFilterChipGroup = findViewById(R.id.logFilterChipGroup)
        chipFilterAll = findViewById(R.id.chipFilterAll)
        chipFilterAllow = findViewById(R.id.chipFilterAllow)
        chipFilterWarn = findViewById(R.id.chipFilterWarn)
        chipFilterStepUp = findViewById(R.id.chipFilterStepUp)
        chipFilterBlock = findViewById(R.id.chipFilterBlock)
        eventLogRecyclerView = findViewById(R.id.eventLogRecyclerView)
        eventLogEmptyView = findViewById(R.id.eventLogEmptyView)
        eventLogEmptyText = findViewById(R.id.eventLogEmptyText)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("saved_tab_id", bottomNavigation.selectedItemId)
    }

    private fun setupNavigation(savedInstanceState: Bundle?) {
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> {
                    showTab(dashboardView)
                    updateRecentActivityTimeline()
                    true
                }
                R.id.nav_enrollment -> {
                    showTab(enrollmentView)
                    syncEnrollmentStepWithState()
                    true
                }
                R.id.nav_settings -> {
                    showTab(settingsView)
                    refreshProfileDisplay()
                    checkKeyboardState()
                    checkDeviceAdminState()
                    true
                }
                R.id.nav_event_log -> {
                    showTab(eventLogView)
                    loadEventLogs()
                    true
                }
                else -> false
            }
        }
        val targetTabId = savedInstanceState?.getInt("saved_tab_id", R.id.nav_dashboard) ?: R.id.nav_dashboard
        bottomNavigation.selectedItemId = targetTabId
    }

    private fun showTab(activeView: View) {
        dashboardView.visibility = if (activeView == dashboardView) View.VISIBLE else View.GONE
        enrollmentView.visibility = if (activeView == enrollmentView) View.VISIBLE else View.GONE
        settingsView.visibility = if (activeView == settingsView) View.VISIBLE else View.GONE
        eventLogView.visibility = if (activeView == eventLogView) View.VISIBLE else View.GONE
        if (::headerEffectView.isInitialized) {
            if (activeView == dashboardView) {
                headerEffectView.resumeAnimation()
            } else {
                headerEffectView.pauseAnimation()
            }
        }
    }

    private fun setupHomeTab() {
        val openEnrollment = {
            bottomNavigation.selectedItemId = R.id.nav_enrollment
        }
        cardNewUserGuide.setOnClickListener { openEnrollment() }
        btnGuideStartEnrollment.setOnClickListener { openEnrollment() }

        val showKeyboardForSandbox = {
            testInput.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(testInput, InputMethodManager.SHOW_IMPLICIT)
        }

        testInput.setOnClickListener { showKeyboardForSandbox() }
        findViewById<View>(R.id.sandboxContainerCard)?.setOnClickListener { showKeyboardForSandbox() }

        clearTextButton.setOnClickListener {
            testInput.text.clear()
        }

        btnVerifierPrimaryAction.setOnClickListener {
            val profile = profileManager.getProfile(DEFAULT_USER_ID)
            if (profile == null || !profile.isReady) {
                val msg =
                    if (profile == null) {
                        "No enrolled profile. Complete enrollment first."
                    } else {
                        "Profile not ready. Complete enrollment first."
                    }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                bottomNavigation.selectedItemId = R.id.nav_enrollment
                return@setOnClickListener
            }

            val snapshot = verifierPreferences.getSnapshot()
            if (shouldOpenPauseSheetOnPrimaryClick(snapshot)) {
                showPauseVerifierBottomSheet()
            } else {
                activateVerifier()
                showKeyboardForSandbox()
            }
        }

        btnChangePauseDuration.setOnClickListener {
            val profile = profileManager.getProfile(DEFAULT_USER_ID)
            if (profile != null && profile.isReady) {
                showPauseVerifierBottomSheet()
            }
        }

        btnGridPolicy.setOnClickListener {
            bottomNavigation.selectedItemId = R.id.nav_settings
        }

        btnViewMoreLogs.setOnClickListener {
            bottomNavigation.selectedItemId = R.id.nav_event_log
        }
    }

    private fun setupSettingsTab() {
        enableKeyboardButton.setOnClickListener {
            handleKeyboardSetupClick()
        }

        deviceAdminButton.setOnClickListener {
            handleAdminSetupClick()
        }

        enrollButton.setOnClickListener {
            bottomNavigation.selectedItemId = R.id.nav_enrollment
        }

        resetButton.setOnClickListener {
            profileManager.deleteUser(DEFAULT_USER_ID)
            verifierPreferences.turnOff()
            val intent =
                Intent(KeystrokeIMEService.ACTION_SET_MODE).apply {
                    putExtra("mode", "IDLE")
                }
            LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
            LocalBroadcastManager.getInstance(this)
                .sendBroadcast(Intent(VerifierPreferences.ACTION_VERIFIER_STATE_CHANGED))

            resetScoreDisplay()
            refreshProfileDisplay()
            setEnrollmentStep(1)
            resetMonkeytypeWords()
            Toast.makeText(this, "Biometric profile deleted & reset", Toast.LENGTH_SHORT).show()
        }

        // Theme Mode Toggle Group
        when (themePreferences.themeMode) {
            ThemeMode.SYSTEM -> themeModeToggleGroup.check(R.id.btnThemeAuto)
            ThemeMode.LIGHT -> themeModeToggleGroup.check(R.id.btnThemeLight)
            ThemeMode.DARK -> themeModeToggleGroup.check(R.id.btnThemeDark)
        }
        themeModeToggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                val newMode =
                    when (checkedId) {
                        R.id.btnThemeLight -> ThemeMode.LIGHT
                        R.id.btnThemeDark -> ThemeMode.DARK
                        else -> ThemeMode.SYSTEM
                    }
                if (themePreferences.themeMode != newMode) {
                    themePreferences.themeMode = newMode
                    themePreferences.applyNightMode()
                }
            }
        }

        // AMOLED True Black Switch
        switchAmoledBlack.isChecked = themePreferences.isAmoledBlackEnabled
        switchAmoledBlack.setOnCheckedChangeListener { _, isChecked ->
            if (themePreferences.isAmoledBlackEnabled != isChecked) {
                themePreferences.isAmoledBlackEnabled = isChecked
                recreate()
            }
        }

        // Palette ChipGroup
        when (themePreferences.palette) {
            ColorPalette.MONET -> paletteChipGroup.check(R.id.chipPaletteMonet)
            ColorPalette.CYAN -> paletteChipGroup.check(R.id.chipPaletteCyan)
            ColorPalette.BLUE -> paletteChipGroup.check(R.id.chipPaletteBlue)
            ColorPalette.EMERALD -> paletteChipGroup.check(R.id.chipPaletteEmerald)
            ColorPalette.AMBER -> paletteChipGroup.check(R.id.chipPaletteAmber)
            ColorPalette.VIOLET -> paletteChipGroup.check(R.id.chipPaletteViolet)
            ColorPalette.CRIMSON -> paletteChipGroup.check(R.id.chipPaletteCrimson)
        }
        paletteChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val selectedPalette =
                when (checkedId) {
                    R.id.chipPaletteCyan -> ColorPalette.CYAN
                    R.id.chipPaletteBlue -> ColorPalette.BLUE
                    R.id.chipPaletteEmerald -> ColorPalette.EMERALD
                    R.id.chipPaletteAmber -> ColorPalette.AMBER
                    R.id.chipPaletteViolet -> ColorPalette.VIOLET
                    R.id.chipPaletteCrimson -> ColorPalette.CRIMSON
                    else -> ColorPalette.MONET
                }
            if (themePreferences.palette != selectedPalette) {
                themePreferences.palette = selectedPalette
                recreate()
            }
        }

        // Header Surface Effect ChipGroup
        when (themePreferences.headerEffect) {
            HeaderEffect.NOTHING -> effectChipGroup.check(R.id.chipEffectNothing)
            HeaderEffect.SNOW -> effectChipGroup.check(R.id.chipEffectSnow)
            HeaderEffect.MAZE -> effectChipGroup.check(R.id.chipEffectMaze)
            HeaderEffect.CIRCUIT -> effectChipGroup.check(R.id.chipEffectCircuit)
            HeaderEffect.CODE_RAIN -> effectChipGroup.check(R.id.chipEffectCodeRain)
        }
        effectChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val selectedEffect =
                when (checkedId) {
                    R.id.chipEffectSnow -> HeaderEffect.SNOW
                    R.id.chipEffectMaze -> HeaderEffect.MAZE
                    R.id.chipEffectCircuit -> HeaderEffect.CIRCUIT
                    R.id.chipEffectCodeRain -> HeaderEffect.CODE_RAIN
                    else -> HeaderEffect.NOTHING
                }
            if (themePreferences.headerEffect != selectedEffect) {
                themePreferences.headerEffect = selectedEffect
                headerEffectView.setEffect(selectedEffect)
            }
        }

        // Keyboard Prompt Switch & Manual Switch Button
        switchPromptKeyboardSwitch.isChecked = themePreferences.promptKeyboardSwitchOnDisable
        switchPromptKeyboardSwitch.setOnCheckedChangeListener { _, isChecked ->
            themePreferences.promptKeyboardSwitchOnDisable = isChecked
        }

        btnSwitchKeyboardManual.setOnClickListener {
            showKeyboardPicker()
        }

        setupKeyboardCustomizationControls()
    }

    private fun setupKeyboardCustomizationControls() {
        val notifyChange = {
            LocalBroadcastManager.getInstance(this).sendBroadcast(
                Intent(KeyboardPreferences.ACTION_SETTINGS_CHANGED),
            )
        }

        fun updateHeightUI(dp: Int) {
            settingsKeyboardHeightLabel.text = "$dp dp"
            sliderKeyboardHeight.value = snapToSlider(sliderKeyboardHeight, dp.toFloat())
        }

        sliderKeyboardHeight.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                val dp = value.toInt()
                keyboardPreferences.heightDp = dp
                settingsKeyboardHeightLabel.text = "$dp dp"
                notifyChange()
            }
        }

        btnSettingsHeightCompact.setOnClickListener {
            keyboardPreferences.heightDp = 240
            updateHeightUI(240)
            notifyChange()
        }
        btnSettingsHeightShort.setOnClickListener {
            keyboardPreferences.heightDp = 280
            updateHeightUI(280)
            notifyChange()
        }
        btnSettingsHeightNormal.setOnClickListener {
            keyboardPreferences.heightDp = 320
            updateHeightUI(320)
            notifyChange()
        }
        btnSettingsHeightTall.setOnClickListener {
            keyboardPreferences.heightDp = 360
            updateHeightUI(360)
            notifyChange()
        }
        btnSettingsHeightXtall.setOnClickListener {
            keyboardPreferences.heightDp = 400
            updateHeightUI(400)
            notifyChange()
        }

        rgLongPressMode.setOnCheckedChangeListener { _, checkedId ->
            val mode =
                if (checkedId == R.id.rbModeRapidFire) {
                    KeyboardPreferences.MODE_RAPID_FIRE
                } else {
                    KeyboardPreferences.MODE_VARIANTS
                }
            keyboardPreferences.longPressMode = mode
            notifyChange()
        }

        sliderLongPressDelay.addOnChangeListener { _, value, fromUser ->
            val delayMs = value.toLong()
            settingsDelayLabel.text = "$delayMs ms"
            if (fromUser) {
                keyboardPreferences.longPressDelayMs = delayMs
                notifyChange()
            }
        }

        switchKeyHints.setOnCheckedChangeListener { _, isChecked ->
            keyboardPreferences.showKeyHints = isChecked
            notifyChange()
        }

        switchNumberRow.setOnCheckedChangeListener { _, isChecked ->
            keyboardPreferences.showNumberRow = isChecked
            notifyChange()
        }

        switchTouchSensitivity.setOnCheckedChangeListener { _, isChecked ->
            keyboardPreferences.isHighTouchSensitivityEnabled = isChecked
            notifyChange()
        }

        btnViewPrivacyAgreement.setOnClickListener {
            showPrivacyAgreementDialog(isMandatory = false)
        }

        switchVibration.setOnCheckedChangeListener { _, isChecked ->
            keyboardPreferences.isVibrationEnabled = isChecked
            layoutVibrationStrength.visibility = if (isChecked) View.VISIBLE else View.GONE
            notifyChange()
        }

        sliderVibrationDuration.addOnChangeListener { _, value, fromUser ->
            val duration = value.toLong()
            settingsVibrationLabel.text = "$duration ms"
            if (fromUser) {
                keyboardPreferences.vibrationDurationMs = duration
                notifyChange()
                try {
                    val vib =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                            vm?.defaultVibrator ?: (getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
                        } else {
                            @Suppress("DEPRECATION")
                            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                        }
                    if (vib != null && vib.hasVibrator()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vib.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                        } else {
                            @Suppress("DEPRECATION")
                            vib.vibrate(duration)
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }

        switchSound.setOnCheckedChangeListener { _, isChecked ->
            keyboardPreferences.isSoundEnabled = isChecked
            notifyChange()
        }

        syncKeyboardSettingsUI()
    }

    private fun snapToSlider(
        slider: Slider,
        rawVal: Float,
    ): Float {
        val from = slider.valueFrom
        val to = slider.valueTo
        val step = slider.stepSize
        val clamped = rawVal.coerceIn(from, to)
        if (step <= 0f) return clamped
        val numSteps = Math.round((clamped - from) / step)
        return (from + numSteps * step).coerceIn(from, to)
    }

    private fun syncKeyboardSettingsUI() {
        if (!::settingsKeyboardHeightLabel.isInitialized) return
        val height = keyboardPreferences.heightDp
        settingsKeyboardHeightLabel.text = "$height dp"
        sliderKeyboardHeight.value = snapToSlider(sliderKeyboardHeight, height.toFloat())

        if (keyboardPreferences.longPressMode == KeyboardPreferences.MODE_RAPID_FIRE) {
            rbModeRapidFire.isChecked = true
        } else {
            rbModeVariants.isChecked = true
        }

        val delay = keyboardPreferences.longPressDelayMs
        settingsDelayLabel.text = "$delay ms"
        sliderLongPressDelay.value = snapToSlider(sliderLongPressDelay, delay.toFloat())

        switchKeyHints.isChecked = keyboardPreferences.showKeyHints
        switchNumberRow.isChecked = keyboardPreferences.showNumberRow
        switchTouchSensitivity.isChecked = keyboardPreferences.isHighTouchSensitivityEnabled
        switchVibration.isChecked = keyboardPreferences.isVibrationEnabled
        layoutVibrationStrength.visibility = if (keyboardPreferences.isVibrationEnabled) View.VISIBLE else View.GONE
        val vibDuration = keyboardPreferences.vibrationDurationMs
        settingsVibrationLabel.text = "$vibDuration ms"
        sliderVibrationDuration.value = snapToSlider(sliderVibrationDuration, vibDuration.toFloat())
        switchSound.isChecked = keyboardPreferences.isSoundEnabled
    }

    private fun updatePrivacyConsentStatusUI() {
        if (!::tvPrivacyConsentStatus.isInitialized) return
        if (privacyConsentPreferences.hasAcceptedConsent()) {
            val ts = privacyConsentPreferences.getAcceptedTimestamp()
            val formattedDate =
                if (ts > 0L) {
                    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ts))
                } else {
                    "Accepted"
                }
            tvPrivacyConsentStatus.text = "Accepted ($formattedDate) • Timing-only on-device processing"
        } else {
            tvPrivacyConsentStatus.text = "Pending acceptance • Required for biometric verification"
        }
    }

    private fun showPrivacyAgreementDialog(isMandatory: Boolean) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_privacy_agreement, null)
        val cbAgree = dialogView.findViewById<com.google.android.material.checkbox.MaterialCheckBox>(R.id.cbPrivacyAgree)
        val btnDecline = dialogView.findViewById<MaterialButton>(R.id.btnPrivacyDecline)
        val btnAccept = dialogView.findViewById<MaterialButton>(R.id.btnPrivacyAccept)

        val dialog =
            MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setCancelable(!isMandatory)
                .create()

        if (!isMandatory && privacyConsentPreferences.hasAcceptedConsent()) {
            cbAgree.isChecked = true
            cbAgree.isEnabled = false
            btnAccept.isEnabled = true
            btnAccept.text = "Close"
            btnDecline.visibility = View.GONE
            btnAccept.setOnClickListener { dialog.dismiss() }
        } else {
            btnAccept.isEnabled = cbAgree.isChecked
            cbAgree.setOnCheckedChangeListener { _, isChecked ->
                btnAccept.isEnabled = isChecked
            }
            btnAccept.setOnClickListener {
                privacyConsentPreferences.acceptConsent()
                updatePrivacyConsentStatusUI()
                dialog.dismiss()
                Toast.makeText(this, "Data Privacy Agreement accepted.", Toast.LENGTH_SHORT).show()
            }
            btnDecline.setOnClickListener {
                if (isMandatory) {
                    Toast.makeText(
                        this,
                        "You must accept the Data Privacy Agreement to use AuthentiKey.",
                        Toast.LENGTH_LONG,
                    ).show()
                    dialog.dismiss()
                    finishAffinity()
                } else {
                    dialog.dismiss()
                }
            }
        }

        dialog.show()
    }

    private fun setupOnboardingFlow() {
        btnStep1Next.setOnClickListener {
            setEnrollmentStep(2)
        }

        btnStep2Back.setOnClickListener {
            setEnrollmentStep(1)
        }
        btnStep2Next.setOnClickListener {
            setEnrollmentStep(3)
            startEnrollmentSession()
            val profile = profileManager.getProfile(DEFAULT_USER_ID)
            if (profile?.awaitingNextRound != true) {
                monkeytypeInput.requestFocus()
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showSoftInput(monkeytypeInput, InputMethodManager.SHOW_IMPLICIT)
            }
        }
        btnStartNextRound.setOnClickListener {
            val updated = profileManager.advanceToNextRound(DEFAULT_USER_ID)
            resetMonkeytypeWords()
            renderEnrollmentRoundState(updated)
            startEnrollmentSession()
            monkeytypeInput.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(monkeytypeInput, InputMethodManager.SHOW_IMPLICIT)
        }
        btnStep2Keyboard.setOnClickListener {
            handleKeyboardSetupClick()
        }
        btnStep2Admin.setOnClickListener {
            handleAdminSetupClick()
        }

        btnStep3Back.setOnClickListener {
            setEnrollmentStep(2)
        }

        btnLaunchMonitor.setOnClickListener {
            bottomNavigation.selectedItemId = R.id.nav_dashboard
            activateVerifier()
        }
    }

    // =========================================================================
    // MONKEYTYPE ENGINE IMPLEMENTATION
    // =========================================================================
    private fun setupMonkeytypeEngine() {
        val enrollPrefs = getSharedPreferences("enrollment_prefs", Context.MODE_PRIVATE)
        currentEnrollmentLanguage =
            EnrollmentLanguage.fromId(enrollPrefs.getString("enrollment_language", EnrollmentLanguage.ENGLISH.id))
        when (currentEnrollmentLanguage) {
            EnrollmentLanguage.ENGLISH -> enrollLanguageChipGroup.check(R.id.chipLangEnglish)
            EnrollmentLanguage.TAGALOG -> enrollLanguageChipGroup.check(R.id.chipLangTagalog)
            EnrollmentLanguage.HILIGAYNON -> enrollLanguageChipGroup.check(R.id.chipLangHiligaynon)
            EnrollmentLanguage.AKLANON -> enrollLanguageChipGroup.check(R.id.chipLangAklanon)
        }
        enrollLanguageChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val selectedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chosen =
                when (selectedId) {
                    R.id.chipLangTagalog -> EnrollmentLanguage.TAGALOG
                    R.id.chipLangHiligaynon -> EnrollmentLanguage.HILIGAYNON
                    R.id.chipLangAklanon -> EnrollmentLanguage.AKLANON
                    else -> EnrollmentLanguage.ENGLISH
                }
            if (chosen != currentEnrollmentLanguage) {
                currentEnrollmentLanguage = chosen
                enrollPrefs.edit().putString("enrollment_language", chosen.id).apply()
                resetMonkeytypeWords()
            }
        }

        resetMonkeytypeWords()

        btnMonkeytypeRestart.setOnClickListener {
            resetMonkeytypeWords()
            monkeytypeInput.requestFocus()
        }

        btnMonkeytypeClear.setOnClickListener {
            monkeytypeInput.text.clear()
        }

        monkeytypeWordsDisplay.setOnClickListener {
            monkeytypeInput.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(monkeytypeInput, InputMethodManager.SHOW_IMPLICIT)
        }

        monkeytypeInput.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int,
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int,
                ) {
                    if (targetWords.isEmpty()) return

                    val rawText = s?.toString() ?: ""

                    // If space is typed, advance to next word!
                    if (rawText.endsWith(" ")) {
                        val typedWord = rawText.trimEnd()
                        val targetWord = targetWords.getOrElse(currentWordIndex) { "" }
                        val isMatch = typedWord == targetWord

                        wordResults.add(isMatch)
                        currentWordIndex++
                        currentTypedWord = ""

                        // If approaching end of buffered words, replenish continuously so it is endless!
                        if (currentWordIndex + 15 >= targetWords.size) {
                            generateMoreWords()
                        }

                        // Reset input field without triggering recursive space
                        monkeytypeInput.removeTextChangedListener(this)
                        monkeytypeInput.setText("")
                        monkeytypeInput.addTextChangedListener(this)

                        updateMonkeytypeStats()
                        renderMonkeytypeDisplay()
                    } else {
                        currentTypedWord = rawText
                        updateMonkeytypeStats()
                        renderMonkeytypeDisplay()
                    }
                }

                override fun afterTextChanged(s: Editable?) {}
            },
        )
    }

    private fun resetMonkeytypeWords() {
        val wordBank = EnrollmentWordBanks.wordsFor(currentEnrollmentLanguage)
        targetWords.clear()
        val random = Random()
        for (i in 0 until 60) {
            val word = wordBank[random.nextInt(wordBank.size)]
            targetWords.add(word)
        }

        currentWordIndex = 0
        currentTypedWord = ""
        wordResults.clear()
        monkeytypeInput.setText("")
        monkeytypeWordCountText.text = "0 words"

        renderMonkeytypeDisplay()
    }

    private fun generateMoreWords() {
        val wordBank = EnrollmentWordBanks.wordsFor(currentEnrollmentLanguage)
        val random = Random()
        for (i in 0 until 30) {
            targetWords.add(wordBank[random.nextInt(wordBank.size)])
        }
    }

    private fun updateMonkeytypeStats() {
        monkeytypeWordCountText.text = "$currentWordIndex words"
    }

    private fun renderMonkeytypeDisplay() {
        val ssb = SpannableStringBuilder()
        val colorPrimary = ContextCompat.getColor(this, R.color.md_theme_primary)
        val colorOnSurface = ContextCompat.getColor(this, R.color.md_theme_onSurface)
        val colorDim = ContextCompat.getColor(this, R.color.md_theme_outline)
        val colorError = ContextCompat.getColor(this, R.color.md_theme_error)
        val colorCursorBg = ContextCompat.getColor(this, R.color.md_theme_primaryContainer)

        // Show a sliding window of words (e.g. 25 words visible around current index)
        val displayStartIndex = (currentWordIndex - 3).coerceAtLeast(0)
        val displayEndIndex = (displayStartIndex + 25).coerceAtMost(targetWords.size)

        for (i in displayStartIndex until displayEndIndex) {
            val word = targetWords[i]
            val wordStart = ssb.length

            if (i < currentWordIndex) {
                // Completed word
                val isCorrect = wordResults.getOrElse(i) { true }
                ssb.append(word)
                if (isCorrect) {
                    ssb.setSpan(ForegroundColorSpan(colorOnSurface), wordStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                } else {
                    ssb.setSpan(ForegroundColorSpan(colorError), wordStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    ssb.setSpan(StrikethroughSpan(), wordStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            } else if (i == currentWordIndex) {
                // Active word (character-by-character Monkeytype matching)
                val typed = currentTypedWord
                for (cIndex in word.indices) {
                    val targetChar = word[cIndex]
                    val charStart = ssb.length
                    ssb.append(targetChar)

                    if (cIndex < typed.length) {
                        if (typed[cIndex] == targetChar) {
                            ssb.setSpan(ForegroundColorSpan(colorPrimary), charStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                            ssb.setSpan(StyleSpan(Typeface.BOLD), charStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                        } else {
                            ssb.setSpan(ForegroundColorSpan(colorError), charStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                            ssb.setSpan(UnderlineSpan(), charStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    } else if (cIndex == typed.length) {
                        // Cursor caret position highlight
                        ssb.setSpan(ForegroundColorSpan(colorOnSurface), charStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                        ssb.setSpan(BackgroundColorSpan(colorCursorBg), charStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                        ssb.setSpan(StyleSpan(Typeface.BOLD), charStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    } else {
                        // Untyped remaining letters
                        ssb.setSpan(ForegroundColorSpan(colorDim), charStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }

                // If user typed extra letters past word end
                if (typed.length > word.length) {
                    val extraChars = typed.substring(word.length)
                    val extraStart = ssb.length
                    ssb.append(extraChars)
                    ssb.setSpan(ForegroundColorSpan(colorError), extraStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    ssb.setSpan(UnderlineSpan(), extraStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            } else {
                // Upcoming dimmed words
                ssb.append(word)
                ssb.setSpan(ForegroundColorSpan(colorDim), wordStart, ssb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

            ssb.append("  ")
        }

        monkeytypeWordsDisplay.text = ssb
    }

    private fun setEnrollmentStep(step: Int) {
        enrollStep1Welcome.visibility = if (step == 1) View.VISIBLE else View.GONE
        enrollStep2Setup.visibility = if (step == 2) View.VISIBLE else View.GONE
        enrollStep3Typing.visibility = if (step == 3) View.VISIBLE else View.GONE
        enrollStep4Complete.visibility = if (step == 4) View.VISIBLE else View.GONE
        updateStepperDots(step)
    }

    private fun updateStepperDots(step: Int) {
        val colorActive = ContextCompat.getColor(this, R.color.md_theme_primary)
        val colorInactive = ContextCompat.getColor(this, R.color.surface_container_high)
        val colorDone = ContextCompat.getColor(this, R.color.risk_allow)
        val textOnPrimary = ContextCompat.getColor(this, R.color.md_theme_onPrimary)
        val textOnVariant = ContextCompat.getColor(this, R.color.md_theme_onSurfaceVariant)

        if (step > 1) {
            stepDot1.setBackgroundResource(R.drawable.stepper_pill_done)
            stepDot1.setTextColor(textOnPrimary)
            stepDot1.text = "✓"
        } else {
            stepDot1.setBackgroundResource(R.drawable.stepper_pill_active)
            stepDot1.setTextColor(textOnPrimary)
            stepDot1.text = "1"
        }
        stepLine1.setBackgroundColor(if (step > 1) colorDone else colorInactive)

        if (step > 2) {
            stepDot2.setBackgroundResource(R.drawable.stepper_pill_done)
            stepDot2.setTextColor(textOnPrimary)
            stepDot2.text = "✓"
        } else if (step == 2) {
            stepDot2.setBackgroundResource(R.drawable.stepper_pill_active)
            stepDot2.setTextColor(textOnPrimary)
            stepDot2.text = "2"
        } else {
            stepDot2.setBackgroundResource(R.drawable.stepper_pill_inactive)
            stepDot2.setTextColor(textOnVariant)
            stepDot2.text = "2"
        }
        stepLine2.setBackgroundColor(if (step > 2) colorDone else colorInactive)

        if (step > 3) {
            stepDot3.setBackgroundResource(R.drawable.stepper_pill_done)
            stepDot3.setTextColor(textOnPrimary)
            stepDot3.text = "✓"
        } else if (step == 3) {
            stepDot3.setBackgroundResource(R.drawable.stepper_pill_active)
            stepDot3.setTextColor(textOnPrimary)
            stepDot3.text = "3"
        } else {
            stepDot3.setBackgroundResource(R.drawable.stepper_pill_inactive)
            stepDot3.setTextColor(textOnVariant)
            stepDot3.text = "3"
        }
        stepLine3.setBackgroundColor(if (step > 3) colorDone else colorInactive)

        if (step == 4) {
            stepDot4.setBackgroundResource(R.drawable.stepper_pill_done)
            stepDot4.setTextColor(textOnPrimary)
            stepDot4.text = "★"
        } else {
            stepDot4.setBackgroundResource(R.drawable.stepper_pill_inactive)
            stepDot4.setTextColor(textOnVariant)
            stepDot4.text = "4"
        }
    }

    private fun syncEnrollmentStepWithState() {
        val profile = profileManager.getProfile(DEFAULT_USER_ID)
        if (profile != null && profile.isReady) {
            setEnrollmentStep(4)
        } else if (profile != null && (profile.keystrokeCount > 0 || profile.currentRound > 1 || profile.awaitingNextRound)) {
            setEnrollmentStep(3)
            updateEnrollmentDisplay(
                keystrokeCount = profile.keystrokeCount,
                progress = profile.progressPct,
                status = profile.status,
                currentRound = profile.currentRound,
                roundKeystrokes = profile.roundKeystrokes,
                awaitingNextRound = profile.awaitingNextRound,
            )
        } else {
            setEnrollmentStep(1)
            renderEnrollmentRoundState(null)
        }
        checkKeyboardState()
        checkDeviceAdminState()
    }

    private fun startEnrollmentSession() {
        val profile = profileManager.getOrCreateProfile(DEFAULT_USER_ID)
        renderEnrollmentRoundState(profile)
        if (profile.awaitingNextRound) {
            val pauseIntent =
                Intent(KeystrokeIMEService.ACTION_SET_MODE).apply {
                    putExtra("mode", "IDLE")
                    putExtra("user_id", DEFAULT_USER_ID)
                }
            LocalBroadcastManager.getInstance(this).sendBroadcast(pauseIntent)
            return
        }
        val intent =
            Intent(KeystrokeIMEService.ACTION_SET_MODE).apply {
                putExtra("mode", "ENROLL")
                putExtra("user_id", DEFAULT_USER_ID)
            }
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
        val cue = roundCueFor(profile.currentRound)
        enrollRhythmStatus.text = "Round ${cue.round} of $ENROLLMENT_ROUNDS"
        monkeytypeInput.requestFocus()
    }

    private fun renderEnrollmentRoundState(
        profile: UserProfile?,
        roundOverride: Int? = null,
        roundKeystrokesOverride: Int? = null,
        awaitingOverride: Boolean? = null,
    ) {
        if (!::enrollRoundBadge.isInitialized) return
        val round = (roundOverride ?: profile?.currentRound ?: 1).coerceIn(1, ENROLLMENT_ROUNDS)
        val roundKs = (roundKeystrokesOverride ?: profile?.roundKeystrokes ?: 0).coerceAtLeast(0)
        val awaiting = awaitingOverride ?: profile?.awaitingNextRound ?: false
        val cue = roundCueFor(round)

        enrollRoundBadge.text = "ROUND $round OF $ENROLLMENT_ROUNDS"
        enrollRoundInstruction.text = cue.instruction
        enrollKeystrokeCounter.text =
            "Round $round: ${roundKs.coerceAtMost(KEYSTROKES_PER_ROUND)} / $KEYSTROKES_PER_ROUND"

        if (awaiting && round < ENROLLMENT_ROUNDS) {
            val nextCue = roundCueFor(round + 1)
            enrollTransitionTitle.text = "Round $round of $ENROLLMENT_ROUNDS Complete"
            enrollTransitionNextPace.text = "Next up: Round ${nextCue.round}"
            enrollTransitionNextInstruction.text = nextCue.instruction
            btnStartNextRound.text = "Start Round ${nextCue.round}"
            monkeytypeArenaCard.visibility = View.GONE
            enrollRoundTransitionCard.visibility = View.VISIBLE
            enrollRhythmStatus.text = "Round $round saved • Ready for Round ${nextCue.round}"
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(monkeytypeInput.windowToken, 0)
        } else {
            monkeytypeArenaCard.visibility = View.VISIBLE
            enrollRoundTransitionCard.visibility = View.GONE
        }
    }

    private fun checkDeviceAdminState() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, ThesisDeviceAdminReceiver::class.java)
        val isActive = dpm.isAdminActive(adminComponent)

        if (isActive) {
            deviceAdminButton.text = getString(R.string.btn_admin_active)
            deviceAdminButton.isEnabled = false
            btnStep2Admin.text = getString(R.string.btn_admin_active)
            btnStep2Admin.isEnabled = false

            settingsAdminStatusLabel.text = "Active & Enforced"
            settingsAdminStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.risk_allow))
            step2AdminStatusLabel.text = "Active & Enforced"
            step2AdminStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.risk_allow))

            gridPolicyStatusText.text = "Enforced"
        } else {
            deviceAdminButton.text = getString(R.string.btn_activate_admin)
            deviceAdminButton.isEnabled = true
            btnStep2Admin.text = getString(R.string.btn_activate_admin)
            btnStep2Admin.isEnabled = true

            settingsAdminStatusLabel.text = "Optional / Recommended"
            settingsAdminStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.md_theme_onSurfaceVariant))
            step2AdminStatusLabel.text = "Optional / Recommended"
            step2AdminStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.md_theme_onSurfaceVariant))

            gridPolicyStatusText.text = "Standby"
        }
    }

    private fun handleAdminSetupClick() {
        val adminComponent = ComponentName(this, ThesisDeviceAdminReceiver::class.java)
        val intent =
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Required to automatically lock the device upon continuous anomaly detection.",
                )
            }
        startActivity(intent)
    }

    private fun checkKeyboardState() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabledMethods = imm.enabledInputMethodList
        var isEnabled = false
        val ourPackage = packageName
        for (method in enabledMethods) {
            if (method.packageName == ourPackage) {
                isEnabled = true
                break
            }
        }

        val currentInputMethodId =
            Settings.Secure.getString(
                contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD,
            )
        val isSelected = currentInputMethodId != null && currentInputMethodId.startsWith(ourPackage)

        if (!isEnabled) {
            enableKeyboardButton.text = getString(R.string.btn_enable_keyboard)
            enableKeyboardButton.isEnabled = true
            btnStep2Keyboard.text = getString(R.string.btn_enable_keyboard)
            btnStep2Keyboard.isEnabled = true

            settingsKeyboardStatusLabel.text = "Not Enabled in System"
            settingsKeyboardStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.md_theme_error))
            step2KeyboardStatusLabel.text = "Not Enabled in System"
            step2KeyboardStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.md_theme_error))
        } else if (!isSelected) {
            enableKeyboardButton.text = getString(R.string.btn_select_keyboard)
            enableKeyboardButton.isEnabled = true
            btnStep2Keyboard.text = getString(R.string.btn_select_keyboard)
            btnStep2Keyboard.isEnabled = true

            settingsKeyboardStatusLabel.text = "Enabled, but Not Active Keyboard"
            settingsKeyboardStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.risk_warn))
            step2KeyboardStatusLabel.text = "Enabled, but Not Active Keyboard"
            step2KeyboardStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.risk_warn))
        } else {
            enableKeyboardButton.text = getString(R.string.btn_keyboard_active)
            enableKeyboardButton.isEnabled = true
            btnStep2Keyboard.text = getString(R.string.btn_keyboard_active)
            btnStep2Keyboard.isEnabled = true

            settingsKeyboardStatusLabel.text = "Active & Ready"
            settingsKeyboardStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.risk_allow))
            step2KeyboardStatusLabel.text = "Active & Ready"
            step2KeyboardStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.risk_allow))
        }
    }

    private fun handleKeyboardSetupClick() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabledMethods = imm.enabledInputMethodList
        var isEnabled = false
        val ourPackage = packageName
        for (method in enabledMethods) {
            if (method.packageName == ourPackage) {
                isEnabled = true
                break
            }
        }

        if (!isEnabled) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        } else {
            imm.showInputMethodPicker()
        }
    }

    private fun setupLogsTab() {
        eventLogAdapter = EventLogAdapter(emptyList())
        eventLogRecyclerView.layoutManager = LinearLayoutManager(this)
        eventLogRecyclerView.adapter = eventLogAdapter

        logFilterChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: R.id.chipFilterAll
            val filter =
                when (checkedId) {
                    R.id.chipFilterAllow -> "ALLOW"
                    R.id.chipFilterWarn -> "WARN"
                    R.id.chipFilterStepUp -> "STEP_UP_AUTH"
                    R.id.chipFilterBlock -> "BLOCK_SESSION"
                    else -> "ALL"
                }
            if (currentFilter != filter) {
                currentFilter = filter
                applyLogFilters()
            }
        }

        logSearchInput.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int,
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int,
                ) {
                    currentSearchQuery = s?.toString()?.trim() ?: ""
                    applyLogFilters()
                }

                override fun afterTextChanged(s: Editable?) {}
            },
        )
    }

    private fun setLogFilter(filter: String) {
        currentFilter = filter
        val targetId =
            when (filter) {
                "ALLOW" -> R.id.chipFilterAllow
                "WARN" -> R.id.chipFilterWarn
                "STEP_UP_AUTH" -> R.id.chipFilterStepUp
                "BLOCK_SESSION" -> R.id.chipFilterBlock
                else -> R.id.chipFilterAll
            }
        logFilterChipGroup.check(targetId)
        applyLogFilters()
    }

    private fun loadEventLogs() {
        allLogs = securityLogger.readAll(DEFAULT_USER_ID).reversed()
        applyLogFilters()
    }

    private fun applyLogFilters() {
        var filtered = allLogs
        if (currentFilter != "ALL") {
            filtered = filtered.filter { Action.normalize(it.action) == currentFilter }
        }
        if (currentSearchQuery.isNotEmpty()) {
            filtered =
                filtered.filter {
                    val norm = Action.normalize(it.action)
                    (it.action?.contains(currentSearchQuery, ignoreCase = true) == true) ||
                        (norm.contains(currentSearchQuery, ignoreCase = true)) ||
                        (it.eventType.contains(currentSearchQuery, ignoreCase = true)) ||
                        (it.payload.contains(currentSearchQuery, ignoreCase = true))
                }
        }
        eventLogAdapter.updateLogs(filtered)
        logCountText.text = "${filtered.size} of ${allLogs.size} events"

        if (filtered.isEmpty()) {
            eventLogRecyclerView.visibility = View.GONE
            eventLogEmptyView.visibility = View.VISIBLE
            eventLogEmptyText.text =
                if (allLogs.isEmpty()) {
                    "No security events recorded yet"
                } else if (currentSearchQuery.isNotEmpty()) {
                    "No events matching \"$currentSearchQuery\""
                } else {
                    val label =
                        when (currentFilter) {
                            "STEP_UP_AUTH" -> "STEP-UP"
                            "BLOCK_SESSION" -> "BLOCK"
                            else -> currentFilter
                        }
                    "No $label events found"
                }
        } else {
            eventLogRecyclerView.visibility = View.VISIBLE
            eventLogEmptyView.visibility = View.GONE
        }
    }

    private fun refreshProfileDisplay() {
        val profile = profileManager.getProfile(DEFAULT_USER_ID)
        if (profile != null) {
            profileStatusText.text = profile.status
            keystrokeCountText.text = "${profile.keystrokeCount}"
            val progress = profile.progressPct.toInt().coerceIn(0, 100)
            enrollmentProgress.progress = progress
            enrollmentPercentText.text = "$progress%"

            enrollTelemetryProgressBar.progress = progress
            enrollTelemetryPercent.text = "$progress%"
            renderEnrollmentRoundState(profile)
            enrollVectorCounter.text = "Vectors: ${profile.vectors.size} / $MIN_ENROLLMENT_VECTORS"

            when (profile.status) {
                "PENDING" -> {
                    enrollButton.text = getString(R.string.btn_start_enrollment)
                    enrollButton.isEnabled = true
                }
                "READY", "ACTIVE" -> {
                    enrollButton.text = "Profile Calibrated"
                    enrollButton.isEnabled = true
                }
            }
        } else {
            profileStatusText.text = getString(R.string.status_not_enrolled)
            keystrokeCountText.text = "0"
            enrollmentProgress.progress = 0
            enrollmentPercentText.text = "0%"
            enrollTelemetryProgressBar.progress = 0
            enrollTelemetryPercent.text = "0%"
            renderEnrollmentRoundState(null)
            enrollVectorCounter.text = "Vectors: 0 / $MIN_ENROLLMENT_VECTORS"
        }
        renderVerifierCard()
        updateGuideCard(profile)
        syncKeyboardSettingsUI()
    }

    private fun updateGuideCard(profile: UserProfile?) {
        if (!::cardNewUserGuide.isInitialized) return

        if (profile == null) {
            guideTagText.text = "GETTING STARTED"
            guideTagText.setTextColor(ContextCompat.getColor(this, R.color.md_theme_primary))
            guideTagText.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.md_theme_primaryContainer))
            guideTitleText.text = "Are you new here?"
            guideDescriptionText.text =
                "Follow our 3-step setup to enable the keyboard, calibrate your unique typing rhythm, " +
                "and activate continuous verification."
            guideStepsContainer.visibility = View.VISIBLE
            btnGuideStartEnrollment.text = "Start Setup & Enrollment →"
            guideStatusIcon.setImageResource(R.drawable.ic_arrow_forward)
            guideStatusIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.md_theme_primary))
        } else if (!profile.isReady) {
            val progress = profile.progressPct.toInt().coerceIn(0, 100)
            guideTagText.text = "SETUP IN PROGRESS ($progress%)"
            guideTagText.setTextColor(ContextCompat.getColor(this, R.color.risk_warn))
            guideTagText.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.risk_warn_bg))
            guideTitleText.text = "Continue your setup"
            guideDescriptionText.text =
                if (profile.awaitingNextRound) {
                    "Round ${profile.currentRound} of $ENROLLMENT_ROUNDS complete " +
                        "(${profile.keystrokeCount} keystrokes). Continue to the next round to calibrate your profile."
                } else {
                    "Round ${profile.currentRound} of $ENROLLMENT_ROUNDS • " +
                        "${profile.keystrokeCount} of $TOTAL_ENROLLMENT_KEYSTROKES keystrokes recorded."
                }
            guideStepsContainer.visibility = View.GONE
            btnGuideStartEnrollment.text = "Resume Enrollment ($progress%) →"
            guideStatusIcon.setImageResource(R.drawable.ic_arrow_forward)
            guideStatusIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.risk_warn))
        } else {
            guideTagText.text = "SETUP COMPLETED"
            guideTagText.setTextColor(ContextCompat.getColor(this, R.color.risk_allow))
            guideTagText.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.risk_allow_bg))
            guideTitleText.text = "Biometric Profile Calibrated"
            guideDescriptionText.text =
                "Your typing rhythm profile is calibrated and active. " +
                "Live continuous verification is ready to monitor typing rhythm anomalies."
            guideStepsContainer.visibility = View.GONE
            btnGuideStartEnrollment.text = "Review or Recalibrate Profile →"
            guideStatusIcon.setImageResource(R.drawable.ic_check_circle)
            guideStatusIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.risk_allow))
        }
    }

    private fun updateRiskDisplay(
        composite: Double,
        ocsvm: Double,
        mahal: Double,
        action: String,
        keystrokeCount: Int,
    ) {
        compositeScoreText.text = String.format("%.3f", composite)
        ocsvmScoreText.text = String.format("%.3f", ocsvm)
        mahalScoreText.text = String.format("%.3f", mahal)
        val normalizedAction = Action.normalize(action)
        actionText.text =
            when (normalizedAction) {
                "STEP_UP_AUTH" -> "STEP-UP"
                "BLOCK_SESSION" -> "BLOCK"
                else -> normalizedAction
            }

        val (textColor, bgColor) =
            when (normalizedAction) {
                "ALLOW" -> Pair(R.color.risk_allow, R.color.risk_allow_bg)
                "WARN" -> Pair(R.color.risk_warn, R.color.risk_warn_bg)
                "STEP_UP_AUTH" -> Pair(R.color.risk_step_up, R.color.risk_step_up_bg)
                "BLOCK_SESSION" -> Pair(R.color.risk_block, R.color.risk_block_bg)
                else -> Pair(R.color.text_secondary, R.color.surface_container_high)
            }
        actionText.setTextColor(ContextCompat.getColor(this, textColor))
        val bgDrawable = actionText.background
        if (bgDrawable is GradientDrawable) {
            bgDrawable.setColor(ContextCompat.getColor(this, bgColor))
        }

        keystrokeCountText.text = "$keystrokeCount"
        updateRecentActivityTimeline()
    }

    private fun updateEnrollmentDisplay(
        keystrokeCount: Int,
        progress: Double,
        status: String,
        currentRound: Int = 1,
        roundKeystrokes: Int = keystrokeCount,
        awaitingNextRound: Boolean = false,
    ) {
        keystrokeCountText.text = "$keystrokeCount"
        val progressInt = progress.toInt().coerceIn(0, 100)
        enrollmentProgress.progress = progressInt
        enrollmentPercentText.text = "$progressInt%"
        profileStatusText.text = status

        enrollTelemetryProgressBar.progress = progressInt
        enrollTelemetryPercent.text = "$progressInt%"
        val profile = profileManager.getProfile(DEFAULT_USER_ID)
        val vectorCount = profile?.vectors?.size ?: 0
        enrollVectorCounter.text = "Vectors: $vectorCount / $MIN_ENROLLMENT_VECTORS"

        renderEnrollmentRoundState(
            profile = profile,
            roundOverride = currentRound,
            roundKeystrokesOverride = roundKeystrokes,
            awaitingOverride = awaitingNextRound,
        )
        if (!awaitingNextRound) {
            val cue = roundCueFor(currentRound)
            enrollRhythmStatus.text = "Round ${cue.round} of $ENROLLMENT_ROUNDS ($keystrokeCount total keystrokes)"
        }

        if (status == "READY" || status == "ACTIVE") {
            setEnrollmentStep(4)
            renderVerifierCard()
            Toast.makeText(this, "🎉 Biometric Profile Calibrated!", Toast.LENGTH_LONG).show()
        }
        updateGuideCard(profile)
    }

    private fun updateRecentActivityTimeline() {
        val logs = securityLogger.readAll(DEFAULT_USER_ID).reversed()
        if (logs.isNotEmpty()) {
            val latest = logs[0]
            val normAction = Action.normalize(latest.action)
            val displayAction =
                when (normAction) {
                    "STEP_UP_AUTH" -> "STEP-UP"
                    "BLOCK_SESSION" -> "BLOCK"
                    else -> normAction
                }
            timelineEvent1Title.text = "$displayAction: ${latest.eventType}"
            timelineEvent1Details.text = "Score: ${latest.riskScore?.let { String.format("%.3f", it) } ?: "N/A"} · ${latest.timestamp.take(16)}"
        } else {
            timelineEvent1Title.text = "Zero-trust engine active"
            timelineEvent1Details.text = "Awaiting continuous typing events..."
        }

        if (logs.size > 1) {
            val second = logs[1]
            val normAction = Action.normalize(second.action)
            val displayAction =
                when (normAction) {
                    "STEP_UP_AUTH" -> "STEP-UP"
                    "BLOCK_SESSION" -> "BLOCK"
                    else -> normAction
                }
            timelineEvent2Title.text = "$displayAction: ${second.eventType}"
            timelineEvent2Details.text = "Score: ${second.riskScore?.let { String.format("%.3f", it) } ?: "N/A"} · ${second.timestamp.take(16)}"
        } else {
            timelineEvent2Title.text = "Biometric models on standby"
            timelineEvent2Details.text = "OCSVM & Mahalanobis distance ready"
        }
    }

    private fun resetScoreDisplay() {
        compositeScoreText.text = "0.000"
        ocsvmScoreText.text = "0.000"
        mahalScoreText.text = "0.000"
        actionText.text = "ALLOW"
        actionText.setTextColor(ContextCompat.getColor(this, R.color.risk_allow))
    }

    private fun activateVerifier() {
        val profile = profileManager.getProfile(DEFAULT_USER_ID)
        if (profile == null || !profile.isReady) {
            Toast.makeText(this, "Profile not ready. Complete enrollment first.", Toast.LENGTH_SHORT).show()
            bottomNavigation.selectedItemId = R.id.nav_enrollment
            return
        }
        verifierPreferences.activate()
        broadcastVerifierStateChanged()
        renderVerifierCard()
        Toast.makeText(this, "Continuous verification active", Toast.LENGTH_SHORT).show()
    }

    private fun pauseVerifier(interval: PauseInterval) {
        verifierPreferences.pauseFor(interval)
        broadcastVerifierStateChanged()
        renderVerifierCard()
        Toast.makeText(this, "Live Verifier paused for ${interval.label}", Toast.LENGTH_SHORT).show()
    }

    private fun turnOffVerifierIndefinitely() {
        val previousMode = verifierPreferences.getSnapshot().mode
        verifierPreferences.turnOff()
        broadcastVerifierStateChanged()
        renderVerifierCard()
        Toast.makeText(this, "Live Verifier turned off", Toast.LENGTH_SHORT).show()
        promptKeyboardSwitchIfNeeded(previousMode)
    }

    private fun broadcastVerifierStateChanged() {
        LocalBroadcastManager.getInstance(this)
            .sendBroadcast(Intent(VerifierPreferences.ACTION_VERIFIER_STATE_CHANGED))
    }

    private fun showPauseVerifierBottomSheet() {
        val dialog = BottomSheetDialog(this)
        val sheetView = layoutInflater.inflate(R.layout.bottom_sheet_pause_verifier, null)
        dialog.setContentView(sheetView)

        val intervalButtons =
            listOf(
                R.id.btnPause5m to PauseInterval.MIN_5,
                R.id.btnPause10m to PauseInterval.MIN_10,
                R.id.btnPause15m to PauseInterval.MIN_15,
                R.id.btnPause30m to PauseInterval.MIN_30,
                R.id.btnPause1h to PauseInterval.HOUR_1,
                R.id.btnPause2h to PauseInterval.HOUR_2,
                R.id.btnPause8h to PauseInterval.HOUR_8,
            )

        for ((viewId, interval) in intervalButtons) {
            val button = sheetView.findViewById<MaterialButton>(viewId)
            button.text = interval.label
            button.setOnClickListener {
                dialog.dismiss()
                pauseVerifier(interval)
            }
        }

        sheetView.findViewById<MaterialButton>(R.id.btnPauseIndefinite).setOnClickListener {
            dialog.dismiss()
            turnOffVerifierIndefinitely()
        }

        dialog.show()
    }

    private fun renderVerifierCard() {
        if (!::cardLiveVerifier.isInitialized) return

        val profile = profileManager.getProfile(DEFAULT_USER_ID)
        val primaryColor = MaterialColors.getColor(cardLiveVerifier, com.google.android.material.R.attr.colorPrimary)
        val onPrimaryColor = MaterialColors.getColor(cardLiveVerifier, com.google.android.material.R.attr.colorOnPrimary)
        val primaryContainer = MaterialColors.getColor(cardLiveVerifier, com.google.android.material.R.attr.colorPrimaryContainer)
        val onPrimaryContainer = MaterialColors.getColor(cardLiveVerifier, com.google.android.material.R.attr.colorOnPrimaryContainer)
        val surfaceContainer = MaterialColors.getColor(cardLiveVerifier, com.google.android.material.R.attr.colorSurfaceContainer)
        val onSurface = MaterialColors.getColor(cardLiveVerifier, com.google.android.material.R.attr.colorOnSurface)
        val onSurfaceVariant = MaterialColors.getColor(cardLiveVerifier, com.google.android.material.R.attr.colorOnSurfaceVariant)
        val outlineVariant = MaterialColors.getColor(cardLiveVerifier, com.google.android.material.R.attr.colorOutlineVariant)

        if (profile == null || !profile.isReady) {
            stopPauseCountdown()
            cardLiveVerifier.setCardBackgroundColor(surfaceContainer)
            cardLiveVerifier.strokeColor = outlineVariant
            verifierIconContainer.backgroundTintList = ColorStateList.valueOf(outlineVariant)
            verifierIcon.setImageResource(R.drawable.ic_shield_biometric)
            verifierIcon.imageTintList = ColorStateList.valueOf(onSurfaceVariant)
            verifierTitleText.setTextColor(onSurface)
            verifierStatusSubtitle.setTextColor(onSurfaceVariant)
            verifierStatusSubtitle.text = if (profile == null) "No enrolled profile" else "Calibrating"
            btnChangePauseDuration.visibility = View.GONE
            applyBadgeStyle(
                verifierStateBadge,
                if (profile == null) "SETUP" else "CALIBRATING",
                onSurfaceVariant,
                ContextCompat.getColor(this, R.color.surface_container_high),
            )
            btnVerifierPrimaryAction.text = getString(R.string.verifier_action_complete_enrollment)
            btnVerifierPrimaryAction.backgroundTintList = ColorStateList.valueOf(primaryColor)
            btnVerifierPrimaryAction.setTextColor(onPrimaryColor)
            heroTitleText.text = if (profile == null) "Status: Standby" else "Status: Calibrating"
            applyHeroActionBadge("STANDBY", R.color.text_secondary, R.color.surface_container_high)
            return
        }

        val snapshot = verifierPreferences.getSnapshot()
        if (snapshot.autoResumed) {
            broadcastVerifierStateChanged()
        }

        when (snapshot.mode) {
            VerifierMode.ACTIVE -> {
                stopPauseCountdown()
                cardLiveVerifier.setCardBackgroundColor(primaryContainer)
                cardLiveVerifier.strokeColor = primaryColor
                verifierIconContainer.backgroundTintList = ColorStateList.valueOf(primaryColor)
                verifierIcon.setImageResource(R.drawable.ic_shield_biometric)
                verifierIcon.imageTintList = ColorStateList.valueOf(onPrimaryColor)
                verifierTitleText.setTextColor(onPrimaryContainer)
                verifierStatusSubtitle.setTextColor(onPrimaryContainer)
                verifierStatusSubtitle.text = "Continuous protection running"
                btnChangePauseDuration.visibility = View.GONE
                applyBadgeStyle(
                    verifierStateBadge,
                    "ACTIVE",
                    ContextCompat.getColor(this, R.color.risk_allow),
                    ContextCompat.getColor(this, R.color.risk_allow_bg),
                )
                btnVerifierPrimaryAction.text = getString(R.string.verifier_action_pause_or_off)
                btnVerifierPrimaryAction.backgroundTintList = ColorStateList.valueOf(primaryColor)
                btnVerifierPrimaryAction.setTextColor(onPrimaryColor)
                heroTitleText.text = "Status: Active"
                if (shouldResetHeroBadgeToAllow(actionText.text.toString())) {
                    applyHeroActionBadge("ALLOW", R.color.risk_allow, R.color.risk_allow_bg)
                }
            }
            VerifierMode.PAUSED -> {
                val warnColor = ContextCompat.getColor(this, R.color.risk_warn)
                val warnBg = ContextCompat.getColor(this, R.color.risk_warn_bg)
                val warnContainer = ContextCompat.getColor(this, R.color.risk_warn_container)
                val warnButtonBg = ContextCompat.getColor(this, R.color.risk_warn_button)
                val onWarnButton = ContextCompat.getColor(this, R.color.on_risk_warn_button)
                val warnOnContainer = ContextCompat.getColor(this, R.color.risk_warn_on_container)
                cardLiveVerifier.setCardBackgroundColor(warnContainer)
                cardLiveVerifier.strokeColor = warnColor
                verifierIconContainer.backgroundTintList = ColorStateList.valueOf(warnButtonBg)
                verifierIcon.setImageResource(R.drawable.ic_pause_circle)
                verifierIcon.imageTintList = ColorStateList.valueOf(onWarnButton)
                verifierTitleText.setTextColor(onSurface)
                verifierStatusSubtitle.setTextColor(onSurfaceVariant)
                verifierStatusSubtitle.text = "Resumes in ${formatRemainingDuration(snapshot.remainingMs)}"
                btnChangePauseDuration.setTextColor(warnOnContainer)
                btnChangePauseDuration.visibility = View.VISIBLE
                applyBadgeStyle(verifierStateBadge, "PAUSED", warnOnContainer, warnBg)
                btnVerifierPrimaryAction.text = getString(R.string.verifier_action_resume_now)
                btnVerifierPrimaryAction.backgroundTintList = ColorStateList.valueOf(warnButtonBg)
                btnVerifierPrimaryAction.setTextColor(onWarnButton)
                heroTitleText.text = "Status: Paused"
                applyHeroActionBadge("PAUSED", R.color.risk_warn_on_container, R.color.risk_warn_bg)
                scheduleNextPauseTick()
            }
            VerifierMode.OFF -> {
                stopPauseCountdown()
                cardLiveVerifier.setCardBackgroundColor(surfaceContainer)
                cardLiveVerifier.strokeColor = outlineVariant
                verifierIconContainer.backgroundTintList = ColorStateList.valueOf(outlineVariant)
                verifierIcon.setImageResource(R.drawable.ic_shield_biometric)
                verifierIcon.imageTintList = ColorStateList.valueOf(onSurfaceVariant)
                verifierTitleText.setTextColor(onSurface)
                verifierStatusSubtitle.setTextColor(onSurfaceVariant)
                verifierStatusSubtitle.text = "Protection disabled"
                btnChangePauseDuration.visibility = View.GONE
                applyBadgeStyle(
                    verifierStateBadge,
                    "OFF",
                    onSurfaceVariant,
                    ContextCompat.getColor(this, R.color.surface_container_high),
                )
                btnVerifierPrimaryAction.text = getString(R.string.verifier_action_activate)
                btnVerifierPrimaryAction.backgroundTintList = ColorStateList.valueOf(primaryColor)
                btnVerifierPrimaryAction.setTextColor(onPrimaryColor)
                heroTitleText.text = "Status: Standby"
                applyHeroActionBadge("STANDBY", R.color.text_secondary, R.color.surface_container_high)
            }
        }
    }

    private fun applyBadgeStyle(
        badge: TextView,
        label: String,
        textColor: Int,
        bgColor: Int,
    ) {
        badge.text = label
        badge.setTextColor(textColor)
        val bgDrawable = badge.background?.mutate()
        if (bgDrawable is GradientDrawable) {
            bgDrawable.setColor(bgColor)
            badge.background = bgDrawable
        }
    }

    private fun applyHeroActionBadge(
        label: String,
        textColorRes: Int,
        bgColorRes: Int,
    ) {
        applyBadgeStyle(
            actionText,
            label,
            ContextCompat.getColor(this, textColorRes),
            ContextCompat.getColor(this, bgColorRes),
        )
    }

    private fun scheduleNextPauseTick() {
        stopPauseCountdown()
        val runnable =
            Runnable {
                renderVerifierCard()
            }
        pauseCountdownRunnable = runnable
        pauseCountdownHandler.postDelayed(runnable, 1_000L)
    }

    private fun stopPauseCountdown() {
        pauseCountdownRunnable?.let { pauseCountdownHandler.removeCallbacks(it) }
        pauseCountdownRunnable = null
    }

    private fun isThesisKeyboardSelected(): Boolean {
        val currentInputMethodId =
            Settings.Secure.getString(
                contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD,
            )
        return currentInputMethodId != null && currentInputMethodId.startsWith(packageName)
    }

    private fun promptKeyboardSwitchIfNeeded(previousMode: VerifierMode) {
        if (
            !shouldPromptKeyboardSwitch(
                previousMode = previousMode,
                newMode = VerifierMode.OFF,
                promptSettingEnabled = themePreferences.promptKeyboardSwitchOnDisable,
                isThesisKeyboardSelected = isThesisKeyboardSelected(),
            )
        ) {
            return
        }

        val dialogView = layoutInflater.inflate(R.layout.dialog_switch_keyboard, null)
        val checkDontShowAgain = dialogView.findViewById<CheckBox>(R.id.checkDontShowAgain)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_switch_keyboard_title)
            .setMessage(R.string.dialog_switch_keyboard_message)
            .setView(dialogView)
            .setPositiveButton(R.string.dialog_switch_keyboard_positive) { _, _ ->
                if (checkDontShowAgain.isChecked) {
                    themePreferences.promptKeyboardSwitchOnDisable = false
                }
                showKeyboardPicker()
            }
            .setNegativeButton(R.string.dialog_switch_keyboard_negative) { _, _ ->
                if (checkDontShowAgain.isChecked) {
                    themePreferences.promptKeyboardSwitchOnDisable = false
                }
            }
            .show()
    }

    private fun showKeyboardPicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }
}
