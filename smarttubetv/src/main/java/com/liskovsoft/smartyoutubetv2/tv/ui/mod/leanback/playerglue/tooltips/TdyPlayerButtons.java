package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.os.Build.VERSION;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.PlaybackControlsRow.MultiAction;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * 3DY-Tube: YouTube TV player buttons (refs/tv_lecteur_*.png).
 * Left: channel avatar, "Description", "Subscribe" pills. Center: previous, play/pause (big), next.
 * Right: [like, dislike, comments, save] pill and [subtitles, settings] pill.
 * Unfocused buttons are dark translucent, the focused one is white with a black icon/label.
 */
public final class TdyPlayerButtons {
    public static final int GROUP_NONE = -1;
    public static final int GROUP_LEFT = 0;
    public static final int GROUP_CENTER = 1;
    public static final int GROUP_RIGHT = 2;
    public static final int GROUP_RIGHT_END = 3;

    private TdyPlayerButtons() {
    }

    public static boolean isEnabled(Context context) {
        return Helpers.getThemeAttr(context, R.attr.cardFocusOutline) != 0;
    }

    public static int getGroup(Action action) {
        long id = action.getId();
        if (id == R.id.action_channel || id == R.id.action_info || id == R.id.action_subscribe) {
            return GROUP_LEFT;
        }
        if (id == R.id.lb_control_skip_previous || id == R.id.lb_control_play_pause || id == R.id.lb_control_skip_next) {
            return GROUP_CENTER;
        }
        if (id == R.id.action_thumbs_up || id == R.id.action_thumbs_down || id == R.id.action_chat || id == R.id.action_playlist_add) {
            return GROUP_RIGHT;
        }
        if (id == R.id.lb_control_closed_captioning || id == R.id.lb_control_high_quality) {
            return GROUP_RIGHT_END;
        }
        return GROUP_NONE;
    }

    private static boolean isOn(Action action) {
        return action instanceof MultiAction && ((MultiAction) action).getIndex() == 1;
    }

    /** Material Symbols icon for the action, null to keep the original one (e.g. channel avatar). */
    private static Drawable getIcon(Context context, Action action) {
        long id = action.getId();
        int resId = 0;
        if (id == R.id.lb_control_play_pause) {
            resId = isOn(action) ? R.drawable.tdy_ic_pause : R.drawable.tdy_ic_play_arrow;
        } else if (id == R.id.lb_control_skip_previous) {
            resId = R.drawable.tdy_ic_skip_previous;
        } else if (id == R.id.lb_control_skip_next) {
            resId = R.drawable.tdy_ic_skip_next;
        } else if (id == R.id.action_thumbs_up) {
            resId = isOn(action) ? R.drawable.tdy_ic_thumb_up_fill : R.drawable.tdy_ic_thumb_up_outline;
        } else if (id == R.id.action_thumbs_down) {
            resId = isOn(action) ? R.drawable.tdy_ic_thumb_down_fill : R.drawable.tdy_ic_thumb_down_outline;
        } else if (id == R.id.action_chat) {
            resId = R.drawable.tdy_ic_comment_outline;
        } else if (id == R.id.action_playlist_add) {
            resId = isOn(action) ? R.drawable.tdy_ic_bookmark_fill : R.drawable.tdy_ic_bookmark_outline;
        } else if (id == R.id.lb_control_closed_captioning) {
            resId = isOn(action) ? R.drawable.tdy_ic_closed_caption_fill : R.drawable.tdy_ic_closed_caption_outline;
        } else if (id == R.id.lb_control_high_quality) {
            resId = R.drawable.tdy_ic_settings_outline;
        }
        return resId != 0 ? ContextCompat.getDrawable(context, resId) : null;
    }

    private static String getText(Context context, Action action) {
        long id = action.getId();
        if (id == R.id.action_info) {
            return context.getString(R.string.tdy_player_description);
        }
        if (id == R.id.action_subscribe) {
            return context.getString(isOn(action) ? R.string.tdy_player_subscribed : R.string.tdy_player_subscribe);
        }
        return null;
    }

    static void apply(ControlButtonPresenterSelector.ActionViewHolder vh, Action action) {
        Context context = vh.view.getContext();
        Resources res = context.getResources();
        int group = getGroup(action);
        vh.view.setTag(R.id.tdy_player_group, group);

        String text = getText(context, action);
        if (text != null && vh.mLabel == null && vh.view instanceof ViewGroup) {
            // leanback's lb_control_button_primary has no label: add one for the text pills
            vh.mLabel = new android.widget.TextView(context);
            vh.mLabel.setDuplicateParentStateEnabled(false);
            vh.mLabel.setFocusable(false);
            ((ViewGroup) vh.view).addView(vh.mLabel);
        }
        boolean isPlay = action.getId() == R.id.lb_control_play_pause;
        boolean isAvatar = action.getId() == R.id.action_channel;
        boolean isGrouped = group == GROUP_RIGHT || group == GROUP_RIGHT_END;
        int size = res.getDimensionPixelSize(isPlay ? R.dimen.tdy_player_play_size : R.dimen.tdy_player_button_size);

        // Focus indicator = the "button" view, sized like the whole control
        int width = size;
        if (text != null && vh.mLabel != null) {
            // Pill width from the text (match_parent measured to 0 inside the control bar)
            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setTextSize(res.getDimension(R.dimen.tdy_player_pill_text_size));
            paint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
            width = (int) Math.ceil(paint.measureText(text)) + 2 * res.getDimensionPixelSize(R.dimen.tdy_player_pill_padding_h);
        }
        FrameLayout.LayoutParams buttonLp = new FrameLayout.LayoutParams(width, size);
        vh.mFocusableView.setLayoutParams(buttonLp);
        if (vh.mFocusableView instanceof ImageView) {
            ((ImageView) vh.mFocusableView).setImageDrawable(null);
        }
        vh.mFocusableView.setBackgroundResource(isGrouped ? R.drawable.tdy_player_button_grouped_bg : R.drawable.tdy_player_button_bg);

        if (text != null) {
            vh.mIcon.setVisibility(View.GONE);
            if (vh.mLabel != null) {
                vh.mLabel.setVisibility(View.VISIBLE);
                vh.mLabel.setText(text);
                vh.mLabel.setTextSize(TypedValue.COMPLEX_UNIT_PX, res.getDimension(R.dimen.tdy_player_pill_text_size));
                vh.mLabel.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
                vh.mLabel.setGravity(Gravity.CENTER);
                int padding = res.getDimensionPixelSize(R.dimen.tdy_player_pill_padding_h);
                vh.mLabel.setPadding(padding, 0, padding, 0);
                vh.mLabel.setMinHeight(size);
                vh.mLabel.setLayoutParams(new FrameLayout.LayoutParams(width, size, Gravity.CENTER));
            }
        } else {
            vh.mIcon.setVisibility(View.VISIBLE);
            if (vh.mLabel != null) {
                vh.mLabel.setVisibility(View.GONE);
            }
            Drawable icon = getIcon(context, action);
            if (icon != null) {
                vh.mIcon.setImageDrawable(icon);
            }
            vh.mIcon.setPadding(0, 0, 0, 0);
            int iconSize = res.getDimensionPixelSize(isAvatar ? R.dimen.tdy_player_avatar_size :
                    isPlay ? R.dimen.tdy_player_play_icon_size : R.dimen.tdy_player_icon_size);
            vh.mIcon.setLayoutParams(new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
            vh.mIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }

        updateFocus(vh, isAvatar);
        vh.mFocusableView.setOnFocusChangeListener((v, hasFocus) -> updateFocus(vh, isAvatar));
    }

    private static void updateFocus(ControlButtonPresenterSelector.ActionViewHolder vh, boolean isAvatar) {
        Context context = vh.view.getContext();
        int color = ContextCompat.getColor(context,
                vh.mFocusableView.hasFocus() ? R.color.tdy_text_on_focus : R.color.tdy_text_primary);
        if (!isAvatar && VERSION.SDK_INT >= 21) {
            vh.mIcon.setImageTintList(ColorStateList.valueOf(color));
        }
        if (vh.mLabel != null) {
            vh.mLabel.setTextColor(color);
        }
    }
}
