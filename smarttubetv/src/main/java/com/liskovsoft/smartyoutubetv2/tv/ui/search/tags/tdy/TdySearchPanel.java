package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.tdy;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * 3DY-Tube: YouTube TV search panel (refs/tv_recherche.png): suggestions on the left, on-screen A-Z keyboard on the right.
 * All sizes are taken from the reference (1920x1080 = 960x540 dp).
 */
public class TdySearchPanel extends FrameLayout {
    public interface Callback {
        void onText(String text);
        void onSubmit();
        void onVoice();
        void onSuggestion(String suggestion);
    }

    private static final String[][] LETTERS = {
            {"A", "B", "C", "D", "E", "F", "G"},
            {"H", "I", "J", "K", "L", "M", "N"},
            {"O", "P", "Q", "R", "S", "T", "U"},
            {"V", "W", "X", "Y", "Z", "-", "'"}};
    private static final String[][] SYMBOLS = {
            {"1", "2", "3", "4", "5", "6", "7"},
            {"8", "9", "0", "é", "è", "à", "ç"},
            {"&", "#", "(", ")", "@", "!", "?"},
            {":", ".", ",", "\"", "/", "+", "_"}};
    private static final int MAX_SUGGESTIONS = 10;

    private final Callback mCallback;
    private final LinearLayout mSuggestions;
    private final List<TextView> mCharKeys = new ArrayList<>();
    private final StringBuilder mText = new StringBuilder();
    private final TextView mFirstKey;
    private boolean mSymbols;

    public TdySearchPanel(Context context, Callback callback) {
        super(context);
        mCallback = callback;

        mSuggestions = new LinearLayout(context);
        mSuggestions.setOrientation(LinearLayout.VERTICAL);
        LayoutParams slp = new LayoutParams(dp(264), LayoutParams.WRAP_CONTENT);
        slp.leftMargin = dp(82);
        slp.topMargin = dp(87);
        addView(mSuggestions, slp);

        LinearLayout keyboard = new LinearLayout(context);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        LayoutParams klp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        klp.leftMargin = dp(357);
        klp.topMargin = dp(84);
        addView(keyboard, klp);

        TextView first = null;
        for (int r = 0; r < LETTERS.length; r++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < LETTERS[r].length; c++) {
                TextView key = createKey(LETTERS[r][c]);
                key.setOnClickListener(v -> type(((TextView) v).getText().toString().toLowerCase()));
                mCharKeys.add(key);
                row.addView(key, new LinearLayout.LayoutParams(dp(33), dp(33)));
                if (first == null) {
                    first = key;
                }
            }
            View special = createSpecialKey(r);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(44), dp(33));
            sp.leftMargin = dp(5);
            row.addView(special, sp);
            keyboard.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        mFirstKey = first;

        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(3);
        blp.leftMargin = dp(3);
        keyboard.addView(buttons, blp);
        buttons.addView(createButton(R.string.tdy_key_space, v -> type(" ")), buttonParams(66, 0));
        buttons.addView(createButton(R.string.tdy_key_clear, v -> setText("")), buttonParams(66, 6));
        buttons.addView(createButton(R.string.tdy_key_search, v -> mCallback.onSubmit()), buttonParams(88, 6));
    }

    private LinearLayout.LayoutParams buttonParams(int widthDp, int marginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(widthDp), dp(27));
        lp.leftMargin = dp(marginDp);
        return lp;
    }

    private TextView createKey(String text) {
        TextView key = new TextView(getContext());
        key.setText(text);
        key.setGravity(Gravity.CENTER);
        key.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        key.setTypeface(ResourcesCompat.getFont(getContext(), R.font.roboto));
        key.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.tdy_key_text));
        key.setBackgroundResource(R.drawable.tdy_key_bg);
        key.setIncludeFontPadding(false);
        key.setFocusable(true);
        key.setClickable(true);
        return key;
    }

    private View createSpecialKey(int row) {
        switch (row) {
            case 0:
                return createIconKey(R.drawable.tdy_ic_backspace, v -> {
                    if (mText.length() > 0) {
                        setText(mText.substring(0, mText.length() - 1));
                    }
                });
            case 1:
                TextView symbols = createKey("&123");
                symbols.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                symbols.setTypeface(ResourcesCompat.getFont(getContext(), R.font.roboto_medium));
                symbols.setOnClickListener(v -> toggleSymbols((TextView) v));
                return symbols;
            case 2:
                // Fire TV has no speech recognizer for apps (voice goes through Alexa): no mic key there
                if (isVoiceAvailable()) {
                    return createIconKey(R.drawable.tdy_ic_mic, v -> mCallback.onVoice());
                }
                View none = new View(getContext());
                none.setFocusable(false);
                return none;
            default:
                View empty = new View(getContext());
                empty.setFocusable(false);
                return empty;
        }
    }

    private boolean isVoiceAvailable() {
        try {
            return android.speech.SpeechRecognizer.isRecognitionAvailable(getContext());
        } catch (RuntimeException e) {
            return false;
        }
    }

    private View createIconKey(int icon, OnClickListener listener) {
        ImageView key = new ImageView(getContext());
        key.setImageResource(icon);
        key.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = dp(7);
        key.setPadding(pad, pad, pad, pad);
        key.setImageTintList(ContextCompat.getColorStateList(getContext(), R.color.tdy_key_text));
        key.setBackgroundResource(R.drawable.tdy_key_bg);
        key.setFocusable(true);
        key.setClickable(true);
        key.setOnClickListener(listener);
        key.setDuplicateParentStateEnabled(false);
        return key;
    }

    private TextView createButton(int text, OnClickListener listener) {
        TextView button = new TextView(getContext());
        button.setText(text);
        button.setGravity(Gravity.CENTER);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        button.setTypeface(ResourcesCompat.getFont(getContext(), R.font.roboto_bold));
        button.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.tdy_key_button_text));
        button.setBackgroundResource(R.drawable.tdy_key_button_bg);
        button.setFocusable(true);
        button.setClickable(true);
        button.setOnClickListener(listener);
        return button;
    }

    private void toggleSymbols(TextView toggle) {
        mSymbols = !mSymbols;
        String[][] layout = mSymbols ? SYMBOLS : LETTERS;
        int i = 0;
        for (String[] row : layout) {
            for (String ch : row) {
                mCharKeys.get(i++).setText(ch);
            }
        }
        toggle.setText(mSymbols ? "ABC" : "&123");
    }

    private void type(String chars) {
        setText(mText + chars);
    }

    /** Sets the text and notifies the callback (search bar update + suggestions). */
    public void setText(String text) {
        syncText(text);
        mCallback.onText(mText.toString());
    }

    /** Sets the text without notifying (text changed elsewhere: voice, suggestion). */
    public void syncText(String text) {
        mText.setLength(0);
        if (text != null) {
            mText.append(text);
        }
    }

    public void setSuggestions(List<String> suggestions) {
        View focused = mSuggestions.findFocus();
        int focusedIndex = focused != null ? mSuggestions.indexOfChild(focused) : -1;
        mSuggestions.removeAllViews();
        if (suggestions == null) {
            return;
        }
        for (int i = 0; i < Math.min(MAX_SUGGESTIONS, suggestions.size()); i++) {
            String suggestion = suggestions.get(i);
            TextView item = new TextView(getContext());
            item.setText(suggestion);
            item.setSingleLine(true);
            item.setEllipsize(android.text.TextUtils.TruncateAt.END);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            item.setTypeface(ResourcesCompat.getFont(getContext(), R.font.roboto_bold));
            item.setTextColor(ContextCompat.getColorStateList(getContext(), R.color.tdy_suggestion_text));
            item.setBackgroundResource(R.drawable.tdy_suggestion_bg);
            android.graphics.drawable.Drawable icon = ContextCompat.getDrawable(getContext(), R.drawable.tdy_ic_search).mutate();
            icon.setBounds(0, 0, dp(17), dp(17));
            item.setCompoundDrawablesRelative(icon, null, null, null);
            item.setCompoundDrawableTintList(ContextCompat.getColorStateList(getContext(), R.color.tdy_suggestion_text));
            item.setCompoundDrawablePadding(dp(10));
            item.setPadding(dp(8), 0, dp(8), 0);
            item.setFocusable(true);
            item.setClickable(true);
            item.setOnClickListener(v -> mCallback.onSuggestion(suggestion));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(27));
            lp.bottomMargin = dp(6);
            mSuggestions.addView(item, lp);
        }
        if (focusedIndex != -1) {
            View target = mSuggestions.getChildAt(Math.min(focusedIndex, mSuggestions.getChildCount() - 1));
            if (target != null) {
                target.requestFocus();
            } else {
                mFirstKey.requestFocus();
            }
        }
    }

    /** Initial focus: first suggestion, else "A". */
    public void focusDefault() {
        if (findFocus() != null) {
            return;
        }
        if (mSuggestions.getChildCount() > 0) {
            mSuggestions.getChildAt(0).requestFocus();
        } else {
            mFirstKey.requestFocus();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

}
