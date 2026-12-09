package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.view.ViewOutlineProvider;
import android.util.TypedValue;
import android.graphics.drawable.Drawable;
import android.os.Build.VERSION;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Presenter;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.ClickbaitRemover;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

/*
 * A CardPresenter is used to generate Views and bind Objects to them on demand.
 * It contains an Image CardView
 */
public class VideoCardPresenter extends LongClickPresenter {
    private static final String TAG = VideoCardPresenter.class.getSimpleName();
    private int mDefaultBackgroundColor = -1;
    private int mDefaultTextColor = -1;
    private int mSelectedBackgroundColor = -1;
    private int mSelectedTextColor = -1;
    private int mCardPreviewType;
    private int mThumbQuality;
    private int mWidth;
    private int mHeight;
    // 3DY-Tube: YouTube-like card style (enabled when the theme defines cardFocusOutline)
    private boolean mIsTdyStyle;
    private int mTdyTitleColor;
    private int mTdyMetaColor;
    private String mViewsTemplate;

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        Context context = parent.getContext();

        mDefaultBackgroundColor =
            ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.cardDefaultBackground));
        mDefaultTextColor =
                ContextCompat.getColor(context, R.color.card_default_text);
        mSelectedBackgroundColor =
                ContextCompat.getColor(context, Helpers.getThemeAttr(context, R.attr.cardSelectedBackground));
        int selectedTextColorRes = Helpers.getThemeAttr(context, R.attr.cardSelectedTextColor); // 3DY-Tube: themable
        mSelectedTextColor =
                ContextCompat.getColor(context, selectedTextColorRes != 0 ? selectedTextColorRes : R.color.card_selected_text_grey);

        mIsTdyStyle = Helpers.getThemeAttr(context, R.attr.cardFocusOutline) != 0;
        mTdyTitleColor = ContextCompat.getColor(context, R.color.tdy_text_primary);
        mTdyMetaColor = ContextCompat.getColor(context, R.color.tdy_text_secondary);
        mViewsTemplate = context.getString(R.string.tdy_views_template);

        mCardPreviewType = getCardPreviewType(context);
        mThumbQuality = getThumbQuality(context);

        boolean isCardMultilineTitleEnabled = isCardMultilineTitleEnabled(context);
        boolean isCardMultilineSubtitleEnabled = isCardMultilineSubtitleEnabled(context);
        boolean isCardTextAutoScrollEnabled = isCardTextAutoScrollEnabled(context);
        float cardTextScrollSpeed = getCardTextScrollSpeed(context);

        updateDimensions(context);

        ComplexImageCardView cardView = new ComplexImageCardView(context) {
            @Override
            public void setSelected(boolean selected) {
                updateCardBackgroundColor(this, selected);
                super.setSelected(selected);
            }
        };

        cardView.setTitleLinesNum(isCardMultilineTitleEnabled ? 2 : 1);
        cardView.setContentLinesNum(isCardMultilineSubtitleEnabled ? 2 : 1);
        cardView.enableTextAutoScroll(isCardTextAutoScrollEnabled);
        cardView.setTextScrollSpeed(cardTextScrollSpeed);
        cardView.setFocusable(true);
        cardView.setFocusableInTouchMode(true);
        cardView.enableBadge(isBadgeEnabled());
        cardView.enableTitle(isTitleEnabled());
        cardView.enableContent(isContentEnabled());
        cardView.setBackgroundColor(mDefaultBackgroundColor); // background is temporarily visible during animations
        //if (VERSION.SDK_INT >= 23 && MainUIData.instance(context).isUiTweakEnabled(MainUIData.UI_TWEAK_ROUNDED_CORNERS)) {
        //    cardView.setForeground(ContextCompat.getDrawable(context, R.drawable.lb_card_outline));
        //}
        if (mIsTdyStyle) {
            applyTdyStyle(cardView);
        }
        updateCardBackgroundColor(cardView, false);
        return new ViewHolder(cardView);
    }

    /** 3DY-Tube: "Channel • views • date" -> "Channel\nviews • date" (split at the first delimiter). */
    private CharSequence splitChannelLine(CharSequence secondTitle) {
        if (secondTitle == null) {
            return null;
        }
        String text = secondTitle.toString();
        // Newer format (some accounts): "Channel  \u00a0  1,1\u00a0k  \u00a0  il y a 20\u00a0min" (no "•", no "views")
        if (!text.contains(Video.TERTIARY_TEXT_DELIM) && text.contains("\u00a0")) {
            String[] parts = text.split(" +\u00a0 +");
            if (parts.length >= 2) {
                StringBuilder rest = new StringBuilder();
                for (int i = 1; i < parts.length; i++) {
                    String part = parts[i].trim();
                    if (part.isEmpty()) {
                        continue;
                    }
                    if (part.matches("[\\d.,\\s\u00a0]+(k|K|M|Md|B|Mrd)?")) {
                        part = mViewsTemplate != null ? String.format(mViewsTemplate, part) : part; // "1,1 k" -> "1,1 k vues"
                    }
                    if (rest.length() > 0) {
                        rest.append(" ").append(Video.TERTIARY_TEXT_DELIM).append(" ");
                    }
                    rest.append(part);
                }
                String channel = parts[0].trim();
                if (!channel.isEmpty() && rest.length() > 0) {
                    return channel + "\n" + rest;
                }
            }
        }
        int idx = text.indexOf(Video.TERTIARY_TEXT_DELIM);
        if (idx <= 0 || idx >= text.length() - 1) {
            return secondTitle;
        }
        String channel = text.substring(0, idx).trim();
        String rest = text.substring(idx + Video.TERTIARY_TEXT_DELIM.length()).trim();
        if (channel.isEmpty() || rest.isEmpty()) {
            return secondTitle;
        }
        return channel + "\n" + rest;
    }

    /** 3DY-Tube: text sizes/weights and info area padding, all from resources (tdy_*). */
    private void applyTdyStyle(ComplexImageCardView cardView) {
        Context context = cardView.getContext();
        cardView.setBadgeStyle(context.getResources().getDimension(R.dimen.tdy_badge_radius),
                context.getResources().getDimensionPixelSize(R.dimen.tdy_badge_padding_h),
                context.getResources().getDimensionPixelSize(R.dimen.tdy_badge_padding_v),
                context.getResources().getDimensionPixelSize(R.dimen.tdy_badge_margin));
        // Rounded thumbnail: clip the image wrapper itself (the leanback rounded-corner overlay is tied to shadows, disabled here)
        View imageWrapper = cardView.findViewById(R.id.main_image_wrapper);
        if (imageWrapper != null && VERSION.SDK_INT >= 21) {
            final float radius = context.getResources().getDimension(R.dimen.tdy_card_radius);
            imageWrapper.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    if (isTdyChannelCard(cardView)) {
                        outline.setOval(0, 0, view.getWidth(), view.getHeight()); // channel: round avatar
                    } else {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                    }
                }
            });
            imageWrapper.setClipToOutline(true);
        }
        View infoField = cardView.findViewById(R.id.info_field);
        if (infoField != null) {
            infoField.setPadding(0, context.getResources().getDimensionPixelSize(R.dimen.tdy_card_info_padding_top),
                    0, context.getResources().getDimensionPixelSize(R.dimen.tdy_card_info_padding_bottom));
        }
        TextView titleText = cardView.findViewById(R.id.title_text);
        if (titleText != null) {
            // Title takes 1 or 2 lines (no empty reserved line before the channel name)
            titleText.setMinLines(1);
            titleText.setMaxLines(2);
            titleText.setTextSize(TypedValue.COMPLEX_UNIT_PX, context.getResources().getDimension(R.dimen.tdy_card_title_size));
            titleText.setTypeface(titleText.getTypeface(), Typeface.BOLD);
        }
        TextView contentText = cardView.findViewById(R.id.content_text);
        if (contentText != null) {
            // Line 1: channel, line 2: views • date
            contentText.setMinLines(1);
            contentText.setMaxLines(2);
            contentText.setTextSize(TypedValue.COMPLEX_UNIT_PX, context.getResources().getDimension(R.dimen.tdy_card_meta_size));
        }
    }

    private void updateCardBackgroundColor(ComplexImageCardView view, boolean selected) {
        if (mIsTdyStyle) {
            // 3DY-Tube: no info background, outline around the thumbnail on focus, fixed text colors
            View infoField = view.findViewById(R.id.info_field);
            if (infoField != null) {
                infoField.setBackgroundColor(mDefaultBackgroundColor);
            }
            View imageWrapper = view.findViewById(R.id.main_image_wrapper);
            if (imageWrapper != null && VERSION.SDK_INT >= 23) {
                imageWrapper.setForeground(selected ? ContextCompat.getDrawable(view.getContext(),
                        isTdyChannelCard(view) ? R.drawable.tdy_card_focus_outline_circle :
                        Helpers.getThemeAttr(view.getContext(), R.attr.cardFocusOutline)) : null);
            }
            TextView titleText = view.findViewById(R.id.title_text);
            if (titleText != null) {
                titleText.setTextColor(mTdyTitleColor);
            }
            TextView contentText = view.findViewById(R.id.content_text);
            if (contentText != null) {
                contentText.setTextColor(mTdyMetaColor);
            }
            return;
        }

        int backgroundColor = selected ? mSelectedBackgroundColor : mDefaultBackgroundColor;
        int textColor = selected ? mSelectedTextColor : mDefaultTextColor;

        // Both background colors should be set because the view's
        // background is temporarily visible during animations.
        // NOTE: has visual bug with rounded corners
        //view.setBackgroundColor(backgroundColor);

        View infoField = view.findViewById(R.id.info_field);
        if (infoField != null) {
            infoField.setBackgroundColor(backgroundColor);
        }

        TextView titleText = view.findViewById(R.id.title_text);
        if (titleText != null) {
            titleText.setTextColor(textColor);
        }
        TextView contentText = view.findViewById(R.id.content_text);
        if (contentText != null) {
            contentText.setTextColor(textColor);
        }
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
        super.onBindViewHolder(viewHolder, item);

        Video video = (Video) item;

        ComplexImageCardView cardView = (ComplexImageCardView) viewHolder.view;
        Context context = cardView.getContext();

        cardView.setTitleText(video.getTitle());
        cardView.setContentText(mIsTdyStyle ? splitChannelLine(video.getSecondTitle()) : video.getSecondTitle());
        // Count progress that very close to zero. E.g. when user closed video immediately.
        cardView.setProgress(video.percentWatched > 0 && video.percentWatched < 1 ? 1 : Math.round(video.percentWatched));
        cardView.setBadgeText(
                video.hasNewContent ? context.getString(R.string.badge_new_content) :
                video.isLive ? context.getString(R.string.badge_live) :
                video.isShorts ? context.getString(R.string.header_shorts).toUpperCase() :
                video.badge
        );
        cardView.setBadgeColor(video.hasNewContent || video.isLive || video.isUpcoming ?
                ContextCompat.getColor(context, R.color.dark_red) :
                ContextCompat.getColor(context, mIsTdyStyle ? R.color.tdy_duration_badge_bg : R.color.black));

        if (mCardPreviewType != MainUIData.CARD_PREVIEW_DISABLED) {
            cardView.setPreview(video);
            cardView.setMute(mCardPreviewType == MainUIData.CARD_PREVIEW_MUTED);
        }

        // 3DY-Tube: channel (e.g. in search results): round avatar, centered text (refs/tv_recherche_resultats.png)
        boolean channelCard = mIsTdyStyle && video.isChannel();
        cardView.setTag(R.id.tdy_channel_card, channelCard);
        int imageWidth = channelCard ? mHeight : mWidth;
        if (mIsTdyStyle) {
            int gravity = channelCard ? android.view.Gravity.CENTER_HORIZONTAL : android.view.Gravity.START;
            TextView titleText = cardView.findViewById(R.id.title_text);
            TextView contentText = cardView.findViewById(R.id.content_text);
            for (TextView text : new TextView[] {titleText, contentText}) {
                if (text != null) {
                    text.setGravity(gravity);
                    text.setTextAlignment(channelCard ? View.TEXT_ALIGNMENT_CENTER : View.TEXT_ALIGNMENT_VIEW_START);
                    android.view.ViewGroup.LayoutParams tlp = text.getLayoutParams();
                    if (tlp != null && tlp.width != android.view.ViewGroup.LayoutParams.MATCH_PARENT) {
                        tlp.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT; // gravity needs the full card width
                        text.setLayoutParams(tlp);
                    }
                }
            }
            if (channelCard) {
                cardView.setBadgeText(null);
                cardView.setProgress(0);
            }
            View imageWrapper = cardView.findViewById(R.id.main_image_wrapper);
            if (imageWrapper != null) {
                imageWrapper.invalidateOutline();
            }
            updateCardBackgroundColor(cardView, cardView.isSelected());
        }
        cardView.setMainImageDimensions(imageWidth, mHeight);

        if (context instanceof Activity && ((Activity) context).isDestroyed()) {
            // Glide.with(context): IllegalArgumentException: You cannot start a load for a destroyed activity
            return;
        }

        Glide.with(context)
                //.asBitmap() // disable animation (webp, gif)
                .load(ClickbaitRemover.updateThumbnail(video, mThumbQuality))
                //.placeholder(mDefaultCardImage)
                .apply(ViewUtil.glideOptions())
                // improve image compression on low end devices
                .override(imageWidth, mHeight)
                // com.liskovsoft.smartyoutubetv2.tv.util.CacheGlideModule
                // Cache makes app crashing on old android versions
                .diskCacheStrategy(VERSION.SDK_INT > 21 ? DiskCacheStrategy.ALL : DiskCacheStrategy.NONE)
                .listener(mErrorListener)
                .error(
                    // Updated thumbnail url not found
                    Glide.with(context)
                        .load(video.cardImageUrl) // always working
                        //.placeholder(mDefaultCardImage)
                        .apply(ViewUtil.glideOptions())
                        .listener(mErrorListener)
                        .error(R.drawable.card_placeholder) // R.color.lb_grey
                )
                .into(cardView.getMainImageView());
    }

    private static boolean isTdyChannelCard(View cardView) {
        return Boolean.TRUE.equals(cardView.getTag(R.id.tdy_channel_card));
    }

    @Override
    public void onUnbindViewHolder(Presenter.ViewHolder viewHolder) {
        super.onUnbindViewHolder(viewHolder);

        ComplexImageCardView cardView = (ComplexImageCardView) viewHolder.view;

        // Remove references to images so that the garbage collector can free up memory.
        cardView.setBadgeImage(null);
        cardView.setMainImage(null);

        // Cleanup Glide resources. https://chatgpt.com/share/682120c5-e428-8010-b848-371b2dec0cd5
        Glide.with(cardView.getContext().getApplicationContext()).clear(cardView.getMainImageView());
    }

    private void updateDimensions(Context context) {
        Pair<Integer, Integer> dimens = getCardDimensPx(context);

        mWidth = dimens.first;
        mHeight = dimens.second;
    }
    
    protected Pair<Integer, Integer> getCardDimensPx(Context context) {
        // 3DY-Tube: bigger 16:9 cards with the 3DY theme
        boolean isTdy = Helpers.getThemeAttr(context, R.attr.cardFocusOutline) != 0;
        return GridFragmentHelper.getCardDimensPx(context,
                isTdy ? R.dimen.tdy_card_width : R.dimen.card_width,
                isTdy ? R.dimen.tdy_card_height : R.dimen.card_height,
                MainUIData.instance(context).getVideoGridScale());
    }

    protected boolean isCardTextAutoScrollEnabled(Context context) {
        return MainUIData.instance(context).isCardTextAutoScrollEnabled();
    }

    protected int getCardPreviewType(Context context) {
        return MainUIData.instance(context).getCardPreviewType();
    }

    protected boolean isCardMultilineTitleEnabled(Context context) {
        return MainUIData.instance(context).isCardMultilineTitleEnabled();
    }

    protected boolean isCardMultilineSubtitleEnabled(Context context) {
        return MainUIData.instance(context).isCardMultilineSubtitleEnabled();
    }

    protected float getCardTextScrollSpeed(Context context) {
        return MainUIData.instance(context).getCardTextScrollSpeed();
    }

    protected int getThumbQuality(Context context) {
        return MainUIData.instance(context).getThumbQuality();
    }

    protected boolean isContentEnabled() {
        return true;
    }

    protected boolean isTitleEnabled() {
        return true;
    }

    protected boolean isBadgeEnabled() {
        return true;
    }

    private final RequestListener<Drawable> mErrorListener = new RequestListener<Drawable>() {
        @Override
        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
            Log.e(TAG, "Glide load failed: " + e);
            return false;
        }

        @Override
        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
            return false;
        }
    };

    private final RequestListener<Bitmap> mErrorListener2 = new RequestListener<Bitmap>() {
        @Override
        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Bitmap> target, boolean isFirstResource) {
            Log.e(TAG, "Glide load failed: " + e);
            return false;
        }

        @Override
        public boolean onResourceReady(Bitmap resource, Object model, Target<Bitmap> target, DataSource dataSource, boolean isFirstResource) {
            return false;
        }
    };
}
