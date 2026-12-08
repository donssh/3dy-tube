package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.RowPresenter;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class CustomListRowPresenter extends ListRowPresenter {
    // 3DY-Tube: YouTube-like rows (no card shadow, focused row bigger than the others)
    private boolean mIsTdyStyle;
    private float mUnselectedScale = 1f;
    private int mAnimDurationMs;

    public CustomListRowPresenter() {
        super(ViewUtil.FOCUS_ZOOM_FACTOR, ViewUtil.FOCUS_DIMMER_ENABLED);
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);
    }

    @Override
    protected RowPresenter.ViewHolder createRowViewHolder(ViewGroup parent) {
        mIsTdyStyle = Helpers.getThemeAttr(parent.getContext(), R.attr.cardFocusOutline) != 0;
        if (mIsTdyStyle) {
            setShadowEnabled(false); // focus = outline only
            TypedValue value = new TypedValue();
            parent.getResources().getValue(R.dimen.tdy_row_unselected_scale, value, true);
            mUnselectedScale = value.getFloat();
            mAnimDurationMs = parent.getResources().getInteger(R.integer.tdy_anim_duration_ms);
        }
        RowPresenter.ViewHolder vh = super.createRowViewHolder(parent);
        if (mIsTdyStyle) {
            applyRowScale((ListRowPresenter.ViewHolder) vh, false, false);
        }
        return vh;
    }

    @Override
    protected void onRowViewSelected(RowPresenter.ViewHolder holder, boolean selected) {
        super.onRowViewSelected(holder, selected);
        if (mIsTdyStyle) {
            applyRowScale((ListRowPresenter.ViewHolder) holder, selected, true);
        }
    }

    private void applyRowScale(ListRowPresenter.ViewHolder holder, boolean selected, boolean animate) {
        View grid = holder.getGridView();
        if (grid == null) {
            return;
        }
        float scale = selected ? 1f : mUnselectedScale;
        // Scale from the top-left of the first card so rows stay aligned on the left edge
        grid.setPivotX(grid.getPaddingLeft());
        grid.setPivotY(0);
        if (animate) {
            grid.animate().scaleX(scale).scaleY(scale).setDuration(mAnimDurationMs).start();
        } else {
            grid.setScaleX(scale);
            grid.setScaleY(scale);
        }
    }
}
