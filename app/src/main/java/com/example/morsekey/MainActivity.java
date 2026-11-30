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
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
    private static final int TAB_HISTORY = 2;
    private static final int TAB_QCODES = 3;

    private static final int REQ_PICK_TXT = 101;
    private static final int MAX_HISTORY_ITEMS = 50;
    private static final long MAX_VIBRATE_MS = 2000L;
    private static final long NEXT_WORD_DELAY_MS = 950L;

    private static final String PREFS_NAME = "morse_holo_prefs";
    private static final String CUSTOM_WORDS_FILE = "custom_words.txt";
    private static final String CUSTOM_WORDS_TEMP = "custom_words.tmp";

    // Holo Dark Palette
    private static final int HOLO_BLUE = Color.parseColor("#33B5E5");
    private static final int HOLO_DARK_BLUE = Color.parseColor("#007799");
    private static final int HOLO_SUB_ACTIVE = Color.parseColor("#006688");
    private static final int HOLO_AMBER = Color.parseColor("#FFBB33");
    private static final int HOLO_GREEN = Color.parseColor("#99CC00");
    private static final int HOLO_RED = Color.parseColor("#FF4444");
    private static final int HOLO_TAB_OFF_TEXT = Color.parseColor("#888888");
    private static final int HOLO_TAB_OFF_LINE = Color.parseColor("#222222");

    // Speed Presets (10 / 15 / 20 WPM)
    private static final int[] SPEED_WPMS = new int[]{10, 15, 20};
    private static final long[] DOT_THRESHOLDS = new long[]{260L, 200L, 145L};
    private static final long[] LETTER_GAPS = new long[]{750L, 600L, 450L};
    private static final long[] WORD_GAPS = new long[]{1650L, 1400L, 1050L};
    private static final int[] PLAYBACK_UNITS = new int[]{110, 80, 58};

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

    // 120 built-in uppercase English words
    private static final String[] BUILTIN_WORDS = new String[]{
            "ABLE", "ABOUT", "ABOVE", "ACROSS", "ACTION", "AFTER", "AGAIN", "AIR", "ALONE", "ALPHA",
            "ALWAYS", "ANCHOR", "ANGEL", "ANIMAL", "ANSWER", "APPLE", "APRIL", "ARROW", "AUDIO", "AUTUMN",
            "BACK", "BADGE", "BAKER", "BAND", "BANK", "BASE", "BEACH", "BEACON", "BEAR", "BELL",
            "BIRD", "BLACK", "BLUE", "BOAT", "BOOK", "BRAVE", "BREAD", "BRIDGE", "BRIGHT", "BROAD",
            "CABIN", "CALL", "CALM", "CAMP", "CARD", "CARGO", "CASTLE", "CHAIR", "CHART", "CHECK",
            "CLEAR", "CLOCK", "CLOUD", "COAST", "CODE", "COLD", "COLOR", "COME", "CORAL", "COUNT",
            "CRAFT", "CREEK", "CROSS", "CROWN", "CYCLE", "DANCE", "DARK", "DAWN", "DELTA", "DESK",
            "DOOR", "DOWN", "DREAM", "DRIVE", "EAGLE", "EARTH", "EAST", "ECHO", "EDGE", "EIGHT",
            "ENGINE", "ENTER", "EQUAL", "EVENT", "EVERY", "FACE", "FACT", "FALL", "FAST", "FIELD",
            "FIRE", "FIRST", "FISH", "FIVE", "FLAG", "FLAME", "FLASH", "FLEET", "FLIGHT", "FLOOR",
            "FOCUS", "FORCE", "FOREST", "FORT", "FOUR", "FRAME", "FREE", "FRESH", "FRIEND", "FRONT",
            "GATE", "GLASS", "GLOBE", "GOLD", "GOOD", "GRACE", "GRAIN", "GRAND", "GRASS", "GREEN"
    };

    // Q-Codes: {Code, Question/Meaning, Answer/Statement}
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

    // Views
    private Button btnTabFree, btnTabPractice, btnTabHistory, btnTabQCodes;
    private View indTabFree, indTabPractice, indTabHistory, indTabQCodes;
    private Button btnSpeed;
    private CheckBox cbVibrate;
    private LinearLayout layoutLiveMorse;
    private TextView tvLiveMorse, tvLiveHint;

    private LinearLayout layoutFreeKey, layoutPractice, layoutHistory, layoutQCodes;
    private ScrollView scrollDecoded;
    private TextView tvDecodedText;
    private Button btnFreePlay, btnFreeCopy, btnFreeSpace, btnFreeBksp, btnFreeSave, btnFreeClear;

    private TextView tvStreak, tvTargetWord, tvPracticeInput, tvPracticeFeedback;
    private Button btnWordSource, btnPracticePlay, btnClearPractice, btnSkipWord;

    private TextView tvHistoryCount;
    private Button btnClearHistory;
    private LinearLayout containerHistory;

    private Button btnSubQCodes, btnSubMorse;
    private EditText etSearchRef;
    private LinearLayout containerRef;
    private Button btnMorseKey;

    // Audio & Haptics (non-blocking FIFO executor prevents UI/HAL touch lag)
    private final Object audioLock = new Object();
    private final ExecutorService audioExecutor = Executors.newSingleThreadExecutor();
    private ToneGenerator toneGenerator;
    private Vibrator vibrator;
    private SharedPreferences prefs;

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
    private boolean useCustomWords = false;
    private long customWordCount = 0L;
    private int wordLoadGeneration = 0;

    private boolean showQCodesSubTab = true;
    private boolean isKeyDown = false;
    private boolean isTransitioningWord = false;
    private String currentTargetWord = "";
    private int streakCount = 0;

    // Playback sequencer state
    private final List<int[]> playbackSteps = new ArrayList<int[]>();
    private int playbackIndex = 0;
    private boolean isPlayingAudio = false;
    private Button activePlayButton = null;
    private String activePlayButtonRestLabel = null;

    private final Runnable decodeLetterRunnable = new Runnable() {
        @Override
        public void run() {
            decodeCurrentSequence();
        }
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

    private final Runnable playbackRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isPlayingAudio || playbackIndex >= playbackSteps.size()) {
                stopPlayback();
                return;
            }
            int[] step = playbackSteps.get(playbackIndex++);
            if (step[0] == 1) {
                startToneAsync();
            } else {
                stopToneAsync();
            }
            handler.postDelayed(this, step[1]);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);

        loadPreferencesAndData();
        bindViews();
        setupListeners();

        if (savedInstanceState != null) {
            activeTab = savedInstanceState.getInt("activeTab", TAB_FREE);
            freeDecodedBuffer.append(savedInstanceState.getString("freeDecoded", ""));
            practiceDecodedBuffer.append(savedInstanceState.getString("practiceDecoded", ""));
            currentTargetWord = savedInstanceState.getString("targetWord", "");
            streakCount = savedInstanceState.getInt("streak", 0);
            showQCodesSubTab = savedInstanceState.getBoolean("showQCodesSubTab", true);
        }

        cbVibrate.setChecked(vibrateEnabled);
        updateSpeedButton();
        updateWordSourceButton();
        applyTabUi();
        updateLiveMorseDisplay();
        updateFreeDecodedDisplay();

        if (currentTargetWord.length() == 0) {
            loadRandomPracticeWord();
        } else {
            updatePracticeDisplay();
        }

        renderHistoryList();
        renderReferenceList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        initToneGeneratorAsync();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopPlayback();
        stopFeedbackAsync();
        isKeyDown = false;
        updateKeyVisual(false);
        handler.removeCallbacks(decodeLetterRunnable);
        handler.removeCallbacks(insertSpaceRunnable);
        handler.removeCallbacks(loadNextWordRunnable);
        isTransitioningWord = false;
        releaseToneGeneratorAsync();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        audioExecutor.shutdown();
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
    }

    private void loadPreferencesAndData() {
        speedIndex = prefs.getInt("speedIndex", 1);
        if (speedIndex < 0 || speedIndex >= SPEED_WPMS.length) {
            speedIndex = 1;
        }
        vibrateEnabled = prefs.getBoolean("vibrateEnabled", true);
        customWordCount = prefs.getLong("customWordCount", 0L);
        useCustomWords = prefs.getBoolean("useCustomWords", false);
        if (useCustomWords && !hasCustomWordsFile()) {
            useCustomWords = false;
        }
        loadHistoryFromPrefs();
    }

    private void bindViews() {
        btnTabFree = (Button) findViewById(R.id.btnTabFree);
        btnTabPractice = (Button) findViewById(R.id.btnTabPractice);
        btnTabHistory = (Button) findViewById(R.id.btnTabHistory);
        btnTabQCodes = (Button) findViewById(R.id.btnTabQCodes);
        indTabFree = findViewById(R.id.indTabFree);
        indTabPractice = findViewById(R.id.indTabPractice);
        indTabHistory = findViewById(R.id.indTabHistory);
        indTabQCodes = findViewById(R.id.indTabQCodes);

        btnSpeed = (Button) findViewById(R.id.btnSpeed);
        cbVibrate = (CheckBox) findViewById(R.id.cbVibrate);
        layoutLiveMorse = (LinearLayout) findViewById(R.id.layoutLiveMorse);
        tvLiveMorse = (TextView) findViewById(R.id.tvLiveMorse);
        tvLiveHint = (TextView) findViewById(R.id.tvLiveHint);

        layoutFreeKey = (LinearLayout) findViewById(R.id.layoutFreeKey);
        layoutPractice = (LinearLayout) findViewById(R.id.layoutPractice);
        layoutHistory = (LinearLayout) findViewById(R.id.layoutHistory);
        layoutQCodes = (LinearLayout) findViewById(R.id.layoutQCodes);

        scrollDecoded = (ScrollView) findViewById(R.id.scrollDecoded);
        tvDecodedText = (TextView) findViewById(R.id.tvDecodedText);
        btnFreePlay = (Button) findViewById(R.id.btnFreePlay);
        btnFreeCopy = (Button) findViewById(R.id.btnFreeCopy);
        btnFreeSpace = (Button) findViewById(R.id.btnFreeSpace);
        btnFreeBksp = (Button) findViewById(R.id.btnFreeBksp);
        btnFreeSave = (Button) findViewById(R.id.btnFreeSave);
        btnFreeClear = (Button) findViewById(R.id.btnFreeClear);

        tvStreak = (TextView) findViewById(R.id.tvStreak);
        tvTargetWord = (TextView) findViewById(R.id.tvTargetWord);
        tvPracticeInput = (TextView) findViewById(R.id.tvPracticeInput);
        tvPracticeFeedback = (TextView) findViewById(R.id.tvPracticeFeedback);
        btnWordSource = (Button) findViewById(R.id.btnWordSource);
        btnPracticePlay = (Button) findViewById(R.id.btnPracticePlay);
        btnClearPractice = (Button) findViewById(R.id.btnClearPractice);
        btnSkipWord = (Button) findViewById(R.id.btnSkipWord);

        tvHistoryCount = (TextView) findViewById(R.id.tvHistoryCount);
        btnClearHistory = (Button) findViewById(R.id.btnClearHistory);
        containerHistory = (LinearLayout) findViewById(R.id.containerHistory);

        btnSubQCodes = (Button) findViewById(R.id.btnSubQCodes);
        btnSubMorse = (Button) findViewById(R.id.btnSubMorse);
        etSearchRef = (EditText) findViewById(R.id.etSearchRef);
        containerRef = (LinearLayout) findViewById(R.id.containerRef);
        btnMorseKey = (Button) findViewById(R.id.btnMorseKey);

        btnMorseKey.setSoundEffectsEnabled(false);
        btnMorseKey.setHapticFeedbackEnabled(false);
    }

    private void setupListeners() {
        btnTabFree.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(TAB_FREE);
            }
        });
        btnTabPractice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(TAB_PRACTICE);
            }
        });
        btnTabHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(TAB_HISTORY);
            }
        });
        btnTabQCodes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(TAB_QCODES);
            }
        });

        btnSpeed.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speedIndex = (speedIndex + 1) % SPEED_WPMS.length;
                prefs.edit().putInt("speedIndex", speedIndex).apply();
                updateSpeedButton();
            }
        });

        cbVibrate.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                vibrateEnabled = isChecked;
                prefs.edit().putBoolean("vibrateEnabled", isChecked).apply();
                if (!isChecked) {
                    cancelVibratorAsync();
                }
            }
        });

        btnFreePlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isPlayingAudio) {
                    stopPlayback();
                } else {
                    playMorseForText(freeDecodedBuffer.toString(), btnFreePlay, "PLAY");
                }
            }
        });

        btnFreeCopy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String msg = freeDecodedBuffer.toString().trim();
                if (msg.length() == 0) {
                    showToast("Nothing to copy");
                    return;
                }
                copyToClipboard(msg);
            }
        });

        btnFreeSpace.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                if (currentMorseBuffer.length() > 0) {
                    decodeCurrentSequence();
                }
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
                if (currentMorseBuffer.length() > 0) {
                    decodeCurrentSequence();
                }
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
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                currentMorseBuffer.setLength(0);
                freeDecodedBuffer.setLength(0);
                updateLiveMorseDisplay();
                updateFreeDecodedDisplay();
            }
        });

        btnWordSource.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showWordSourceDialog();
            }
        });

        btnPracticePlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isPlayingAudio) {
                    stopPlayback();
                } else {
                    playMorseForText(currentTargetWord, btnPracticePlay, "HEAR WORD");
                }
            }
        });

        btnClearPractice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isTransitioningWord) {
                    return;
                }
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

        btnClearHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (historyEntries.isEmpty()) {
                    return;
                }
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
            @Override
            public void onClick(View v) {
                showQCodesSubTab = true;
                renderReferenceList();
            }
        });

        btnSubMorse.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showQCodesSubTab = false;
                renderReferenceList();
            }
        });

        etSearchRef.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderReferenceList();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnMorseKey.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    if (v.getParent() != null) {
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if (!isKeyDown && !isTransitioningWord) {
                        stopPlayback();
                        isKeyDown = true;
                        handler.removeCallbacks(decodeLetterRunnable);
                        handler.removeCallbacks(insertSpaceRunnable);
                        startFeedbackAsync();
                        updateKeyVisual(true);
                    }
                    return true;
                } else if (action == MotionEvent.ACTION_UP) {
                    if (isKeyDown) {
                        isKeyDown = false;
                        stopFeedbackAsync();
                        updateKeyVisual(false);

                        // Kernel touch timestamps immune to UI/Audio HAL stalls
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
                        stopFeedbackAsync();
                        updateKeyVisual(false);
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void switchTab(int newTab) {
        if (activeTab == newTab) {
            return;
        }
        stopPlayback();
        handler.removeCallbacks(decodeLetterRunnable);
        handler.removeCallbacks(insertSpaceRunnable);
        handler.removeCallbacks(loadNextWordRunnable);
        isTransitioningWord = false;
        currentMorseBuffer.setLength(0);
        updateLiveMorseDisplay();

        activeTab = newTab;
        applyTabUi();
        if (activeTab == TAB_HISTORY) {
            renderHistoryList();
        }
    }

    private void applyTabUi() {
        styleTab(btnTabFree, indTabFree, activeTab == TAB_FREE);
        styleTab(btnTabPractice, indTabPractice, activeTab == TAB_PRACTICE);
        styleTab(btnTabHistory, indTabHistory, activeTab == TAB_HISTORY);
        styleTab(btnTabQCodes, indTabQCodes, activeTab == TAB_QCODES);

        layoutFreeKey.setVisibility(activeTab == TAB_FREE ? View.VISIBLE : View.GONE);
        layoutPractice.setVisibility(activeTab == TAB_PRACTICE ? View.VISIBLE : View.GONE);
        layoutHistory.setVisibility(activeTab == TAB_HISTORY ? View.VISIBLE : View.GONE);
        layoutQCodes.setVisibility(activeTab == TAB_QCODES ? View.VISIBLE : View.GONE);

        boolean showKeyer = (activeTab == TAB_FREE || activeTab == TAB_PRACTICE);
        layoutLiveMorse.setVisibility(showKeyer ? View.VISIBLE : View.GONE);
        btnMorseKey.setVisibility(showKeyer ? View.VISIBLE : View.GONE);
    }

    private void styleTab(Button btn, View indicator, boolean active) {
        btn.setTextColor(active ? HOLO_BLUE : HOLO_TAB_OFF_TEXT);
        indicator.setBackgroundColor(active ? HOLO_BLUE : HOLO_TAB_OFF_LINE);
    }

    private void updateSpeedButton() {
        btnSpeed.setText("SPEED: " + SPEED_WPMS[speedIndex] + " WPM");
        btnMorseKey.setText("HOLD TO KEY\nDot (< " + DOT_THRESHOLDS[speedIndex]
                + "ms)   |   Dash (>= " + DOT_THRESHOLDS[speedIndex] + "ms)");
    }

    private void updateWordSourceButton() {
        if (useCustomWords && hasCustomWordsFile()) {
            btnWordSource.setText("DICT: FILE (" + formatCompactCount(customWordCount) + ")");
        } else {
            btnWordSource.setText("DICT: BUILT-IN (" + BUILTIN_WORDS.length + ")");
        }
    }

    private String formatCompactCount(long count) {
        if (count >= 1000000L) {
            return String.format(Locale.US, "%.1fM", count / 1000000.0);
        } else if (count >= 1000L) {
            return (count / 1000L) + "K";
        }
        return String.valueOf(count);
    }

    private void decodeCurrentSequence() {
        if (currentMorseBuffer.length() == 0) {
            return;
        }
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
        if (isTransitioningWord || currentTargetWord.length() == 0) {
            return;
        }
        practiceDecodedBuffer.append(letter);
        String typed = practiceDecodedBuffer.toString();

        if (typed.equals(currentTargetWord)) {
            handler.removeCallbacks(insertSpaceRunnable);
            streakCount++;
            isTransitioningWord = true;
            tvPracticeInput.setTextColor(HOLO_GREEN);
            tvPracticeFeedback.setTextColor(HOLO_GREEN);
            tvPracticeFeedback.setText("CORRECT!");
            tvStreak.setText("STREAK: " + streakCount);
            tvPracticeInput.setText(typed);

            handler.postDelayed(loadNextWordRunnable, NEXT_WORD_DELAY_MS);
        } else if (currentTargetWord.startsWith(typed)) {
            tvPracticeInput.setTextColor(HOLO_BLUE);
            tvPracticeFeedback.setText("");
            updatePracticeDisplay();
        } else {
            tvPracticeInput.setTextColor(HOLO_RED);
            tvPracticeFeedback.setTextColor(HOLO_RED);
            tvPracticeFeedback.setText("Mismatch - tap CLEAR");
            updatePracticeDisplay();
        }
    }

    private void loadRandomPracticeWord() {
        final int gen = ++wordLoadGeneration;
        practiceDecodedBuffer.setLength(0);
        tvPracticeInput.setTextColor(HOLO_BLUE);
        tvPracticeFeedback.setText("");

        if (!useCustomWords || !hasCustomWordsFile()) {
            currentTargetWord = pickBuiltinWord();
            updatePracticeDisplay();
            return;
        }

        final File file = getCustomWordsFile();
        final String avoid = currentTargetWord;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String picked = pickRandomWordFromFile(file, avoid);
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (gen != wordLoadGeneration) {
                            return;
                        }
                        if (picked != null && picked.length() > 0) {
                            currentTargetWord = picked;
                        } else {
                            currentTargetWord = pickBuiltinWord();
                        }
                        updatePracticeDisplay();
                    }
                });
            }
        }).start();
    }

    private String pickBuiltinWord() {
        String candidate = BUILTIN_WORDS[random.nextInt(BUILTIN_WORDS.length)];
        while (candidate.equals(currentTargetWord) && BUILTIN_WORDS.length > 1) {
            candidate = BUILTIN_WORDS[random.nextInt(BUILTIN_WORDS.length)];
        }
        return candidate;
    }

    // Dynamically seeks random byte offsets in the file using ~512 bytes of RAM
    private String pickRandomWordFromFile(File file, String avoidWord) {
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(file, "r");
            long len = raf.length();
            if (len <= 0L) {
                return null;
            }

            if (len <= 512L) {
                byte[] buf = new byte[(int) len];
                raf.seek(0L);
                int read = raf.read(buf);
                if (read <= 0) {
                    return null;
                }
                List<String> words = extractWordsFromBuffer(buf, read, false, true);
                return pickFromSmallList(words, avoidWord);
            }

            byte[] buf = new byte[512];
            for (int attempt = 0; attempt < 16; attempt++) {
                long pos = (long) (random.nextDouble() * len);
                if (pos >= len) {
                    pos = 0L;
                }
                raf.seek(pos);
                int read = raf.read(buf);
                if (read <= 0) {
                    continue;
                }
                boolean skipLeadingFragment = (pos > 0L);
                boolean hitEof = (pos + read >= len);
                List<String> words = extractWordsFromBuffer(buf, read, skipLeadingFragment, hitEof);
                String picked = pickFromSmallList(words, avoidWord);
                if (picked != null) {
                    return picked;
                }
            }
        } catch (IOException ignored) {
        } finally {
            closeQuietly(raf);
        }
        return null;
    }

    private List<String> extractWordsFromBuffer(byte[] buf, int length, boolean skipFirstFragment, boolean hitEof) {
        List<String> words = new ArrayList<String>();
        int idx = 0;

        if (skipFirstFragment) {
            while (idx < length && isAsciiLetter(buf[idx])) {
                idx++;
            }
        }

        StringBuilder token = new StringBuilder(16);
        while (idx < length) {
            byte b = buf[idx++];
            if (isAsciiLetter(b)) {
                if (token.length() <= 12) {
                    token.append((char) toUpperAscii(b));
                }
            } else {
                if (token.length() >= 2 && token.length() <= 12) {
                    words.add(token.toString());
                }
                token.setLength(0);
            }
        }

        if (hitEof && token.length() >= 2 && token.length() <= 12) {
            words.add(token.toString());
        }
        return words;
    }

    private String pickFromSmallList(List<String> words, String avoidWord) {
        if (words.isEmpty()) {
            return null;
        }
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

    private void updateLiveMorseDisplay() {
        if (currentMorseBuffer.length() == 0) {
            tvLiveMorse.setText("_");
            tvLiveHint.setText("READY");
            tvLiveHint.setTextColor(Color.parseColor("#777777"));
        } else {
            String code = currentMorseBuffer.toString();
            tvLiveMorse.setText(code);
            Character match = MORSE_MAP.get(code);
            if (match != null) {
                tvLiveHint.setText("-> " + match);
                tvLiveHint.setTextColor(HOLO_GREEN);
            } else {
                tvLiveHint.setText("-> ?");
                tvLiveHint.setTextColor(HOLO_AMBER);
            }
        }
    }

    private void updateFreeDecodedDisplay() {
        tvDecodedText.setText(freeDecodedBuffer.toString());
        scrollDecoded.post(new Runnable() {
            @Override
            public void run() {
                scrollDecoded.scrollTo(0, tvDecodedText.getBottom());
            }
        });
    }

    private void updatePracticeDisplay() {
        tvStreak.setText("STREAK: " + streakCount);
        tvTargetWord.setText(currentTargetWord);
        tvPracticeInput.setText(practiceDecodedBuffer.toString());
    }

    private void updateKeyVisual(boolean pressed) {
        if (pressed) {
            btnMorseKey.setBackgroundColor(HOLO_AMBER);
            btnMorseKey.setTextColor(Color.BLACK);
        } else {
            btnMorseKey.setBackgroundColor(HOLO_DARK_BLUE);
            btnMorseKey.setTextColor(Color.WHITE);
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
                .setTitle("Practice Dictionary")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String chosen = items[which];
                        if (chosen.startsWith("Use Built-in")) {
                            useCustomWords = false;
                            prefs.edit().putBoolean("useCustomWords", false).apply();
                            updateWordSourceButton();
                            loadRandomPracticeWord();
                        } else if (chosen.startsWith("Use Loaded External")) {
                            useCustomWords = true;
                            prefs.edit().putBoolean("useCustomWords", true).apply();
                            updateWordSourceButton();
                            loadRandomPracticeWord();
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
        input.setTextColor(Color.WHITE);

        new AlertDialog.Builder(this)
                .setTitle("Load External .txt File")
                .setMessage("Enter path to a plain-text word list:")
                .setView(input)
                .setPositiveButton("Load", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String path = input.getText().toString().trim();
                        if (path.length() > 0) {
                            importWordsFromPathAsync(path);
                        }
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
                        long count = streamCopyAndCountWords(is);
                        finishCustomImport(count, null);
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
                    long count = streamCopyAndCountWords(is);
                    finishCustomImport(count, null);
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
                        if (letterRun >= 2 && letterRun <= 12) {
                            validCount++;
                        }
                        letterRun = 0;
                    }
                }
            }
            if (letterRun >= 2 && letterRun <= 12) {
                validCount++;
            }
            fos.flush();
        } finally {
            closeQuietly(fos);
        }

        if (validCount > 0L) {
            if (targetFile.exists()) {
                targetFile.delete();
            }
            if (!tempFile.renameTo(targetFile)) {
                throw new IOException("Could not save dictionary file");
            }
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
                updateWordSourceButton();
                loadRandomPracticeWord();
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
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString("history_json", arr.toString()).apply();
    }

    private void loadHistoryFromPrefs() {
        historyEntries.clear();
        String json = prefs.getString("history_json", "");
        if (json.length() == 0) {
            return;
        }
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
        } catch (JSONException ignored) {
        }
    }

    private void renderHistoryList() {
        containerHistory.removeAllViews();
        tvHistoryCount.setText("SAVED HISTORY (" + historyEntries.size() + ")");

        if (historyEntries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No saved messages yet.\nTap SAVE in Free Key to store a transmission.");
            empty.setTextColor(Color.parseColor("#666666"));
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
            row.setBackgroundColor(Color.parseColor("#1B1B1B"));
            row.setPadding(dp(10), dp(8), dp(10), dp(8));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, dp(6));
            row.setLayoutParams(lp);

            TextView meta = new TextView(this);
            meta.setText(item.mode + "  •  " + item.time);
            meta.setTextColor(HOLO_BLUE);
            meta.setTextSize(11f);
            meta.setTypeface(null, Typeface.BOLD);

            TextView body = new TextView(this);
            body.setText(item.text);
            body.setTextColor(Color.WHITE);
            body.setTextSize(16f);
            body.setTypeface(Typeface.MONOSPACE);
            body.setPadding(0, dp(2), 0, dp(2));

            TextView morsePreview = new TextView(this);
            morsePreview.setText(encodeToMorsePreview(item.text));
            morsePreview.setTextColor(HOLO_AMBER);
            morsePreview.setTextSize(12f);
            morsePreview.setTypeface(Typeface.MONOSPACE);

            row.addView(meta);
            row.addView(body);
            row.addView(morsePreview);

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showHistoryActionDialog(index, item);
                }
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
                            playMorseForText(item.text, null, null);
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
        btnSubQCodes.setBackgroundColor(showQCodesSubTab ? HOLO_SUB_ACTIVE : Color.parseColor("#222222"));
        btnSubQCodes.setTextColor(showQCodesSubTab ? Color.WHITE : Color.parseColor("#AAAAAA"));
        btnSubMorse.setBackgroundColor(!showQCodesSubTab ? HOLO_SUB_ACTIVE : Color.parseColor("#222222"));
        btnSubMorse.setTextColor(!showQCodesSubTab ? Color.WHITE : Color.parseColor("#AAAAAA"));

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
        row.setBackgroundColor(Color.parseColor("#1B1B1B"));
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
        tvTitle.setTextColor(HOLO_BLUE);
        tvTitle.setTextSize(16f);
        tvTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvMorse = new TextView(this);
        tvMorse.setText(morse);
        tvMorse.setTextColor(HOLO_AMBER);
        tvMorse.setTextSize(14f);
        tvMorse.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);

        top.addView(tvTitle);
        top.addView(tvMorse);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(desc);
        tvDesc.setTextColor(Color.parseColor("#CCCCCC"));
        tvDesc.setTextSize(12f);
        tvDesc.setPadding(0, dp(3), 0, 0);

        row.addView(top);
        row.addView(tvDesc);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playMorseForText(audioText, null, null);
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

    private void playMorseForText(String text, Button btn, String restLabel) {
        stopPlayback();
        String upper = text.toUpperCase(Locale.US).trim();
        if (upper.length() == 0) {
            showToast("Nothing to play");
            return;
        }

        int unit = PLAYBACK_UNITS[speedIndex];
        playbackSteps.clear();

        for (int i = 0; i < upper.length(); i++) {
            char c = upper.charAt(i);
            if (c == ' ') {
                playbackSteps.add(new int[]{0, unit * 4});
                continue;
            }
            String code = CHAR_TO_MORSE.get(c);
            if (code == null) {
                continue;
            }
            for (int j = 0; j < code.length(); j++) {
                int toneMs = (code.charAt(j) == '.') ? unit : (unit * 3);
                playbackSteps.add(new int[]{1, toneMs});
                if (j < code.length() - 1) {
                    playbackSteps.add(new int[]{0, unit});
                }
            }
            playbackSteps.add(new int[]{0, unit * 3});
        }

        if (playbackSteps.isEmpty()) {
            return;
        }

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
        stopToneAsync();
        if (activePlayButton != null && activePlayButtonRestLabel != null) {
            activePlayButton.setText(activePlayButtonRestLabel);
        }
        activePlayButton = null;
        activePlayButtonRestLabel = null;
    }

    // ================= NON-BLOCKING HARDWARE HELPERS =================

    private void runAudioTask(Runnable task) {
        if (!audioExecutor.isShutdown()) {
            try {
                audioExecutor.execute(task);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void initToneGeneratorAsync() {
        runAudioTask(new Runnable() {
            @Override
            public void run() {
                synchronized (audioLock) {
                    if (toneGenerator == null) {
                        try {
                            toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 85);
                        } catch (RuntimeException ignored) {
                            toneGenerator = null;
                        }
                    }
                }
            }
        });
    }

    private void releaseToneGeneratorAsync() {
        runAudioTask(new Runnable() {
            @Override
            public void run() {
                synchronized (audioLock) {
                    if (toneGenerator != null) {
                        try {
                            toneGenerator.stopTone();
                            toneGenerator.release();
                        } catch (RuntimeException ignored) {
                        }
                        toneGenerator = null;
                    }
                }
            }
        });
    }

    private void startToneAsync() {
        runAudioTask(new Runnable() {
            @Override
            public void run() {
                synchronized (audioLock) {
                    if (toneGenerator != null) {
                        try {
                            toneGenerator.startTone(ToneGenerator.TONE_DTMF_1);
                        } catch (RuntimeException ignored) {
                        }
                    }
                }
            }
        });
    }

    private void stopToneAsync() {
        runAudioTask(new Runnable() {
            @Override
            public void run() {
                synchronized (audioLock) {
                    if (toneGenerator != null) {
                        try {
                            toneGenerator.stopTone();
                        } catch (RuntimeException ignored) {
                        }
                    }
                }
            }
        });
    }

    private void startFeedbackAsync() {
        final boolean doVibrate = vibrateEnabled;
        runAudioTask(new Runnable() {
            @Override
            public void run() {
                synchronized (audioLock) {
                    if (toneGenerator != null) {
                        try {
                            toneGenerator.startTone(ToneGenerator.TONE_DTMF_1);
                        } catch (RuntimeException ignored) {
                        }
                    }
                }
                if (doVibrate && vibrator != null && vibrator.hasVibrator()) {
                    vibrator.vibrate(MAX_VIBRATE_MS);
                }
            }
        });
    }

    private void stopFeedbackAsync() {
        runAudioTask(new Runnable() {
            @Override
            public void run() {
                synchronized (audioLock) {
                    if (toneGenerator != null) {
                        try {
                            toneGenerator.stopTone();
                        } catch (RuntimeException ignored) {
                        }
                    }
                }
                if (vibrator != null) {
                    vibrator.cancel();
                }
            }
        });
    }

    private void cancelVibratorAsync() {
        runAudioTask(new Runnable() {
            @Override
            public void run() {
                if (vibrator != null) {
                    vibrator.cancel();
                }
            }
        });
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
            } catch (IOException ignored) {
            }
        }
    }
}
