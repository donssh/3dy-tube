package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.headers;


import android.view.ViewGroup;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.recyclerview.widget.RecyclerView;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import androidx.leanback.widget.VerticalGridView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import androidx.annotation.Nullable;
import androidx.annotation.NonNull;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnLayoutChangeListener;
import androidx.leanback.app.HeadersSupportFragment;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowHeaderPresenter;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;

public class ExtendedHeadersSupportFragment extends HeadersSupportFragment {
    public interface OnHeaderLongPressedListener {
        /**
         * Called when a header item has been long pressed.
         *
         * @param viewHolder Row ViewHolder object corresponding to the selected Header.
         * @param row Row object corresponding to the selected Header.
         */
        void onHeaderLongPressed(RowHeaderPresenter.ViewHolder viewHolder, Row row);
    }

    private OnHeaderLongPressedListener mOnHeaderLongPressedListener;

    public ExtendedHeadersSupportFragment() {
        Helpers.setField(this, "mAdapterListener", mCustomAdapterListener);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 3DY-Tube: icon rail, narrow list padding so icons fit in the collapsed width
        if (getContext() != null && Helpers.getThemeAttr(getContext(), R.attr.cardFocusOutline) != 0 && getVerticalGridView() != null) {
            getVerticalGridView().setPaddingRelative(
                    getResources().getDimensionPixelSize(R.dimen.tdy_sidebar_padding_start),
                    getVerticalGridView().getPaddingTop(),
                    getResources().getDimensionPixelSize(R.dimen.tdy_sidebar_padding_end),
                    getVerticalGridView().getPaddingBottom());
            // The right-edge fading gradient would cover the icons of the narrow rail
            View fadeEdge = view.findViewById(R.id.fade_out_edge);
            if (fadeEdge != null) {
                fadeEdge.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public void setAlignment(int windowAlignOffsetTop) {
        super.setAlignment(windowAlignOffsetTop);

        // 3DY-Tube: static rail (scroll only when the focused item would leave the screen),
        // first item starts at the same place as before
        VerticalGridView grid = getVerticalGridView();
        if (grid != null && getContext() != null && Helpers.getThemeAttr(getContext(), R.attr.cardFocusOutline) != 0) {
            grid.setPaddingRelative(grid.getPaddingStart(), windowAlignOffsetTop, grid.getPaddingEnd(), grid.getPaddingBottom());
            grid.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
            grid.setVerticalSpacing(0); // pills touch each other, like YouTube
            grid.setClipToPadding(false); // icons must not be clipped in the narrow collapsed rail
            if (!mTdyDecorated) {
                mTdyDecorated = true;
                grid.addItemDecoration(new TdyDividerDecoration());
                // Current section = activated (filled icon), also visible when the rail is collapsed
                grid.addOnChildViewHolderSelectedListener(new OnChildViewHolderSelectedListener() {
                    @Override
                    public void onChildViewHolderSelected(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
                        updateTdyActivated();
                    }
                });
                grid.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> updateTdyActivated());
            }
        }
    }

    private boolean mTdyDecorated;

    private void updateTdyActivated() {
        VerticalGridView grid = getVerticalGridView();
        if (grid == null) {
            return;
        }
        int selected = grid.getSelectedPosition();
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            child.setActivated(grid.getChildAdapterPosition(child) == selected);
        }
    }

    /** 3DY-Tube: line under the Library section, like YouTube (personal sections / categories). */
    private class TdyDividerDecoration extends RecyclerView.ItemDecoration {
        private final Paint mPaint = new Paint();

        private boolean isDividerAfter(RecyclerView parent, View child) {
            RecyclerView.ViewHolder holder = parent.getChildViewHolder(child);
            if (holder instanceof ItemBridgeAdapter.ViewHolder) {
                Object item = ((ItemBridgeAdapter.ViewHolder) holder).getItem();
                return item instanceof Row && ((Row) item).getHeaderItem() != null
                        && ((Row) item).getHeaderItem().getId() == MediaGroup.TYPE_USER_PLAYLISTS
                        && parent.getChildAdapterPosition(child) < parent.getAdapter().getItemCount() - 1;
            }
            return false;
        }

        @Override
        public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
            if (isDividerAfter(parent, view)) {
                Resources res = parent.getResources();
                outRect.bottom = 2 * res.getDimensionPixelSize(R.dimen.tdy_sidebar_divider_spacing)
                        + res.getDimensionPixelSize(R.dimen.tdy_sidebar_divider_height);
            }
        }

        @Override
        public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
            Resources res = parent.getResources();
            mPaint.setColor(ContextCompat.getColor(parent.getContext(), R.color.tdy_divider));
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                if (isDividerAfter(parent, child)) {
                    float top = child.getBottom() + child.getTranslationY() + res.getDimensionPixelSize(R.dimen.tdy_sidebar_divider_spacing);
                    c.drawRect(child.getLeft(), top,
                            child.getRight() + res.getDimensionPixelSize(R.dimen.tdy_sidebar_divider_extra_end),
                            top + res.getDimensionPixelSize(R.dimen.tdy_sidebar_divider_height), mPaint);
                }
            }
        }
    }

    public void setOnHeaderLongPressedListener(OnHeaderLongPressedListener listener) {
        mOnHeaderLongPressedListener = listener;
    }

    private final ItemBridgeAdapter.AdapterListener mCustomAdapterListener =
            new ItemBridgeAdapter.AdapterListener() {
                @Override
                public void onCreate(final ItemBridgeAdapter.ViewHolder viewHolder) {
                    ItemBridgeAdapter.Wrapper wrapper = (ItemBridgeAdapter.Wrapper) Helpers.getField(ExtendedHeadersSupportFragment.this, "mWrapper");
                    OnLayoutChangeListener layoutChangeListener = (OnLayoutChangeListener) Helpers.getField(ExtendedHeadersSupportFragment.this, "sLayoutChangeListener");

                    View headerView = viewHolder.getViewHolder().view;

                    headerView.setOnClickListener(v -> {
                        OnHeaderClickedListener onHeaderClickedListener =
                                (OnHeaderClickedListener) Helpers.getField(ExtendedHeadersSupportFragment.this, "mOnHeaderClickedListener");
                        if (onHeaderClickedListener != null) {
                            onHeaderClickedListener.onHeaderClicked(
                                    (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                    (Row) viewHolder.getItem());
                        }
                    });

                    // NEW CODE
                    headerView.setOnLongClickListener(v -> {
                        if (mOnHeaderLongPressedListener != null) {
                            mOnHeaderLongPressedListener.onHeaderLongPressed(
                                    (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                    (Row) viewHolder.getItem());
                            return true; // don't provoke single click event
                        }

                        return false; // work as usual
                    });

                    // NEW CODE
                    headerView.setOnKeyListener((v, keyCode, event) -> {
                        if (mOnHeaderLongPressedListener != null) {
                            if (KeyHelpers.isMenuKey(keyCode)) {
                                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                                    mOnHeaderLongPressedListener.onHeaderLongPressed(
                                            (RowHeaderPresenter.ViewHolder) viewHolder.getViewHolder(),
                                            (Row) viewHolder.getItem());
                                }
                            }
                        }

                        return false; // enable navigation events
                    });

                    if (wrapper != null) {
                        viewHolder.itemView.addOnLayoutChangeListener(layoutChangeListener);
                    } else {
                        headerView.addOnLayoutChangeListener(layoutChangeListener);
                    }
                }

            };
}
