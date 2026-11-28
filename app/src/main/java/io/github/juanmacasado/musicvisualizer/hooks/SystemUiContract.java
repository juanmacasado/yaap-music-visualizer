// SPDX-License-Identifier: GPL-3.0-only
package io.github.juanmacasado.musicvisualizer.hooks;

import java.util.List;

/**
 * Every SystemUI class, field and method this module reads or hooks, in one place.
 *
 * <p>{@link ContractVerifier} checks these declarations in SystemUI before any hook is installed.
 * {@code scripts/systemui-contract.json} is generated from them for {@code
 * scripts/check-reference.py}, which checks a SystemUI APK without a device; a unit test fails when
 * that file is out of date.
 *
 * <p>Class names are relative to {@code com.android.systemui}. A type written {@code @key;} refers
 * to the class resolved for that key.
 */
public final class SystemUiContract {
    private SystemUiContract() {}

    /** A SystemUI class; the first name that exists is used. */
    public record TypeSpec(String key, List<String> names, boolean required) {}

    /**
     * A non-static field. Any of {@code types} is accepted by the static check; at runtime the
     * field must be assignable to the first. The field must exist from {@code sinceSdk} on when
     * {@code required}; when present, its type is always checked.
     */
    public record FieldSpec(
            String owner, String name, List<String> types, int sinceSdk, boolean required) {
        FieldSpec(String owner, String name, String type) {
            this(owner, name, List.of(type), 35, true);
        }
    }

    /**
     * A non-static void method with a code body. When {@code group} is set, at least one method of
     * that group must exist; otherwise {@code required} decides.
     */
    public record MethodSpec(
            String owner, String name, String descriptor, boolean required, String group) {
        MethodSpec(String owner, String name, String descriptor) {
            this(owner, name, descriptor, true, null);
        }
    }

    // Type keys.
    public static final String WINDOW = "window";
    public static final String STATE = "state";
    public static final String MEDIA = "media";
    public static final String SCRIM = "scrim";
    public static final String SCRIM_STATE = "scrimState";
    public static final String UDFPS = "udfps";
    public static final String OVERLAY_PARAMS = "overlayParams";
    public static final String WINDOW_ROOT = "windowRoot";
    public static final String SHADE_ROOT = "shadeRoot";

    // NotificationShadeWindowControllerImpl
    public static final String CURRENT_STATE = "mCurrentState";
    public static final String ROOT_VIEW = "mWindowRootView";
    public static final String APPLY = "apply";

    // NotificationShadeWindowState
    public static final String KEYGUARD_SHOWING = "keyguardShowing";
    public static final String STATUS_BAR_STATE = "statusBarState";
    public static final String SWITCHING_USERS = "isSwitchingUsers";

    // NotificationMediaManager
    public static final String MEDIA_CONTROLLER = "mMediaController";
    public static final String MEDIA_METADATA = "mMediaMetadata";
    public static final String MEDIA_UPDATE = "dispatchUpdateMediaMetaData";
    public static final String MEDIA_NOTIFICATION_KEY = "mMediaNotificationKey";
    public static final String MEDIA_DATA_MANAGER = "mMediaDataManager";
    public static final String NOTIF_COLLECTION = "mNotifCollection";

    // Objects reached from NotificationMediaManager, read only for optional artwork.
    public static final String NOTIFICATION_SET = "mNotificationSet";
    public static final String NOTIFICATION_SBN = "mSbn";
    public static final String MEDIA_ENTRIES = "mediaEntries";
    public static final String MEDIA_DATA_USER = "userId";
    public static final String MEDIA_DATA_PACKAGE = "packageName";
    public static final String MEDIA_DATA_TOKEN = "token";
    public static final String MEDIA_DATA_SONG = "song";
    public static final String MEDIA_DATA_ARTWORK = "artwork";

    // ScrimController
    public static final String SCRIM_STATE_FIELD = "mState";
    public static final String SCRIM_SCREEN_ON = "mScreenOn";
    public static final String SCRIM_BOUNCER_TO_GONE = "mIsBouncerToGoneTransitionRunning";
    public static final String SCRIM_OCCLUDE_ANIMATION = "mOccludeAnimationPlaying";
    public static final String SCRIM_TO_FULL_SHADE = "mTransitioningToFullShade";
    public static final String SCRIM_BOUNCER_HIDDEN = "mBouncerHiddenFraction";
    public static final String SCRIM_FRONT_ALPHA = "mInFrontAlpha";
    public static final String UPDATE_SCRIMS = "updateScrims";
    public static final String APPLY_AND_DISPATCH = "applyAndDispatchState";

    // UdfpsController and UdfpsOverlayParams
    public static final String FINGER_DOWN_FIELD = "mOnFingerDown";
    public static final String OVERLAY_PARAMS_FIELD = "mOverlayParams";
    public static final String FINGER_DOWN = "onFingerDown";
    public static final String FINGER_UP = "onFingerUp";
    public static final String UPDATE_OVERLAY_PARAMS = "updateOverlayParams";
    public static final String SENSOR_BOUNDS = "sensorBounds";
    public static final String ROTATION = "rotation";
    public static final String NATURAL_WIDTH = "naturalDisplayWidth";
    public static final String NATURAL_HEIGHT = "naturalDisplayHeight";

    // Shade root views
    public static final String ATTACHED = "onAttachedToWindow";
    public static final String ROOT_ATTACH_GROUP = "shade root attachment";

    // View IDs in the shade window, looked up by name.
    public static final String SCRIM_BEHIND_ID = "scrim_behind";
    public static final String SCRIM_IN_FRONT_ID = "scrim_in_front";
    public static final String BOUNCER_ID = "keyguard_bouncer_container";
    public static final String KEYGUARD_ROOT_ID = "keyguard_root_view";

    public static final List<TypeSpec> TYPES =
            List.of(
                    new TypeSpec(
                            WINDOW, List.of("shade.NotificationShadeWindowControllerImpl"), true),
                    new TypeSpec(STATE, List.of("shade.NotificationShadeWindowState"), true),
                    new TypeSpec(
                            MEDIA,
                            List.of(
                                    "media.NotificationMediaManager",
                                    "statusbar.NotificationMediaManager"),
                            true),
                    new TypeSpec(SCRIM, List.of("statusbar.phone.ScrimController"), true),
                    new TypeSpec(SCRIM_STATE, List.of("statusbar.phone.ScrimState"), true),
                    new TypeSpec(UDFPS, List.of("biometrics.UdfpsController"), true),
                    new TypeSpec(
                            OVERLAY_PARAMS,
                            List.of("biometrics.shared.model.UdfpsOverlayParams"),
                            true),
                    new TypeSpec(WINDOW_ROOT, List.of("scene.ui.view.WindowRootView"), false),
                    new TypeSpec(SHADE_ROOT, List.of("shade.NotificationShadeWindowView"), false));

    /**
     * Window states that hide the overlay, with the SDK in which YAAP introduced each one. Any that
     * is present is checked at runtime.
     */
    public static final List<FieldSpec> WINDOW_GUARDS =
            List.of(
                    guard("keyguardOccluded", 35),
                    guard("keyguardGoingAway", 35),
                    guard("keyguardFadingAway", 35),
                    guard("bouncerShowing", 35),
                    guard("dozing", 35),
                    guard("qsExpanded", 35),
                    guard("keyguardNeedsInput", 35),
                    guard("remoteInputActive", 35),
                    guard(SWITCHING_USERS, 35),
                    guard("communalVisible", 35),
                    guard("glanceableHubShowing", 35),
                    guard("isOnOrGoingToDream", 36),
                    guard("dreaming", 35),
                    guard("isAnimatingGoneToAod", 37),
                    guard("isAnimatingSurfaceBehind", 37),
                    guard("launchingActivityFromNotification", 35),
                    guard("launchingActivityFromWidget", 37),
                    guard("lightRevealScrimOpaque", 35));

    public static final List<FieldSpec> FIELDS =
            List.of(
                    new FieldSpec(WINDOW, CURRENT_STATE, "@" + STATE + ";"),
                    new FieldSpec(
                            WINDOW,
                            ROOT_VIEW,
                            List.of(
                                    "Landroid/view/ViewGroup;",
                                    "Landroid/widget/FrameLayout;",
                                    "@" + WINDOW_ROOT + ";",
                                    "@" + SHADE_ROOT + ";"),
                            35,
                            true),
                    new FieldSpec(STATE, KEYGUARD_SHOWING, "Z"),
                    new FieldSpec(STATE, STATUS_BAR_STATE, "I"),
                    new FieldSpec(
                            MEDIA, MEDIA_CONTROLLER, "Landroid/media/session/MediaController;"),
                    new FieldSpec(MEDIA, MEDIA_METADATA, "Landroid/media/MediaMetadata;"),
                    optional(MEDIA, MEDIA_NOTIFICATION_KEY, "Ljava/lang/String;"),
                    optional(
                            MEDIA,
                            MEDIA_DATA_MANAGER,
                            "Lcom/android/systemui/media/controls/domain/pipeline/MediaDataManager;"),
                    optional(
                            MEDIA,
                            NOTIF_COLLECTION,
                            "Lcom/android/systemui/statusbar/notification/collection/NotifCollection;"),
                    new FieldSpec(SCRIM, SCRIM_STATE_FIELD, "@" + SCRIM_STATE + ";"),
                    new FieldSpec(SCRIM, SCRIM_SCREEN_ON, "Z"),
                    new FieldSpec(SCRIM, SCRIM_BOUNCER_TO_GONE, "Z"),
                    new FieldSpec(SCRIM, SCRIM_OCCLUDE_ANIMATION, "Z"),
                    new FieldSpec(SCRIM, SCRIM_TO_FULL_SHADE, "Z"),
                    new FieldSpec(SCRIM, SCRIM_BOUNCER_HIDDEN, "F"),
                    new FieldSpec(SCRIM, SCRIM_FRONT_ALPHA, "F"),
                    new FieldSpec(UDFPS, FINGER_DOWN_FIELD, "Z"),
                    new FieldSpec(UDFPS, OVERLAY_PARAMS_FIELD, "@" + OVERLAY_PARAMS + ";"),
                    new FieldSpec(OVERLAY_PARAMS, SENSOR_BOUNDS, "Landroid/graphics/Rect;"),
                    new FieldSpec(OVERLAY_PARAMS, ROTATION, "I"),
                    new FieldSpec(OVERLAY_PARAMS, NATURAL_WIDTH, "I"),
                    new FieldSpec(OVERLAY_PARAMS, NATURAL_HEIGHT, "I"));

    public static final List<MethodSpec> METHODS =
            List.of(
                    new MethodSpec(WINDOW, APPLY, "(@" + STATE + ";)V"),
                    new MethodSpec(WINDOW_ROOT, ATTACHED, "()V", false, ROOT_ATTACH_GROUP),
                    new MethodSpec(SHADE_ROOT, ATTACHED, "()V", false, ROOT_ATTACH_GROUP),
                    new MethodSpec(MEDIA, MEDIA_UPDATE, "()V", false, null),
                    new MethodSpec(SCRIM, UPDATE_SCRIMS, "()V"),
                    new MethodSpec(SCRIM, APPLY_AND_DISPATCH, "()V"),
                    new MethodSpec(UDFPS, FINGER_DOWN, "(JIFFFFFJJZ)V"),
                    new MethodSpec(UDFPS, FINGER_UP, "(JLandroid/view/View;IFFFFFJJZ)V"));

    private static FieldSpec guard(String name, int sinceSdk) {
        return new FieldSpec(STATE, name, List.of("Z"), sinceSdk, true);
    }

    private static FieldSpec optional(String owner, String name, String type) {
        return new FieldSpec(owner, name, List.of(type), 35, false);
    }
}
