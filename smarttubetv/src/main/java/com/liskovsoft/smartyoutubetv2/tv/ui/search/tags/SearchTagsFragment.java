package com.liskovsoft.smartyoutubetv2.tv.ui.search.tags;

import android.os.Bundle;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.Presenter;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.vineyard.SearchTagsFragmentBase;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

public class SearchTagsFragment extends SearchTagsFragmentBase {
    private static final String TAG = SearchTagsFragment.class.getSimpleName();
    private SearchPresenter mSearchPresenter;
    private Map<Integer, VideoGroupObjectAdapter> mSearchGroupAdapters;
    private String mSearchQuery;
    private String mNewQuery;
    private VideoCardPresenter mCardPresenter;
    private ShortsCardPresenter mShortsPresenter;
    private SearchData mSearchData;
    private boolean mIsFragmentCreated;
    private CrashRestorer mCrashRestorer;
    // 3DY-Tube: YouTube TV search page (refs/tv_recherche.png)
    private com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.tdy.TdySearchPanel mTdyPanel;
    private boolean mTdyFocusResults;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        if (getContext() == null) {
            throw new IllegalStateException("Can't create SearchTagsFragment: the context is null");
        }

        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mSearchPresenter = SearchPresenter.instance(getContext());
        mSearchPresenter.setView(this);
        mCardPresenter = new VideoCardPresenter();
        mShortsPresenter = new ShortsCardPresenter();
        mSearchGroupAdapters = new HashMap<>();
        mSearchData = SearchData.instance(getContext());

        setupEventListeners();
        setKeyboardAutoShowEnabled(mSearchData.isKeyboardAutoShowEnabled());
        setKeyboardFixEnabled(mSearchData.isKeyboardFixEnabled());
        setTypingCorrectionDisabled(mSearchData.isTypingCorrectionDisabled());
    }

    private void setupEventListeners() {
        ItemViewLongPressedListener listener = new ItemViewLongPressedListener();
        mCardPresenter.setOnItemViewLongPressedListener(listener);
        mShortsPresenter.setOnItemViewLongPressedListener(listener);
        setSearchTagsLongPressListener(listener);
    }

    private boolean isTdy() {
        return mTdyPanel != null;
    }

    @Override
    public void onViewCreated(@NonNull android.view.View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getContext() == null || !com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks.PlaybackTransportRowPresenter.isTdyStyle(getContext())) {
            return;
        }

        initTdy(view);
    }

    private void initTdy(android.view.View root) {
        android.content.Context context = root.getContext();
        android.content.res.Resources res = context.getResources();
        float density = res.getDisplayMetrics().density;
        androidx.leanback.widget.SearchBar searchBar = root.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_bar);
        android.view.View items = searchBar.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_bar_items);
        androidx.leanback.widget.SearchEditText editor = searchBar.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_text_editor);

        // Orbs hidden: the on-screen keyboard has search / voice keys
        for (int id : new int[] {com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_bar_speech_orb,
                com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_bar_search_orb, com.liskovsoft.smartyoutubetv2.tv.R.id.search_settings_orb}) {
            android.view.View orb = searchBar.findViewById(id);
            if (orb != null) {
                orb.setVisibility(android.view.View.GONE);
                orb.setFocusable(false);
            }
        }

        // Search bar: big pill (561x36 dp at 78,33)
        android.view.ViewGroup.MarginLayoutParams barLp = (android.view.ViewGroup.MarginLayoutParams) searchBar.getLayoutParams();
        barLp.topMargin = Math.round(33 * density);
        searchBar.setLayoutParams(barLp);
        android.widget.RelativeLayout.LayoutParams lp = (android.widget.RelativeLayout.LayoutParams) items.getLayoutParams();
        lp.width = Math.round(561 * density);
        lp.height = Math.round(36 * density);
        lp.setMarginStart(Math.round(78 * density));
        lp.topMargin = 0;
        lp.bottomMargin = 0;
        items.setLayoutParams(lp);
        items.setPadding(Math.round(16 * density), 0, Math.round(16 * density), 0);
        android.widget.RelativeLayout.LayoutParams elp = (android.widget.RelativeLayout.LayoutParams) editor.getLayoutParams();
        elp.setMarginStart(0);
        editor.setLayoutParams(elp);
        editor.setPadding(0, 0, 0, 0);
        editor.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 21);
        editor.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(context, com.liskovsoft.smartyoutubetv2.tv.R.font.roboto_bold));
        editor.setHint(com.liskovsoft.smartyoutubetv2.tv.R.string.tdy_search_pill);
        // No system keyboard: text comes from the on-screen keyboard
        editor.setFocusable(false);
        editor.setFocusableInTouchMode(false);
        items.setFocusable(true);
        items.setClickable(true);
        items.setOnClickListener(v -> showTdyPanel(true));
        items.setOnFocusChangeListener((v, focused) -> updateTdyBar(items, editor, focused));
        updateTdyBar(items, editor, false);

        mTdyPanel = new com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.tdy.TdySearchPanel(context,
                new com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.tdy.TdySearchPanel.Callback() {
                    @Override
                    public void onText(String text) {
                        mNewQuery = TextUtils.isEmpty(text) ? null : text; // not a voice query
                        setSearchQuery(text, false);
                        if (TextUtils.isEmpty(text)) {
                            loadSearchTags("");
                        }
                    }

                    @Override
                    public void onSubmit() {
                        String text = getSearchBarText();
                        if (!TextUtils.isEmpty(text)) {
                            submitQuery(text);
                        }
                    }

                    @Override
                    public void onVoice() {
                        startRecognition();
                    }

                    @Override
                    public void onSuggestion(String suggestion) {
                        mTdyPanel.syncText(suggestion);
                        setSearchQuery(suggestion, true);
                    }
                });
        ((android.view.ViewGroup) root.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_frame)).addView(mTdyPanel,
                new android.widget.FrameLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT));

        // Logo top right
        android.widget.ImageView logo = new android.widget.ImageView(context);
        logo.setImageResource(com.liskovsoft.smartyoutubetv2.tv.R.drawable.tdy_logo);
        logo.setAdjustViewBounds(true);
        android.widget.FrameLayout.LayoutParams logoLp = new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(24 * density), android.view.Gravity.END | android.view.Gravity.TOP);
        logoLp.topMargin = Math.round(39 * density);
        logoLp.rightMargin = Math.round(54 * density);
        ((android.view.ViewGroup) root.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_frame)).addView(logo, logoLp);

        setTdySuggestionsListener(suggestions -> {
            if (mTdyPanel != null) {
                mTdyPanel.setSuggestions(suggestions);
                if (mTdyPanel.getVisibility() == android.view.View.VISIBLE) {
                    mTdyPanel.focusDefault();
                }
            }
        });
        showTdyPanel(true);
    }

    private void updateTdyBar(android.view.View items, android.widget.TextView editor, boolean focused) {
        android.content.Context context = items.getContext();
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(items.getLayoutParams().height / 2f);
        bg.setColor(androidx.core.content.ContextCompat.getColor(context,
                focused ? com.liskovsoft.smartyoutubetv2.tv.R.color.tdy_focus_fill : com.liskovsoft.smartyoutubetv2.tv.R.color.tdy_surface_raised));
        items.setBackground(bg);
        editor.setTextColor(focused ? androidx.core.content.ContextCompat.getColor(context, com.liskovsoft.smartyoutubetv2.tv.R.color.tdy_text_on_focus) : 0xFFFFFFFF);
        editor.setHintTextColor(focused ? 0xFF606060 : 0xFF6E6E6E);
    }

    /** Keyboard + suggestions visible (results hidden), or results visible. */
    private void showTdyPanel(boolean show) {
        if (mTdyPanel == null || getView() == null) {
            return;
        }
        android.view.View results = getView().findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_results_frame);
        mTdyPanel.setVisibility(show ? android.view.View.VISIBLE : android.view.View.GONE);
        // bar: wide while typing, narrower above the results (refs/tv_recherche_resultats.png)
        android.view.View items = getView().findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_bar_items);
        if (items != null) {
            android.view.ViewGroup.LayoutParams ilp = items.getLayoutParams();
            ilp.width = Math.round((show ? 561 : 315) * getResources().getDisplayMetrics().density);
            items.setLayoutParams(ilp);
        }
        if (results != null) {
            results.setVisibility(show ? android.view.View.GONE : android.view.View.VISIBLE);
        }
        if (show) {
            mTdyPanel.syncText(getSearchBarText());
            mTdyPanel.post(() -> mTdyPanel.focusDefault());
        }
    }

    /** Rows are laid out asynchronously: retry until a card has the focus. */
    private void focusTdyResults(int attempts) {
        androidx.leanback.widget.VerticalGridView grid = getRowsSupportFragment() != null ? getRowsSupportFragment().getVerticalGridView() : null;
        if (grid == null || attempts <= 0 || mTdyPanel == null || mTdyPanel.getVisibility() == android.view.View.VISIBLE) {
            return;
        }
        if (grid.getChildCount() > 0 && grid.requestFocus() && grid.hasFocus()) {
            return;
        }
        grid.postDelayed(() -> focusTdyResults(attempts - 1), 150);
    }

    /** BACK on the results returns to the keyboard. */
    public boolean onTdyBack() {
        if (mTdyPanel != null && mTdyPanel.getVisibility() != android.view.View.VISIBLE) {
            showTdyPanel(true);
            return true;
        }
        return false;
    }

    @Override
    public void focusOnSearchField() {
        if (isTdy()) {
            showTdyPanel(true);
            return;
        }
        super.focusOnSearchField();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistVideo(outState, mSearchPresenter.getCurrentVideo());
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mSearchPresenter.onViewInitialized();

        // Restore state after crash
        mCrashRestorer.restorePlayback();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mSearchPresenter.onViewDestroyed();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mSearchPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void updateSearch(VideoGroup group) {
        if (isComputingLayout(group)) {
            return;
        }

        freeze(true);

        update(group);

        freeze(false);

        if (mTdyFocusResults && getRowsSupportFragment() != null && getRowsSupportFragment().getVerticalGridView() != null
                && hasResults()) {
            mTdyFocusResults = false;
            getRowsSupportFragment().setSelectedPosition(0);
            focusTdyResults(10);
        }
    }

    @Override
    public void clearSearch() {
        mSearchQuery = null;

        for (VideoGroupObjectAdapter adapter : mSearchGroupAdapters.values()) {
            adapter.clear();
        }

        mSearchGroupAdapters.clear();

        ObjectAdapter resultsAdapter = getResultsAdapter();

        if (resultsAdapter == null) {
            return;
        }

        int size = resultsAdapter.size();
        int index = 0;

        for (int i = 0; i < size; i++) {
            Object row = resultsAdapter.get(index);
            if (row instanceof ListRow &&
                    ((ListRow) row).getAdapter() instanceof VideoGroupObjectAdapter) {
                // Notify about changes (could help with search autofocus)
                detachAdapter(index);
            } else {
                index++;
            }
        }
    }

    @Override
    public void clearSearchTags() {
        clearTags();
    }

    @Override
    public void removeSearchTag(Tag tag) {
        removeTag(tag);
    }

    @Override
    public void setTagsProvider(MediaServiceSearchTagProvider provider) {
        setSearchTagsProvider(provider);
    }

    @Override
    public void startSearch(String searchText) {
        startSearch(searchText, false);
    }

    @Override
    public String getSearchText() {
        return getSearchBarText();
    }

    @Override
    public void startVoiceRecognition() {
        startSearch(null, true);
    }

    @Override
    public boolean onQueryTextChange(String newQuery) {
        loadSearchTags(newQuery);

        // Commit on voice input.
        // Note, that voice detection is far from ideal and may results duplicate search loading.
        if (isVoiceQuery(newQuery)) {
            loadSearchResult(newQuery);
        }

        return true;
    }

    @Override
    public boolean onQueryTextSubmit(String query) {
        loadSearchResult(query);
        return true;
    }

    @Override
    protected void focusOnResults() {
        if (mSearchData.isFocusOnResultsEnabled() && !TextUtils.isEmpty(mNewQuery)) {
            super.focusOnResults();
            if (getRowsSupportFragment() != null) {
                // Move selection to the videos (second row)
                getRowsSupportFragment().setSelectedPosition(findResultsIndex());
            }
        }
    }

    /**
     * Usually, but not always: first row - tags, second row is video results
     */
    private int findResultsIndex() {
        ObjectAdapter rows = getResultsAdapter();

        int index = -1;

        for (int i = 0; i < rows.size(); i++) {
            Object row = rows.get(i);
            if (row instanceof ListRow &&
                ((ListRow) row).getAdapter() instanceof VideoGroupObjectAdapter) {
                index = i;
                break;
            }
        }

        return index;
    }

    @Override
    protected void onItemViewClicked(Object item) {
        if (item instanceof Video) {
            mSearchPresenter.onVideoItemClicked((Video) item);
        } else if (item instanceof Tag) {
            startSearch(((Tag) item).tag, false);
        }
    }

    @Override
    protected void onItemViewSelected(Object item) {
        if (item instanceof Video) {
            mSearchPresenter.onVideoItemSelected((Video) item);
            checkScrollEnd((Video) item);
        }
    }

    /**
     * Fix: voice search: autofocus on results (mNewQuery is null)
     */
    @Override
    protected void submitQuery(String query) {
        mNewQuery = query;
        super.submitQuery(query);
    }

    @Override
    public void onSearchSettingsClicked() {
        mSearchPresenter.onSearchSettingsClicked();
    }

    private void checkScrollEnd(Video item) {
        VideoGroupObjectAdapter resultsAdapter = getItemResultsAdapter(item);

        if (resultsAdapter == null) {
            return;
        }

        int size = resultsAdapter.size();
        int index = resultsAdapter.indexOf(item);

        if (index > (size - ViewUtil.ROW_SCROLL_CONTINUE_NUM)) {
            mSearchPresenter.onScrollEnd((Video) resultsAdapter.get(size - 1));
        }
    }

    private VideoGroupObjectAdapter getItemResultsAdapter(Video item) {
        for (VideoGroupObjectAdapter adapter : mSearchGroupAdapters.values()) {
            int index = adapter.indexOf(item);

            if (index != -1) {
                return adapter;
            }
        }
        
        return null;
    }

    private void startSearch(String searchText, boolean enableRecognition) {
        mNewQuery = null;

        if (searchText != null) {
            setSearchQuery(searchText, true);
        } else {
            selectAllText();
            loadSearchTags("");
            // Show suggested videos on empty search
            loadSearchResult("");

            if (enableRecognition && isRecognitionAvailable()) {
                startRecognition();
            } else {
                focusOnSearchField();
            }
        }

        if (getRowsSupportFragment() != null) {
            // Move selection to the top
            getRowsSupportFragment().setSelectedPosition(0);
        }
    }

    private boolean isRecognitionAvailable() {
        try {
            return SpeechRecognizer.isRecognitionAvailable(getContext());
        } catch (NullPointerException e) {
            // Attempt to invoke virtual method 'android.content.pm.PackageManager android.content.Context.getPackageManager()' on a null object reference
            return false;
        }
    }

    private void update(VideoGroup group) {
        int action = group.getAction();

        if (action == VideoGroup.ACTION_REPLACE) {
            clearSearch();
        } else if (action == VideoGroup.ACTION_SYNC) {
            VideoGroupObjectAdapter adapter = mSearchGroupAdapters.get(group.getId());
            if (adapter != null) {
                adapter.sync(group);
            }
            return;
        }

        if (group.isEmpty()) {
            return;
        }

        HeaderItem rowHeader = new HeaderItem(group.getTitle());
        int mediaGroupId = group.getId(); // Create unique int from category.

        VideoGroupObjectAdapter existingAdapter = mSearchGroupAdapters.get(mediaGroupId);

        if (existingAdapter == null) {
            VideoGroupObjectAdapter mediaGroupAdapter = new VideoGroupObjectAdapter(group, group.isShorts() ? mShortsPresenter : mCardPresenter);

            mSearchGroupAdapters.put(mediaGroupId, mediaGroupAdapter);
            
            attachAdapter(getResultsAdapter().size(), rowHeader, mediaGroupAdapter);
        } else {
            Log.d(TAG, "Continue row %s %s", group.getTitle(), System.currentTimeMillis());

            existingAdapter.add(group); // continue row
        }
    }

    private void loadSearchResult(String searchQuery) {
        // Don't show suggested videos (empty query).
        // They are inaccurate and usually have problems with layout.
        if (isTdy() && !TextUtils.isEmpty(searchQuery)) {
            // a real search (keyboard, suggestion, voice): show the results
            mTdyPanel.syncText(searchQuery);
            showTdyPanel(false);
            mTdyFocusResults = true;
        }
        if (!TextUtils.isEmpty(searchQuery) && !searchQuery.equals(mSearchQuery)) {
            mSearchQuery = searchQuery;
            mSearchPresenter.onSearch(searchQuery);
        }
    }

    /**
     * Check that previous query is null
     */
    private boolean isVoiceQuery(String newQuery) {
        if (TextUtils.isEmpty(newQuery)) {
            mNewQuery = null;
            return false;
        }

        boolean isVoice = mNewQuery == null && newQuery.length() > 1;

        mNewQuery = newQuery;

        return isVoice;
    }

    private int findPositionById(int id) {
        if (getResultsAdapter() != null) {
            VideoGroupObjectAdapter needed = mSearchGroupAdapters.get(id);
            for (int i = 0; i < getResultsAdapter().size(); i++) {
                Object row = getResultsAdapter().get(i);

                if (row instanceof ListRow) {
                    // Could be one of those: TagAdapter, VideoGroupObjectAdapter
                    ObjectAdapter adapter = ((ListRow) row).getAdapter();
                    if (adapter == needed) {
                        return i;
                    }
                }
            }
        }

        return -1;
    }

    private boolean isComputingLayout(VideoGroup group) {
        int action = group.getAction();

        // Attempt to fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        if (action == VideoGroup.ACTION_SYNC && getRowsSupportFragment() != null && getRowsSupportFragment().getVerticalGridView() != null) {
            int position = findPositionById(group.getId());
            if (position != -1) {
                RecyclerView.ViewHolder viewHolder = getRowsSupportFragment().getVerticalGridView().findViewHolderForAdapterPosition(position);
                if (viewHolder != null) {
                    Object nestedRecyclerView = Helpers.getField(viewHolder, "mNestedRecyclerView");
                    if (nestedRecyclerView instanceof WeakReference) {
                        Object recyclerView = ((WeakReference<?>) nestedRecyclerView).get();
                        return recyclerView instanceof RecyclerView && ((RecyclerView) recyclerView).isComputingLayout();
                    }
                }
            }
        }

        return false;
    }

    public void onFinish() {
        mSearchPresenter.onFinish();
    }

    @Override
    public void finishReally() {
        LeanbackActivity activity = (LeanbackActivity) getActivity();

        if (activity != null) {
            activity.finishReally();
        }
    }

    private final class ItemViewLongPressedListener implements OnItemLongPressedListener {
        @Override
        public void onItemLongPressed(Presenter.ViewHolder itemViewHolder, Object item) {
            if (item instanceof Video) {
                mSearchPresenter.onVideoItemLongClicked((Video) item);
            } else if (item instanceof Tag) {
                mSearchPresenter.onTagLongClicked((Tag) item);
                //startSearch(((Tag) item).tag, false);
            }
        }
    }
}
