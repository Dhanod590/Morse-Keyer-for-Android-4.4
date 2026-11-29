package com.example.morsekey;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class MainActivity extends Activity {

    private static final long DOT_THRESHOLD_MS = 200L;
    private static final long LETTER_GAP_MS = 600L;
    private static final long WORD_GAP_MS = 1400L;
    private static final long NEXT_WORD_DELAY_MS = 950L;
    private static final long MAX_VIBRATE_MS = 2000L;

    private static final int COLOR_TAB_ACTIVE = Color.parseColor("#1E88E5");
    private static final int COLOR_TAB_INACTIVE = Color.parseColor("#262B33");
    private static final int COLOR_KEY_IDLE = Color.parseColor("#1E88E5");
    private static final int COLOR_KEY_PRESSED = Color.parseColor("#FFB300");

    private static final Map<String, Character> MORSE_MAP = new HashMap<String, Character>();

    static {
        // Letters A-Z
        MORSE_MAP.put(".-", 'A');
        MORSE_MAP.put("-...", 'B');
        MORSE_MAP.put("-.-.", 'C');
        MORSE_MAP.put("-..", 'D');
        MORSE_MAP.put(".", 'E');
        MORSE_MAP.put("..-.", 'F');
        MORSE_MAP.put("--.", 'G');
        MORSE_MAP.put("....", 'H');
        MORSE_MAP.put("..", 'I');
        MORSE_MAP.put(".---", 'J');
        MORSE_MAP.put("-.-", 'K');
        MORSE_MAP.put(".-..", 'L');
        MORSE_MAP.put("--", 'M');
        MORSE_MAP.put("-.", 'N');
        MORSE_MAP.put("---", 'O');
        MORSE_MAP.put(".--.", 'P');
        MORSE_MAP.put("--.-", 'Q');
        MORSE_MAP.put(".-.", 'R');
        MORSE_MAP.put("...", 'S');
        MORSE_MAP.put("-", 'T');
        MORSE_MAP.put("..-", 'U');
        MORSE_MAP.put("...-", 'V');
        MORSE_MAP.put(".--", 'W');
        MORSE_MAP.put("-..-", 'X');
        MORSE_MAP.put("-.--", 'Y');
        MORSE_MAP.put("--..", 'Z');

        // Digits 0-9
        MORSE_MAP.put("-----", '0');
        MORSE_MAP.put(".----", '1');
        MORSE_MAP.put("..---", '2');
        MORSE_MAP.put("...--", '3');
        MORSE_MAP.put("....-", '4');
        MORSE_MAP.put(".....", '5');
        MORSE_MAP.put("-....", '6');
        MORSE_MAP.put("--...", '7');
        MORSE_MAP.put("---..", '8');
        MORSE_MAP.put("----.", '9');
    }

    // 120 common uppercase English words for Practice Mode
    private static final String[] PRACTICE_WORDS = new String[]{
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

    // UI Views
    private Button btnTabFreeKey;
    private Button btnTabPractice;
    private CheckBox cbVibrate;
    private TextView tvLiveMorse;
    private LinearLayout layoutFreeKey;
    private LinearLayout layoutPractice;
    private ScrollView scrollDecoded;
    private TextView tvDecodedText;
    private Button btnSpace;
    private Button btnClearFree;
    private TextView tvStreak;
    private Button btnClearPractice;
    private Button btnSkipWord;
    private TextView tvTargetWord;
    private TextView tvPracticeInput;
    private TextView tvPracticeFeedback;
    private Button btnMorseKey;

    // Audio & Haptics
    private ToneGenerator toneGenerator;
    private Vibrator vibrator;
    private boolean vibrateEnabled = true;

    // Timing & State
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final StringBuilder currentMorseBuffer = new StringBuilder();
    private final StringBuilder freeDecodedBuffer = new StringBuilder();
    private final StringBuilder practiceDecodedBuffer = new StringBuilder();

    private boolean isPracticeMode = false;
    private boolean isKeyDown = false;
    private boolean isTransitioningWord = false;
    private long pressStartTime = 0L;
    private String currentTargetWord = "";
    private int streakCount = 0;

    private final Runnable decodeLetterRunnable = new Runnable() {
        @Override
        public void run() {
            decodeCurrentSequence();
        }
    };

    private final Runnable insertSpaceRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isPracticeMode && freeDecodedBuffer.length() > 0) {
                char lastChar = freeDecodedBuffer.charAt(freeDecodedBuffer.length() - 1);
                if (lastChar != ' ') {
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);

        bindViews();
        setupListeners();

        if (savedInstanceState != null) {
            isPracticeMode = savedInstanceState.getBoolean("isPracticeMode", false);
            vibrateEnabled = savedInstanceState.getBoolean("vibrateEnabled", true);
            freeDecodedBuffer.append(savedInstanceState.getString("freeDecoded", ""));
            practiceDecodedBuffer.append(savedInstanceState.getString("practiceDecoded", ""));
            currentTargetWord = savedInstanceState.getString("targetWord", "");
            streakCount = savedInstanceState.getInt("streak", 0);
        }

        if (currentTargetWord.length() == 0) {
            currentTargetWord = pickRandomWord();
        }

        cbVibrate.setChecked(vibrateEnabled);
        applyModeUi();
        updateLiveMorseDisplay();
        updateFreeDecodedDisplay();
        updatePracticeDisplay();
    }

    @Override
    protected void onResume() {
        super.onResume();
        initToneGenerator();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopFeedback();
        isKeyDown = false;
        updateKeyVisual(false);
        handler.removeCallbacks(decodeLetterRunnable);
        handler.removeCallbacks(insertSpaceRunnable);
        handler.removeCallbacks(loadNextWordRunnable);
        isTransitioningWord = false;
        releaseToneGenerator();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("isPracticeMode", isPracticeMode);
        outState.putBoolean("vibrateEnabled", vibrateEnabled);
        outState.putString("freeDecoded", freeDecodedBuffer.toString());
        outState.putString("practiceDecoded", practiceDecodedBuffer.toString());
        outState.putString("targetWord", currentTargetWord);
        outState.putInt("streak", streakCount);
    }

    private void bindViews() {
        btnTabFreeKey = (Button) findViewById(R.id.btnTabFreeKey);
        btnTabPractice = (Button) findViewById(R.id.btnTabPractice);
        cbVibrate = (CheckBox) findViewById(R.id.cbVibrate);
        tvLiveMorse = (TextView) findViewById(R.id.tvLiveMorse);
        layoutFreeKey = (LinearLayout) findViewById(R.id.layoutFreeKey);
        layoutPractice = (LinearLayout) findViewById(R.id.layoutPractice);
        scrollDecoded = (ScrollView) findViewById(R.id.scrollDecoded);
        tvDecodedText = (TextView) findViewById(R.id.tvDecodedText);
        btnSpace = (Button) findViewById(R.id.btnSpace);
        btnClearFree = (Button) findViewById(R.id.btnClearFree);
        tvStreak = (TextView) findViewById(R.id.tvStreak);
        btnClearPractice = (Button) findViewById(R.id.btnClearPractice);
        btnSkipWord = (Button) findViewById(R.id.btnSkipWord);
        tvTargetWord = (TextView) findViewById(R.id.tvTargetWord);
        tvPracticeInput = (TextView) findViewById(R.id.tvPracticeInput);
        tvPracticeFeedback = (TextView) findViewById(R.id.tvPracticeFeedback);
        btnMorseKey = (Button) findViewById(R.id.btnMorseKey);
    }

    private void setupListeners() {
        btnTabFreeKey.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchMode(false);
            }
        });

        btnTabPractice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchMode(true);
            }
        });

        cbVibrate.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                vibrateEnabled = isChecked;
                if (!isChecked && vibrator != null) {
                    vibrator.cancel();
                }
            }
        });

        btnSpace.setOnClickListener(new View.OnClickListener() {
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

        btnClearFree.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handler.removeCallbacks(decodeLetterRunnable);
                handler.removeCallbacks(insertSpaceRunnable);
                currentMorseBuffer.setLength(0);
                freeDecodedBuffer.setLength(0);
                updateLiveMorseDisplay();
                updateFreeDecodedDisplay();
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

        btnMorseKey.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                int action = event.getActionMasked();

                if (action == MotionEvent.ACTION_DOWN) {
                    if (!isKeyDown && !isTransitioningWord) {
                        isKeyDown = true;
                        pressStartTime = SystemClock.elapsedRealtime();
                        handler.removeCallbacks(decodeLetterRunnable);
                        handler.removeCallbacks(insertSpaceRunnable);
                        startFeedback();
                        updateKeyVisual(true);
                    }
                    return true;
                } else if (action == MotionEvent.ACTION_UP) {
                    if (isKeyDown) {
                        isKeyDown = false;
                        stopFeedback();
                        updateKeyVisual(false);

                        long duration = SystemClock.elapsedRealtime() - pressStartTime;
                        char symbol = (duration < DOT_THRESHOLD_MS) ? '.' : '-';
                        currentMorseBuffer.append(symbol);
                        updateLiveMorseDisplay();

                        handler.postDelayed(decodeLetterRunnable, LETTER_GAP_MS);
                        handler.postDelayed(insertSpaceRunnable, WORD_GAP_MS);
                    }
                    return true;
                } else if (action == MotionEvent.ACTION_CANCEL) {
                    if (isKeyDown) {
                        isKeyDown = false;
                        stopFeedback();
                        updateKeyVisual(false);
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void switchMode(boolean practiceMode) {
        if (isPracticeMode == practiceMode) {
            return;
        }
        handler.removeCallbacks(decodeLetterRunnable);
        handler.removeCallbacks(insertSpaceRunnable);
        handler.removeCallbacks(loadNextWordRunnable);
        isTransitioningWord = false;
        currentMorseBuffer.setLength(0);
        updateLiveMorseDisplay();

        isPracticeMode = practiceMode;
        applyModeUi();
    }

    private void applyModeUi() {
        if (isPracticeMode) {
            btnTabPractice.setBackgroundColor(COLOR_TAB_ACTIVE);
            btnTabPractice.setTextColor(Color.WHITE);
            btnTabFreeKey.setBackgroundColor(COLOR_TAB_INACTIVE);
            btnTabFreeKey.setTextColor(Color.parseColor("#B0BEC5"));

            layoutFreeKey.setVisibility(View.GONE);
            layoutPractice.setVisibility(View.VISIBLE);
            updatePracticeDisplay();
        } else {
            btnTabFreeKey.setBackgroundColor(COLOR_TAB_ACTIVE);
            btnTabFreeKey.setTextColor(Color.WHITE);
            btnTabPractice.setBackgroundColor(COLOR_TAB_INACTIVE);
            btnTabPractice.setTextColor(Color.parseColor("#B0BEC5"));

            layoutPractice.setVisibility(View.GONE);
            layoutFreeKey.setVisibility(View.VISIBLE);
            updateFreeDecodedDisplay();
        }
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

        if (isPracticeMode) {
            handlePracticeLetter(outputChar);
        } else {
            freeDecodedBuffer.append(outputChar);
            updateFreeDecodedDisplay();
        }
    }

    private void handlePracticeLetter(char letter) {
        if (isTransitioningWord) {
            return;
        }

        practiceDecodedBuffer.append(letter);
        String typed = practiceDecodedBuffer.toString();

        if (typed.equals(currentTargetWord)) {
            handler.removeCallbacks(insertSpaceRunnable);
            streakCount++;
            isTransitioningWord = true;
            tvPracticeInput.setTextColor(Color.parseColor("#66BB6A"));
            tvPracticeFeedback.setTextColor(Color.parseColor("#66BB6A"));
            tvPracticeFeedback.setText("Correct!");
            tvStreak.setText("Streak: " + streakCount);
            tvPracticeInput.setText(typed);

            handler.postDelayed(loadNextWordRunnable, NEXT_WORD_DELAY_MS);
        } else if (currentTargetWord.startsWith(typed)) {
            tvPracticeInput.setTextColor(Color.parseColor("#80CBC4"));
            tvPracticeFeedback.setText("");
            updatePracticeDisplay();
        } else {
            tvPracticeInput.setTextColor(Color.parseColor("#EF5350"));
            tvPracticeFeedback.setTextColor(Color.parseColor("#EF5350"));
            tvPracticeFeedback.setText("Mismatch - tap Clear to retry");
            updatePracticeDisplay();
        }
    }

    private void loadRandomPracticeWord() {
        currentTargetWord = pickRandomWord();
        practiceDecodedBuffer.setLength(0);
        tvPracticeInput.setTextColor(Color.parseColor("#80CBC4"));
        tvPracticeFeedback.setText("");
        updatePracticeDisplay();
    }

    private String pickRandomWord() {
        String candidate = PRACTICE_WORDS[random.nextInt(PRACTICE_WORDS.length)];
        while (candidate.equals(currentTargetWord) && PRACTICE_WORDS.length > 1) {
            candidate = PRACTICE_WORDS[random.nextInt(PRACTICE_WORDS.length)];
        }
        return candidate;
    }

    private void updateLiveMorseDisplay() {
        if (currentMorseBuffer.length() == 0) {
            tvLiveMorse.setText("_");
        } else {
            tvLiveMorse.setText(currentMorseBuffer.toString());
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
        tvStreak.setText("Streak: " + streakCount);
        tvTargetWord.setText(currentTargetWord);
        tvPracticeInput.setText(practiceDecodedBuffer.toString());
    }

    private void updateKeyVisual(boolean pressed) {
        if (pressed) {
            btnMorseKey.setBackgroundColor(COLOR_KEY_PRESSED);
            btnMorseKey.setTextColor(Color.parseColor("#121417"));
        } else {
            btnMorseKey.setBackgroundColor(COLOR_KEY_IDLE);
            btnMorseKey.setTextColor(Color.WHITE);
        }
    }

    private void initToneGenerator() {
        if (toneGenerator == null) {
            try {
                toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
            } catch (RuntimeException ignored) {
                toneGenerator = null;
            }
        }
    }

    private void releaseToneGenerator() {
        if (toneGenerator != null) {
            try {
                toneGenerator.stopTone();
                toneGenerator.release();
            } catch (RuntimeException ignored) {
                // Ignore audio teardown failures on older devices
            }
            toneGenerator = null;
        }
    }

    private void startFeedback() {
        if (toneGenerator != null) {
            try {
                toneGenerator.startTone(ToneGenerator.TONE_DTMF_1);
            } catch (RuntimeException ignored) {
            }
        }
        if (vibrateEnabled && vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(MAX_VIBRATE_MS);
        }
    }

    private void stopFeedback() {
        if (toneGenerator != null) {
            try {
                toneGenerator.stopTone();
            } catch (RuntimeException ignored) {
            }
        }
        if (vibrator != null) {
            vibrator.cancel();
        }
    }
}
