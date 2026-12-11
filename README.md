# AuthentiKey: Continuous Behavioral Biometric Authentication System

<!-- [![Team](https://img.shields.io/badge/Team-BUGCS-1E88E5?style=flat&logo=github)](https://github.com/BUGCS)
[![Project](https://img.shields.io/badge/Project-AuthentiKey-00E5FF)](#overview--problem-statement)
[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9334)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin%202.1-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Design](https://img.shields.io/badge/Design-Material%203%20Expressive-00677E?logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Security](https://img.shields.io/badge/Cryptography-AES--256--GCM%20%7C%20Android%20Keystore-00E5FF)](https://developer.android.com/training/articles/keystore)
[![Engine](https://img.shields.io/badge/Engine-OCSVM%20%2B%20Mahalanobis%20Distance-FF6F00)](#machine-learning--biometric-engine)
[![License](https://img.shields.io/badge/License-Academic%20Thesis-blue.svg)](#academic-thesis--citation) -->

> **Official Thesis Title:**  
> *Development of a Continuous Behavioral Biometrics Authentication System Using One-Class Support Vector Machine and Mahalanobis Distance for Mobile Device Keystroke Dynamics*  
>  
> **Researchers (Team BUGCS):** Ashly E. Choco, Chate Mae N. Caluba, Dhenise Ices A. Dela Cruz, and Jan Leigh Augustine S. Muñoz  
> **Institution:** Information Technology Education Department, Garcia College of Technology, Kalibo, Aklan, Philippines  
> **Degree:** Bachelor of Science in Computer Science (May 2026)  
> **System Name:** **AuthentiKey**

---

## Table of Contents

- [Overview & Problem Statement](#overview--problem-statement)
- [Zero-Trust Security Paradigm](#zero-trust-security-paradigm)
- [System Architecture](#system-architecture)
- [Machine Learning & Biometric Engine](#machine-learning--biometric-engine)
  - [1. Feature Extraction Pipeline](#1-feature-extraction-pipeline)
  - [2. One-Class Support Vector Machine (OCSVM)](#2-one-class-support-vector-machine-ocsvm)
  - [3. Mahalanobis Distance Normalizer](#3-mahalanobis-distance-normalizer)
  - [4. Composite Risk Scoring & Adaptive Thresholds](#4-composite-risk-scoring--adaptive-thresholds)
  - [5. Progressive 3-Strike Anomaly Filter](#5-progressive-3-strike-anomaly-filter)
- [Hardware & Platform Integrations](#hardware--platform-integrations)
  - [Custom Input Method Editor (IME)](#custom-input-method-editor-ime)
  - [Live Verifier Lifecycle & Timed Pause](#live-verifier-lifecycle--timed-pause)
  - [Device Administration & Hardware Lockout](#device-administration--hardware-lockout)
  - [Step-Up Authentication](#step-up-authentication)
  - [Encrypted Security Logging](#encrypted-security-logging)
  - [Data Privacy Consent & RA 10173 Compliance](#data-privacy-consent--ra-10173-compliance)
- [User Experience & UI Architecture](#user-experience--ui-architecture)
- [Prerequisites & Build Requirements](#prerequisites--build-requirements)
- [Installation & Getting Started](#installation--getting-started)
- [User Walkthrough & Operation](#user-walkthrough--operation)
- [Privacy & Threat Mitigation](#privacy--threat-mitigation)
- [Evaluation & Benchmark Results](#evaluation--benchmark-results)
- [Academic Thesis & Citation](#academic-thesis--citation)

---

## Overview & Problem Statement

Conventional mobile security mechanisms rely almost entirely on **point-in-time / episodic authentication** (e.g., biometric fingerprint scanners, facial recognition, or PINs/passwords evaluated once at the device lock screen). Once successfully unlocked, modern smartphones transition into an **implicit trust state** where any holder of the physical device is presumed to be the authorized owner.

This model fails against critical mobile attack vectors:
1. **Device Theft in Active Sessions**: A smartphone snatched while in use (e.g., in public transit or cafés) remains fully unlocked, granting adversaries unfettered access to banking apps, emails, and sensitive credentials.
2. **Co-Worker & Family Impersonation**: An unlocked device left unattended on a desk allows unauthorized third parties to read and manipulate data without re-authenticating.
3. **Shoulder Surfing & Coerced Unlock**: Static PINs and unlock gestures can be observed from afar and subsequently exploited.

**AuthentiKey** (developed by **Team BUGCS**) solves this vulnerability by introducing **continuous, passive, behavioral biometric verification**. Operating transparently at the operating system layer via an Android Custom Input Method Editor (IME), the system continuously models the legitimate owner's micro-timing rhythm—specifically dwell times, flight times, and inter-key intervals across alphanumeric keys—without degrading user experience or recording keystroke content.

```
┌────────────────────────────────────────────────────────────────────────┐
│                        TRADITIONAL MOBILE MODEL                        │
│  [Screen Lock] ──(Fingerprint/PIN)──▶ [Unlocked Session: 100% Trust]   │
│                                           │ (Theft / Takeover)         │
│                                           ▼                            │
│                                   Adversary In Control                 │
└────────────────────────────────────────────────────────────────────────┘

┌────────────────────────────────────────────────────────────────────────┐
│                AUTHENTIKEY ZERO-TRUST CONTINUOUS MODEL                 │
│  [Screen Lock] ──▶ [Active Session] ──▶ Continuous Keystroke Timing    │
│                           │                    │                       │
│                           │                    ▼                       │
│                           │            Dual ML Verification            │
│                           │            (OCSVM + Mahalanobis)           │
│                           ▼                    │                       │
│                 Cadence Divergence? ───────────┘                       │
│                     │                                                  │
│                     ├── [Warn]        ──▶ Visual IME Alert             │
│                     ├── [Step-Up]     ──▶ Biometric / PIN Challenge    │
│                     └── [Block]       ──▶ Instant Device Hardware Lock │
└────────────────────────────────────────────────────────────────────────┘
```

---

## Zero-Trust Security Paradigm

The system adheres to modern **Zero-Trust Architecture (ZTA)** principles:
- **Never Trust, Always Verify**: Active possession of an unlocked phone does not imply identity verification. Every interaction window is continuously re-authenticated.
- **Micro-Segmentation of Behavioral Trust**: Trust is treated as an ephemeral metric that degrades when typing patterns diverge from the enrolled user baseline.
- **Fail-Secure Defense-in-Depth**: Escalation occurs smoothly from subtle UI alerts (`WARN`) to explicit biometric confirmation (`STEP_UP_AUTH`) and finally complete OS-level lockout (`BLOCK_SESSION`).

---

## System Architecture

The following diagram illustrates the continuous end-to-end telemetry and scoring pipeline:

```mermaid
flowchart TD
    subgraph UI_Layer ["Android Operating System & Presentation"]
        KBD["KeystrokeIMEService (Custom IME)"]
        TOUCH["Touch Down / Up Events\n(MotionEvent.eventTime / uptimeMillis)"]
        MONITOR["MainActivity Home Dashboard\n(Material 3 Expressive)"]
        STATUS_PILL["Live Telemetry & Status Pill\n(ALLOW | WARN | STEP_UP | BLOCK | PAUSED)"]
    end

    subgraph Pipeline ["Biometric Processing Pipeline"]
        FEAT["FeatureExtractor\n(Alphanumeric, Artifact & Pause Filtering)"]
        FV["6-Dimensional Statistical Vector\n[μ_dwell, σ_dwell, μ_flight, σ_flight, μ_iki, σ_iki]"]
    end

    subgraph ML_Engine ["Dual ML Anomaly Detection Engine"]
        OCSVM["OCSVMModel (Pure-Kotlin)\nRBF Kernel • SMO Quadratic Optimizer"]
        MAHAL["MahalanobisNormalizer (Pure-Kotlin)\nShrinkage-Regularized Full Covariance"]
        SCORE_OCSVM["Normalized OCSVM Score\nS_ocsvm ∈ [0, 1]"]
        SCORE_MAHAL["Normalized Mahalanobis Score\nS_mahal ∈ [0, 1]"]
    end

    subgraph Policy ["Decision & Policy Enforcement"]
        SCORER["RiskScorer\nComposite = 0.6·S_ocsvm + 0.4·S_mahal"]
        ADAPT["Adaptive Dynamic Warn Threshold\nRolling Leniency in [0.35, 0.55]"]
        STRIKE["3-Strike Filter\n(Consecutive Anomaly Protection)"]
        DECISION{"Policy Action"}
    end

    subgraph Security_Enforcement ["Enforcement & Persistence"]
        ALLOW_ACT["ALLOW (< τ_warn)\nNormal Session Continuation"]
        WARN_ACT["WARN (τ_warn – 0.60)\nVisual Feedback on Keyboard"]
        STEP_ACT["STEP_UP_AUTH (0.60 – 0.80)\nKeyguard Biometric Challenge"]
        BLOCK_ACT["BLOCK_SESSION (≥ 0.80)\nDevicePolicyManager.lockNow()"]
        SEC_LOG["SecurityLogger\nAndroid Keystore (AES-256-GCM)\nEncrypted SQLite Database"]
        PROF_DB["ProfileManager\nSQLite v2 (3-Round State) & Model JSON"]
    end

    TOUCH --> KBD
    KBD --> FEAT
    FEAT --> FV
    FV --> OCSVM
    FV --> MAHAL
    OCSVM --> SCORE_OCSVM
    MAHAL --> SCORE_MAHAL
    SCORE_OCSVM --> SCORER
    SCORE_MAHAL --> SCORER
    ADAPT --> SCORER
    SCORER --> STRIKE
    STRIKE --> DECISION

    DECISION -->|Strike 0 / Legit| ALLOW_ACT
    DECISION -->|Strike 1| WARN_ACT
    DECISION -->|Strike 2| STEP_ACT
    DECISION -->|Strike 3| BLOCK_ACT

    ALLOW_ACT --> STATUS_PILL
    WARN_ACT --> STATUS_PILL
    STEP_ACT --> STATUS_PILL
    BLOCK_ACT --> STATUS_PILL
    STATUS_PILL --> MONITOR

    DECISION --> SEC_LOG
    FV --> PROF_DB
```

---

## Machine Learning & Biometric Engine

All machine learning models and linear algebra operations are developed in **100% pure Kotlin** without requiring heavy native C++ wrappers, external Python bridges, or cloud inferences. This guarantees zero-latency, private, on-device evaluation grounded in three complementary foundations:
- **Kinematic Motor Control Theory** (Schmidt, 1975): Learned text-entry motor habits yield distinctive, repeatable typing rhythms.
- **Multivariate Statistical Covariance Theory** (Mahalanobis, 1936; Ledoit & Wolf, 2004): Correlated dwell, flight, and IKI intervals are modeled jointly via shrinkage-regularized Mahalanobis Distance.
- **Statistical Learning Theory** (Vapnik, 1998; Schölkopf et al., 2001): One-class novelty detection (RBF-kernel OCSVM) models the legitimate user exclusively from positive enrollment samples without requiring impostor training data.

### 1. Feature Extraction Pipeline

The [`FeatureExtractor`](app/src/main/java/com/chate/thesis/FeatureExtractor.kt) class intercepts paired touch events ($t_{\text{down}}$, $t_{\text{up}}$) with monotonic millisecond precision (`MotionEvent.eventTime` / `SystemClock.uptimeMillis()`) and extracts three core temporal metrics:

- **Dwell Time ($T_{\text{dwell}}$)**: The physical duration a key remains held down.

$$
T_{\text{dwell}} = t_{\text{up}}^{(i)} - t_{\text{down}}^{(i)}
$$

- **Flight Time ($T_{\text{flight}}$)**: The latency between releasing the current key and pressing the subsequent key (negative values represent multi-touch rollover typing).

$$
T_{\text{flight}} = t_{\text{down}}^{(i+1)} - t_{\text{up}}^{(i)}
$$

- **Inter-Key Interval ($T_{\text{IKI}}$)**: The total elapsed time between consecutive key presses.

$$
T_{\text{IKI}} = t_{\text{down}}^{(i+1)} - t_{\text{down}}^{(i)}
$$

#### Alphanumeric Keystroke Filtering
Before event pairing and timing computation, [`FeatureExtractor.isLetterOrDigitKeyCode`](app/src/main/java/com/chate/thesis/FeatureExtractor.kt#L118-L120) retains **only alphanumeric keystrokes**—letters (`A–Z`, key codes `29..54`) and digits (`0–9`, key codes `7..16`, plus numpad `0–9`, key codes `144..153`). Non-alphanumeric keys (`Space`, `Delete/Backspace`, `Enter`, `Shift`, punctuation, and symbols) are excluded so navigation and editing bursts do not distort rhythm biometrics.

#### Artifact & Noise Filtering
Mobile typing contains physical noise (touch tremors, deliberate long pauses, browsing delays). Paired alphanumeric events are filtered before statistical aggregation:

- **Dwell Filter**: Discards capacitive touch artifacts under 10 ms and stuck keys over 600 ms ($10\text{ ms} \le T_{\text{dwell}} \le 600\text{ ms}$).
- **Flight Filter**: Discards reading and cognitive pauses exceeding 1.2 s ($-300\text{ ms} \le T_{\text{flight}} \le 1200\text{ ms}$).
- **IKI Filter**: Discards inter-word idle intervals exceeding 1.5 s ($0\text{ ms} \le T_{\text{IKI}} \le 1500\text{ ms}$).

#### 6-Dimensional Statistical Vector

Extracted features across an evaluation window (20 keystroke events) are aggregated into a fixed 6-dimensional statistical vector:

$$
\mathbf{x} = \begin{bmatrix} \mu_{\text{dwell}} & \sigma_{\text{dwell}} & \mu_{\text{flight}} & \sigma_{\text{flight}} & \mu_{\text{iki}} & \sigma_{\text{iki}} \end{bmatrix}^T \in \mathbb{R}^6
$$

---

### 2. One-Class Support Vector Machine (OCSVM)

The [`OCSVMModel`](app/src/main/java/com/chate/thesis/OCSVMModel.kt) maps legitimate user timing patterns into a high-dimensional feature space using a **Radial Basis Function (RBF)** Gaussian kernel:

$$
K(\mathbf{x}_i, \mathbf{x}_j) = \exp\left(-\gamma \|\mathbf{x}_i - \mathbf{x}_j\|^2\right), \quad \gamma = \frac{1}{2d} = \frac{1}{12}
$$

#### Dual Optimization via Sequential Minimal Optimization (SMO)

Trained strictly on positive baseline vectors (legitimate user enrollment, with $\nu = 0.1$) by minimizing the dual quadratic objective:

$$
\min_{\boldsymbol{\alpha}} \frac{1}{2} \sum_{i=1}^n \sum_{j=1}^n \alpha_i \alpha_j K(\mathbf{x}_i, \mathbf{x}_j)
$$

subject to the box and equality constraints:

$$
0 \le \alpha_i \le \frac{1}{n \cdot \nu}, \quad \sum_{i=1}^n \alpha_i = 1
$$

- **StandardScaler**: Features are normalized to zero mean and unit population variance ($\mu = 0, \; \sigma = 1$, matching `ddof = 0`).
- **Decision Function**: The hyperplane separation distance is computed across the support vectors:

$$
f(\mathbf{x}) = \sum_{i \in \text{SV}} \alpha_i K(\mathbf{s}_i, \mathbf{x}) - \rho
$$

- **Score Normalization**: Decision values are mapped smoothly into $S_{\text{ocsvm}} \in [0, 1]$, where inliers score $< 0.35$ and anomalous rhythms scale toward $1.0$.

---

### 3. Mahalanobis Distance Normalizer

The [`MahalanobisNormalizer`](app/src/main/java/com/chate/thesis/MahalanobisNormalizer.kt) measures the scale-invariant statistical distance between candidate feature vectors and the user's calibration centroid, accounting for covariance across features:

$$
D_M(\mathbf{x}) = \sqrt{(\mathbf{x} - \boldsymbol{\mu})^T \boldsymbol{\Sigma}^{-1} (\mathbf{x} - \boldsymbol{\mu})}
$$

#### Pure-Kotlin Linear Algebra Engine

- **Cold-Start Handling**: When sample size $N < 15$, the system avoids rank deficiency by utilizing a diagonal variance approximation:

$$
\boldsymbol{\Sigma}^{-1} \approx \mathrm{diag}\left(\frac{1}{\sigma_1^2}, \frac{1}{\sigma_2^2}, \dots, \frac{1}{\sigma_d^2}\right)
$$

- **Shrinkage-Regularized Full Covariance Inversion**: For $N \ge 15$ (including standard 3-round enrollments of ~22–24 vectors), the sample covariance matrix $\boldsymbol{\Sigma}$ (`ddof = 1`) is regularized via diagonal shrinkage ($\boldsymbol{\Sigma}_{\text{reg}} = (1 - \alpha)\boldsymbol{\Sigma} + \alpha\,\mathrm{diag}(\boldsymbol{\Sigma}) + \epsilon\mathbf{I}$ with $\alpha = 0.15, \epsilon = 10^{-4}$) and inverted via **Gauss-Jordan elimination with partial pivoting**. This preserves dwell/flight/IKI correlations to keep False Acceptance Rate (FAR) low while preventing singularity from collinear timing features.
- **Ill-Conditioned Fallback**: If $\boldsymbol{\Sigma}_{\text{reg}}$ still cannot be inverted, the normalizer falls back cleanly to the diagonal variance approximation.
- **Normalized Mahalanobis Score**: Scales the raw distance relative to the distribution boundary:

$$
S_{\text{mahal}} = \min\left(\frac{D_M(\mathbf{x})}{10.0}, 1.0\right)
$$

---

### 4. Composite Risk Scoring & Adaptive Thresholds

The [`RiskScorer`](app/src/main/java/com/chate/thesis/RiskScorer.kt) combines the dual model outputs through an optimal weighted fusion:

$$
\text{Composite} = 0.6 \cdot S_{\text{ocsvm}} + 0.4 \cdot S_{\text{mahal}}
$$

#### Adaptive Dynamic Warning Threshold

Typing cadence varies naturally under cognitive load or fatigue. To reduce false warnings for users whose recent scores remain consistently low, [`RiskScorer.adaptiveThreshold()`](app/src/main/java/com/chate/thesis/RiskScorer.kt#L196-L224) evaluates a rolling history of the last 20 composite scores (falling back to the base threshold `0.35` when fewer than 5 scores are recorded). It computes the recent upper bound $u = \mu_{\text{recent}} + 1.5 \cdot \sigma_{\text{recent}}$ (using population standard deviation). When $u < 0.35$, $\tau_{\text{warn}}$ relaxes smoothly up toward `0.55`; when $u \ge 0.35$, it stays anchored at the strict base threshold `0.35`:

$$
\tau_{\text{warn}} = \begin{cases}
\mathrm{clip}\left(0.35 + (0.55 - 0.35) \cdot \dfrac{0.35 - u}{0.35}, \; 0.35, \; 0.55\right) & \text{if } u < 0.35 \\[8pt]
0.35 & \text{if } u \ge 0.35
\end{cases}
$$

#### Tiered Policy Decision Framework

| Action | Score Range | System Response |
| :--- | :---: | :--- |
| **`ALLOW`** | `[0.00, τ_warn)` | Legitimate behavioral match. Session proceeds seamlessly without friction. |
| **`WARN`** | `[τ_warn, 0.60)` | Moderate timing divergence. Displays subtle warning telemetry on the IME strip. |
| **`STEP_UP_AUTH`** | `[0.60, 0.80)` | Significant behavioral divergence. Triggers biometric prompt or PIN challenge. |
| **`BLOCK_SESSION`** | `≥ 0.80` | Critical biometric mismatch. Enforces immediate hardware device lockdown. |

For consistent audit logging and UI filtering across legacy and display strings, `Action.from` and `Action.normalize` canonicalize stored labels into `ALLOW`, `WARN`, `STEP_UP_AUTH`, and `BLOCK_SESSION`.

---

### 5. Progressive 3-Strike Anomaly Filter

To prevent abrupt lockouts caused by isolated transient anomalies (e.g., momentary distraction, sneezing, or one-handed typing), the system implements a **consecutive strike counter**:

```mermaid
stateDiagram-v2
    [*] --> Inlier : Normal Typing

    Inlier --> Strike1 : Anomaly Detected (Score ≥ 0.60)
    Strike1 --> Inlier : Non-Anomaly (Score < 0.60)
    
    Strike1 --> Strike2 : Consecutive Anomaly 2
    Strike2 --> Inlier : Step-Up Auth Succeeded
    Strike2 --> Blocked : Step-Up Auth Failed
    
    Strike2 --> Strike3 : Consecutive Anomaly 3
    Strike3 --> Blocked : Device Policy Lockout
    
    Blocked --> [*] : Admin / Owner Re-Auth

    note right of Strike1
        Action: WARN
        IME visual alert
    end note

    note right of Strike2
        Action: STEP_UP_AUTH
        System credential challenge
    end note

    note right of Strike3
        Action: BLOCK_SESSION
        Device locked via Device Admin
    end note
```

- **Strike 1**: Downgraded to `WARN` (feedback presented to the user).
- **Strike 2**: Prompts `STEP_UP_AUTH` (device credential challenge via Keyguard).
- **Strike 3**: Triggers `BLOCK_SESSION` (device screen locked immediately).
- Any non-anomaly window (composite score $< 0.60$, i.e. `ALLOW` or `WARN`) resets the strike counter to zero.

---

## Hardware & Platform Integrations

### Custom Input Method Editor (IME)
- Implemented as [`KeystrokeIMEService`](app/src/main/java/com/chate/thesis/KeystrokeIMEService.kt) extending Android's `InputMethodService`, functioning globally across messaging apps, browsers, and text fields.
- **Biometric Status Bar**: Displays real-time operational mode, threat level, normalized anomaly score, or enrollment round badge (`R1 • 45%` / `R1 DONE`) directly above the keyboard, synchronized with persisted verifier state and seamless dynamic theme re-inflation.
- **Dedicated Numeric Row**: Toggleable dedicated `1–0` number row above the QWERTY rows ([`KeyboardPreferences.showNumberRow`](app/src/main/java/com/chate/thesis/KeyboardPreferences.kt#L78-L80), enabled by default).
- **Expanded Touch Targets & High Touch Sensitivity**: Configurable via [`KeyboardPreferences.isHighTouchSensitivityEnabled`](app/src/main/java/com/chate/thesis/KeyboardPreferences.kt#L82-L84) (enabled by default). Features zero dead-zone key styling, 48dp status bar and mode toggle controls, Row 2 outer edge-spacer touch forwarding to `a` and `l`, nearest-key container fallback, and expanded touch slop.
- **Typing Ergonomics**:
  - 3-state shift/caps logic via [`CapsMode`](app/src/main/java/com/chate/thesis/CapsMode.kt) (`OFF`, `ON_ONCE`, `LOCKED`).
  - Combined `?123` / `#+=` symbol and extended symbol layers, plus a floating key preview bubble.
  - Configurable long-press behavior: **Character Variants** popup (diacritics, currency, punctuation via [`CharacterVariants`](app/src/main/java/com/chate/thesis/CharacterVariants.kt)) or **Rapid-Fire** repeat mode with adjustable delay slider, plus optional key hints.
- **Resizing & Tactile/Audio Feedback**:
  - In-keyboard drag-to-resize panel plus Settings presets (`240`, `280`, `320`, `360`, `400 dp`) and continuous slider (`220–460 dp`, default `320 dp`).
  - Direct one-shot haptic vibration with adjustable strength slider (`10–80 ms`, using `android.permission.VIBRATE`) and `SoundPool` keypress audio cues (`keypress_standard.ogg`, `keypress_spacebar.ogg`, `keypress_delete.ogg`, `keypress_return.ogg`).

### Live Verifier Lifecycle & Timed Pause
- Managed via [`VerifierState`](app/src/main/java/com/chate/thesis/VerifierState.kt) and persisted in [`VerifierPreferences`](app/src/main/java/com/chate/thesis/VerifierPreferences.kt) across three modes: `ACTIVE`, `PAUSED`, and `OFF`.
- **Timed Pause Bottom Sheet**: Allows temporarily pausing continuous verification for preset intervals (`5 min`, `10 min`, `15 min`, `30 min`, `1 hr`, `2 hr`, `8 hr`) with a live countdown timer and automatic resume in both the UI and `KeystrokeIMEService` when the timer expires.
- **Keyboard Offboarding Prompt**: Optional dialog when turning verification off while AuthentiKey is the active IME, offering a quick switch back to the device's standard keyboard.

### Device Administration & Hardware Lockout
- Utilizes [`ThesisDeviceAdminReceiver`](app/src/main/java/com/chate/thesis/ThesisDeviceAdminReceiver.kt) with `android.permission.BIND_DEVICE_ADMIN`.
- When `BLOCK_SESSION` is declared or step-up authentication is aborted, the application invokes `DevicePolicyManager.lockNow()`, forcing the phone into an immediate hardware lock state.
- In-app lockouts route to [`BlockedActivity`](app/src/main/java/com/chate/thesis/BlockedActivity.kt), which disables back navigation. Authenticating via Keyguard on the blocked screen deletes/resets the user's biometric profile and transitions the verifier to `OFF`/`IDLE` for clean re-enrollment.

### Step-Up Authentication
- Handled by [`StepUpAuthActivity`](app/src/main/java/com/chate/thesis/StepUpAuthActivity.kt).
- Integrates with Android's secure `KeyguardManager.createConfirmDeviceCredentialIntent()`.
- Passing the system challenge resets the risk scorer's rolling history and strike counter, restoring the session to `ALLOW`.

### Encrypted Security Logging
- Powered by [`SecurityLogger`](app/src/main/java/com/chate/thesis/SecurityLogger.kt).
- SQLite storage (`security_log.db`) secured using **AES-256-GCM** with keys (`biometric_log_key`) managed by the **Android Keystore** (`AndroidKeyStore`).
- Every payload includes a unique 12-byte initialization vector (IV) and a 128-bit authentication tag, preventing tampering or unauthorized extraction of timing telemetry.

### Data Privacy Consent & RA 10173 Compliance
- Managed by [`PrivacyConsentPreferences`](app/src/main/java/com/chate/thesis/PrivacyConsentPreferences.kt) and presented via [`dialog_privacy_agreement.xml`](app/src/main/res/layout/dialog_privacy_agreement.xml).
- **Mandatory First-Launch Consent**: Requires explicit checkbox acceptance of the **Data Privacy Agreement & Terms of Usage** before using the app, persisting consent version and acceptance timestamp.
- **Regulatory Transparency (Republic Act No. 10173)**: Discloses alphanumeric timing-only data collection, 100% local on-device processing, AES-256-GCM log encryption, optional Device Admin lockout behavior, and user rights under the Philippine Data Privacy Act of 2012 (right to be informed, inspect security logs, and erasure via **Reset Profile**). Accessible anytime from Settings with live acceptance status.

---

## User Experience & UI Architecture

Designed according to **Material Design 3 Expressive** specifications with customizable theming and visual effects ([`ThemePreferences`](app/src/main/java/com/chate/thesis/ThemePreferences.kt), [`HeaderSurfaceView`](app/src/main/java/com/chate/thesis/ui/HeaderSurfaceView.kt)):

- **Theming & Palettes**: Supports **Automatic / Light / Dark** modes, an **AMOLED True-Black** surface toggle (preserving Monet dynamic accents when both are enabled), and **7 color palettes**: Monet (Dynamic), Electric Cyan, Cyber Blue, Emerald Forest, Sunset Amber, Neon Violet, and Crimson Rose.
- **Ambient Header Effects**: 5 live-rendered hero banner effects inspired by JingMatrix/Vector: **Nothing (Still)**, **Snow**, **Maze**, **Circuit**, and **Code Rain**.
- **Expressive Geometry & Accessibility**: Custom adaptive launcher icon, 28dp hero card radii, 24dp action cards, rounded pill controls, and strict ≥ 48 × 48 dp touch targets across app controls, keyboard bar, height presets, and consent dialog.
- **Dynamic 4-Destination Navigation** ([`bottom_nav_menu.xml`](app/src/main/res/menu/bottom_nav_menu.xml), [`MainActivity`](app/src/main/java/com/chate/thesis/MainActivity.kt)):
  1. **Home** (`Biometric Home`): Hero status banner with ambient header effects, live Composite/OCSVM/Mahalanobis score breakdown, Getting Started guide card, Live Verifier command card with timed pause sheet, Enforcer Policy shortcut, interactive verification sandbox, and recent activity timeline.
  2. **Enrollment** (`Biometric Enrollment`): 4-step guided wizard (`Welcome → Setup → Calibration → Ready`) featuring a **Monkeytype-style word typing arena**, **3 natural-pace rounds of 150 keystrokes each (450 total)** with resumable between-round checkpoints (IME pauses and clears its buffer at round boundaries, persisted in SQLite v2 via [`EnrollmentRoundState`](app/src/main/java/com/chate/thesis/EnrollmentRoundState.kt)), and selectable **multilingual word banks** ([`EnrollmentWordBanks`](app/src/main/java/com/chate/thesis/EnrollmentWordBanks.kt)): **English**, **Tagalog**, **Hiligaynon / Ilonggo**, and **Aklanon**.
  3. **Settings**: Keyboard/Device Admin setup, enrollment profile progress & **Reset Profile** (right to erasure), Keyboard Customization (height presets & slider, long-press mode & delay, key hints, numeric row, high touch sensitivity, vibration toggle & strength slider, keypress sound, keyboard-switch prompt & manual switcher), Appearance & Theming (theme mode, AMOLED Black, 7 palettes, 5 header effects), and Data Privacy Agreement status/viewer.
  4. **Logs** (`Security Logs`): Real-time decrypted audit feed with live search input and action filter chips (`All`, `Allow`, `Warn`, `Step-Up`, `Block`).

---

## Prerequisites & Build Requirements

- **Android Studio**: Ladybug / Meerkat or newer (supporting AGP 9.x & JDK 21)
- **Android SDK**:
  - `compileSdk`: **34** (Android 14)
  - `targetSdk`: **34** (Android 14)
  - `minSdk`: **26** (Android 8.0 Oreo)
- **Build Toolchain**:
  - **Java Development Kit**: JDK **21** (Temurin 21 in CI)
  - **Gradle**: **9.4.1**
  - **Android Gradle Plugin (AGP)**: **9.2.1**
  - **Kotlin**: **2.1.21**
- **Physical Device or Emulator**: Android 8.0+ with lock screen security enabled (PIN, pattern, or biometric configured for step-up authentication)

---

## Installation & Getting Started

### 1. Clone Repository
```bash
git clone https://github.com/BUGCS/AuthentiKey.git
cd AuthentiKey
```

### 2. Build via Gradle
Build the debug APK using the Gradle wrapper:

```bash
# On Linux / macOS
./gradlew assembleDebug

# On Windows PowerShell
.\gradlew.bat assembleDebug
```

### 3. Run Automated Unit Tests
Verify model calibration, alphanumeric/timing filters, verifier state, and layout contract tests:

```bash
# On Linux / macOS
./gradlew testDebugUnitTest

# On Windows PowerShell
.\gradlew.bat testDebugUnitTest
```

### 4. Code Formatting & Linting (Ktlint)
Check or auto-format Kotlin sources using the configured Ktlint Gradle plugin:

```bash
# Check formatting
./gradlew ktlintCheck

# Auto-format Kotlin files
./gradlew ktlintFormat

# Run full CI verification locally
./gradlew ktlintCheck testDebugUnitTest
```

### 5. Install onto Device
Connect your physical device via USB debugging or start an Android Virtual Device (AVD):

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 6. GitHub Actions CI/CD
- **[Test & Lint](.github/workflows/test.yml)**: Automatically runs `./gradlew ktlintCheck testDebugUnitTest` on JDK 21 for every push and pull request targeting `master`.
- **[Build Debug APK](.github/workflows/build-apk.yml)**: Manual `workflow_dispatch` workflow that builds `app-debug.apk` and uploads it as a workflow artifact.

---

## User Walkthrough & Operation

### Step 1: Privacy Consent & Initial Permission Setup
1. Launch **AuthentiKey**.
2. Review and accept the mandatory **Data Privacy Agreement & Terms of Usage** dialog (disclosing timing-only alphanumeric processing and RA 10173 data rights).
3. Navigate to **Enrollment** (Setup step) or **Settings**.
4. Tap **Enable Keyboard** → Toggle on **Keystroke Authenticator** under Android System Settings.
5. Tap **Select Keyboard** → Choose **Keystroke Authenticator** as your active input method.
6. Tap **Activate Device Admin** → Grant **AuthentiKey Device Admin** permission so the system can lock the phone upon detecting an impostor.

### Step 2: Guided Typing Calibration
1. Navigate to the **Enrollment** tab.
2. Follow the 4-step onboarding wizard (`Welcome → Setup → Calibration → Ready`):
   - Select your preferred word bank language (**English**, **Tagalog**, **Hiligaynon / Ilonggo**, or **Aklanon**).
   - Complete **3 natural-pace typing rounds** of **150 keystrokes each** (**450 keystrokes total**, ~22–24 feature vectors) in the Monkeytype-style word arena, with a resumable checkpoint between rounds where the IME pauses and resets its buffer cleanly.
3. Once Round 3 concludes, the application automatically fits the OCSVM model and shrinkage-regularized Mahalanobis covariance matrix on all pooled vectors, transitioning status to **READY**.

### Step 3: Continuous Monitoring & Sandbox Testing
1. Navigate to the **Home** tab.
2. Activate the **Live Verifier** command card (or use **Pause / Turn Off** to open the timed pause sheet with preset durations or switch to standby).
3. Type inside the test sandbox or any messaging application:
   - **Legitimate Typing**: The keyboard status bar remains green (`ALLOW`), with composite risk below $\tau_{\text{warn}}$.
   - **Simulated Impostor Typing**: Type with exaggerated pauses, alternating speeds, or pass the device to another person.
   - The status transitions to yellow (`WARN`), then triggers a system credential dialog (`STEP_UP_AUTH`), and finally locks the screen (`BLOCK_SESSION`).

### Step 4: Audit Trail Inspection
1. Navigate to the **Logs** tab.
2. Search log entries or filter by action chip (**All**, **Allow**, **Warn**, **Step-Up**, **Block**) to inspect real-time decrypted security events containing timestamps, threat scores, and policy decisions.

---

## Privacy & Threat Mitigation

| Risk / Attack Vector | Mitigation Strategy in AuthentiKey (Team BUGCS) |
| :--- | :--- |
| **Keystroke Snooping & Keylogging** | The system **never stores or transmits typed characters or passwords**. Only anonymized millisecond timing intervals ($t_{\text{dwell}}, t_{\text{flight}}, t_{\text{iki}}$) from alphanumeric keys (`A–Z`, `0–9`) are evaluated. |
| **Cloud Surveillance & Data Leaks** | Inference and model training execute **100% locally on-device**. The application requests zero network permissions (`android.permission.INTERNET` is omitted; only `android.permission.VIBRATE` and system-bound IME/Device Admin permissions are declared). |
| **Tampering with Audit Logs** | Security logs are encrypted with **AES-256-GCM** using keys generated within the hardware-backed **Android Keystore**, making database extraction unreadable without device credentials. |
| **Adversarial Noise & False Alarms** | The **3-Strike Anomaly Filter** and **Adaptive Rolling Thresholds** prevent false rejections caused by momentary distractions or fatigue. |
| **Direct Session Takeover** | Immediate integration with **DevicePolicyManager** terminates the session and locks the phone before data exfiltration can occur. |
| **Regulatory Compliance & User Control (RA 10173)** | Enforces mandatory first-launch informed consent, provides transparent audit log inspection in **Logs**, and supports one-tap local biometric erasure via **Reset Profile** in **Settings**. |

> [!NOTE]
> **Current Scope & Encryption Boundary:** AuthentiKey operates strictly on Android using unimodal alphanumeric keystroke dynamics. Hardware-backed **AES-256-GCM** encryption is currently applied to `security_log.db` event payloads, while serialized model JSON files and enrollment feature data are stored in app-private local storage.

---

## Evaluation & Benchmark Results

Empirical testing and system quality evaluation were conducted with **105 respondents** (**100 Android mobile-device users** and **5 Information Technology experts**). All **11 tested core system functions** passed their specified requirements.

### Objective Biometric Performance

| Metric | Evaluation Scope | Result |
| :--- | :--- | :---: |
| **False Acceptance Rate (FAR)** | Multi-window operational (3-strike policy) | **2.50%** |
| **False Rejection Rate (FRR)** | Multi-window operational (3-strike policy) | **2.00%** |
| **Equal Error Rate (EER)** | Single-window threshold sweep (20-keystroke windows) | **3.85%** |

### On-Device Computational Performance

Profiled across $N = 500$ timed 20-keystroke verification windows on a mid-range Android device (Samsung Galaxy A54 5G, Exynos 1380, 8 GB RAM, Android 15):

| Pipeline Stage / Resource | Measured Result |
| :--- | :---: |
| **Feature Extraction** | `1.24 ms` |
| **Pure-Kotlin OCSVM Evaluation** | `1.85 ms` |
| **Mahalanobis Distance Computation** | `0.32 ms` |
| **Score Fusion & Risk Decision** | `0.49 ms` |
| **Average Total Authentication Latency** | **`3.90 ms`** (SD `0.42 ms`, P95 `4.68 ms`; target `< 10.0 ms`) |
| **Memory & Storage Footprint** | **`38 MB` RAM / `< 4.2 MB` local SQLite storage** |

### ISO/IEC 25010:2011 Quality & User-Perceived Evaluation

Evaluated on a 5-point Likert scale across the five selected ISO/IEC 25010:2011 product quality characteristics and User-Perceived Authentication Performance:

| Quality Characteristic | Sample ($n$) | Weighted Mean | SD | Verbal Interpretation |
| :--- | :---: | :---: | :---: | :--- |
| **Functional Suitability** | 105 | `4.60` | `0.35` | Strongly Agree (Highly Acceptable) |
| **Performance Efficiency** | 105 | `4.53` | `0.34` | Strongly Agree (Highly Acceptable) |
| **Portability** | 103 | `4.53` | `0.30` | Strongly Agree (Highly Acceptable) |
| **Usability / Accessibility** | 103 | `4.38` | `0.39` | Strongly Agree (Highly Acceptable) |
| **Security** *(IT Experts Only)* | 5 | `4.13` | `0.64` | Agree (Acceptable) |
| **Unweighted ISO/IEC 25010 Mean** | 5 Dimensions | **`4.44`** | — | **Strongly Agree (Highly Acceptable)** |
| **User-Perceived Authentication Performance** | 105 | **`4.48`** | `0.44` | **Strongly Agree (Highly Acceptable)** |

---

## Academic Thesis & Citation

This project constitutes the practical engineering implementation of the following undergraduate computer science thesis conducted by **Team BUGCS** at **Garcia College of Technology** (Kalibo, Aklan, Philippines):

```bibtex
@misc{choco2026authentikey,
  author       = {Choco, Ashly E. and Caluba, Chate Mae N. and Dela Cruz, Dhenise Ices A. and Mu{\~n}oz, Jan Leigh Augustine S.},
  title        = {Development of a Continuous Behavioral Biometrics Authentication System
                  Using One-Class Support Vector Machine and Mahalanobis Distance for
                  Mobile Device Keystroke Dynamics},
  howpublished = {Bachelor of Science in Computer Science Thesis, Information Technology Education Department, Garcia College of Technology},
  address      = {Kalibo, Aklan, Philippines},
  month        = may,
  year         = {2026},
  note         = {Team BUGCS — Android Native Zero-Trust Behavioral Biometrics Implementation (AuthentiKey).}
}
```

---

<p align="center">
  <sub>Developed by <b>Team BUGCS</b> • Built with Material 3 Expressive & Kotlin</sub>
</p>
