package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnFocusChangeListener;
import android.view.ViewGroup;

import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowPresenter;
import androidx.leanback.widget.SearchBar;
import androidx.leanback.widget.SearchEditText;
import androidx.leanback.widget.SearchOrbView;
import androidx.leanback.widget.SpeechOrbView;
import androidx.leanback.widget.SpeechRecognitionCallback;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.helpers.PermissionHelpers;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import net.gotev.speech.GoogleVoiceTypingDisabledException;
import net.gotev.speech.Speech;
import net.gotev.speech.SpeechDelegate;
import net.gotev.speech.SpeechRecognitionNotAvailable;
import net.gotev.speech.SpeechUtil;

import java.util.ArrayList;
import java.util.List;

public class ChannelHeaderPresenter extends RowPresenter {
    private static final String TAG = ChannelHeaderPresenter.class.getSimpleName();
    private static final String EXTRA_LEANBACK_BADGE_PRESENT = "LEANBACK_BADGE_PRESENT";
    private static final int REQUEST_SPEECH = 0x00000010;
    private static final int RESULTS_CHANGED = 0x1;
    private static final int QUERY_COMPLETE = 0x2;
    private boolean mIsKeyboardAutoShowEnabled;
    private boolean mIsKeyboardFixEnabled;
    private Drawable mBadgeDrawable;
    private int mStatus;
    private String mTitle;

    public interface ChannelHeaderProvider {
        boolean onSearchChange(String newQuery);
        boolean onSearchSubmit(String query);
        void onSearchSettingsClicked();
        String getChannelTitle();
        default String getChannelName() { return null; }
        default String getChannelSubs() { return null; }
        default String getChannelAvatarUrl() { return null; }
        /** null = unknown (button hidden) */
        default Boolean isChannelSubscribed() { return null; }
        default void onSubscribeClicked() { }
    }

    public static class ChannelHeaderCallback extends Row implements ChannelHeaderProvider {
        @Override
        public boolean onSearchChange(String newQuery) {
            return false;
        }

        @Override
        public boolean onSearchSubmit(String query) {
            return false;
        }

        @Override
        public void onSearchSettingsClicked() {

        }

        @Override
        public String getChannelTitle() {
            return null;
        }
    }

    @Override
    protected ViewHolder createRowViewHolder(ViewGroup parent) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View channelHeader = inflater.inflate(R.layout.channel_header, parent, false);
        init(channelHeader);

        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);

        return new ViewHolder(channelHeader);
    }

    private void init(View header) {
        Context context = header.getContext();
        SearchData searchData = SearchData.instance(context);
        mIsKeyboardAutoShowEnabled = searchData.isKeyboardAutoShowEnabled();
        mIsKeyboardFixEnabled = searchData.isKeyboardFixEnabled();
        SearchBar searchBar = header.findViewById(R.id.lb_search_bar);
        SearchOrbView searchOrbView = searchBar.findViewById(R.id.lb_search_bar_search_orb);
        SpeechOrbView speechOrbView = searchBar.findViewById(R.id.lb_search_bar_speech_orb);
        SearchEditText searchTextEditor = searchBar.findViewById(R.id.lb_search_text_editor);
        SearchOrbView searchSettingsOrbView = searchBar.findViewById(R.id.search_settings_orb);
        // Default recognizer. Used when there's no speech callbacks specified.
        searchBar.setSpeechRecognizer(SpeechRecognizer.createSpeechRecognizer(context));
        searchBar.setOnFocusChangeListener((v, focused) -> {
            Log.d(TAG, "search bar focused");
        });
        searchBar.setPermissionListener(() -> PermissionHelpers.verifyMicPermissions(context));
        searchTextEditor.setSelectAllOnFocus(true); // Select all on focus (easy clear previous search)
        boolean tdy = com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowPresenter.isTdyStyle(context);
        if (tdy) {
            initTdySearchPill(searchBar, speechOrbView, searchOrbView, searchSettingsOrbView, searchTextEditor);
        }
        searchTextEditor.setOnFocusChangeListener((v, focused) -> {
            Log.d(TAG, "on search field focused");

            if (tdy) {
                updateTdySearchPill(searchBar, focused);
            }

            if (mIsKeyboardAutoShowEnabled && focused) {
                Helpers.showKeyboardAlt(v.getContext(), v);
            }
        });

        if (mIsKeyboardFixEnabled) {
            KeyHelpers.fixEnterKey(searchTextEditor);
        }

        searchOrbView.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                Helpers.hideKeyboard(context, v);
            }
        });

        searchSettingsOrbView.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                Helpers.hideKeyboard(context, v);
            }
        });

        OnFocusChangeListener previousListener = speechOrbView.getOnFocusChangeListener();
        speechOrbView.setOnFocusChangeListener((v, focused) -> {
            if (!focused) {
                stopSpeechService(context);
            }

            // Fix: Enable edit field dynamic style: white/grey, listening/non listening
            if (previousListener != null) {
                previousListener.onFocusChange(v, focused);
            }
        });
    }

    /**
     * 3DY-Tube: channel search styled like the home "Rechercher" pill (grey, white when focused, search icon),
     * mic / settings / search orbs hidden (submit with the keyboard).
     */
    private void initTdySearchPill(SearchBar searchBar, SpeechOrbView speechOrb, SearchOrbView searchOrb,
                                   SearchOrbView settingsOrb, SearchEditText editor) {
        Context context = searchBar.getContext();
        android.content.res.Resources res = context.getResources();
        speechOrb.setVisibility(View.GONE);
        speechOrb.setFocusable(false);
        searchOrb.setVisibility(View.GONE);
        settingsOrb.setVisibility(View.GONE);

        View items = searchBar.findViewById(R.id.lb_search_bar_items);
        android.widget.RelativeLayout.LayoutParams lp = (android.widget.RelativeLayout.LayoutParams) items.getLayoutParams();
        lp.width = res.getDimensionPixelSize(R.dimen.tdy_channel_search_width);
        lp.height = res.getDimensionPixelSize(R.dimen.tdy_search_pill_height);
        lp.setMarginStart(res.getDimensionPixelSize(R.dimen.tdy_channel_header_padding_start));
        lp.topMargin = 0;
        lp.bottomMargin = 0;
        items.setLayoutParams(lp);
        items.setPadding(res.getDimensionPixelSize(R.dimen.tdy_search_pill_padding_h), 0, res.getDimensionPixelSize(R.dimen.tdy_search_pill_padding_h), 0);

        android.widget.ImageView badge = searchBar.findViewById(R.id.lb_search_bar_badge);
        badge.setImageResource(R.drawable.tdy_ic_search);
        badge.setVisibility(View.VISIBLE);
        android.widget.RelativeLayout.LayoutParams blp = (android.widget.RelativeLayout.LayoutParams) badge.getLayoutParams();
        blp.width = blp.height = res.getDimensionPixelSize(R.dimen.tdy_channel_search_icon_size);
        blp.setMarginStart(0);
        badge.setLayoutParams(blp);

        android.widget.RelativeLayout.LayoutParams elp = (android.widget.RelativeLayout.LayoutParams) editor.getLayoutParams();
        elp.setMarginStart(res.getDimensionPixelSize(R.dimen.tdy_search_pill_icon_padding));
        editor.setLayoutParams(elp);
        editor.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, res.getDimension(R.dimen.tdy_search_pill_text_size));
        editor.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(context, R.font.roboto));
        editor.setPadding(0, 0, 0, 0);
        updateTdySearchPill(searchBar, false);
    }

    private static void updateTdySearchPill(SearchBar searchBar, boolean focused) {
        Context context = searchBar.getContext();
        View items = searchBar.findViewById(R.id.lb_search_bar_items);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(context.getResources().getDimension(R.dimen.tdy_search_pill_radius));
        bg.setColor(androidx.core.content.ContextCompat.getColor(context, focused ? R.color.tdy_focus_fill : R.color.tdy_surface_raised));
        items.setBackground(bg);
        int content = androidx.core.content.ContextCompat.getColor(context, focused ? R.color.tdy_text_on_focus : R.color.tdy_text_secondary);
        SearchEditText editor = searchBar.findViewById(R.id.lb_search_text_editor);
        editor.setTextColor(content);
        editor.setHintTextColor(content);
        android.widget.ImageView badge = searchBar.findViewById(R.id.lb_search_bar_badge);
        badge.setColorFilter(content);
    }

    /** 3DY-Tube: YouTube TV channel header (avatar, name, subscribers), channel search below. */
    private void bindTdyHeader(View root, ChannelHeaderProvider provider, SearchBar searchBar) {
        View header = root.findViewById(R.id.tdy_channel_header);
        if (header == null) {
            return;
        }
        Context context = root.getContext();
        String name = provider.getChannelName();
        android.widget.TextView nameView = root.findViewById(R.id.tdy_channel_name);
        android.widget.TextView subsView = root.findViewById(R.id.tdy_channel_subs);
        android.widget.ImageView avatarView = root.findViewById(R.id.tdy_channel_avatar);
        nameView.setText(name != null ? name : context.getString(R.string.content_type_channel));
        String subs = provider.getChannelSubs();
        subsView.setText(subs);
        subsView.setVisibility(subs != null ? View.VISIBLE : View.GONE);
        String avatar = provider.getChannelAvatarUrl();
        if (avatar != null) {
            avatarView.setVisibility(View.VISIBLE);
            com.bumptech.glide.Glide.with(context.getApplicationContext())
                    .load(avatar)
                    .apply(com.bumptech.glide.request.RequestOptions.circleCropTransform())
                    .into(avatarView);
        } else {
            avatarView.setVisibility(View.GONE);
        }
        searchBar.setTitle(context.getString(R.string.tdy_channel_search));

        android.widget.TextView subscribe = root.findViewById(R.id.tdy_channel_subscribe);
        Boolean subscribed = provider.isChannelSubscribed();
        subscribe.setVisibility(subscribed != null ? View.VISIBLE : View.GONE);
        if (subscribed != null) {
            subscribe.setText(subscribed ? R.string.tdy_player_subscribed : R.string.tdy_player_subscribe);
            subscribe.setOnClickListener(v -> provider.onSubscribeClicked());
        }
    }

    @Override
    protected void onBindRowViewHolder(ViewHolder vh, Object item) {
        super.onBindRowViewHolder(vh, item);

        ChannelHeaderProvider provider = (ChannelHeaderProvider) item;
        SearchBar searchBar = vh.view.findViewById(R.id.lb_search_bar);
        Context context = searchBar.getContext();
        SearchOrbView searchOrbView = searchBar.findViewById(R.id.lb_search_bar_search_orb);
        SpeechOrbView speechOrbView = searchBar.findViewById(R.id.lb_search_bar_speech_orb);
        SearchEditText searchTextEditor = searchBar.findViewById(R.id.lb_search_text_editor);
        SearchOrbView searchSettingsOrbView = searchBar.findViewById(R.id.search_settings_orb);
        String channelName = provider.getChannelTitle();
        searchBar.setTitle(channelName != null ? channelName : context.getString(R.string.content_type_channel));
        bindTdyHeader(vh.view, provider, searchBar);
        switch (SearchData.instance(context).getSpeechRecognizerType()) {
            case SearchData.SPEECH_RECOGNIZER_SYSTEM:
                // NOP
                break;
            case SearchData.SPEECH_RECOGNIZER_INTENT:
                searchBar.setSpeechRecognizer(null);
                searchBar.setSpeechRecognitionCallback(new RecognizerIntentCallback(context, provider, searchBar));
                break;
            case SearchData.SPEECH_RECOGNIZER_GOTEV:
                searchBar.setSpeechRecognizer(null);
                Speech.init(context);
                searchBar.setSpeechRecognitionCallback(new GotevCallback(context, provider, searchBar, speechOrbView));
                break;
        }
        searchBar.setSearchBarListener(new SearchBar.SearchBarListener() {
            @Override
            public void onSearchQueryChange(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onSearchQueryChange %s %s", query,
                        null == provider ? "(null)" : provider));
                if (null != provider) {
                    retrieveResults(provider, query);
                }
            }

            @Override
            public void onSearchQuerySubmit(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onSearchQuerySubmit %s", query));
                submitQuery(provider, query);
            }

            @Override
            public void onKeyboardDismiss(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onKeyboardDismiss %s", query));
                // MOD: don't focus on results row after hiding keyboard
                //queryComplete();
            }
        });
        searchTextEditor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // NOP
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // NOP
            }

            @Override
            public void afterTextChanged(Editable s) {
                //Utils.enableScreensaver(getActivity(), true);
            }
        });
        searchOrbView.setOnOrbClickedListener(v -> submitQuery(provider, getSearchBarText(searchTextEditor)));
        searchSettingsOrbView.setOnOrbClickedListener(v -> provider.onSearchSettingsClicked());

        if (null != mBadgeDrawable) {
            setBadgeDrawable(searchBar, mBadgeDrawable);
        }

        if (null != mTitle) {
            setTitle(searchBar, mTitle);
        }
    }

    private final class RecognizerIntentCallback implements SpeechRecognitionCallback {
        private final Context mContext;
        private final ChannelHeaderProvider mProvider;
        private final SearchBar mSearchBar;

        public RecognizerIntentCallback(Context context, ChannelHeaderProvider provider, SearchBar searchBar) {
            mContext = context;
            mProvider = provider;
            mSearchBar = searchBar;
        }

        @Override
        public void recognizeSpeech() {
            if (PermissionHelpers.hasMicPermissions(mContext)) {
                MessageHelpers.showMessage(mContext, R.string.disable_mic_permission);
            }

            try {
                if (mContext instanceof MotherActivity) {
                    ((MotherActivity) mContext).addOnResult(this::onActivityResult);
                    ((MotherActivity) mContext).startActivityForResult(getRecognizerIntent(mSearchBar), REQUEST_SPEECH);
                }
            } catch (ActivityNotFoundException e) {
                Log.e(TAG, "Cannot find activity for speech recognizer", e);
            } catch (NullPointerException e) {
                Log.e(TAG, "Speech recognizer can't obtain applicationInfo", e);
            }
        }

        private void onActivityResult(int requestCode, int resultCode, Intent data) {
            if (requestCode == REQUEST_SPEECH) {
                switch (resultCode) {
                    case Activity.RESULT_OK:
                        String result = getRecognizerResult(data);
                        if (result != null) {
                            submitQuery(mProvider, result);
                        }
                        break;
                    case Activity.RESULT_CANCELED:
                        Log.i(TAG, "Recognizer canceled");
                        break;
                }
            }
        }
    }

    private final class GotevCallback implements SpeechRecognitionCallback {
        private final Context mContext;
        private final ChannelHeaderProvider mProvider;
        private final SearchBar mSearchBar;
        private final SpeechOrbView mSpeechOrbView;

        public GotevCallback(Context context, ChannelHeaderProvider provider, SearchBar searchBar, SpeechOrbView speechOrbView) {
            mContext = context;
            mProvider = provider;
            mSearchBar = searchBar;
            mSpeechOrbView = speechOrbView;
        }

        @Override
        public void recognizeSpeech() {
            try {
                // you must have android.permission.RECORD_AUDIO granted at this point
                PermissionHelpers.verifyMicPermissions(mContext);
                Speech.getInstance().startListening(new SpeechDelegate() {
                    @Override
                    public void onStartOfSpeech() {
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "speech recognition is now active");
                        showListening(mSpeechOrbView);
                    }

                    @Override
                    public void onSpeechRmsChanged(float value) {
                        com.liskovsoft.sharedutils.mylogger.Log.d(TAG, "rms is now: " + value);
                    }

                    @Override
                    public void onSpeechPartialResults(List<String> results) {
                        StringBuilder str = new StringBuilder();
                        for (String res : results) {
                            str.append(res).append(" ");
                        }

                        String result = str.toString().trim();
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "partial result: " + result);
                        applyExternalQuery(mProvider, mSearchBar, result, true);

                        showNotListening(mSpeechOrbView);
                    }

                    @Override
                    public void onSpeechResult(String result) {
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "result: " + result);
                        applyExternalQuery(mProvider, mSearchBar, result, true);

                        showNotListening(mSpeechOrbView);
                    }
                });
            } catch (SpeechRecognitionNotAvailable | GoogleVoiceTypingDisabledException exc) {
                com.liskovsoft.sharedutils.mylogger.Log.e(TAG, "Speech recognition is not available on this device!");
                // You can prompt the user if he wants to install Google App to have
                // speech recognition, and then you can simply call:
                try {
                    SpeechUtil.redirectUserToGoogleAppOnPlayStore(mContext);
                } catch (ActivityNotFoundException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Returns an intent that can be used to request speech recognition.
     * Built from the base {@link RecognizerIntent#ACTION_RECOGNIZE_SPEECH} plus
     * extras:
     *
     * <ul>
     * <li>{@link RecognizerIntent#EXTRA_LANGUAGE_MODEL} set to
     * {@link RecognizerIntent#LANGUAGE_MODEL_FREE_FORM}</li>
     * <li>{@link RecognizerIntent#EXTRA_PARTIAL_RESULTS} set to true</li>
     * <li>{@link RecognizerIntent#EXTRA_PROMPT} set to the search bar hint text</li>
     * </ul>
     */
    private Intent getRecognizerIntent(SearchBar searchBar) {
        Intent recognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        if (searchBar != null && searchBar.getHint() != null) {
            recognizerIntent.putExtra(RecognizerIntent.EXTRA_PROMPT, searchBar.getHint());
        }
        recognizerIntent.putExtra(EXTRA_LEANBACK_BADGE_PRESENT, mBadgeDrawable != null);
        return recognizerIntent;
    }

    private String getRecognizerResult(Intent intent) {
        ArrayList<String> matches = intent.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        return matches != null && matches.size() > 0 ? matches.get(0) : null;
    }

    private void submitQuery(ChannelHeaderProvider provider, String query) {
        if (query == null) {
            return;
        }
        
        if (null != provider) {
            provider.onSearchSubmit(query);
        }
    }

    private String getSearchBarText(SearchEditText searchTextEditor) {
        return searchTextEditor.getText().toString();
    }

    private void retrieveResults(ChannelHeaderProvider provider, String searchQuery) {
        if (BuildConfig.DEBUG) Log.v(TAG, "retrieveResults " + searchQuery);
        if (provider.onSearchChange(searchQuery)) {
            mStatus &= ~QUERY_COMPLETE;
        }
    }

    private void stopSpeechService(Context context) {
        // Note: Other services don't need to be stopped

        if (SearchData.instance(context).getSpeechRecognizerType() != SearchData.SPEECH_RECOGNIZER_GOTEV) {
            return;
        }

        try {
            Speech.getInstance().stopListening();
        } catch (IllegalArgumentException | NoSuchMethodError e) { // Speech service not registered/Android 4 (no such method)
            e.printStackTrace();
        }
    }

    private void setTitle(SearchBar searchBar, String title) {
        mTitle = title;
        if (null != searchBar) {
            searchBar.setTitle(title);
        }
    }

    private void setBadgeDrawable(SearchBar searchBar, Drawable drawable) {
        mBadgeDrawable = drawable;
        if (null != searchBar) {
            searchBar.setBadgeDrawable(drawable);
        }
    }

    private void applyExternalQuery(ChannelHeaderProvider provider, SearchBar mSearchBar, String query, boolean submit) {
        if (query == null || mSearchBar == null) {
            return;
        }
        mSearchBar.setSearchQuery(query);
        if (submit) {
            submitQuery(provider, query);
        }
    }

    private void showListening(SpeechOrbView speechOrbView) {
        if (speechOrbView != null) {
            speechOrbView.showListening();
        }
    }

    private void showNotListening(SpeechOrbView speechOrbView) {
        if (speechOrbView != null) {
            speechOrbView.showNotListening();
        }

        //if (mSearchTextEditor != null) {
        //    // Hide "Speak to search" when not listening
        //    mSearchTextEditor.setHint("");
        //}
    }
}
