package com.liskovsoft.smartyoutubetv2.tv.ui.channel;

import android.os.Bundle;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter.ChannelHeaderCallback;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultipleRowsFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;
import com.liskovsoft.googlecommon.common.helpers.YouTubeHelper;

public class ChannelFragment extends MultipleRowsFragment implements ChannelView {
    private static final String TAG = ChannelFragment.class.getSimpleName();
    private ChannelPresenter mChannelPresenter;
    private ProgressBarManager mProgressBarManager;
    private boolean mIsFragmentCreated;
    private CrashRestorer mCrashRestorer;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        if (getContext() == null) {
            return;
        }

        mCrashRestorer = new CrashRestorer(getContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mChannelPresenter = ChannelPresenter.instance(getContext());
        mChannelPresenter.setView(this);

        mProgressBarManager = new ProgressBarManager();
        if (MainUIData.instance(getContext()).isChannelSearchBarEnabled()) {
            addHeader(new ChannelHeaderCallback() {
                @Override
                public void onSearchSettingsClicked() {
                    mChannelPresenter.onSearchSettingsClicked();
                }

                @Override
                public boolean onSearchSubmit(String query) {
                    return mChannelPresenter.onSearchSubmit(query);
                }

                @Override
                public Boolean isChannelSubscribed() {
                    if (mTdySubscribed != null) {
                        return mTdySubscribed;
                    }
                    Video channel = mChannelPresenter.getChannel();
                    return channel != null && channel.authorImageUrl != null ? channel.isSubscribed : null;
                }

                @Override
                public void onSubscribeClicked() {
                    toggleTdySubscription();
                }

                @Override
                public String getChannelName() {
                    Video channel = mChannelPresenter.getChannel();
                    String name = channel == null ? null : Helpers.firstNonNull(channel.getAuthor(), channel.getTitle());
                    return name != null ? name : mTdyFallbackName;
                }

                @Override
                public String getChannelSubs() {
                    Video channel = mChannelPresenter.getChannel();
                    return channel != null && channel.subscriberCount != null ? channel.subscriberCount : mTdySubs;
                }

                @Override
                public String getChannelAvatarUrl() {
                    Video channel = mChannelPresenter.getChannel();
                    if (channel != null && channel.authorImageUrl != null) {
                        return channel.authorImageUrl;
                    }
                    if (mTdyAvatar != null) {
                        return mTdyAvatar;
                    }
                    return channel != null && channel.isChannel() ? channel.cardImageUrl : null;
                }

                @Override
                public String getChannelTitle() {
                    if (mChannelPresenter.getChannel() == null) {
                        return Helpers.startsWith(mChannelPresenter.getChannelId(), "@") ? mChannelPresenter.getChannelId() : null;
                    }

                    String author = mChannelPresenter.getChannel().getAuthor();
                    String title = mChannelPresenter.getChannel().getTitle();
                    String subs = mChannelPresenter.getChannel().subscriberCount;

                    return Helpers.toString(YouTubeHelper.createInfo(Helpers.firstNonNull(author, title), subs));
                }
            });
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Called when the activity is paused
        mCrashRestorer.persistHeaderIndex(outState, getPosition());
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        if (getActivity() == null) {
            return;
        }

        // Don't move to onCreateView
        mProgressBarManager.setRootView((ViewGroup) getActivity().findViewById(android.R.id.content).getRootView());

        mChannelPresenter.onViewInitialized();
        
        // Restore state after crash
        mCrashRestorer.restoreHeader((idx, video) -> {
            setPosition(idx);
        });
        mCrashRestorer.restorePlayback();
    }

    private int mTdyAlignOffset;
    private int mTdyHeaderHeight;
    private String mTdyFallbackName; // 3DY-Tube: channel opened by link: name taken from its videos

    private boolean mTdyInfoRequested;
    private String mTdyAvatar;
    private String mTdySubs;
    private Boolean mTdySubscribed;

    private void toggleTdySubscription() {
        String channelId = mChannelPresenter.getChannelId();
        Boolean subscribed = mTdySubscribed;
        Video channel = mChannelPresenter.getChannel();
        if (subscribed == null) {
            subscribed = channel != null && channel.isSubscribed;
        }
        if (channelId == null || getContext() == null) {
            return;
        }
        com.liskovsoft.mediaserviceinterfaces.MediaItemService service =
                com.liskovsoft.youtubeapi.service.YouTubeServiceManager.instance().getMediaItemService();
        com.liskovsoft.sharedutils.rx.RxHelper.execute(subscribed ? service.unsubscribeObserve(channelId) : service.subscribeObserve(channelId));
        mTdySubscribed = !subscribed;
        if (channel != null) {
            channel.isSubscribed = mTdySubscribed;
        }
        com.liskovsoft.sharedutils.helpers.MessageHelpers.showMessage(getContext(),
                mTdySubscribed ? com.liskovsoft.smartyoutubetv2.tv.R.string.subscribed_to_channel : com.liskovsoft.smartyoutubetv2.tv.R.string.unsubscribed_from_channel);
        refreshTdyHeader();
    }

    @Override
    public void clear() {
        super.clear();
        mTdyFallbackName = null;
        mTdyInfoRequested = false;
        mTdyAvatar = null;
        mTdySubs = null;
        mTdySubscribed = null;
    }

    private void refreshTdyHeader() {
        if (getAdapter() instanceof androidx.leanback.widget.ArrayObjectAdapter && getAdapter().size() > 0) {
            ((androidx.leanback.widget.ArrayObjectAdapter) getAdapter()).notifyArrayItemRangeChanged(0, 1);
        }
        // header height may change (avatar loaded): realign the first row under it
        androidx.leanback.widget.VerticalGridView grid = getVerticalGridView();
        if (grid != null) {
            grid.postDelayed(() -> {
                android.view.View header = grid.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_frame);
                if (header != null && header.getHeight() > 0 && grid.getSelectedPosition() <= 1) {
                    mTdyHeaderHeight = header.getHeight();
                    grid.setWindowAlignmentOffset(mTdyHeaderHeight);
                    grid.requestLayout();
                }
            }, 300);
        }
    }

    /**
     * 3DY-Tube: channel opened from a video card (menu > open channel) or a link has no avatar / subscribers:
     * load them from a video's metadata (the source video, else the first video of the channel).
     */
    private void loadTdyChannelInfo(Video channel, com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup group) {
        if (mTdyInfoRequested || (channel != null && channel.authorImageUrl != null && channel.subscriberCount != null)) {
            return;
        }
        String videoId = channel != null && channel.videoId != null ? channel.videoId : null;
        if (videoId == null && group != null && group.getVideos() != null) {
            for (Video video : group.getVideos()) {
                if (video.videoId != null) {
                    videoId = video.videoId;
                    break;
                }
            }
        }
        if (videoId == null) {
            return;
        }
        mTdyInfoRequested = true;
        com.liskovsoft.sharedutils.rx.RxHelper.execute(
                com.liskovsoft.youtubeapi.service.YouTubeServiceManager.instance().getMediaItemService().getMetadataObserve(videoId),
                metadata -> {
                    if (metadata == null || !mTdyInfoRequested) {
                        return;
                    }
                    mTdyAvatar = metadata.getAuthorImageUrl();
                    mTdySubs = metadata.getSubscriberCount();
                    mTdySubscribed = metadata.isSubscribed();
                    if (mTdyFallbackName == null) {
                        mTdyFallbackName = metadata.getAuthor();
                    }
                    refreshTdyHeader();
                },
                error -> { }
        );
    }

    @Override
    public void update(com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup group) {
        super.update(group);
        Video channel = mChannelPresenter != null ? mChannelPresenter.getChannel() : null;
        loadTdyChannelInfo(channel, group);
        if (mTdyFallbackName == null && (channel == null || channel.getAuthor() == null) && group != null
                && group.getVideos() != null && !group.getVideos().isEmpty()) {
            mTdyFallbackName = group.getVideos().get(0).getAuthor();
            if (mTdyFallbackName != null) {
                refreshTdyHeader();
            }
        }
    }

    @Override
    public void setAlignment(int windowAlignOffsetTop) {
        super.setAlignment(windowAlignOffsetTop);
        mTdyAlignOffset = windowAlignOffsetTop;
    }

    @Override
    public void onViewCreated(@NonNull android.view.View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        androidx.leanback.widget.VerticalGridView grid = getVerticalGridView();
        if (grid == null) {
            return;
        }
        mTdyAlignOffset = grid.getWindowAlignmentOffset();
        // 3DY-Tube: on the first rows keep the channel header (row 0) fully visible: align the selected row just below it
        grid.addOnChildViewHolderSelectedListener(new androidx.leanback.widget.OnChildViewHolderSelectedListener() {
            @Override
            public void onChildViewHolderSelected(androidx.recyclerview.widget.RecyclerView parent,
                                                  androidx.recyclerview.widget.RecyclerView.ViewHolder child, int position, int subposition) {
                int offset = mTdyAlignOffset;
                if (position <= 1 && MainUIData.instance(grid.getContext()).isChannelSearchBarEnabled()) {
                    android.view.View header = grid.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.lb_search_frame);
                    if (header != null && header.getHeight() > 0) {
                        mTdyHeaderHeight = header.getHeight();
                    }
                    offset = mTdyHeaderHeight > 0 ? mTdyHeaderHeight :
                            grid.getResources().getDimensionPixelSize(com.liskovsoft.smartyoutubetv2.tv.R.dimen.tdy_channel_rows_offset);
                }
                if (grid.getWindowAlignmentOffset() != offset) {
                    grid.setWindowAlignmentOffset(offset);
                }
            }
        });
    }

    @Override
    protected VideoGroupPresenter getMainPresenter() {
        return ChannelPresenter.instance(getContext());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mChannelPresenter.onViewDestroyed();
    }

    public void onFinish() {
        mChannelPresenter.onFinish();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mChannelPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void showProgressBar(boolean show) {
        if (show) {
            mProgressBarManager.show();
        } else {
            mProgressBarManager.hide();
        }
    }
}
