package com.example.morsekey;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int TAB_FREE = 0;
    private static final int TAB_PRACTICE = 1;
    private static final int TAB_LISTEN = 2;
    private static final int TAB_HISTORY = 3;
    private static final int TAB_QCODES = 4;
    private static final int TAB_SETTINGS = 5;

    private static final int REQ_PICK_TXT = 101;
    private static final int MAX_HISTORY_ITEMS = 50;
    private static final long MAX_VIBRATE_MS = 2000L;
    private static final long NEXT_WORD_DELAY_MS = 950L;

    private static final int FALLBACK_SAMPLE_RATE = 44100;
    private static final long IDLE_PAUSE_MS = 20000L;
    private static final int MIN_FREQ_HZ = 300;
    private static final int DEFAULT_FREQ_HZ = 700;
    private static final int MIN_LISTEN_WPM = 5;
    private static final int DEFAULT_LISTEN_WPM = 15;

    private static final String PREFS_NAME = "morse_holo_prefs";
    private static final String CUSTOM_WORDS_FILE = "custom_words.txt";
    private static final String CUSTOM_WORDS_TEMP = "custom_words.tmp";
    private static final String LISTEN_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    // Keying Speed Presets (10 / 15 / 20 WPM)
    private static final int[] SPEED_WPMS = new int[]{10, 15, 20};
    private static final long[] DOT_THRESHOLDS = new long[]{260L, 200L, 145L};
    private static final long[] LETTER_GAPS = new long[]{750L, 600L, 450L};
    private static final long[] WORD_GAPS = new long[]{1650L, 1400L, 1050L};
    private static final int[] PLAYBACK_UNITS = new int[]{120, 80, 60};

    private static final Map<String, Character> MORSE_MAP = new HashMap<String, Character>();
    private static final Map<Character, String> CHAR_TO_MORSE = new HashMap<Character, String>();

    static {
        putMorse(".-", 'A');
        putMorse("-...", 'B');
        putMorse("-.-.", 'C');
        putMorse("-..", 'D');
        putMorse(".", 'E');
        putMorse("..-.", 'F');
        putMorse("--.", 'G');
        putMorse("....", 'H');
        putMorse("..", 'I');
        putMorse(".---", 'J');
        putMorse("-.-", 'K');
        putMorse(".-..", 'L');
        putMorse("--", 'M');
        putMorse("-.", 'N');
        putMorse("---", 'O');
        putMorse(".--.", 'P');
        putMorse("--.-", 'Q');
        putMorse(".-.", 'R');
        putMorse("...", 'S');
        putMorse("-", 'T');
        putMorse("..-", 'U');
        putMorse("...-", 'V');
        putMorse(".--", 'W');
        putMorse("-..-", 'X');
        putMorse("-.--", 'Y');
        putMorse("--..", 'Z');

        putMorse("-----", '0');
        putMorse(".----", '1');
        putMorse("..---", '2');
        putMorse("...--", '3');
        putMorse("....-", '4');
        putMorse(".....", '5');
        putMorse("-....", '6');
        putMorse("--...", '7');
        putMorse("---..", '8');
        putMorse("----.", '9');
    }

    private static void putMorse(String code, char letter) {
        MORSE_MAP.put(code, letter);
        CHAR_TO_MORSE.put(letter, code);
    }

    // Built-in uppercase English words covering every letter A-Z
    private static final String[] BUILTIN_WORDS = new String[]{
            "ABLE", "ABOUT", "ABOVE", "ACROSS", "ACTION", "AFTER", "AGAIN", "AIR", "ALONE", "ALPHA",
            "ALWAYS", "ANCHOR", "ANGEL", "ANIMAL", "ANSWER", "APPLE", "APRIL", "ARROW", "AUDIO", "AUTUMN",
            "BACK", "BADGE", "BAKER", "BAND", "BANK", "BASE", "BEACH", "BEACON", "BEAR", "BELL",
            "BIRD", "BLACK", "BLUE", "BOAT", "BOOK", "BRAVE", "BREAD", "BRIDGE", "BRIGHT", "BROAD",
            "CABIN", "CALL", "CALM", "CAMP", "CARD", "CARGO", "CASTLE", "CHAIR", "CHART", "CHECK",
            "CLEAR", "CLOCK", "CLOUD", "COAST", "CODE", "COLD", "COLOR", "COME", "CORAL", "COUNT",
            "DANCE", "DARK", "DAWN", "DELTA", "DESK", "DOOR", "DOWN", "DREAM", "DRIVE",
            "EAGLE", "EARTH", "EAST", "ECHO", "EDGE", "EIGHT", "ENGINE", "ENTER", "EQUAL", "EVENT",
            "FACE", "FACT", "FALL", "FAST", "FIELD", "FIRE", "FIRST", "FISH", "FIVE", "FLAG",
            "FLAME", "FLASH", "FLEET", "FLIGHT", "FLOOR", "FOCUS", "FORCE", "FOREST", "FORT", "FOUR",
            "GATE", "GLASS", "GLOBE", "GOLD", "GOOD", "GRACE", "GRAIN", "GRAND", "GRASS", "GREEN",
            "HARBOR", "HEART", "HEAVY", "HELLO", "HILL", "HOME", "HONEY", "HOPE", "HORSE", "HOTEL",
            "ICE", "IDEA", "IMAGE", "INDIA", "IRON", "ISLAND", "ITEM",
            "JACKET", "JAZZ", "JEWEL", "JOIN", "JOKE", "JUDGE", "JUICE", "JUMP", "JUNE",
            "KEEP", "KEY", "KIND", "KING", "KITE", "KNIGHT", "KNOW",
            "LAKE", "LAMP", "LAND", "LASER", "LEAF", "LEARN", "LEMON", "LEVEL", "LIGHT", "LION",
            "MAGIC", "MAJOR", "MAPLE", "MARCH", "METAL", "MIGHT", "MODEL", "MONEY", "MOON", "MUSIC",
            "NAME", "NAVY", "NEAR", "NEED", "NERVE", "NIGHT", "NOISE", "NORTH", "NOTE", "NUMBER",
            "OCEAN", "OFFER", "OLIVE", "OPEN", "ORBIT", "ORDER", "ORGAN", "OTHER", "OUTER", "OWNER",
            "PAGE", "PAINT", "PANEL", "PAPER", "PEACE", "PEARL", "PHONE", "PHOTO", "PIANO", "PILOT",
            "PIXEL", "PLACE", "PLANE", "PLANET", "PLANT", "POINT", "POWER", "PRICE", "PRIME", "PULSE",
            "QUAKE", "QUART", "QUEEN", "QUERY", "QUEST", "QUICK", "QUIET", "QUILT", "QUITE", "QUOTE",
            "RADAR", "RADIO", "RAIN", "RANGE", "RAPID", "REACH", "READY", "RIGHT", "RIVER", "ROBOT",
            "SAFE", "SAIL", "SAND", "SCALE", "SCORE", "SCOUT", "SEARCH", "SEVEN", "SHADE", "SHAPE",
            "SHARE", "SHARP", "SHELL", "SHIFT", "SHINE", "SHIP", "SHORT", "SIGHT", "SIGNAL", "SILVER",
            "SIMPLE", "SKILL", "SLEEP", "SMALL", "SMART", "SMILE", "SMOKE", "SNOW", "SOLAR", "SOLID",
            "SOUND", "SOUTH", "SPACE", "SPARK", "SPEAK", "SPEED", "SPORT", "SPRING", "STAGE", "STAR",
            "START", "STATE", "STEAM", "STEEL", "STONE", "STORM", "STORY", "STUDY", "SUGAR", "SUMMER",
            "TABLE", "TALK", "TASTE", "TEACH", "TEAM", "TEMPO", "THANK", "THINK", "THREE", "TIGER",
            "TIME", "TODAY", "TOKEN", "TOPIC", "TOTAL", "TOUCH", "TOWER", "TRACK", "TRADE", "TRAIN",
            "ULTRA", "UNCLE", "UNDER", "UNION", "UNIT", "UNITY", "UNTIL", "UPPER", "URBAN", "USUAL",
            "VALID", "VALUE", "VALVE", "VAULT", "VIDEO", "VIEW", "VIGOR", "VIRUS", "VISIT", "VOICE",
            "WAGON", "WAIT", "WALK", "WATCH", "WATER", "WAVE", "WEST", "WHALE", "WHEEL", "WHITE",
            "WHOLE", "WIDE", "WILD", "WIND", "WINDOW", "WINTER", "WIRE", "WISE", "WONDER", "WORLD",
            "XENON", "XEROX", "XRAY",
            "YACHT", "YARD", "YEAR", "YELLOW", "YIELD", "YOUNG", "YOUTH",
            "ZEBRA", "ZERO", "ZEST", "ZINC", "ZONE", "ZOOM"
    };

    // Q-Codes
    private static final String[][] Q_CODES = new String[][]{
            {"QRA", "What is the name of your station?", "The name of my station is ..."},
            {"QRG", "Will you tell me my exact frequency?", "Your exact frequency is ... kHz/MHz."},
            {"QRH", "Does my frequency vary?", "Your frequency varies."},
            {"QRI", "How is the tone of my transmission?", "Tone is 1 (good), 2 (variable), or 3 (bad)."},
            {"QRK", "What is the readability of my signals?", "Readability is 1 (unreadable) to 5 (perfect)."},
            {"QRL", "Are you busy? / Is frequency in use?", "I am busy / This frequency is in use."},
            {"QRM", "Are you experiencing man-made interference?", "I have man-made interference (1 nil to 5 extreme)."},
            {"QRN", "Are you troubled by atmospheric static?", "I am troubled by static noise (1 to 5)."},
            {"QRO", "Shall I increase transmitter power?", "Increase transmitter power."},
            {"QRP", "Shall I decrease transmitter power?", "Decrease power (low-power operation)."},
            {"QRQ", "Shall I send faster?", "Send faster (more words per minute)."},
            {"QRS", "Shall I send more slowly?", "Send more slowly."},
            {"QRT", "Shall I stop sending?", "Stop sending / Going off the air."},
            {"QRU", "Have you anything for me?", "I have nothing for you."},
            {"QRV", "Are you ready?", "I am ready to receive/transmit."},
            {"QRX", "When will you call me again?", "Please wait / Stand by until ..."},
            {"QRZ", "Who is calling me?", "You are being called by ..."},
            {"QSA", "What is the strength of my signals?", "Signal strength is 1 (weak) to 5 (very strong)."},
            {"QSB", "Are my signals fading?", "Your signals are fading."},
            {"QSL", "Can you acknowledge receipt?", "I acknowledge receipt / Confirmed."},
            {"QSO", "Can you communicate with ... directly?", "I can communicate (a two-way radio contact)."},
            {"QSP", "Will you relay to ...?", "I will relay a message to ..."},
            {"QSY", "Shall I change frequency?", "Change transmission to another frequency."},
            {"QTH", "What is your position / location?", "My location is ..."},
            {"QTR", "What is the correct time?", "The correct time is ... UTC."}
    };

    // Common CW Prosigns & Abbreviations
    private static final String[][] CW_EXTRAS = new String[][]{
            {"CQ", "Calling any station (general call)"},
            {"DE", "From / This is (used before callsign)"},
            {"K", "Over / Go ahead and transmit"},
            {"KN", "Over to named station only"},
            {"AR", "End of message (.-.-.)"},
            {"SK", "End of contact / Silent Key (...-.-)"},
            {"73", "Best regards"},
            {"88", "Love and kisses"},
            {"SOS", "Distress signal (...---...)"}
    };

    private static class HistoryEntry {
        String time;
        String mode;
        String text;

        HistoryEntry(String time, String mode, String text) {
            this.time = time;
            this.mode = mode;
            this.text = text;
        }
    }

    // Root & Tabs
    private LinearLayout rootLayout, tabBarLayout;
    private View divTab1, divTab2, divTab3, divTab4, divTab5, divMainTop;
    private Button btnTabFree, btnTabPractice, btnTabListen, btnTabHistory, btnTabQCodes, btnTabSettings;
    private View indTabFree, indTabPractice, indTabListen, indTabHistory, indTabQCodes, indTabSettings;

    // Live Morse Bar
    private LinearLayout layoutLiveMorse;
    private TextView tvLiveHeader, tvLiveHint, tvLiveMorse;

    // Middle Screens
    private LinearLayout layoutFreeKey, layoutPractice, layoutListen, layoutHistory, layoutQCodes;
    private ScrollView layoutSettings;

    // Free Key Views
    private View divFree;
    private TextView tvFreeHeader, tvDecodedText;
    private ScrollView scrollDecoded;
    private Button btnFreePlay, btnFreeCopy, btnFreeSpace, btnFreeBksp, btnFreeSave, btnFreeClear;

    // Practice Views
    private View divPractice;
    private TextView tvStreak, tvTargetLabel, tvTargetWord, tvInputLabel, tvPracticeInput, tvPracticeFeedback;
    private Button btnPracticeFilter, btnWordSource, btnPracticePlay, btnClearPractice, btnSkipWord;

    // Listen Views
    private LinearLayout layoutListenWpmBar;
    private View divListen;
    private TextView tvListenStreak, tvListenWpm, tvListenStatus, tvListenDisplay, tvListenFeedback;
    private Button btnListenMode, btnListenFilter, btnListenSource, btnListenPlay, btnListenCheck, btnListenReveal;
    private SeekBar sbListenWpm;
    private EditText etListenAnswer;

    // History Views
    private View divHistory;
    private TextView tvHistoryCount;
    private Button btnClearHistory;
    private LinearLayout containerHistory;

    // Reference Views
    private Button btnSubQCodes, btnSubMorse;
    private EditText etSearchRef;
    private TextView tvRefHint;
    private LinearLayout containerRef;

    // Settings Views
    private TextView tvSetSecAudio, tvToneFreq, tvSetSecKeyer, tvSetSpeedLabel, tvSetSecTheme, tvSetSecDict;
    private LinearLayout cardSetAudio, cardSetKeyer, cardSetTheme, cardSetDict;
    private Button btnTestTone, btnKeyerStraight, btnKeyerIambic, btnWpm10, btnWpm15, btnWpm20;
    private Button btnThemeDark, btnThemeLight, btnSetDictSource, btnSetFilters;
    private SeekBar sbToneFreq;
    private CheckBox cbVibrate, cbSwapPaddles;

    // Bottom Keyers
    private Button btnMorseKey;
    private LinearLayout layoutIambicPaddles;
    private Button btnPaddleLeft, btnPaddleRight;

    // AudioTrack CW Engine & Non-blocking Vibrator
    private final Object audioMonitor = new Object();
    private volatile boolean audioLoopRunning = false;
    private volatile boolean toneActive = false;
    private volatile int toneFrequencyHz = DEFAULT_FREQ_HZ;
    private Thread audioThread;

    private final ExecutorService vibratorExecutor = Executors.newSingleThreadExecutor();
    private Vibrator vibrator;
    private SharedPreferences prefs;

    // Dynamic Theme Colors
    private boolean isDarkMode = true;
    private int cAccentBlue, cAmber, cGreen, cRed, cPrimaryText, cSecondaryText;
    private int cPanelBg, cSubBg, cRowBg, cDivider, cNeutralBtnBg, cNeutralBtnText;
    private int cBlueBtnBg, cRedBtnBg, cGreenBtnBg, cKeyIdle, cKeyAltIdle, cTabOffText, cTabOffLine;

    // State
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final StringBuilder currentMorseBuffer = new StringBuilder();
    private final StringBuilder freeDecodedBuffer = new StringBuilder();
    private final StringBuilder practiceDecodedBuffer = new StringBuilder();
    private final List<HistoryEntry> historyEntries = new ArrayList<HistoryEntry>();

    private int activeTab = TAB_FREE;
    private int speedIndex = 1;
    private boolean vibrateEnabled = true;
    private boolean iambicMode = false;
    private boolean swapPaddles = false;
    private boolean useCustomWords = false;
    private long customWordCount = 0L;

    // Practice Filters
    private int filterMinLen = 2;
    private int filterMaxLen = 12;
    private char filterStartLetter = 0;

    private int practiceLoadGen = 0;
    private boolean showQCodesSubTab = true;
    private boolean isKeyDown = false;
    private boolean isTransitioningWord = false;
    private String currentTargetWord = "";
    private int streakCount = 0;

    // Iambic Paddle State
    private boolean ditHeld = false;
    private boolean dahHeld = false;
    private boolean ditMemory = false;
    private boolean dahMemory = false;
    private boolean iambicRunning = false;
    private char lastIambicElement = 0;

    // Listen Mode State
    private boolean listenWordMode = true;
    private int listenWpm = DEFAULT_LISTEN_WPM;
    private int listenStreak = 0;
    private int listenLoadGen = 0;
    private String currentListenTarget = "";
    private boolean listenRevealed = false;
    private boolean isListenTransitioning = false;

    // Playback sequencer state
    private final List<int[]> playbackSteps = new ArrayList<int[]>();
    private int playbackIndex = 0;
    private boolean isPlayingAudio = false;
    private Button activePlayButton = null;
    private String activePlayButtonRestLabel = null;

    private final Runnable decodeLetterRunnable = new Runnable() {
        @Override
        public void run() { decodeCurrentSequence(); }
    };

    private final Runnable insertSpaceRunnable = new Runnable() {
        @Override
        public void run() {
            if (activeTab == TAB_FREE && freeDecodedBuffer.length() > 0) {
                char last = freeDecodedBuffer.charAt(freeDecodedBuffer.length() - 1);
                if (last != ' ') {
                    freeDecodedBuffer.append(' ');
                    updateFreeDecodedDisplay();
                }
            }
        }
    };

    private final Runnable loadNextWordRunnable = new Runnable() {
        @Override
        public void run() {
            isTransitioningWord = false;
            loadRandomPracticeWord();
        }
    };

    private final Runnable loadNextListenRunnable = new Runnable() {
        @Override
        public void run() {
            isListenTransitioning = false;
            loadNextListenTarget(true);
        }
    };

    private final Runnable stopPreviewBeepRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isKeyDown && !iambicRunning && !isPlayingAudio) {
                setToneActive(false);
            }
        }
    };

    private final Runnable iambicEndToneRunnable = new Runnable() {
        @Override
        public void run() {
            setToneActive(false);
            cancelVibratorAsync();
        }
    };

    private final Runnable iambicNextRunnable = new Runnable() {
        @Override
        public void run() {
            scheduleNextIambicOrFinish();
        }
    };

    private final Runnable playbackRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isPlayingAudio || playbackIndex >= playbackSteps.size()) {
                stopPlayback();
                return;
            }
            int[] step = playbackSteps.get(playbackIndex++);
            setToneActive(step[0] == 1);
            handler.postDelayed(this, step[1]);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        isDarkMode = prefs.getBoolean("darkMode", true);
        setTheme(isDarkMode ? android.R.style.Theme_Holo_NoActionBar : android.R.style.Theme_Holo_Light_NoActionBar);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);

        loadPreferencesAndData();
        computeThemePalette();
        bindViews();
        setupListeners();

        if (savedInstanceState != null) {
            activeTab = savedInstanceState.getInt("activeTab", TAB_FREE);
            freeDecodedBuffer.append(savedInstanceState.getString("freeDecoded", ""));
            practiceDecodedBuffer.append(savedInstanceState.getString("practiceDecoded", ""));
            currentTargetWord = savedInstanceState.getString("targetWord", "");
            streakCount = savedInstanceState.getInt("streak", 0);
            showQCodesSubTab = savedInstanceState.getBoolean("showQCodesSubTab", true);
            currentListenTarget = savedInstanceState.getString("listenTarget", "");
            listenStreak = savedInstanceState.getInt("listenStreak", 0);
        }

        cbVibrate.setChecked(vibrateEnabled);
        cbSwapPaddles.setChecked(swapPaddles);
        sbToneFreq.setProgress((toneFrequencyHz - MIN_FREQ_HZ) / 10);
        updateToneFreqLabel();
        sbListenWpm.setProgress(listenWpm - MIN_LISTEN_WPM);
        updateListenWpmLabel();
        updateFilterButtons();
        updateWordSourceButtons();
        updateListenModeButton();

        applyThemeToViews();
        updateSpeedSettingsUi();
        updateKeyerSettingsUi();
        updateThemeSettingsUi();
        applyPaddleLabels();
        applyTabUi();
        updateLiveMorseDisplay();
        updateFreeDecodedDisplay();

        if (currentTargetWord.length() == 0) {
            loadRandomPracticeWord();
        } else {
            updatePracticeDisplay();
        }

        if (currentListenTarget.length() == 0) {
            loadNextListenTarget(false);
        } else {
            updateListenCardUi();
        }

        renderHistoryList();
        renderReferenceList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startAudioEngine();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopPlayback();
        stopIambicKeyer();
        handler.removeCallbacks(stopPreviewBeepRunnable);
        setToneActive(false);
        cancelVibratorAsync();
        isKeyDown = false;
        updateStraightKeyVisual(false);
        handler.removeCallbacks(decodeLetterRunnable);
        handler.removeCallbacks(insertSpaceRunnable);
        handler.removeCallbacks(loadNextWordRunnable);
        handler.removeCallbacks(loadNextListenRunnable);
        isTransitioningWord = false;
        isListenTransitioning = false;
        stopAudioEngine();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        vibratorExecutor.shutdown();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("activeTab", activeTab);
        outState.putString("freeDecoded", freeDecodedBuffer.toString());
        outState.putString("practiceDecoded", practiceDecodedBuffer.toString());
        outState.putString("targetWord", currentTargetWord);
        outState.putInt("streak", streakCount);
        outState.putBoolean("showQCodesSubTab", showQCodesSubTab);
        outState.putString("listenTarget", currentListenTarget);
        outState.putInt("listenStreak", listenStreak);
    }

    private void loadPreferencesAndData() {
        speedIndex = prefs.getInt("speedIndex", 1);
        if (speedIndex < 0 || speedIndex >= SPEED_WPMS.length) speedIndex = 1;

        vibrateEnabled = prefs.getBoolean("vibrateEnabled", true);
        iambicMode = prefs.getBoolean("iambicMode", false);
        swapPaddles = prefs.getBoolean("swapPaddles", false);

        toneFrequencyHz = prefs.getInt("toneFrequencyHz", DEFAULT_FREQ_HZ);
        if (toneFrequencyHz < MIN_FREQ_HZ || toneFrequencyHz > 1200) toneFrequencyHz = DEFAULT_FREQ_HZ;

        listenWpm = prefs.getInt("listenWpm", DEFAULT_LISTEN_WPM);
        if (listenWpm < MIN_LISTEN_WPM || listenWpm > 35) listenWpm = DEFAULT_LISTEN_WPM;
        listenWordMode = prefs.getBoolean("listenWordMode", true);

        filterMinLen = prefs.getInt("filterMinLen", 2);
        filterMaxLen = prefs.getInt("filterMaxLen", 12);
        if (filterMinLen < 2 || filterMinLen > 12) filterMinLen = 2;
        if (filterMaxLen < filterMinLen || filterMaxLen > 12) filterMaxLen = 12;

        String startStr = prefs.getString("filterStartLetter", "");
        filterStartLetter = (startStr.length() == 1 && startStr.charAt(0) >= 'A' && startStr.charAt(0) <= 'Z')
                ? startStr.charAt(0) : 0;

        customWordCount = prefs.getLong("customWordCount", 0L);
        useCustomWords = prefs.getBoolean("useCustomWords", false);
        if (useCustomWords && !hasCustomWordsFile()) useCustomWords = false;

        loadHistoryFromPrefs();
    }

    private void computeThemePalette() {
        if (isDarkMode) {
            cAccentBlue = Color.parseColor("#33B5E5");
            cAmber = Color.parseColor("#FFBB33");
            cGreen = Color.parseColor("#99CC00");
            cRed = Color.parseColor("#FF4444");
            cPrimaryText = Color.parseColor("#FFFFFF");
            cSecondaryText = Color.parseColor("#AAAAAA");
            cPanelBg = Color.parseColor("#141414");
            cSubBg = Color.parseColor("#0B0B0B");
            cRowBg = Color.parseColor("#1B1B1B");
            cDivider = Color.parseColor("#282828");
            cNeutralBtnBg = Color.parseColor("#222222");
            cNeutralBtnText = Color.parseColor("#EEEEEE");
            cBlueBtnBg = Color.parseColor("#1E2B30");
            cRedBtnBg = Color.parseColor("#2D1B1B");
            cGreenBtnBg = Color.parseColor("#19301A");
            cKeyIdle = Color.parseColor("#007799");
            cKeyAltIdle = Color.parseColor("#005577");
            cTabOffText = Color.parseColor("#888888");
            cTabOffLine = Color.parseColor("#222222");
        } else {
            cAccentBlue = Color.parseColor("#0099CC");
            cAmber = Color.parseColor("#D98200");
            cGreen = Color.parseColor("#558B00");
            cRed = Color.parseColor("#CC0000");
            cPrimaryText = Color.parseColor("#111111");
            cSecondaryText = Color.parseColor("#555555");
            cPanelBg = Color.parseColor("#FFFFFF");
            cSubBg = Color.parseColor("#ECECEC");
            cRowBg = Color.parseColor("#F5F5F5");
            cDivider = Color.parseColor("#D0D0D0");
            cNeutralBtnBg = Color.parseColor("#E0E0E0");
            cNeutralBtnText = Color.parseColor("#111111");
            cBlueBtnBg = Color.parseColor("#D9EFF7");
            cRedBtnBg = Color.parseColor("#F7DCDC");
            cGreenBtnBg = Color.parseColor("#E3F2D6");
            cKeyIdle = Color.parseColor("#0099CC");
            cKeyAltIdle = Color.parseColor("#0077AA");
            cTabOffText = Color.parseColor("#666666");
            cTabOffLine = Color.parseColor("#CCCCCC");
        }
    }

    private void bindViews() {
        rootLayout = (LinearLayout) findViewById(R.id.rootLayout);
        tabBarLayout = (LinearLayout) findViewById(R.id.tabBarLayout);
        divTab1 = findViewById(R.id.divTab1);
        divTab2 = findViewById(R.id.divTab2);
        divTab3 = findViewById(R.id.divTab3);
        divTab4 = findViewById(R.id.divTab4);
        divTab5 = findViewById(R.id.divTab5);
        divMainTop = findViewById(R.id.divMainTop);

        btnTabFree = (Button) findViewById(R.id.btnTabFree);
        btnTabPractice = (Button) findViewById(R.id.btnTabPractice);
        btnTabListen = (Button) findViewById(R.id.btnTabListen);
        btnTabHistory = (Button) findViewById(R.id.btnTabHistory);
        btnTabQCodes = (Button) findViewById(R.id.btnTabQCodes);
        btnTabSettings = (Button) findViewById(R.id.btnTabSettings);

        indTabFree = findViewById(R.id.indTabFree);
        indTabPractice = findViewById(R.id.indTabPractice);
        indTabListen = findViewById(R.id.indTabListen);
        indTabHistory = findViewById(R.id.indTabHistory);
        indTabQCodes = findViewById(R.id.indTabQCodes);
        indTabSettings = findViewById(R.id.indTabSettings);

        layoutLiveMorse = (LinearLayout) findViewById(R.id.layoutLiveMorse);
        tvLiveHeader = (TextView) findViewById(R.id.tvLiveHeader);
        tvLiveHint = (TextView) findViewById(R.id.tvLiveHint);
        tvLiveMorse = (TextView) findViewById(R.id.tvLiveMorse);

        layoutFreeKey = (LinearLayout) findViewById(R.id.layoutFreeKey);
        layoutPractice = (LinearLayout) findViewById(R.id.layoutPractice);
        layoutListen = (LinearLayout) findViewById(R.id.layoutListen);
        layoutHistory = (LinearLayout) findViewById(R.id.layoutHistory);
        layoutQCodes = (LinearLayout) findViewById(R.id.layoutQCodes);
        layoutSettings = (ScrollView) findViewById(R.id.layoutSettings);

        divFree = findViewById(R.id.divFree);
        tvFreeHeader = (TextView) findViewById(R.id.tvFreeHeader);
        scrollDecoded = (ScrollView) findViewById(R.id.scrollDecoded);
        tvDecodedText = (TextView) findViewById(R.id.tvDecodedText);
        btnFreePlay = (Button) findViewById(R.id.btnFreePlay);
        btnFreeCopy = (Button) findViewById(R.id.btnFreeCopy);
        btnFreeSpace = (Button) findViewById(R.id.btnFreeSpace);
        btnFreeBksp = (Button) findViewById(R.id.btnFreeBksp);
        btnFreeSave = (Button) findViewById(R.id.btnFreeSave);
        btnFreeClear = (Button) findViewById(R.id.btnFreeClear);

        divPractice = findViewById(R.id.divPractice);
        tvStreak = (TextView) findViewById(R.id.tvStreak);
        tvTargetLabel = (TextView) findViewById(R.id.tvTargetLabel);
        tvTargetWord = (TextView) findViewById(R.id.tvTargetWord);
        tvInputLabel = (TextView) findViewById(R.id.tvInputLabel);
        tvPracticeInput = (TextView) findViewById(R.id.tvPracticeInput);
        tvPracticeFeedback = (TextView) findViewById(R.id.tvPracticeFeedback);
        btnPracticeFilter = (Button) findViewById(R.id.btnPracticeFilter);
        btnWordSource = (Button) findViewById(R.id.btnWordSource);
        btnPracticePlay = (Button) findViewById(R.id.btnPracticePlay);
        btnClearPractice = (Button) findViewById(R.id.btnClearPractice);
        btnSkipWord = (Button) findViewById(R.id.btnSkipWord);

        layoutListenWpmBar = (LinearLayout) findViewById(R.id.layoutListenWpmBar);
        divListen = findViewById(R.id.divListen);
        tvListenStreak = (TextView) findViewById(R.id.tvListenStreak);
        tvListenWpm = (TextView) findViewById(R.id.tvListenWpm);
        tvListenStatus = (TextView) findViewById(R.id.tvListenStatus);
        tvListenDisplay = (TextView) findViewById(R.id.tvListenDisplay);
        tvListenFeedback = (TextView) findViewById(R.id.tvListenFeedback);
        btnListenMode = (Button) findViewById(R.id.btnListenMode);
        btnListenFilter = (Button) findViewById(R.id.btnListenFilter);
        btnListenSource = (Button) findViewById(R.id.btnListenSource);
        sbListenWpm = (SeekBar) findViewById(R.id.sbListenWpm);
        etListenAnswer = (EditText) findViewById(R.id.etListenAnswer);
        btnListenPlay = (Button) findViewById(R.id.btnListenPlay);
        btnListenCheck = (Button) findViewById(R.id.btnListenCheck);
        btnListenReveal = (Button) findViewById(R.id.btnListenReveal);

        divHistory = findViewById(R.id.divHistory);
        tvHistoryCount = (TextView) findViewById(R.id.tvHistoryCount);
        btnClearHistory = (Button) findViewById(R.id.btnClearHistory);
        containerHistory = (LinearLayout) findViewById(R.id.containerHistory);

        btnSubQCodes = (Button) findViewById(R.id.btnSubQCodes);
        btnSubMorse = (Button) findViewById(R.id.btnSubMorse);
        etSearchRef = (EditText) findViewById(R.id.etSearchRef);
        tvRefHint = (TextView) findViewById(R.id.tvRefHint);
        containerRef = (LinearLayout) findViewById(R.id.containerRef);

        tvSetSecAudio = (TextView) findViewById(R.id.tvSetSecAudio);
        tvToneFreq = (TextView) findViewById(R.id.tvToneFreq);
        tvSetSecKeyer = (TextView) findViewById(R.id.tvSetSecKeyer);
        tvSetSpeedLabel = (TextView) findViewById(R.id.tvSetSpeedLabel);
        tvSetSecTheme = (TextView) findViewById(R.id.tvSetSecTheme);
        tvSetSecDict = (TextView) findViewById(R.id.tvSetSecDict);
        cardSetAudio = (LinearLayout) findViewById(R.id.cardSetAudio);
        cardSetKeyer = (LinearLayout) findViewById(R.id.cardSetKeyer);
        cardSetTheme = (LinearLayout) findViewById(R.id.cardSetTheme);
        cardSetDict = (LinearLayout) findViewById(R.id.cardSetDict);
        btnTestTone = (Button) findViewById(R.id.btnTestTone);
        sbToneFreq = (SeekBar) findViewById(R.id.sbToneFreq);
        cbVibrate = (CheckBox) findViewById(R.id.cbVibrate);
        btnKeyerStraight = (Button) findViewById(R.id.btnKeyerStraight);
        btnKeyerIambic = (Button) findViewById(R.id.btnKeyerIambic);
        cbSwapPaddles = (CheckBox) findViewById(R.id.cbSwapPaddles);
        btnWpm10 = (Button) findViewById(R.id.btnWpm10);
        btnWpm15 = (Button) findViewById(R.id.btnWpm15);
        btnWpm20 = (Button) findViewById(R.id.btnWpm20);
        btnThemeDark = (Button) findViewById(R.id.btnThemeDark);
        btnThemeLight = (Button) findViewById(R.id.btnThemeLight);
        btnSetDictSource = (Button) findViewById(R.id.btnSetDictSource);
        btnSetFilters = (Button) findViewById(R.id.btnSetFilters);

        btnMorseKey = (Button) findViewById(R.id.btnMorseKey);
        layoutIambicPaddles = (LinearLayout) findViewById(R.id.layoutIambicPaddles);
        btnPaddleLeft = (Button) findViewById(R.id.btnPaddleLeft);
        btnPaddleRight = (Button) findViewById(R.id.btnPaddleRight);

        btnMorseKey.setSoundEffectsEnabled(false);
        btnMorseKey.setHapticFeedbackEnabled(false);
        btnPaddleLeft.setSoundEffectsEnabled(false);
        btnPaddleLeft.setHapticFeedbackEnabled(false);
        btnPaddleRight.setSoundEffectsEnabled(false);
        btnPaddleRight.setHapticFeedbackEnabled(false);
    }

    private void applyThemeToViews() {
        rootLayout.setBackgroundColor(isDarkMode ? Color.BLACK : Color.parseColor("#E5E5E5"));
        tabBarLayout.setBackgroundColor(isDarkMode ? Color.parseColor("#111111") : Color.parseColor("#F5F5F5"));

        divTab1.setBackgroundColor(cDivider);
        divTab2.setBackgroundColor(cDivider);
        divTab3.setBackgroundColor(cDivider);
        divTab4.setBackgroundColor(cDivider);
        divTab5.setBackgroundColor(cDivider);
        divMainTop.setBackgroundColor(cDivider);

        layoutLiveMorse.setBackgroundColor(cPanelBg);
        tvLiveHeader.setTextColor(cAccentBlue);
        tvLiveMorse.setTextColor(cAmber);

        layoutFreeKey.setBackgroundColor(cPanelBg);
        tvFreeHeader.setTextColor(cAccentBlue);
        divFree.setBackgroundColor(cDivider);
        tvDecodedText.setTextColor(cPrimaryText);
        tvDecodedText.setHintTextColor(cSecondaryText);
        btnFreePlay.setBackgroundColor(cBlueBtnBg);
        btnFreePlay.setTextColor(cAccentBlue);
        btnFreeCopy.setBackgroundColor(cNeutralBtnBg);
        btnFreeCopy.setTextColor(cNeutralBtnText);
        btnFreeSpace.setBackgroundColor(cNeutralBtnBg);
        btnFreeSpace.setTextColor(cNeutralBtnText);
        btnFreeBksp.setBackgroundColor(cNeutralBtnBg);
        btnFreeBksp.setTextColor(cNeutralBtnText);
        btnFreeSave.setBackgroundColor(cGreenBtnBg);
        btnFreeSave.setTextColor(cGreen);
        btnFreeClear.setBackgroundColor(cRedBtnBg);
        btnFreeClear.setTextColor(cRed);

        layoutPractice.setBackgroundColor(cPanelBg);
        divPractice.setBackgroundColor(cDivider);
        tvStreak.setTextColor(cGreen);
        btnPracticeFilter.setBackgroundColor(cNeutralBtnBg);
        btnPracticeFilter.setTextColor(cAmber);
        btnWordSource.setBackgroundColor(cBlueBtnBg);
        btnWordSource.setTextColor(cAccentBlue);
        tvTargetLabel.setTextColor(cSecondaryText);
        tvTargetWord.setTextColor(cPrimaryText);
        tvInputLabel.setTextColor(cSecondaryText);
        tvPracticeInput.setTextColor(cAccentBlue);
        tvPracticeInput.setHintTextColor(cSecondaryText);
        btnPracticePlay.setBackgroundColor(cBlueBtnBg);
        btnPracticePlay.setTextColor(cAccentBlue);
        btnClearPractice.setBackgroundColor(cRedBtnBg);
        btnClearPractice.setTextColor(cRed);
        btnSkipWord.setBackgroundColor(cNeutralBtnBg);
        btnSkipWord.setTextColor(cNeutralBtnText);

        layoutListen.setBackgroundColor(cPanelBg);
        tvListenStreak.setTextColor(cGreen);
        btnListenMode.setBackgroundColor(isDarkMode ? Color.parseColor("#006688") : Color.parseColor("#0099CC"));
        btnListenFilter.setBackgroundColor(cNeutralBtnBg);
        btnListenFilter.setTextColor(cAmber);
        btnListenSource.setBackgroundColor(cBlueBtnBg);
        btnListenSource.setTextColor(cAccentBlue);
        layoutListenWpmBar.setBackgroundColor(cSubBg);
        tvListenWpm.setTextColor(cAccentBlue);
        divListen.setBackgroundColor(cDivider);
        tvListenStatus.setTextColor(cSecondaryText);
        tvListenDisplay.setTextColor(cAmber);
        etListenAnswer.setBackgroundColor(cSubBg);
        etListenAnswer.setTextColor(cPrimaryText);
        etListenAnswer.setHintTextColor(cSecondaryText);
        btnListenPlay.setBackgroundColor(cBlueBtnBg);
        btnListenPlay.setTextColor(cAccentBlue);
        btnListenCheck.setBackgroundColor(cGreenBtnBg);
        btnListenCheck.setTextColor(cGreen);
        btnListenReveal.setBackgroundColor(cNeutralBtnBg);
        btnListenReveal.setTextColor(cNeutralBtnText);

        layoutHistory.setBackgroundColor(cPanelBg);
        tvHistoryCount.setTextColor(cAccentBlue);
        btnClearHistory.setBackgroundColor(cRedBtnBg);
        btnClearHistory.setTextColor(cRed);
        divHistory.setBackgroundColor(cDivider);

        layoutQCodes.setBackgroundColor(cPanelBg);
        etSearchRef.setBackgroundColor(cSubBg);
        etSearchRef.setTextColor(cPrimaryText);
        etSearchRef.setHintTextColor(cSecondaryText);
        tvRefHint.setTextColor(cSecondaryText);

        layoutSettings.setBackgroundColor(cPanelBg);
        tvSetSecAudio.setTextColor(cAccentBlue);
        tvSetSecKeyer.setTextColor(cAccentBlue);
        tvSetSecTheme.setTextColor(cAccentBlue);
        tvSetSecDict.setTextColor(cAccentBlue);
        cardSetAudio.setBackgroundColor(cRowBg);
        cardSetKeyer.setBackgroundColor(cRowBg);
        cardSetTheme.setBackgroundColor(cRowBg);
        cardSetDict.setBackgroundColor(cRowBg);
        tvToneFreq.setTextColor(cAmber);
        btnTestTone.setBackgroundColor(cBlueBtnBg);
        btnTestTone.setTextColor(cAccentBlue);
        cbVibrate.setTextColor(cPrimaryText);
        cbSwapPaddles.setTextColor(cPrimaryText);
        tvSetSpeedLabel.setTextColor(cSecondaryText);
        btnSetDictSource.setBackgroundColor(cBlueBtnBg);
        btnSetDictSource.setTextColor(cAccentBlue);
        btnSetFilters.setBackgroundColor(cNeutralBtnBg);
        btnSetFilters.setTextColor(cAmber);

        updateStraightKeyVisual(false);
        updatePaddleVisual(true, false);
        updatePaddleVisual(false, false);
    }

    private void setupListeners() {
        btnTabFree.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchTab(TAB_FREE); }
        });
        btnTabPractice.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchTab(TAB_PRACTICE); }
        });
        btnTabListen.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchTab(TAB_LISTEN); }
        });
        btnTabHistory.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchTab(TAB_HISTORY); }
        });
        btnTabQCodes.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchTab(TAB_QCODES); }
        });
        btnTabSettings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchTab(TAB_SETTINGS); }
        });

        // SETTINGS LISTENERS
        sbToneFreq.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                toneFrequencyHz = MIN_FREQ_HZ + (progress * 10);
                updateToneFreqLabel();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                prefs.edit().putInt("toneFrequencyHz", toneFrequencyHz).apply();
                playPreviewBeep();
            }
        });

        btnTestTone.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { playPreviewBeep(); }
        });

        cbVibrate.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                vibrateEnabled = isChecked;
                prefs.edit().putBoolean("vibrateEnabled", isChecked).apply();
                if (!isChecked) cancelVibratorAsync();
            }
        });

        btnKeyerStraight.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setKeyerMode(false);
            }
        });

        btnKeyerIambic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setKeyerMode(true);
            }
        });

        cbSwapPaddles.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                swapPaddles = isChecked;
                prefs.edit().putBoolean("swapPaddles", isChecked).apply();
                applyPaddleLabels();
            }
        });

        btnWpm10.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setKeyingSpeed(0); }
        });
        btnWpm15.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setKeyingSpeed(1); }
        });
        btnWpm20.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setKeyingSpeed(2); }
        });

        btnThemeDark.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchHoloTheme(true); }
        });
        btnThemeLight.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { switchHoloTheme(false); }
        });

        btnSetDictSource.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWordSourceDialog(); }
        });
        btnSetFilters.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPracticeFiltersDialog(); }
        });

        // FREE KEY LISTENERS
        btnFreePlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isPlayingAudio) stopPlayback();
                else playMorseForText(freeDecodedBuffer.toString(), PLAYBACK_UNITS[speedIndex], btnFreePlay, "PLAY");
            }
        });

        btnFreeCopy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String msg = freeDecodedBuffer.toString().trim();
                if (msg.length() == 0) showToast("Nothing to copy");
                else copyToClipboard(msg);
            }
        });

        btnFreeSpace.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                if (currentMorseBuffer.length() > 0) decodeCurrentSequence();
                freeDecodedBuffer.append(' ');
                updateFreeDecodedDisplay();
            }
        });

        btnFreeBksp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                if (currentMorseBuffer.length() > 0) {
                    currentMorseBuffer.deleteCharAt(currentMorseBuffer.length() - 1);
                    updateLiveMorseDisplay();
                } else if (freeDecodedBuffer.length() > 0) {
                    freeDecodedBuffer.deleteCharAt(freeDecodedBuffer.length() - 1);
                    updateFreeDecodedDisplay();
                }
            }
        });

        btnFreeSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                if (currentMorseBuffer.length() > 0) decodeCurrentSequence();
                String msg = freeDecodedBuffer.toString().trim();
                if (msg.length() == 0) {
                    showToast("Type a message first");
                    return;
                }
                addHistoryEntry("FREE", msg);
                showToast("Saved to History");
            }
        });

        btnFreeClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopPlayback();
                stopIambicKeyer();
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                currentMorseBuffer.setLength(0);
                freeDecodedBuffer.setLength(0);
                updateLiveMorseDisplay();
                updateFreeDecodedDisplay();
            }
        });

        // PRACTICE LISTENERS
        btnPracticeFilter.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPracticeFiltersDialog(); }
        });
        btnWordSource.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWordSourceDialog(); }
        });
        btnPracticePlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isPlayingAudio) stopPlayback();
                else playMorseForText(currentTargetWord, PLAYBACK_UNITS[speedIndex], btnPracticePlay, "HEAR WORD");
            }
        });
        btnClearPractice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isTransitioningWord) return;
                stopIambicKeyer();
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                currentMorseBuffer.setLength(0);
                practiceDecodedBuffer.setLength(0);
                tvPracticeFeedback.setText("");
                updateLiveMorseDisplay();
                updatePracticeDisplay();
            }
        });
        btnSkipWord.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopPlayback();
                stopIambicKeyer();
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                handler.removeCallbacks(loadNextWordRunnable);
                isTransitioningWord = false;
                streakCount = 0;
                currentMorseBuffer.setLength(0);
                updateLiveMorseDisplay();
                loadRandomPracticeWord();
            }
        });

        // LISTEN PRACTICE LISTENERS
        btnListenMode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listenWordMode = !listenWordMode;
                prefs.edit().putBoolean("listenWordMode", listenWordMode).apply();
                updateListenModeButton();
                loadNextListenTarget(true);
            }
        });
        btnListenFilter.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPracticeFiltersDialog(); }
        });
        btnListenSource.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWordSourceDialog(); }
        });
        sbListenWpm.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                listenWpm = MIN_LISTEN_WPM + progress;
                updateListenWpmLabel();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                prefs.edit().putInt("listenWpm", listenWpm).apply();
            }
        });
        btnListenPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isPlayingAudio) stopPlayback();
                else playListenTarget();
            }
        });
        btnListenCheck.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { checkListenAnswer(); }
        });
        btnListenReveal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isListenTransitioning) return;
                if (!listenRevealed) {
                    listenRevealed = true;
                    listenStreak = 0;
                    tvListenStreak.setText("STREAK: 0");
                    tvListenDisplay.setText(currentListenTarget);
                    tvListenDisplay.setTextColor(cAccentBlue);
                    tvListenFeedback.setTextColor(cAmber);
                    tvListenFeedback.setText(encodeToMorsePreview(currentListenTarget));
                    btnListenReveal.setText("NEXT");
                } else {
                    loadNextListenTarget(true);
                }
            }
        });
        etListenAnswer.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                        && event.getAction() == KeyEvent.ACTION_DOWN)) {
                    checkListenAnswer();
                    return true;
                }
                return false;
            }
        });

        // HISTORY & REFERENCE LISTENERS
        btnClearHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (historyEntries.isEmpty()) return;
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Clear History")
                        .setMessage("Delete all saved Morse transmissions?")
                        .setPositiveButton("Clear", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                historyEntries.clear();
                                saveHistoryToPrefs();
                                renderHistoryList();
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });
        btnSubQCodes.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showQCodesSubTab = true; renderReferenceList(); }
        });
        btnSubMorse.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showQCodesSubTab = false; renderReferenceList(); }
        });
        etSearchRef.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderReferenceList(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        // STRAIGHT MORSE KEY (KERNEL TIMESTAMP + ZERO-LAG)
        btnMorseKey.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                    if (!isKeyDown && !isTransitioningWord) {
                        stopPlayback();
                        handler.removeCallbacks(stopPreviewBeepRunnable);
                        isKeyDown = true;
                        handler.removeCallbacks(decodeLetterRunnable);
                        handler.removeCallbacks(insertSpaceRunnable);
                        setToneActive(true);
                        startVibrateAsync();
                        updateStraightKeyVisual(true);
                    }
                    return true;
                } else if (action == MotionEvent.ACTION_UP) {
                    if (isKeyDown) {
                        isKeyDown = false;
                        setToneActive(false);
                        cancelVibratorAsync();
                        updateStraightKeyVisual(false);

                        long duration = event.getEventTime() - event.getDownTime();
                        char symbol = (duration < DOT_THRESHOLDS[speedIndex]) ? '.' : '-';
                        currentMorseBuffer.append(symbol);
                        updateLiveMorseDisplay();

                        handler.postDelayed(decodeLetterRunnable, LETTER_GAPS[speedIndex]);
                        handler.postDelayed(insertSpaceRunnable, WORD_GAPS[speedIndex]);
                    }
                    return true;
                } else if (action == MotionEvent.ACTION_CANCEL) {
                    if (isKeyDown) {
                        isKeyDown = false;
                        setToneActive(false);
                        cancelVibratorAsync();
                        updateStraightKeyVisual(false);
                    }
                    return true;
                }
                return false;
            }
        });

        // DUAL IAMBIC PADDLES (MULTI-TOUCH + ZERO-LAG)
        btnPaddleLeft.setOnTouchListener(createPaddleTouchListener(true));
        btnPaddleRight.setOnTouchListener(createPaddleTouchListener(false));
    }

    private View.OnTouchListener createPaddleTouchListener(final boolean isLeftPaddle) {
        return new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int action = event.getActionMasked();
                boolean isDit = isLeftPaddle ? !swapPaddles : swapPaddles;

                if (action == MotionEvent.ACTION_DOWN) {
                    if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                    if (!isTransitioningWord) {
                        stopPlayback();
                        handler.removeCallbacks(stopPreviewBeepRunnable);
                        handler.removeCallbacks(decodeLetterRunnable);
                        handler.removeCallbacks(insertSpaceRunnable);

                        if (isDit) {
                            ditHeld = true;
                            ditMemory = true;
                        } else {
                            dahHeld = true;
                            dahMemory = true;
                        }
                        updatePaddleVisual(isLeftPaddle, true);

                        if (!iambicRunning) {
                            scheduleNextIambicOrFinish();
                        }
                    }
                    return true;
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    if (isDit) {
                        ditHeld = false;
                    } else {
                        dahHeld = false;
                    }
                    updatePaddleVisual(isLeftPaddle, false);
                    return true;
                }
                return false;
            }
        };
    }

    private void scheduleNextIambicOrFinish() {
        char next = 0;
        if (lastIambicElement == '.') {
            if (dahHeld || dahMemory) {
                next = '-';
                dahMemory = false;
            } else if (ditHeld || ditMemory) {
                next = '.';
                ditMemory = false;
            }
        } else if (lastIambicElement == '-') {
            if (ditHeld || ditMemory) {
                next = '.';
                ditMemory = false;
            } else if (dahHeld || dahMemory) {
                next = '-';
                dahMemory = false;
            }
        } else {
            if (ditHeld || ditMemory) {
                next = '.';
                ditMemory = false;
            } else if (dahHeld || dahMemory) {
                next = '-';
                dahMemory = false;
            }
        }

        if (next == 0) {
            iambicRunning = false;
            lastIambicElement = 0;
            if (currentMorseBuffer.length() > 0) {
                long unitMs = PLAYBACK_UNITS[speedIndex];
                long decodeDelay = Math.max(200L, LETTER_GAPS[speedIndex] - unitMs);
                handler.postDelayed(decodeLetterRunnable, decodeDelay);
                handler.postDelayed(insertSpaceRunnable, WORD_GAPS[speedIndex]);
            }
            return;
        }

        iambicRunning = true;
        lastIambicElement = next;
        currentMorseBuffer.append(next);
        updateLiveMorseDisplay();

        int unitMs = PLAYBACK_UNITS[speedIndex];
        int toneMs = (next == '.') ? unitMs : (unitMs * 3);

        setToneActive(true);
        startVibrateAsync();
        handler.postDelayed(iambicEndToneRunnable, toneMs);
        handler.postDelayed(iambicNextRunnable, toneMs + unitMs);
    }

    private void stopIambicKeyer() {
        ditHeld = false;
        dahHeld = false;
        ditMemory = false;
        dahMemory = false;
        iambicRunning = false;
        lastIambicElement = 0;
        handler.removeCallbacks(iambicEndToneRunnable);
        handler.removeCallbacks(iambicNextRunnable);
        setToneActive(false);
        cancelVibratorAsync();
        updatePaddleVisual(true, false);
        updatePaddleVisual(false, false);
    }

    private void playPreviewBeep() {
        if (!isKeyDown && !iambicRunning && !isPlayingAudio) {
            handler.removeCallbacks(stopPreviewBeepRunnable);
            setToneActive(true);
            handler.postDelayed(stopPreviewBeepRunnable, 130L);
        }
    }

    private void setKeyerMode(boolean iambic) {
        if (iambicMode == iambic) return;
        stopIambicKeyer();
        isKeyDown = false;
        setToneActive(false);
        cancelVibratorAsync();
        iambicMode = iambic;
        prefs.edit().putBoolean("iambicMode", iambic).apply();
        updateKeyerSettingsUi();
        applyTabUi();
    }

    private void setKeyingSpeed(int newIndex) {
        speedIndex = newIndex;
        prefs.edit().putInt("speedIndex", speedIndex).apply();
        updateSpeedSettingsUi();
    }

    private void switchHoloTheme(boolean dark) {
        if (isDarkMode == dark) return;
        prefs.edit().putBoolean("darkMode", dark).apply();
        recreate();
    }

    private void switchTab(int newTab) {
        if (activeTab == newTab) return;
        stopPlayback();
        stopIambicKeyer();
        handler.removeCallbacks(decodeLetterRunnable);
        handler.removeCallbacks(insertSpaceRunnable);
        handler.removeCallbacks(loadNextWordRunnable);
        handler.removeCallbacks(loadNextListenRunnable);
        isTransitioningWord = false;
        isListenTransitioning = false;
        currentMorseBuffer.setLength(0);
        updateLiveMorseDisplay();

        activeTab = newTab;
        applyTabUi();
        if (activeTab == TAB_HISTORY) {
            renderHistoryList();
        } else if (activeTab == TAB_LISTEN && !listenRevealed) {
            playListenTarget();
        }
    }

    private void applyTabUi() {
        styleTab(btnTabFree, indTabFree, activeTab == TAB_FREE);
        styleTab(btnTabPractice, indTabPractice, activeTab == TAB_PRACTICE);
        styleTab(btnTabListen, indTabListen, activeTab == TAB_LISTEN);
        styleTab(btnTabHistory, indTabHistory, activeTab == TAB_HISTORY);
        styleTab(btnTabQCodes, indTabQCodes, activeTab == TAB_QCODES);
        styleTab(btnTabSettings, indTabSettings, activeTab == TAB_SETTINGS);

        layoutFreeKey.setVisibility(activeTab == TAB_FREE ? View.VISIBLE : View.GONE);
        layoutPractice.setVisibility(activeTab == TAB_PRACTICE ? View.VISIBLE : View.GONE);
        layoutListen.setVisibility(activeTab == TAB_LISTEN ? View.VISIBLE : View.GONE);
        layoutHistory.setVisibility(activeTab == TAB_HISTORY ? View.VISIBLE : View.GONE);
        layoutQCodes.setVisibility(activeTab == TAB_QCODES ? View.VISIBLE : View.GONE);
        layoutSettings.setVisibility(activeTab == TAB_SETTINGS ? View.VISIBLE : View.GONE);

        boolean showKeyer = (activeTab == TAB_FREE || activeTab == TAB_PRACTICE);
        layoutLiveMorse.setVisibility(showKeyer ? View.VISIBLE : View.GONE);
        btnMorseKey.setVisibility((showKeyer && !iambicMode) ? View.VISIBLE : View.GONE);
        layoutIambicPaddles.setVisibility((showKeyer && iambicMode) ? View.VISIBLE : View.GONE);
    }

    private void styleTab(Button btn, View indicator, boolean active) {
        btn.setTextColor(active ? cAccentBlue : cTabOffText);
        indicator.setBackgroundColor(active ? cAccentBlue : cTabOffLine);
    }

    private void updateSpeedSettingsUi() {
        styleSegmentedButton(btnWpm10, speedIndex == 0);
        styleSegmentedButton(btnWpm15, speedIndex == 1);
        styleSegmentedButton(btnWpm20, speedIndex == 2);

        tvLiveHeader.setText("LIVE KEYING (" + SPEED_WPMS[speedIndex] + " WPM • "
                + (iambicMode ? "IAMBIC" : "STRAIGHT") + ")");
        btnMorseKey.setText("HOLD TO KEY\nDot (< " + DOT_THRESHOLDS[speedIndex]
                + "ms)   |   Dash (>= " + DOT_THRESHOLDS[speedIndex] + "ms)");
    }

    private void updateKeyerSettingsUi() {
        styleSegmentedButton(btnKeyerStraight, !iambicMode);
        styleSegmentedButton(btnKeyerIambic, iambicMode);
        cbSwapPaddles.setVisibility(iambicMode ? View.VISIBLE : View.GONE);
        tvLiveHeader.setText("LIVE KEYING (" + SPEED_WPMS[speedIndex] + " WPM • "
                + (iambicMode ? "IAMBIC" : "STRAIGHT") + ")");
    }

    private void updateThemeSettingsUi() {
        styleSegmentedButton(btnThemeDark, isDarkMode);
        styleSegmentedButton(btnThemeLight, !isDarkMode);
    }

    private void styleSegmentedButton(Button btn, boolean active) {
        if (active) {
            btn.setBackgroundColor(isDarkMode ? Color.parseColor("#006688") : Color.parseColor("#0099CC"));
            btn.setTextColor(Color.WHITE);
        } else {
            btn.setBackgroundColor(cNeutralBtnBg);
            btn.setTextColor(cSecondaryText);
        }
    }

    private void applyPaddleLabels() {
        if (!swapPaddles) {
            btnPaddleLeft.setText("DIT\n( . )");
            btnPaddleRight.setText("DAH\n( - )");
        } else {
            btnPaddleLeft.setText("DAH\n( - )");
            btnPaddleRight.setText("DIT\n( . )");
        }
    }

    private void updateToneFreqLabel() {
        tvToneFreq.setText("TONE FREQUENCY: " + toneFrequencyHz + " Hz");
    }

    private void updateListenWpmLabel() {
        tvListenWpm.setText("PLAY: " + listenWpm + " WPM");
    }

    private void updateFilterButtons() {
        String startLabel = (filterStartLetter == 0) ? "ALL" : String.valueOf(filterStartLetter);
        String label = "LEN:" + filterMinLen + "-" + filterMaxLen + " • " + startLabel;
        btnPracticeFilter.setText(label);
        btnListenFilter.setText(label);
        btnSetFilters.setText("FILTERS (" + label + ")");
    }

    private void updateWordSourceButtons() {
        if (useCustomWords && hasCustomWordsFile()) {
            String compact = formatCompactCount(customWordCount);
            btnWordSource.setText("FILE (" + compact + ")");
            btnListenSource.setText("FILE (" + compact + ")");
            btnSetDictSource.setText("DICT: FILE (" + compact + ")");
        } else {
            btnWordSource.setText("BUILT-IN");
            btnListenSource.setText("BUILT-IN");
            btnSetDictSource.setText("DICT: BUILT-IN");
        }
    }

    private void updateListenModeButton() {
        btnListenMode.setText(listenWordMode ? "MODE: WORD" : "MODE: LETTER");
        btnListenFilter.setVisibility(listenWordMode ? View.VISIBLE : View.GONE);
        btnListenSource.setVisibility(listenWordMode ? View.VISIBLE : View.GONE);
    }

    private String formatCompactCount(long count) {
        if (count >= 1000000L) {
            return String.format(Locale.US, "%.1fM", count / 1000000.0);
        } else if (count >= 1000L) {
            return (count / 1000L) + "K";
        }
        return String.valueOf(count);
    }

    // ================= KEYING DECODER =================

    private void decodeCurrentSequence() {
        if (currentMorseBuffer.length() == 0) return;
        String code = currentMorseBuffer.toString();
        currentMorseBuffer.setLength(0);
        updateLiveMorseDisplay();

        Character decodedChar = MORSE_MAP.get(code);
        char outputChar = (decodedChar != null) ? decodedChar.charValue() : '?';

        if (activeTab == TAB_PRACTICE) {
            handlePracticeLetter(outputChar);
        } else if (activeTab == TAB_FREE) {
            freeDecodedBuffer.append(outputChar);
            updateFreeDecodedDisplay();
        }
    }

    private void handlePracticeLetter(char letter) {
        if (isTransitioningWord || currentTargetWord.length() == 0) return;
        practiceDecodedBuffer.append(letter);
        String typed = practiceDecodedBuffer.toString();

        if (typed.equals(currentTargetWord)) {
            handler.removeCallbacks(insertSpaceRunnable);
            streakCount++;
            isTransitioningWord = true;
            tvPracticeInput.setTextColor(cGreen);
            tvPracticeFeedback.setTextColor(cGreen);
            tvPracticeFeedback.setText("CORRECT!");
            tvStreak.setText("STREAK: " + streakCount);
            tvPracticeInput.setText(typed);

            handler.postDelayed(loadNextWordRunnable, NEXT_WORD_DELAY_MS);
        } else if (currentTargetWord.startsWith(typed)) {
            tvPracticeInput.setTextColor(cAccentBlue);
            tvPracticeFeedback.setText("");
            updatePracticeDisplay();
        } else {
            tvPracticeInput.setTextColor(cRed);
            tvPracticeFeedback.setTextColor(cRed);
            tvPracticeFeedback.setText("Mismatch - tap CLEAR");
            updatePracticeDisplay();
        }
    }

    // ================= LISTEN PRACTICE =================

    private void loadNextListenTarget(final boolean autoPlay) {
        final int gen = ++listenLoadGen;
        listenRevealed = false;
        isListenTransitioning = false;
        etListenAnswer.setText("");
        tvListenFeedback.setText("");
        btnListenReveal.setText("REVEAL");

        if (!listenWordMode) {
            char chosen = pickRandomLetter();
            currentListenTarget = String.valueOf(chosen);
            updateListenCardUi();
            if (autoPlay && activeTab == TAB_LISTEN) {
                playListenTarget();
            }
            return;
        }

        if (!useCustomWords || !hasCustomWordsFile()) {
            String picked = pickBuiltinWordWithFilters(currentListenTarget);
            if (picked == null) {
                picked = pickAnyBuiltinWord(currentListenTarget);
                showToast("No built-in words match filters");
            }
            currentListenTarget = picked;
            updateListenCardUi();
            if (autoPlay && activeTab == TAB_LISTEN) {
                playListenTarget();
            }
            return;
        }

        final File file = getCustomWordsFile();
        final String avoid = currentListenTarget;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String picked = pickFilteredWordFromFile(file, avoid);
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (gen != listenLoadGen) return;
                        if (picked != null && picked.length() > 0) {
                            currentListenTarget = picked;
                        } else {
                            String fallback = pickBuiltinWordWithFilters(avoid);
                            currentListenTarget = (fallback != null) ? fallback : pickAnyBuiltinWord(avoid);
                            showToast("No matching words found for filter");
                        }
                        updateListenCardUi();
                        if (autoPlay && activeTab == TAB_LISTEN) {
                            playListenTarget();
                        }
                    }
                });
            }
        }).start();
    }

    private char pickRandomLetter() {
        if (filterStartLetter != 0) return filterStartLetter;
        char c = LISTEN_LETTERS.charAt(random.nextInt(LISTEN_LETTERS.length()));
        if (currentListenTarget.length() == 1 && currentListenTarget.charAt(0) == c) {
            c = LISTEN_LETTERS.charAt(random.nextInt(LISTEN_LETTERS.length()));
        }
        return c;
    }

    private void updateListenCardUi() {
        tvListenStreak.setText("STREAK: " + listenStreak);
        if (!listenWordMode) {
            tvListenStatus.setText("LISTEN & TYPE THE CHARACTER");
            tvListenDisplay.setText("_");
        } else {
            int len = currentListenTarget.length();
            tvListenStatus.setText("LISTEN & TYPE THE WORD (" + len + " LETTERS)");
            StringBuilder mask = new StringBuilder();
            for (int i = 0; i < len; i++) {
                if (i > 0) mask.append(' ');
                mask.append('_');
            }
            tvListenDisplay.setText(mask.toString());
        }
        tvListenDisplay.setTextColor(cAmber);
    }

    private void playListenTarget() {
        if (currentListenTarget.length() == 0) return;
        int unitMs = Math.max(25, 1200 / listenWpm);
        playMorseForText(currentListenTarget, unitMs, btnListenPlay, "PLAY");
    }

    private void checkListenAnswer() {
        if (isListenTransitioning || currentListenTarget.length() == 0) return;
        String guess = etListenAnswer.getText().toString().trim().toUpperCase(Locale.US);
        if (guess.length() == 0) {
            playListenTarget();
            return;
        }

        if (guess.equals(currentListenTarget)) {
            stopPlayback();
            if (!listenRevealed) listenStreak++;
            isListenTransitioning = true;
            tvListenStreak.setText("STREAK: " + listenStreak);
            tvListenDisplay.setText(currentListenTarget);
            tvListenDisplay.setTextColor(cGreen);
            tvListenFeedback.setTextColor(cGreen);
            tvListenFeedback.setText("CORRECT!  " + encodeToMorsePreview(currentListenTarget));
            handler.postDelayed(loadNextListenRunnable, 1100L);
        } else {
            listenStreak = 0;
            tvListenStreak.setText("STREAK: 0");
            tvListenFeedback.setTextColor(cRed);
            tvListenFeedback.setText("Wrong — tap PLAY to listen again or REVEAL");
        }
    }

    // ================= WORD SELECTION & FILTERS =================

    private void loadRandomPracticeWord() {
        final int gen = ++practiceLoadGen;
        practiceDecodedBuffer.setLength(0);
        tvPracticeInput.setTextColor(cAccentBlue);
        tvPracticeFeedback.setText("");

        if (!useCustomWords || !hasCustomWordsFile()) {
            String picked = pickBuiltinWordWithFilters(currentTargetWord);
            if (picked == null) {
                picked = pickAnyBuiltinWord(currentTargetWord);
                showToast("No built-in words match filter");
            }
            currentTargetWord = picked;
            updatePracticeDisplay();
            return;
        }

        final File file = getCustomWordsFile();
        final String avoid = currentTargetWord;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String picked = pickFilteredWordFromFile(file, avoid);
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (gen != practiceLoadGen) return;
                        if (picked != null && picked.length() > 0) {
                            currentTargetWord = picked;
                        } else {
                            String fallback = pickBuiltinWordWithFilters(avoid);
                            currentTargetWord = (fallback != null) ? fallback : pickAnyBuiltinWord(avoid);
                            showToast("No file words match filter");
                        }
                        updatePracticeDisplay();
                    }
                });
            }
        }).start();
    }

    private boolean matchesFilters(String word) {
        int len = word.length();
        if (len < filterMinLen || len > filterMaxLen) return false;
        return filterStartLetter == 0 || word.charAt(0) == filterStartLetter;
    }

    private String pickBuiltinWordWithFilters(String avoidWord) {
        List<String> matches = new ArrayList<String>();
        for (String w : BUILTIN_WORDS) {
            if (matchesFilters(w)) matches.add(w);
        }
        return pickFromSmallList(matches, avoidWord);
    }

    private String pickAnyBuiltinWord(String avoidWord) {
        String candidate = BUILTIN_WORDS[random.nextInt(BUILTIN_WORDS.length)];
        while (candidate.equals(avoidWord) && BUILTIN_WORDS.length > 1) {
            candidate = BUILTIN_WORDS[random.nextInt(BUILTIN_WORDS.length)];
        }
        return candidate;
    }

    private String pickFilteredWordFromFile(File file, String avoidWord) {
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(file, "r");
            long len = raf.length();
            if (len <= 0L) return null;

            if (len <= 512L) {
                byte[] buf = new byte[(int) len];
                raf.seek(0L);
                int read = raf.read(buf);
                if (read <= 0) return null;
                return pickFromSmallList(extractMatchingWords(buf, read, false, true), avoidWord);
            }

            byte[] buf = new byte[512];
            int probes = (filterStartLetter == 0) ? 20 : 35;
            for (int attempt = 0; attempt < probes; attempt++) {
                long pos = (long) (random.nextDouble() * len);
                if (pos >= len) pos = 0L;
                raf.seek(pos);
                int read = raf.read(buf);
                if (read <= 0) continue;

                List<String> matches = extractMatchingWords(buf, read, pos > 0L, pos + read >= len);
                String picked = pickFromSmallList(matches, avoidWord);
                if (picked != null) return picked;
            }

            long startPos = (long) (random.nextDouble() * len);
            List<String> collected = scanChunkRange(raf, startPos, len, 24);
            if (collected.size() < 24 && startPos > 0L) {
                collected.addAll(scanChunkRange(raf, 0L, startPos, 24 - collected.size()));
            }
            return pickFromSmallList(collected, avoidWord);
        } catch (IOException ignored) {
        } finally {
            closeQuietly(raf);
        }
        return null;
    }

    private List<String> scanChunkRange(RandomAccessFile raf, long start, long end, int limit) throws IOException {
        List<String> results = new ArrayList<String>();
        raf.seek(start);
        byte[] buf = new byte[8192];
        long cursor = start;
        StringBuilder token = new StringBuilder(16);
        boolean skippingLeading = (start > 0L);

        while (cursor < end && results.size() < limit) {
            int toRead = (int) Math.min(buf.length, end - cursor);
            int read = raf.read(buf, 0, toRead);
            if (read <= 0) break;
            cursor += read;

            int i = 0;
            if (skippingLeading) {
                while (i < read && isAsciiLetter(buf[i])) i++;
                if (i < read) skippingLeading = false;
            }

            while (i < read) {
                byte b = buf[i++];
                if (isAsciiLetter(b)) {
                    if (token.length() <= 12) token.append((char) toUpperAscii(b));
                } else {
                    if (token.length() >= 2 && token.length() <= 12) {
                        String word = token.toString();
                        if (matchesFilters(word)) {
                            results.add(word);
                            if (results.size() >= limit) break;
                        }
                    }
                    token.setLength(0);
                }
            }
        }

        if (cursor >= raf.length() && token.length() >= 2 && token.length() <= 12 && results.size() < limit) {
            String word = token.toString();
            if (matchesFilters(word)) results.add(word);
        }
        return results;
    }

    private List<String> extractMatchingWords(byte[] buf, int length, boolean skipFirstFragment, boolean hitEof) {
        List<String> words = new ArrayList<String>();
        int idx = 0;
        if (skipFirstFragment) {
            while (idx < length && isAsciiLetter(buf[idx])) idx++;
        }

        StringBuilder token = new StringBuilder(16);
        while (idx < length) {
            byte b = buf[idx++];
            if (isAsciiLetter(b)) {
                if (token.length() <= 12) token.append((char) toUpperAscii(b));
            } else {
                if (token.length() >= 2 && token.length() <= 12) {
                    String w = token.toString();
                    if (matchesFilters(w)) words.add(w);
                }
                token.setLength(0);
            }
        }

        if (hitEof && token.length() >= 2 && token.length() <= 12) {
            String w = token.toString();
            if (matchesFilters(w)) words.add(w);
        }
        return words;
    }

    private String pickFromSmallList(List<String> words, String avoidWord) {
        if (words.isEmpty()) return null;
        String candidate = words.get(random.nextInt(words.size()));
        if (words.size() > 1 && candidate.equals(avoidWord)) {
            candidate = words.get(random.nextInt(words.size()));
        }
        return candidate;
    }

    private boolean isAsciiLetter(byte b) {
        return (b >= 'A' && b <= 'Z') || (b >= 'a' && b <= 'z');
    }

    private byte toUpperAscii(byte b) {
        return (b >= 'a' && b <= 'z') ? (byte) (b - 32) : b;
    }

    // ================= WORD FILTERS DIALOG =================

    private void showPracticeFiltersDialog() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(12), dp(18), dp(6));

        final TextView tvMinLabel = new TextView(this);
        tvMinLabel.setText("Min Word Letters: " + filterMinLen);
        tvMinLabel.setTextColor(cPrimaryText);
        tvMinLabel.setTextSize(14f);

        final SeekBar sbMin = new SeekBar(this);
        sbMin.setMax(10);
        sbMin.setProgress(filterMinLen - 2);

        final TextView tvMaxLabel = new TextView(this);
        tvMaxLabel.setText("Max Word Letters: " + filterMaxLen);
        tvMaxLabel.setTextColor(cPrimaryText);
        tvMaxLabel.setTextSize(14f);
        tvMaxLabel.setPadding(0, dp(10), 0, 0);

        final SeekBar sbMax = new SeekBar(this);
        sbMax.setMax(10);
        sbMax.setProgress(filterMaxLen - 2);

        sbMin.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int minVal = progress + 2;
                tvMinLabel.setText("Min Word Letters: " + minVal);
                if (sbMax.getProgress() + 2 < minVal) sbMax.setProgress(minVal - 2);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        sbMax.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int maxVal = progress + 2;
                tvMaxLabel.setText("Max Word Letters: " + maxVal);
                if (sbMin.getProgress() + 2 > maxVal) sbMin.setProgress(maxVal - 2);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        final char[] selectedStart = new char[]{filterStartLetter};
        final Button btnStartPick = new Button(this);
        btnStartPick.setText("Starting Letter: " + (selectedStart[0] == 0 ? "ALL (A-Z)" : String.valueOf(selectedStart[0])));
        btnStartPick.setTextColor(cAccentBlue);
        btnStartPick.setBackgroundColor(cNeutralBtnBg);

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnLp.setMargins(0, dp(14), 0, 0);
        btnStartPick.setLayoutParams(btnLp);

        btnStartPick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String[] letters = new String[27];
                letters[0] = "ALL (A-Z)";
                for (int i = 0; i < 26; i++) {
                    letters[i + 1] = String.valueOf((char) ('A' + i));
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Starting Letter")
                        .setItems(letters, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                selectedStart[0] = (which == 0) ? 0 : (char) ('A' + which - 1);
                                btnStartPick.setText("Starting Letter: " + letters[which]);
                            }
                        })
                        .show();
            }
        });

        panel.addView(tvMinLabel);
        panel.addView(sbMin);
        panel.addView(tvMaxLabel);
        panel.addView(sbMax);
        panel.addView(btnStartPick);

        new AlertDialog.Builder(this)
                .setTitle("Word Filters")
                .setView(panel)
                .setPositiveButton("Apply", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        filterMinLen = sbMin.getProgress() + 2;
                        filterMaxLen = sbMax.getProgress() + 2;
                        filterStartLetter = selectedStart[0];
                        prefs.edit()
                                .putInt("filterMinLen", filterMinLen)
                                .putInt("filterMaxLen", filterMaxLen)
                                .putString("filterStartLetter", filterStartLetter == 0 ? "" : String.valueOf(filterStartLetter))
                                .apply();
                        updateFilterButtons();
                        loadRandomPracticeWord();
                        loadNextListenTarget(activeTab == TAB_LISTEN);
                    }
                })
                .setNeutralButton("Reset", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        filterMinLen = 2;
                        filterMaxLen = 12;
                        filterStartLetter = 0;
                        prefs.edit()
                                .putInt("filterMinLen", 2)
                                .putInt("filterMaxLen", 12)
                                .putString("filterStartLetter", "")
                                .apply();
                        updateFilterButtons();
                        loadRandomPracticeWord();
                        loadNextListenTarget(activeTab == TAB_LISTEN);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ================= VISUAL UPDATES =================

    private void updateLiveMorseDisplay() {
        if (currentMorseBuffer.length() == 0) {
            tvLiveMorse.setText("_");
            tvLiveHint.setText("READY");
            tvLiveHint.setTextColor(cSecondaryText);
        } else {
            String code = currentMorseBuffer.toString();
            tvLiveMorse.setText(code);
            Character match = MORSE_MAP.get(code);
            if (match != null) {
                tvLiveHint.setText("-> " + match);
                tvLiveHint.setTextColor(cGreen);
            } else {
                tvLiveHint.setText("-> ?");
                tvLiveHint.setTextColor(cAmber);
            }
        }
    }

    private void updateFreeDecodedDisplay() {
        tvDecodedText.setText(freeDecodedBuffer.toString());
        scrollDecoded.post(new Runnable() {
            @Override
            public void run() { scrollDecoded.scrollTo(0, tvDecodedText.getBottom()); }
        });
    }

    private void updatePracticeDisplay() {
        tvStreak.setText("STREAK: " + streakCount);
        tvTargetWord.setText(currentTargetWord);
        tvPracticeInput.setText(practiceDecodedBuffer.toString());
    }

    private void updateStraightKeyVisual(boolean pressed) {
        if (pressed) {
            btnMorseKey.setBackgroundColor(cAmber);
            btnMorseKey.setTextColor(Color.BLACK);
        } else {
            btnMorseKey.setBackgroundColor(cKeyIdle);
            btnMorseKey.setTextColor(Color.WHITE);
        }
    }

    private void updatePaddleVisual(boolean isLeftPaddle, boolean pressed) {
        Button target = isLeftPaddle ? btnPaddleLeft : btnPaddleRight;
        if (pressed) {
            target.setBackgroundColor(cAmber);
            target.setTextColor(Color.BLACK);
        } else {
            target.setBackgroundColor(isLeftPaddle ? cKeyIdle : cKeyAltIdle);
            target.setTextColor(Color.WHITE);
        }
    }

    // ================= EXTERNAL WORD LIST IMPORT =================

    private File getCustomWordsFile() {
        return new File(getFilesDir(), CUSTOM_WORDS_FILE);
    }

    private boolean hasCustomWordsFile() {
        File f = getCustomWordsFile();
        return f.exists() && f.length() > 0L && customWordCount > 0L;
    }

    private void showWordSourceDialog() {
        List<String> options = new ArrayList<String>();
        options.add("Use Built-in Words (" + BUILTIN_WORDS.length + ")");
        if (hasCustomWordsFile()) {
            options.add("Use Loaded External File (" + formatCompactCount(customWordCount) + " words)");
        }
        options.add("Import .txt File (File Picker)");
        options.add("Import .txt by File Path");

        final String[] items = options.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Word Dictionary")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String chosen = items[which];
                        if (chosen.startsWith("Use Built-in")) {
                            useCustomWords = false;
                            prefs.edit().putBoolean("useCustomWords", false).apply();
                            updateWordSourceButtons();
                            loadRandomPracticeWord();
                            loadNextListenTarget(activeTab == TAB_LISTEN);
                        } else if (chosen.startsWith("Use Loaded External")) {
                            useCustomWords = true;
                            prefs.edit().putBoolean("useCustomWords", true).apply();
                            updateWordSourceButtons();
                            loadRandomPracticeWord();
                            loadNextListenTarget(activeTab == TAB_LISTEN);
                        } else if (chosen.contains("File Picker")) {
                            openTxtFilePicker();
                        } else {
                            showManualPathDialog();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openTxtFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        try {
            startActivityForResult(Intent.createChooser(intent, "Select Word List (.txt)"), REQ_PICK_TXT);
        } catch (Exception e) {
            showManualPathDialog();
        }
    }

    private void showManualPathDialog() {
        final EditText input = new EditText(this);
        input.setText("/sdcard/Download/words.txt");
        input.setSingleLine(true);
        input.setTextColor(cPrimaryText);

        new AlertDialog.Builder(this)
                .setTitle("Load External .txt File")
                .setMessage("Enter path to a plain-text word list:")
                .setView(input)
                .setPositiveButton("Load", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String path = input.getText().toString().trim();
                        if (path.length() > 0) importWordsFromPathAsync(path);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_TXT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            importWordsFromUriAsync(data.getData());
        }
    }

    private void importWordsFromUriAsync(final Uri uri) {
        showToast("Importing word file...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                InputStream is = null;
                try {
                    is = getContentResolver().openInputStream(uri);
                    if (is != null) {
                        finishCustomImport(streamCopyAndCountWords(is), null);
                    } else {
                        finishCustomImport(0L, "Could not open file");
                    }
                } catch (Exception e) {
                    finishCustomImport(0L, "Import failed: " + e.getMessage());
                } finally {
                    closeQuietly(is);
                }
            }
        }).start();
    }

    private void importWordsFromPathAsync(final String path) {
        showToast("Importing word file...");
        new Thread(new Runnable() {
            @Override
            public void run() {
                InputStream is = null;
                try {
                    File file = new File(path);
                    if (!file.exists() || !file.canRead()) {
                        finishCustomImport(0L, "File not found or unreadable");
                        return;
                    }
                    is = new FileInputStream(file);
                    finishCustomImport(streamCopyAndCountWords(is), null);
                } catch (Exception e) {
                    finishCustomImport(0L, "Import failed: " + e.getMessage());
                } finally {
                    closeQuietly(is);
                }
            }
        }).start();
    }

    private long streamCopyAndCountWords(InputStream is) throws IOException {
        File tempFile = new File(getFilesDir(), CUSTOM_WORDS_TEMP);
        File targetFile = getCustomWordsFile();
        FileOutputStream fos = null;
        long validCount = 0L;
        int letterRun = 0;

        try {
            fos = new FileOutputStream(tempFile);
            byte[] buf = new byte[8192];
            int read;
            while ((read = is.read(buf)) != -1) {
                fos.write(buf, 0, read);
                for (int i = 0; i < read; i++) {
                    if (isAsciiLetter(buf[i])) {
                        letterRun++;
                    } else {
                        if (letterRun >= 2 && letterRun <= 12) validCount++;
                        letterRun = 0;
                    }
                }
            }
            if (letterRun >= 2 && letterRun <= 12) validCount++;
            fos.flush();
        } finally {
            closeQuietly(fos);
        }

        if (validCount > 0L) {
            if (targetFile.exists()) targetFile.delete();
            if (!tempFile.renameTo(targetFile)) throw new IOException("Could not save dictionary file");
        } else if (tempFile.exists()) {
            tempFile.delete();
        }
        return validCount;
    }

    private void finishCustomImport(final long count, final String errorMsg) {
        handler.post(new Runnable() {
            @Override
            public void run() {
                if (errorMsg != null) {
                    showToast(errorMsg);
                    return;
                }
                if (count <= 0L) {
                    showToast("No valid A-Z words found in file");
                    return;
                }
                customWordCount = count;
                useCustomWords = true;
                prefs.edit()
                        .putLong("customWordCount", count)
                        .putBoolean("useCustomWords", true)
                        .apply();
                updateWordSourceButtons();
                loadRandomPracticeWord();
                loadNextListenTarget(activeTab == TAB_LISTEN);
                showToast("Ready: " + formatCompactCount(count) + " words");
            }
        });
    }

    // ================= HISTORY =================

    private void addHistoryEntry(String mode, String text) {
        String time = new SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(new Date());
        historyEntries.add(0, new HistoryEntry(time, mode, text));
        while (historyEntries.size() > MAX_HISTORY_ITEMS) {
            historyEntries.remove(historyEntries.size() - 1);
        }
        saveHistoryToPrefs();
    }

    private void saveHistoryToPrefs() {
        JSONArray arr = new JSONArray();
        for (HistoryEntry entry : historyEntries) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("time", entry.time);
                obj.put("mode", entry.mode);
                obj.put("text", entry.text);
                arr.put(obj);
            } catch (JSONException ignored) {}
        }
        prefs.edit().putString("history_json", arr.toString()).apply();
    }

    private void loadHistoryFromPrefs() {
        historyEntries.clear();
        String json = prefs.getString("history_json", "");
        if (json.length() == 0) return;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                historyEntries.add(new HistoryEntry(
                        obj.optString("time", ""),
                        obj.optString("mode", "FREE"),
                        obj.optString("text", "")
                ));
            }
        } catch (JSONException ignored) {}
    }

    private void renderHistoryList() {
        containerHistory.removeAllViews();
        tvHistoryCount.setText("SAVED HISTORY (" + historyEntries.size() + ")");

        if (historyEntries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No saved messages yet.\nTap SAVE in Free Key to store a transmission.");
            empty.setTextColor(cSecondaryText);
            empty.setTextSize(13f);
            empty.setPadding(dp(4), dp(16), dp(4), dp(16));
            containerHistory.addView(empty);
            return;
        }

        for (int i = 0; i < historyEntries.size(); i++) {
            final int index = i;
            final HistoryEntry item = historyEntries.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundColor(cRowBg);
            row.setPadding(dp(10), dp(8), dp(10), dp(8));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, dp(6));
            row.setLayoutParams(lp);

            TextView meta = new TextView(this);
            meta.setText(item.mode + "  •  " + item.time);
            meta.setTextColor(cAccentBlue);
            meta.setTextSize(11f);
            meta.setTypeface(null, Typeface.BOLD);

            TextView body = new TextView(this);
            body.setText(item.text);
            body.setTextColor(cPrimaryText);
            body.setTextSize(16f);
            body.setTypeface(Typeface.MONOSPACE);
            body.setPadding(0, dp(2), 0, dp(2));

            TextView morsePreview = new TextView(this);
            morsePreview.setText(encodeToMorsePreview(item.text));
            morsePreview.setTextColor(cAmber);
            morsePreview.setTextSize(12f);
            morsePreview.setTypeface(Typeface.MONOSPACE);

            row.addView(meta);
            row.addView(body);
            row.addView(morsePreview);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { showHistoryActionDialog(index, item); }
            });

            containerHistory.addView(row);
        }
    }

    private void showHistoryActionDialog(final int index, final HistoryEntry item) {
        String[] actions = new String[]{"Play Morse Audio", "Copy Text", "Delete Entry"};
        new AlertDialog.Builder(this)
                .setTitle(item.text)
                .setItems(actions, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            playMorseForText(item.text, PLAYBACK_UNITS[speedIndex], null, null);
                        } else if (which == 1) {
                            copyToClipboard(item.text);
                        } else if (which == 2) {
                            historyEntries.remove(index);
                            saveHistoryToPrefs();
                            renderHistoryList();
                        }
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    // ================= Q-CODES & MORSE CHART =================

    private void renderReferenceList() {
        styleSegmentedButton(btnSubQCodes, showQCodesSubTab);
        styleSegmentedButton(btnSubMorse, !showQCodesSubTab);

        containerRef.removeAllViews();
        String query = etSearchRef.getText().toString().trim().toLowerCase(Locale.US);

        if (showQCodesSubTab) {
            for (String[] q : Q_CODES) {
                String haystack = (q[0] + " " + q[1] + " " + q[2]).toLowerCase(Locale.US);
                if (query.length() == 0 || haystack.contains(query)) {
                    addReferenceRow(q[0], encodeToMorsePreview(q[0]),
                            "Q: " + q[1] + "\nA: " + q[2], q[0]);
                }
            }
        } else {
            String order = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
            for (int i = 0; i < order.length(); i++) {
                char c = order.charAt(i);
                String label = String.valueOf(c);
                String code = CHAR_TO_MORSE.get(c);
                if (query.length() == 0 || label.toLowerCase(Locale.US).contains(query) || code.contains(query)) {
                    addReferenceRow(label, code, "Character '" + label + "'", label);
                }
            }
            for (String[] cw : CW_EXTRAS) {
                String haystack = (cw[0] + " " + cw[1]).toLowerCase(Locale.US);
                if (query.length() == 0 || haystack.contains(query)) {
                    addReferenceRow(cw[0], encodeToMorsePreview(cw[0]), cw[1], cw[0]);
                }
            }
        }
    }

    private void addReferenceRow(String title, String morse, String desc, final String audioText) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundColor(cRowBg);
        row.setPadding(dp(10), dp(8), dp(10), dp(8));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, dp(5));
        row.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(cAccentBlue);
        tvTitle.setTextSize(16f);
        tvTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvMorse = new TextView(this);
        tvMorse.setText(morse);
        tvMorse.setTextColor(cAmber);
        tvMorse.setTextSize(14f);
        tvMorse.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);

        top.addView(tvTitle);
        top.addView(tvMorse);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextColor(cPrimaryText);
        tvDesc.setTextSize(12f);
        tvDesc.setPadding(0, dp(3), 0, 0);

        row.addView(top);
        row.addView(tvDesc);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playMorseForText(audioText, PLAYBACK_UNITS[speedIndex], null, null);
            }
        });

        containerRef.addView(row);
    }

    private String encodeToMorsePreview(String text) {
        StringBuilder sb = new StringBuilder();
        String upper = text.toUpperCase(Locale.US);
        for (int i = 0; i < upper.length(); i++) {
            char c = upper.charAt(i);
            if (c == ' ') {
                sb.append(" / ");
            } else {
                String code = CHAR_TO_MORSE.get(c);
                if (code != null) {
                    if (sb.length() > 0 && sb.charAt(sb.length() - 1) != ' ') {
                        sb.append(' ');
                    }
                    sb.append(code);
                }
            }
        }
        return sb.toString().trim();
    }

    // ================= AUDIO PLAYBACK =================

    private void playMorseForText(String text, int unitMs, Button btn, String restLabel) {
        stopPlayback();
        String upper = text.toUpperCase(Locale.US).trim();
        if (upper.length() == 0) {
            showToast("Nothing to play");
            return;
        }

        playbackSteps.clear();
        for (int i = 0; i < upper.length(); i++) {
            char c = upper.charAt(i);
            if (c == ' ') {
                playbackSteps.add(new int[]{0, unitMs * 4});
                continue;
            }
            String code = CHAR_TO_MORSE.get(c);
            if (code == null) continue;

            for (int j = 0; j < code.length(); j++) {
                int toneMs = (code.charAt(j) == '.') ? unitMs : (unitMs * 3);
                playbackSteps.add(new int[]{1, toneMs});
                if (j < code.length() - 1) {
                    playbackSteps.add(new int[]{0, unitMs});
                }
            }
            playbackSteps.add(new int[]{0, unitMs * 3});
        }

        if (playbackSteps.isEmpty()) return;

        isPlayingAudio = true;
        playbackIndex = 0;
        activePlayButton = btn;
        activePlayButtonRestLabel = restLabel;
        if (activePlayButton != null) {
            activePlayButton.setText("STOP");
        }
        handler.post(playbackRunnable);
    }

    private void stopPlayback() {
        isPlayingAudio = false;
        handler.removeCallbacks(playbackRunnable);
        setToneActive(false);
        if (activePlayButton != null && activePlayButtonRestLabel != null) {
            activePlayButton.setText(activePlayButtonRestLabel);
        }
        activePlayButton = null;
        activePlayButtonRestLabel = null;
    }

    // ================= ZERO-LAG STATIC AUDIOTRACK CW ENGINE =================

    private void setToneActive(boolean active) {
        synchronized (audioMonitor) {
            toneActive = active;
            audioMonitor.notifyAll();
        }
    }

    private void startAudioEngine() {
        synchronized (audioMonitor) {
            if (audioLoopRunning) return;
            audioLoopRunning = true;
            audioThread = new Thread(new Runnable() {
                @Override
                public void run() { runAudioLoop(); }
            }, "MorseAudioThread");
            audioThread.setPriority(Thread.MAX_PRIORITY);
            audioThread.start();
        }
    }

    private void stopAudioEngine() {
        Thread t;
        synchronized (audioMonitor) {
            toneActive = false;
            audioLoopRunning = false;
            audioMonitor.notifyAll();
            t = audioThread;
            audioThread = null;
        }
        if (t != null) {
            try {
                t.join(300L);
            } catch (InterruptedException ignored) {}
        }
    }

    private void runAudioLoop() {
        AudioTrack track = null;
        int sampleRate = getNativeSampleRate();
        int builtFreq = -1;
        boolean isTrackPlaying = false;
        boolean lastGainActive = false;
        long lastActiveMs = System.nanoTime() / 1000000L;

        try {
            while (audioLoopRunning) {
                boolean targetActive;
                int targetFreq;
                synchronized (audioMonitor) {
                    targetActive = toneActive;
                    targetFreq = toneFrequencyHz;
                }

                if (track == null || (targetActive && builtFreq != targetFreq)) {
                    releaseTrackQuietly(track);
                    track = null;
                    isTrackPlaying = false;
                    lastGainActive = false;

                    track = createStaticToneTrack(sampleRate, targetFreq);
                    if (track == null) break;
                    builtFreq = targetFreq;

                    synchronized (audioMonitor) {
                        targetActive = toneActive;
                    }
                    setTrackGain(track, targetActive ? 1.0f : 0.0f);
                    try {
                        track.play();
                        isTrackPlaying = true;
                        lastGainActive = targetActive;
                        lastActiveMs = System.nanoTime() / 1000000L;
                    } catch (IllegalStateException ignored) {
                        releaseTrackQuietly(track);
                        track = null;
                        isTrackPlaying = false;
                        continue;
                    }
                } else {
                    if (targetActive) {
                        if (!isTrackPlaying) {
                            try {
                                track.setPlaybackHeadPosition(0);
                            } catch (Throwable ignored) {}
                            setTrackGain(track, 1.0f);
                            try {
                                track.play();
                                isTrackPlaying = true;
                            } catch (IllegalStateException ignored) {
                                releaseTrackQuietly(track);
                                track = null;
                                isTrackPlaying = false;
                                continue;
                            }
                        } else if (!lastGainActive) {
                            setTrackGain(track, 1.0f);
                        }
                        lastGainActive = true;
                        lastActiveMs = System.nanoTime() / 1000000L;
                    } else if (lastGainActive) {
                        setTrackGain(track, 0.0f);
                        lastGainActive = false;
                        lastActiveMs = System.nanoTime() / 1000000L;
                    }
                }

                synchronized (audioMonitor) {
                    if (!audioLoopRunning) break;
                    if (toneActive == targetActive && (!toneActive || builtFreq == toneFrequencyHz)) {
                        if (!toneActive && isTrackPlaying) {
                            long elapsed = (System.nanoTime() / 1000000L) - lastActiveMs;
                            long remain = IDLE_PAUSE_MS - elapsed;
                            if (remain <= 0L) {
                                try {
                                    track.pause();
                                } catch (IllegalStateException ignored) {}
                                isTrackPlaying = false;
                                try {
                                    audioMonitor.wait();
                                } catch (InterruptedException ignored) {}
                            } else {
                                try {
                                    audioMonitor.wait(remain);
                                } catch (InterruptedException ignored) {}
                            }
                        } else {
                            try {
                                audioMonitor.wait();
                            } catch (InterruptedException ignored) {}
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            releaseTrackQuietly(track);
        }
    }

    private int getNativeSampleRate() {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                String rateProp = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE);
                if (rateProp != null) {
                    int parsed = Integer.parseInt(rateProp);
                    if (parsed >= 8000 && parsed <= 96000) return parsed;
                }
            }
        } catch (Throwable ignored) {}
        return FALLBACK_SAMPLE_RATE;
    }

    private AudioTrack createStaticToneTrack(int sampleRate, int freqHz) {
        int cycles = Math.max(24, freqHz / 4);
        int numFrames = (int) Math.round((sampleRate * (double) cycles) / freqHz);
        if (numFrames < 256) numFrames = 256;

        short[] pcm = new short[numFrames];
        double twoPiCycles = 2.0 * Math.PI * cycles;
        for (int i = 0; i < numFrames; i++) {
            pcm[i] = (short) (Math.sin((twoPiCycles * i) / numFrames) * 22000.0);
        }

        int bufBytes = pcm.length * 2;
        AudioTrack track;
        if (Build.VERSION.SDK_INT >= 26) {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(bufBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build();
        } else if (Build.VERSION.SDK_INT >= 21) {
            track = new AudioTrack(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    bufBytes,
                    AudioTrack.MODE_STATIC,
                    AudioManager.AUDIO_SESSION_ID_GENERATE);
        } else {
            track = new AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufBytes,
                    AudioTrack.MODE_STATIC);
        }

        if (track.getState() == AudioTrack.STATE_UNINITIALIZED) {
            releaseTrackQuietly(track);
            return null;
        }
        int written = track.write(pcm, 0, pcm.length);
        if (written <= 0 || track.getState() != AudioTrack.STATE_INITIALIZED) {
            releaseTrackQuietly(track);
            return null;
        }
        if (track.setLoopPoints(0, numFrames, -1) != AudioTrack.SUCCESS && numFrames > 2) {
            track.setLoopPoints(0, numFrames - 1, -1);
        }
        return track;
    }

    private void setTrackGain(AudioTrack track, float gain) {
        if (track == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 21) {
                track.setVolume(gain);
            } else {
                track.setStereoVolume(gain, gain);
            }
        } catch (Throwable ignored) {}
    }

    private void releaseTrackQuietly(AudioTrack track) {
        if (track != null) {
            try {
                track.pause();
                track.flush();
                track.release();
            } catch (Throwable ignored) {}
        }
    }

    // ================= VIBRATOR & HELPERS =================

    private void startVibrateAsync() {
        if (!vibrateEnabled || vibratorExecutor.isShutdown()) return;
        try {
            vibratorExecutor.execute(new Runnable() {
                @Override
                public void run() {
                    if (vibrator != null && vibrator.hasVibrator()) {
                        vibrator.vibrate(MAX_VIBRATE_MS);
                    }
                }
            });
        } catch (RuntimeException ignored) {}
    }

    private void cancelVibratorAsync() {
        if (vibratorExecutor.isShutdown()) return;
        try {
            vibratorExecutor.execute(new Runnable() {
                @Override
                public void run() {
                    if (vibrator != null) vibrator.cancel();
                }
            });
        } catch (RuntimeException ignored) {}
    }

    private void copyToClipboard(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Morse Text", text));
            showToast("Copied to clipboard");
        }
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void closeQuietly(java.io.Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (IOException ignored) {}
        }
    }
}
