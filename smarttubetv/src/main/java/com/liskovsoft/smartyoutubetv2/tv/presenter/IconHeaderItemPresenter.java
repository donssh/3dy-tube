package com.liskovsoft.smartyoutubetv2.tv.presenter;

import com.liskovsoft.sharedutils.helpers.Helpers;
import android.widget.LinearLayout;
import android.view.Gravity;
import android.util.TypedValue;
import android.os.Build.VERSION;
import android.content.res.Resources;
import android.content.res.ColorStateList;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowHeaderPresenter;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class IconHeaderItemPresenter extends RowHeaderPresenter {
    private static final String TAG = IconHeaderItemPresenter.class.getSimpleName();
    private float mUnselectedAlpha;
    private boolean mIsTdyStyle;
    private final int mResId;
    private final String mIconUrl;
    private Drawable mDefaultIcon;

    public IconHeaderItemPresenter(int resId, String iconUrl) {
        mResId = resId;
        mIconUrl = iconUrl;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup) {
        mUnselectedAlpha = viewGroup.getResources()
                .getFraction(R.fraction.lb_browse_header_unselect_alpha, 1, 1);
        LayoutInflater inflater = (LayoutInflater) viewGroup.getContext()
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        mDefaultIcon = new ColorDrawable(ContextCompat.getColor(viewGroup.getContext(), R.color.lb_grey));

        View view = inflater.inflate(R.layout.icon_header_item, null);
        view.setAlpha(mUnselectedAlpha); // Initialize icons to be at half-opacity.

        mIsTdyStyle = Helpers.getThemeAttr(viewGroup.getContext(), R.attr.cardFocusOutline) != 0;
        if (mIsTdyStyle) {
            applyTdyStyle(view);
        }

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
        HeaderItem headerItem;

        if (item instanceof PageRow) {
            headerItem = ((PageRow) item).getHeaderItem();
        } else {
            headerItem = ((ListRow) item).getHeaderItem();
        }

        View rootView = viewHolder.view;
        rootView.setFocusable(true);

        ImageView iconView = rootView.findViewById(R.id.header_icon);
        if (iconView != null) {
            if (mIconUrl != null) {
                Glide.with(rootView.getContext())
                        .load(mIconUrl)
                        .apply(ViewUtil.glideOptions().error(mDefaultIcon))
                        .listener(mErrorListener)
                        .into(iconView);

                //ViewUtil.makeMonochrome(iconView);
            } else {
                int resId = mIsTdyStyle ? getTdyIcon(mResId) : mResId;
                Drawable icon = resId > 0 ? ContextCompat.getDrawable(rootView.getContext(), resId) : mDefaultIcon;
                iconView.setImageDrawable(icon);
            }
        }

        TextView label = rootView.findViewById(R.id.header_label);
        if (label != null) {
            label.setText(headerItem.getName());
        }
    }

    /** 3DY-Tube: Material Symbols icon (outlined, filled when activated) for the known sections. */
    private static int getTdyIcon(int resId) {
        if (resId == R.drawable.icon_home) return R.drawable.tdy_ic_home;
        if (resId == R.drawable.icon_subscriptions) return R.drawable.tdy_ic_subscriptions;
        if (resId == R.drawable.icon_playlist) return R.drawable.tdy_ic_bookmark;
        if (resId == R.drawable.icon_history) return R.drawable.tdy_ic_history;
        if (resId == R.drawable.icon_music) return R.drawable.tdy_ic_album;
        if (resId == R.drawable.icon_live) return R.drawable.tdy_ic_sensors;
        if (resId == R.drawable.icon_gaming) return R.drawable.tdy_ic_stadia_controller;
        if (resId == R.drawable.icon_news) return R.drawable.tdy_ic_feed;
        if (resId == R.drawable.icon_sports) return R.drawable.tdy_ic_trophy;
        if (resId == R.drawable.icon_settings) return R.drawable.tdy_ic_settings;
        return resId;
    }

    /** 3DY-Tube: YouTube-like rail item (white pill on focus, black icon/label), sizes from tdy_sidebar_*. */
    private void applyTdyStyle(View view) {
        Context context = view.getContext();
        Resources res = context.getResources();
        if (view instanceof LinearLayout) {
            ((LinearLayout) view).setGravity(Gravity.CENTER_VERTICAL);
            // In the collapsed rail the item is narrower than its paddings: don't clip the icon
            ((LinearLayout) view).setClipToPadding(false);
            ((LinearLayout) view).setClipChildren(false);
        }
        view.setAlpha(1f);
        view.setBackgroundResource(R.drawable.tdy_sidebar_item_bg);
        // Same fixed width for every pill (the leanback wrapper wraps its content)
        view.setLayoutParams(new ViewGroup.LayoutParams(res.getDimensionPixelSize(R.dimen.tdy_sidebar_pill_width),
                res.getDimensionPixelSize(R.dimen.tdy_sidebar_item_height)));
        view.setMinimumHeight(res.getDimensionPixelSize(R.dimen.tdy_sidebar_item_height));
        view.setPaddingRelative(res.getDimensionPixelSize(R.dimen.tdy_sidebar_item_padding_start), 0,
                res.getDimensionPixelSize(R.dimen.tdy_sidebar_item_padding_end), 0);

        ColorStateList content = ContextCompat.getColorStateList(context, R.color.tdy_sidebar_item_content);

        ImageView iconView = view.findViewById(R.id.header_icon);
        if (iconView != null) {
            ViewGroup.LayoutParams lp = iconView.getLayoutParams();
            lp.width = lp.height = res.getDimensionPixelSize(R.dimen.tdy_sidebar_icon_size);
            iconView.setLayoutParams(lp);
            iconView.setDuplicateParentStateEnabled(true);
            if (mIconUrl == null && VERSION.SDK_INT >= 21) {
                iconView.setImageTintList(content);
            }
        }

        TextView label = view.findViewById(R.id.header_label);
        if (label != null) {
            if (label.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) label.getLayoutParams();
                lp.topMargin = 0;
                lp.setMarginStart(res.getDimensionPixelSize(R.dimen.tdy_sidebar_label_margin));
                label.setLayoutParams(lp);
            }
            label.setDuplicateParentStateEnabled(true);
            label.setTextColor(content);
            label.setTextSize(TypedValue.COMPLEX_UNIT_PX, res.getDimension(R.dimen.tdy_sidebar_label_size));
        }
    }

    @Override
    public void onUnbindViewHolder(Presenter.ViewHolder viewHolder) {
        // NOP
    }

    // TODO: This is a temporary fix. Remove me when leanback onCreateViewHolder no longer sets the
    // mUnselectAlpha, and also assumes the xml inflation will return a RowHeaderView.
    @Override
    protected void onSelectLevelChanged(RowHeaderPresenter.ViewHolder holder) {
        if (mIsTdyStyle) { // 3DY-Tube: no dimming (the focused pill must be pure white)
            holder.view.setAlpha(1f);
            return;
        }
        holder.view.setAlpha(mUnselectedAlpha + holder.getSelectLevel() *
                (1.0f - mUnselectedAlpha));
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
}
