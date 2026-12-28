/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.DialogInterface;
import android.widget.Button;
import androidx.appcompat.app.AlertDialog;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

/** Tracks open dialogs per Activity to prevent WindowLeaked errors and keep invalid forms open. */
public final class DialogLifecycleHelper {

  private static final Map<Activity, List<WeakReference<Dialog>>> OPEN_DIALOGS =
      new WeakHashMap<>();

  private DialogLifecycleHelper() {}

  /** Shows {@code dialog} and tracks it for clean dismissal when its host Activity is destroyed. */
  public static AlertDialog showTracked(Context context, AlertDialog dialog) {
    return showTrackedDialog(context, dialog);
  }

  /**
   * Shows any {@link Dialog} (such as {@code DatePickerDialog}) if its host Activity is alive and
   * tracks it for clean dismissal on Activity destruction.
   */
  public static <T extends Dialog> T showTrackedDialog(Context context, T dialog) {
    if (isHostDestroyed(context)) {
      return dialog;
    }
    dialog.show();
    trackDialog(context, dialog);
    return dialog;
  }

  /**
   * Shows {@code dialog} and overrides its positive button so validation errors keep the form open.
   *
   * @param context host context
   * @param dialog created alert dialog (positive button must be configured on the builder)
   * @param onPositiveValid returns {@code true} when validation/save succeeded and dialog can close
   * @return shown dialog
   */
  public static AlertDialog showValidated(
      Context context, AlertDialog dialog, BooleanSupplier onPositiveValid) {
    if (isHostDestroyed(context)) {
      return dialog;
    }
    dialog.show();
    trackDialog(context, dialog);
    Button positive = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
    if (positive != null) {
      positive.setOnClickListener(
          v -> {
            if (onPositiveValid.getAsBoolean()) {
              dialog.dismiss();
            }
          });
    }
    return dialog;
  }

  private static boolean isHostDestroyed(Context context) {
    Activity activity = findActivity(context);
    return activity != null && (activity.isFinishing() || activity.isDestroyed());
  }

  /**
   * Dismisses all tracked dialogs owned by {@code activity} cleanly (e.g., on rotation/destroy).
   */
  public static void dismissAll(Activity activity) {
    if (activity == null) {
      return;
    }
    List<WeakReference<Dialog>> refs;
    synchronized (OPEN_DIALOGS) {
      refs = OPEN_DIALOGS.remove(activity);
    }
    if (refs == null) {
      return;
    }
    for (WeakReference<Dialog> ref : refs) {
      Dialog d = ref.get();
      if (d != null && d.isShowing()) {
        d.dismiss();
      }
    }
  }

  private static void trackDialog(Context context, Dialog dialog) {
    Activity activity = findActivity(context);
    if (activity == null) {
      return;
    }
    synchronized (OPEN_DIALOGS) {
      List<WeakReference<Dialog>> list =
          OPEN_DIALOGS.computeIfAbsent(activity, k -> new ArrayList<>());
      list.removeIf(
          r -> {
            Dialog existing = r.get();
            return existing == null || !existing.isShowing();
          });
      list.add(new WeakReference<>(dialog));
    }
  }

  private static Activity findActivity(Context context) {
    Context curr = context;
    while (curr instanceof ContextWrapper wrapper) {
      if (curr instanceof Activity activity) {
        return activity;
      }
      curr = wrapper.getBaseContext();
    }
    return null;
  }
}
