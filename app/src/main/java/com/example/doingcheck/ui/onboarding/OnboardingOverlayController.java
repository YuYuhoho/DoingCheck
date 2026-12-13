package com.example.doingcheck.ui.onboarding;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.StringRes;

import com.example.doingcheck.R;
import com.example.doingcheck.ui.MainActivity;
import com.example.doingcheck.util.PrefsManager;
import com.google.android.material.button.MaterialButton;

import java.util.Arrays;
import java.util.List;

/**
 * Coordinates the 6-step cross-tab interactive spotlight onboarding tour
 * with dedicated penguin mascot poses and property animations per step.
 */
public class OnboardingOverlayController {

    private static final int CARD_CENTER = 0;
    private static final int CARD_BELOW = 1;
    private static final int CARD_ABOVE = 2;

    private static class GuideStep {
        @IdRes final int tabId;
        @IdRes final int targetViewId; // 0 = no spotlight (centered welcome)
        @DrawableRes final int mascotDrawable;
        @StringRes final int titleRes;
        @StringRes final int descRes;
        final int cardPlacement;
        final int animStyle;
        final boolean interactiveTargetAdvance;

        GuideStep(@IdRes int tabId, @IdRes int targetViewId, @DrawableRes int mascotDrawable,
                  @StringRes int titleRes, @StringRes int descRes, int cardPlacement, int animStyle,
                  boolean interactiveTargetAdvance) {
            this.tabId = tabId;
            this.targetViewId = targetViewId;
            this.mascotDrawable = mascotDrawable;
            this.titleRes = titleRes;
            this.descRes = descRes;
            this.cardPlacement = cardPlacement;
            this.animStyle = animStyle;
            this.interactiveTargetAdvance = interactiveTargetAdvance;
        }
    }

    private final MainActivity activity;
    private final PrefsManager prefs;
    private final View overlayRoot;
    private final SpotlightOverlayView spotlightView;
    private final LinearLayout cardContainer;
    private final ImageView ivMascot;
    private final TextView tvStep;
    private final TextView tvTitle;
    private final TextView tvDesc;
    private final MaterialButton btnSkip;
    private final MaterialButton btnPrev;
    private final MaterialButton btnNext;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final List<GuideStep> steps = Arrays.asList(
            new GuideStep(R.id.nav_home, 0, R.drawable.ic_penguin_guide_wave,
                    R.string.onboarding_step1_title, R.string.onboarding_step1_desc, CARD_CENTER, 0, false),
            new GuideStep(R.id.nav_home, R.id.home_profile_bar, R.drawable.ic_penguin_guide_profile,
                    R.string.onboarding_step2_title, R.string.onboarding_step2_desc, CARD_BELOW, 1, false),
            new GuideStep(R.id.nav_home, R.id.card_week_calendar, R.drawable.ic_penguin_guide_calendar,
                    R.string.onboarding_step3_title, R.string.onboarding_step3_desc, CARD_BELOW, 2, false),
            new GuideStep(R.id.nav_home, R.id.fab_add_habit, R.drawable.ic_penguin_guide_add,
                    R.string.onboarding_step4_title, R.string.onboarding_step4_desc, CARD_ABOVE, 3, false),
            new GuideStep(R.id.nav_home, R.id.nav_list, R.drawable.ic_penguin_guide_list,
                    R.string.onboarding_step5_title, R.string.onboarding_step5_desc, CARD_ABOVE, 4, true),
            new GuideStep(R.id.nav_list, R.id.list_filter_section, R.drawable.ic_penguin_guide_list,
                    R.string.onboarding_step6_title, R.string.onboarding_step6_desc, CARD_BELOW, 4, false),
            new GuideStep(R.id.nav_list, R.id.nav_settings, R.drawable.ic_penguin_guide_settings,
                    R.string.onboarding_step7_title, R.string.onboarding_step7_desc, CARD_ABOVE, 5, true),
            new GuideStep(R.id.nav_settings, R.id.card_settings_reminder, R.drawable.ic_penguin_guide_calendar,
                    R.string.onboarding_step8_title, R.string.onboarding_step8_desc, CARD_BELOW, 2, false),
            new GuideStep(R.id.nav_settings, R.id.card_settings_font, R.drawable.ic_penguin_guide_profile,
                    R.string.onboarding_step9_title, R.string.onboarding_step9_desc, CARD_BELOW, 1, false),
            new GuideStep(R.id.nav_settings, R.id.card_settings_categories, R.drawable.ic_penguin_guide_list,
                    R.string.onboarding_step10_title, R.string.onboarding_step10_desc, CARD_ABOVE, 4, false),
            new GuideStep(R.id.nav_settings, R.id.card_onboarding_replay, R.drawable.ic_penguin_guide_settings,
                    R.string.onboarding_step11_title, R.string.onboarding_step11_desc, CARD_ABOVE, 5, false)
    );

    private int currentStepIndex = 0;
    private boolean isShowing = false;
    private AnimatorSet activeMascotAnimator;

    public OnboardingOverlayController(MainActivity activity, View overlayRoot) {
        this.activity = activity;
        this.prefs = new PrefsManager(activity);
        this.overlayRoot = overlayRoot;
        this.spotlightView = overlayRoot.findViewById(R.id.spotlight_view);
        this.cardContainer = overlayRoot.findViewById(R.id.onboarding_card_container);
        this.ivMascot = overlayRoot.findViewById(R.id.iv_onboarding_mascot);
        this.tvStep = overlayRoot.findViewById(R.id.tv_onboarding_step);
        this.tvTitle = overlayRoot.findViewById(R.id.tv_onboarding_title);
        this.tvDesc = overlayRoot.findViewById(R.id.tv_onboarding_desc);
        this.btnSkip = overlayRoot.findViewById(R.id.btn_onboarding_skip);
        this.btnPrev = overlayRoot.findViewById(R.id.btn_onboarding_prev);
        this.btnNext = overlayRoot.findViewById(R.id.btn_onboarding_next);

        btnSkip.setOnClickListener(v -> finishTour());
        btnPrev.setOnClickListener(v -> {
            if (currentStepIndex > 0) {
                showStep(currentStepIndex - 1);
            }
        });
        btnNext.setOnClickListener(v -> {
            if (currentStepIndex + 1 < steps.size()) {
                showStep(currentStepIndex + 1);
            } else {
                finishTour();
            }
        });
    }

    public boolean isShowing() {
        return isShowing;
    }

    public void startTour() {
        if (overlayRoot == null || activity.isFinishing() || activity.isDestroyed()) return;
        isShowing = true;
        currentStepIndex = 0;
        overlayRoot.setVisibility(View.VISIBLE);
        overlayRoot.setAlpha(0f);
        overlayRoot.animate().alpha(1f).setDuration(220L).start();
        showStep(0);
    }

    /**
     * Handles hardware/gesture Back press while onboarding is active.
     * Steps back if on step >= 2; absorbs press on step 1 to prevent accidental exit.
     */
    public boolean handleBackPressed() {
        if (!isShowing) return false;
        if (currentStepIndex > 0) {
            showStep(currentStepIndex - 1);
        }
        return true;
    }

    public void destroy() {
        mainHandler.removeCallbacksAndMessages(null);
        stopMascotAnimation();
    }

    private void showStep(int index) {
        currentStepIndex = index;
        GuideStep step = steps.get(index);

        tvStep.setText(activity.getString(R.string.onboarding_step_format, index + 1, steps.size()));
        tvTitle.setText(step.titleRes);
        tvDesc.setText(step.descRes);
        ivMascot.setImageResource(step.mascotDrawable);

        btnPrev.setVisibility(index == 0 ? View.INVISIBLE : View.VISIBLE);
        if (step.interactiveTargetAdvance) {
            btnNext.setVisibility(View.GONE);
        } else {
            btnNext.setVisibility(View.VISIBLE);
            btnNext.setText(index == steps.size() - 1 ? R.string.onboarding_finish : R.string.onboarding_next);
        }

        playMascotAnimation(step.animStyle);

        // Switch tab if needed so the target view is attached and laid out
        activity.navigateToTabInternal(step.tabId);
        mainHandler.removeCallbacksAndMessages(null);
        mainHandler.postDelayed(() -> bindSpotlightForStep(step), 120L);
    }

    private void bindSpotlightForStep(GuideStep step) {
        if (!isShowing || activity.isFinishing() || activity.isDestroyed()) return;

        if (step.targetViewId == 0) {
            spotlightView.setTargetTapListener(null);
            spotlightView.setTargetRect(null);
            positionCard(CARD_CENTER, null);
            return;
        }

        // On Settings tab, scroll so the target sits at the opposite edge of the onboarding card
        if (step.tabId == R.id.nav_settings) {
            ScrollView sv = activity.findViewById(R.id.settings_scroll_view);
            View target = activity.findViewById(step.targetViewId);
            if (sv != null && target != null) {
                float density = activity.getResources().getDisplayMetrics().density;
                int padPx = (int) (16f * density);
                int scrollY;
                if (step.cardPlacement == CARD_BELOW) {
                    // Place target near top so card fits cleanly below
                    scrollY = Math.max(0, target.getTop() - padPx);
                } else {
                    // Place target near bottom of viewport so card fits cleanly above
                    scrollY = Math.max(0, target.getBottom() - sv.getHeight() + padPx);
                }
                sv.scrollTo(0, scrollY);
                sv.post(() -> measureAndApplySpotlight(step));
                return;
            }
        }
        measureAndApplySpotlight(step);
    }

    private void measureAndApplySpotlight(GuideStep step) {
        if (!isShowing || activity.isFinishing() || activity.isDestroyed()) return;

        View target = activity.findViewById(step.targetViewId);
        if (target == null || target.getWidth() == 0 || target.getHeight() == 0) {
            spotlightView.setTargetRect(null);
            positionCard(CARD_CENTER, null);
            return;
        }

        int[] overlayLoc = new int[2];
        int[] targetLoc = new int[2];
        overlayRoot.getLocationInWindow(overlayLoc);
        target.getLocationInWindow(targetLoc);

        float pad = 8f * activity.getResources().getDisplayMetrics().density;
        float left = targetLoc[0] - overlayLoc[0] - pad;
        float top = targetLoc[1] - overlayLoc[1] - pad;
        float right = left + target.getWidth() + pad * 2f;
        float bottom = top + target.getHeight() + pad * 2f;

        RectF rect = new RectF(
                Math.max(0f, left),
                Math.max(0f, top),
                Math.min(overlayRoot.getWidth(), right),
                Math.min(overlayRoot.getHeight(), bottom)
        );
        spotlightView.setTargetRect(rect);
        if (step.interactiveTargetAdvance && currentStepIndex + 1 < steps.size()) {
            final int nextStep = currentStepIndex + 1;
            spotlightView.setTargetTapListener(() -> showStep(nextStep));
        } else {
            spotlightView.setTargetTapListener(null);
        }
        positionCard(step.cardPlacement, rect);
    }

    private void positionCard(int preferredPlacement, RectF targetRect) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) cardContainer.getLayoutParams();
        float density = activity.getResources().getDisplayMetrics().density;
        int marginH = (int) (20f * density);
        int gap = (int) (10f * density);
        int edgeMargin = (int) (12f * density);
        int overlayW = overlayRoot.getWidth();
        int overlayH = overlayRoot.getHeight();

        // Reset mascot size to default before measuring
        int defaultMascotPx = (int) (128f * density);
        LinearLayout.LayoutParams mascotLp = (LinearLayout.LayoutParams) ivMascot.getLayoutParams();
        mascotLp.width = defaultMascotPx;
        mascotLp.height = defaultMascotPx;
        ivMascot.setLayoutParams(mascotLp);

        if (preferredPlacement == CARD_CENTER || targetRect == null) {
            lp.gravity = Gravity.CENTER;
            lp.setMargins(marginH, 0, marginH, 0);
            cardContainer.setLayoutParams(lp);
            animateCardEntrance();
            return;
        }

        // Measure actual card height (respecting dynamic fontScale!)
        int widthSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, overlayW - marginH * 2), View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        cardContainer.measure(widthSpec, heightSpec);
        int cardH = cardContainer.getMeasuredHeight();

        int spaceAbove = Math.max(0, (int) targetRect.top - gap - edgeMargin);
        int spaceBelow = Math.max(0, overlayH - (int) targetRect.bottom - gap - edgeMargin);

        int placement = preferredPlacement;
        if (placement == CARD_ABOVE && spaceAbove < cardH && spaceBelow > spaceAbove) {
            placement = CARD_BELOW;
        } else if (placement == CARD_BELOW && spaceBelow < cardH && spaceAbove > spaceBelow) {
            placement = CARD_ABOVE;
        }

        int availableSpace = (placement == CARD_ABOVE) ? spaceAbove : spaceBelow;
        if (cardH > availableSpace) {
            // Shrink mascot smoothly if space is tight (e.g., large font scale or short screen)
            int overflow = cardH - availableSpace;
            int minMascotPx = (int) (72f * density);
            int adjustedMascotPx = Math.max(minMascotPx, defaultMascotPx - overflow);
            mascotLp.width = adjustedMascotPx;
            mascotLp.height = adjustedMascotPx;
            ivMascot.setLayoutParams(mascotLp);
            cardContainer.measure(widthSpec, heightSpec);
            cardH = cardContainer.getMeasuredHeight();
        }

        if (placement == CARD_BELOW) {
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            int topMargin = (int) targetRect.bottom + gap;
            int maxTop = Math.max(topMargin, overlayH - cardH - edgeMargin);
            lp.setMargins(marginH, Math.min(topMargin, maxTop), marginH, edgeMargin);
        } else {
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            int bottomMargin = overlayH - (int) targetRect.top + gap;
            int maxBottom = Math.max(bottomMargin, overlayH - cardH - edgeMargin);
            lp.setMargins(marginH, edgeMargin, marginH, Math.min(bottomMargin, maxBottom));
        }
        cardContainer.setLayoutParams(lp);
        animateCardEntrance();
    }

    private void animateCardEntrance() {
        cardContainer.setAlpha(0f);
        cardContainer.setScaleX(0.95f);
        cardContainer.setScaleY(0.95f);
        cardContainer.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(200L)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void stopMascotAnimation() {
        if (activeMascotAnimator != null) {
            activeMascotAnimator.cancel();
            activeMascotAnimator = null;
        }
        ivMascot.setTranslationX(0f);
        ivMascot.setTranslationY(0f);
        ivMascot.setRotation(0f);
        ivMascot.setScaleX(1f);
        ivMascot.setScaleY(1f);
    }

    private void playMascotAnimation(int style) {
        stopMascotAnimation();
        float d = activity.getResources().getDisplayMetrics().density;
        activeMascotAnimator = new AnimatorSet();

        if (style == 0) {
            // Welcome: friendly wave sway + gentle float
            ObjectAnimator rot = ObjectAnimator.ofFloat(ivMascot, View.ROTATION, -7f, 7f);
            rot.setDuration(550L);
            rot.setRepeatCount(ValueAnimator.INFINITE);
            rot.setRepeatMode(ValueAnimator.REVERSE);
            ObjectAnimator bob = ObjectAnimator.ofFloat(ivMascot, View.TRANSLATION_Y, 0f, -8f * d);
            bob.setDuration(600L);
            bob.setRepeatCount(ValueAnimator.INFINITE);
            bob.setRepeatMode(ValueAnimator.REVERSE);
            activeMascotAnimator.playTogether(rot, bob);
        } else if (style == 1) {
            // Profile: curious head tilt looking up
            ObjectAnimator tilt = ObjectAnimator.ofFloat(ivMascot, View.ROTATION, -10f, 3f);
            tilt.setDuration(700L);
            tilt.setRepeatCount(ValueAnimator.INFINITE);
            tilt.setRepeatMode(ValueAnimator.REVERSE);
            activeMascotAnimator.play(tilt);
        } else if (style == 2) {
            // Calendar: cheering hop + pulse
            ObjectAnimator hop = ObjectAnimator.ofFloat(ivMascot, View.TRANSLATION_Y, 0f, -12f * d);
            hop.setDuration(420L);
            hop.setRepeatCount(ValueAnimator.INFINITE);
            hop.setRepeatMode(ValueAnimator.REVERSE);
            ObjectAnimator sx = ObjectAnimator.ofFloat(ivMascot, View.SCALE_X, 1f, 1.07f);
            sx.setDuration(420L);
            sx.setRepeatCount(ValueAnimator.INFINITE);
            sx.setRepeatMode(ValueAnimator.REVERSE);
            ObjectAnimator sy = ObjectAnimator.ofFloat(ivMascot, View.SCALE_Y, 1f, 1.07f);
            sy.setDuration(420L);
            sy.setRepeatCount(ValueAnimator.INFINITE);
            sy.setRepeatMode(ValueAnimator.REVERSE);
            activeMascotAnimator.playTogether(hop, sx, sy);
        } else if (style == 3) {
            // FAB Add: excited bounce + wiggle
            ObjectAnimator hop = ObjectAnimator.ofFloat(ivMascot, View.TRANSLATION_Y, 0f, -14f * d);
            hop.setDuration(360L);
            hop.setRepeatCount(ValueAnimator.INFINITE);
            hop.setRepeatMode(ValueAnimator.REVERSE);
            ObjectAnimator rot = ObjectAnimator.ofFloat(ivMascot, View.ROTATION, -8f, 8f);
            rot.setDuration(360L);
            rot.setRepeatCount(ValueAnimator.INFINITE);
            rot.setRepeatMode(ValueAnimator.REVERSE);
            activeMascotAnimator.playTogether(hop, rot);
        } else if (style == 4) {
            // Habit List: detective scanning left-right
            ObjectAnimator scan = ObjectAnimator.ofFloat(ivMascot, View.TRANSLATION_X, -10f * d, 10f * d);
            scan.setDuration(750L);
            scan.setRepeatCount(ValueAnimator.INFINITE);
            scan.setRepeatMode(ValueAnimator.REVERSE);
            ObjectAnimator tilt = ObjectAnimator.ofFloat(ivMascot, View.ROTATION, -5f, 5f);
            tilt.setDuration(750L);
            tilt.setRepeatCount(ValueAnimator.INFINITE);
            tilt.setRepeatMode(ValueAnimator.REVERSE);
            activeMascotAnimator.playTogether(scan, tilt);
        } else {
            // Settings & Finish: celebratory jump + happy sway
            ObjectAnimator hop = ObjectAnimator.ofFloat(ivMascot, View.TRANSLATION_Y, 0f, -12f * d);
            hop.setDuration(400L);
            hop.setRepeatCount(ValueAnimator.INFINITE);
            hop.setRepeatMode(ValueAnimator.REVERSE);
            ObjectAnimator rot = ObjectAnimator.ofFloat(ivMascot, View.ROTATION, -10f, 10f);
            rot.setDuration(400L);
            rot.setRepeatCount(ValueAnimator.INFINITE);
            rot.setRepeatMode(ValueAnimator.REVERSE);
            activeMascotAnimator.playTogether(hop, rot);
        }

        activeMascotAnimator.start();
    }

    private void finishTour() {
        if (!isShowing) return;
        isShowing = false;
        mainHandler.removeCallbacksAndMessages(null);
        stopMascotAnimation();
        prefs.setOnboardingCompleted(true);

        // Return to Home tab cleanly upon finishing or skipping
        activity.navigateToTabInternal(R.id.nav_home);

        overlayRoot.animate()
                .alpha(0f)
                .setDuration(200L)
                .withEndAction(() -> {
                    overlayRoot.setVisibility(View.GONE);
                    spotlightView.setTargetTapListener(null);
                    spotlightView.setTargetRect(null);
                })
                .start();
    }
}
