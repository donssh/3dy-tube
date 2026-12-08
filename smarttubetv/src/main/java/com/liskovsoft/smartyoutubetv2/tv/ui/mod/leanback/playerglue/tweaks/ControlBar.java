/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tooltips.TdyPlayerButtons;

import java.util.ArrayList;

class ControlBar extends LinearLayout {

    public interface OnChildFocusedListener {

        public void onChildFocusedListener(View child, View focused);
    }

    private int mChildMarginFromCenter;
    private OnChildFocusedListener mOnChildFocusedListener;
    // Can't set to static. Because we have two control bars.
    private int mLastFocusIndex = -1;
    // MOD: Sync focus index between rows
    private static int sSharedFocusIndex = -1;
    private boolean mIsSharedFocusEnabled = true;
    private boolean mDefaultFocusToMiddle = true;
    private boolean mFocusRecovery = true;
    // 3DY-Tube: YouTube TV layout (left group, centered transport group, right pills)
    private boolean mTdy;
    private Paint mTdyPillPaint;
    private final RectF mTdyRect = new RectF();

    public ControlBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        resetFocus(); // MOD: reset global focus index
        initTdy(context);
    }

    public ControlBar(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        resetFocus(); // MOD: reset global focus index
        initTdy(context);
    }

    private void initTdy(Context context) {
        mTdy = TdyPlayerButtons.isEnabled(context);
        if (mTdy) {
            mTdyPillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            mTdyPillPaint.setColor(ContextCompat.getColor(context, R.color.tdy_player_button_bg));
            setWillNotDraw(false);
            setClipChildren(false);
        }
    }

    private static int getTdyGroup(View child) {
        Object tag = child.getTag(R.id.tdy_player_group);
        return tag instanceof Integer ? (Integer) tag : TdyPlayerButtons.GROUP_NONE;
    }

    void setDefaultFocusToMiddle(boolean defaultFocusToMiddle) {
        mDefaultFocusToMiddle = defaultFocusToMiddle;
    }

    /**
     * MOD: enable/disable focus restoration
     */
    void setFocusRecovery(boolean focusRecovery) {
        mFocusRecovery = focusRecovery;
    }

    /**
     * MOD: synced navigation between rows
     */
    void setSharedFocusEnabled(boolean enabled) {
        mIsSharedFocusEnabled = enabled;
    }

    void resetFocus() {
        setFocusIndex(-1);
    }

    int getDefaultFocusIndex() {
        if (mTdy) {
            // play/pause = middle of the center group
            int first = -1, last = -1;
            for (int i = 0; i < getChildCount(); i++) {
                if (getTdyGroup(getChildAt(i)) == TdyPlayerButtons.GROUP_CENTER) {
                    if (first == -1) first = i;
                    last = i;
                }
            }
            if (first != -1) {
                return (first + last) / 2;
            }
        }
        return mDefaultFocusToMiddle ? getChildCount() / 2 : 0;
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        if (getChildCount() > 0) {
            // MOD: fix situation when rows have different length
            if (getFocusIndex() >= getChildCount()) {
                setFocusIndex(getChildCount() - 1);
            }

            int index = getFocusIndex() >= 0 && getFocusIndex() < getChildCount()
                    ? getFocusIndex() : getDefaultFocusIndex();

            if (getChildAt(index).requestFocus(direction, previouslyFocusedRect)) {
                return true;
            }
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        if ((direction == ViewGroup.FOCUS_UP || direction == ViewGroup.FOCUS_DOWN)) {
            if (getFocusIndex() >= 0 && getFocusIndex() < getChildCount()) {
                views.add(getChildAt(getFocusIndex()));
            } else if (getChildCount() > 0) {
                views.add(getChildAt(getDefaultFocusIndex()));
            }
        } else {
            super.addFocusables(views, direction, focusableMode);
        }
    }

    public void setOnChildFocusedListener(OnChildFocusedListener listener) {
        mOnChildFocusedListener = listener;
    }

    public void setChildMarginFromCenter(int marginFromCenter) {
        mChildMarginFromCenter = marginFromCenter;
    }

    @Override
    public void requestChildFocus(View child, View focused) {
        super.requestChildFocus(child, focused);
        if (mFocusRecovery) {
            setFocusIndex(indexOfChild(child));
        }
        if (mOnChildFocusedListener != null) {
            mOnChildFocusedListener.onChildFocusedListener(child, focused);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (mTdy) {
            int height = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                LayoutParams lp = (LayoutParams) child.getLayoutParams();
                lp.setMarginStart(0);
                lp.setMarginEnd(0);
                child.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                height = Math.max(height, child.getMeasuredHeight());
            }
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height);
            return;
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (mChildMarginFromCenter <= 0) {
            return;
        }

        int totalExtraMargin = 0;
        for (int i = 0; i < getChildCount() - 1; i++) {
            View first = getChildAt(i);
            View second = getChildAt(i+1);
            int measuredWidth = first.getMeasuredWidth() + second.getMeasuredWidth();
            int marginStart = mChildMarginFromCenter - measuredWidth / 2;
            LayoutParams lp = (LayoutParams) second.getLayoutParams();
            int extraMargin = marginStart - lp.getMarginStart();
            lp.setMarginStart(marginStart);
            second.setLayoutParams(lp);
            totalExtraMargin += extraMargin;
        }
        setMeasuredDimension(getMeasuredWidth() + totalExtraMargin, getMeasuredHeight());
    }

    private void setFocusIndex(int index) {
        mLastFocusIndex = index;
        if (index != -1) // don't reset global focus between player launches
            sSharedFocusIndex = index;
    }

    private int getFocusIndex() {
        return mIsSharedFocusEnabled ? sSharedFocusIndex : mLastFocusIndex;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (!mTdy) {
            super.onLayout(changed, l, t, r, b);
            return;
        }
        int width = r - l;
        int height = b - t;
        int gap = getResources().getDimensionPixelSize(R.dimen.tdy_player_button_gap);
        int groupGap = getResources().getDimensionPixelSize(R.dimen.tdy_player_group_gap);

        // Left group (and unknown buttons)
        int x = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            int g = getTdyGroup(c);
            if (g == TdyPlayerButtons.GROUP_LEFT || g == TdyPlayerButtons.GROUP_NONE) {
                x = layoutTdyChild(c, x, height) + gap;
            }
        }

        // Center group, centered on the screen
        int centerWidth = 0, centerCount = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (getTdyGroup(c) == TdyPlayerButtons.GROUP_CENTER) {
                centerWidth += c.getMeasuredWidth();
                centerCount++;
            }
        }
        x = (width - centerWidth - gap * Math.max(0, centerCount - 1)) / 2;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (getTdyGroup(c) == TdyPlayerButtons.GROUP_CENTER) {
                x = layoutTdyChild(c, x, height) + gap;
            }
        }

        // Right pills, from the right edge: [RIGHT] gap [RIGHT_END]
        int endWidth = groupWidth(TdyPlayerButtons.GROUP_RIGHT_END);
        int rightWidth = groupWidth(TdyPlayerButtons.GROUP_RIGHT);
        x = width - endWidth - (endWidth > 0 && rightWidth > 0 ? groupGap : 0) - rightWidth;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (getTdyGroup(c) == TdyPlayerButtons.GROUP_RIGHT) {
                x = layoutTdyChild(c, x, height);
            }
        }
        x = width - endWidth;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (getTdyGroup(c) == TdyPlayerButtons.GROUP_RIGHT_END) {
                x = layoutTdyChild(c, x, height);
            }
        }
    }

    private int groupWidth(int group) {
        int w = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (getTdyGroup(c) == group) {
                w += c.getMeasuredWidth();
            }
        }
        return w;
    }

    private static int layoutTdyChild(View c, int x, int height) {
        int top = (height - c.getMeasuredHeight()) / 2;
        c.layout(x, top, x + c.getMeasuredWidth(), top + c.getMeasuredHeight());
        return x + c.getMeasuredWidth();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (mTdy) {
            // Shared dark pill behind each right group (refs/tv_lecteur_like.png)
            drawGroupPill(canvas, TdyPlayerButtons.GROUP_RIGHT);
            drawGroupPill(canvas, TdyPlayerButtons.GROUP_RIGHT_END);
        }
        super.dispatchDraw(canvas);
    }

    private void drawGroupPill(Canvas canvas, int group) {
        boolean found = false;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (getTdyGroup(c) != group || c.getVisibility() != VISIBLE) {
                continue;
            }
            if (!found) {
                mTdyRect.set(c.getLeft(), c.getTop(), c.getRight(), c.getBottom());
                found = true;
            } else {
                mTdyRect.union(c.getLeft(), c.getTop(), c.getRight(), c.getBottom());
            }
        }
        if (found) {
            float radius = mTdyRect.height() / 2f;
            canvas.drawRoundRect(mTdyRect, radius, radius, mTdyPillPaint);
        }
    }
}
