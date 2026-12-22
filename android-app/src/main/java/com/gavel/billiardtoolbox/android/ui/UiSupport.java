/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import com.gavel.billiardtoolbox.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Shared UI styling, date picking, clipboard/share helpers, and Material widget factories. */
public final class UiSupport {

  private UiSupport() {}

  public static int dp(Context context, int value) {
    return Math.round(
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, context.getResources().getDisplayMetrics()));
  }

  public static int color(Context context, int resId) {
    return ContextCompat.getColor(context, resId);
  }

  public static LinearLayout makeColumn(Context context) {
    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setLayoutParams(
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return column;
  }

  public static LinearLayout makeRow(Context context) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setLayoutParams(
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return row;
  }

  public static LinearLayout makeCard(Context context) {
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackgroundResource(R.drawable.bg_card);
    int pad = dp(context, 14);
    card.setPadding(pad, pad, pad, pad);
    LinearLayout.LayoutParams params =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    params.bottomMargin = dp(context, 12);
    card.setLayoutParams(params);
    return card;
  }

  public static TextView makeSectionTitle(Context context, String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
    tv.setTypeface(Typeface.DEFAULT_BOLD);
    tv.setTextColor(color(context, R.color.text_primary));
    tv.setPadding(0, 0, 0, dp(context, 6));
    return tv;
  }

  public static TextView makeBodyText(Context context, String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
    tv.setTextColor(color(context, R.color.text_primary));
    return tv;
  }

  public static TextView makeMutedText(Context context, String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
    tv.setTextColor(color(context, R.color.text_muted));
    return tv;
  }

  public static TextView makePill(Context context, String text, boolean accentStyle) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
    tv.setTypeface(Typeface.DEFAULT_BOLD);
    if (accentStyle) {
      tv.setBackgroundResource(R.drawable.bg_accent_pill);
      tv.setTextColor(color(context, R.color.accent_pill_fg));
    } else {
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(color(context, R.color.chip_bg));
      bg.setCornerRadius(dp(context, 999));
      tv.setBackground(bg);
      tv.setTextColor(color(context, R.color.chip_fg));
    }
    int h = dp(context, 10);
    int v = dp(context, 4);
    tv.setPadding(h, v, h, v);
    return tv;
  }

  public static MaterialButton makePrimaryButton(
      Context context, String text, View.OnClickListener onClick) {
    MaterialButton btn = new MaterialButton(context);
    btn.setText(text);
    btn.setAllCaps(false);
    btn.setBackgroundTintList(ColorStateList.valueOf(color(context, R.color.accent)));
    btn.setTextColor(color(context, android.R.color.white));
    btn.setOnClickListener(onClick);
    return btn;
  }

  public static MaterialButton makeSecondaryButton(
      Context context, String text, View.OnClickListener onClick) {
    MaterialButton btn =
        new MaterialButton(
            context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
    btn.setText(text);
    btn.setAllCaps(false);
    btn.setTextColor(color(context, R.color.accent));
    btn.setStrokeColor(ColorStateList.valueOf(color(context, R.color.accent)));
    btn.setOnClickListener(onClick);
    return btn;
  }

  public static MaterialButton makeSmallButton(
      Context context, String text, View.OnClickListener onClick) {
    MaterialButton btn = makeSecondaryButton(context, text, onClick);
    btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
    int h = dp(context, 10);
    int v = dp(context, 4);
    btn.setPadding(h, v, h, v);
    btn.setMinHeight(dp(context, 36));
    btn.setMinimumHeight(dp(context, 36));
    return btn;
  }

  public static LinearLayout.LayoutParams weightedParams(Context context, int marginEndDp) {
    LinearLayout.LayoutParams params =
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    params.setMarginEnd(dp(context, marginEndDp));
    return params;
  }

  public static View verticalSpacer(Context context, int heightDp) {
    View spacer = new View(context);
    spacer.setLayoutParams(
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, heightDp)));
    return spacer;
  }

  public static EditText makeInput(Context context, String hint, String initial) {
    EditText input = new EditText(context);
    input.setHint(hint);
    input.setText(initial == null ? "" : initial);
    input.setTextColor(color(context, R.color.text_primary));
    input.setHintTextColor(color(context, R.color.text_muted));
    input.setSingleLine(true);
    return input;
  }

  public static EditText makeNumberInput(Context context, String hint, String initial) {
    EditText input = makeInput(context, hint, initial);
    input.setInputType(InputType.TYPE_CLASS_NUMBER);
    return input;
  }

  public static EditText makeDecimalInput(Context context, String hint, String initial) {
    EditText input = makeInput(context, hint, initial);
    input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    return input;
  }

  public static TextView makeFieldLabel(Context context, String label) {
    TextView tv = makeMutedText(context, label);
    tv.setPadding(0, dp(context, 6), 0, 0);
    return tv;
  }

  public static LinearLayout makeLabeledField(Context context, String label, View field) {
    LinearLayout block = makeColumn(context);
    block.addView(makeFieldLabel(context, label));
    block.addView(field);
    return block;
  }

  public static void addLabeledField(
      LinearLayout parent, Context context, String label, View field) {
    parent.addView(makeFieldLabel(context, label));
    parent.addView(field);
  }

  public static <T> Spinner makeSpinner(Context context, List<T> items) {
    Spinner spinner = new Spinner(context);
    ArrayAdapter<T> adapter =
        new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, items);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    spinner.setAdapter(adapter);
    return spinner;
  }

  public static void pickDate(
      Context context, LocalDate current, Consumer<LocalDate> onDatePicked) {
    LocalDate seed = current == null ? LocalDate.now() : current;
    new DatePickerDialog(
            context,
            (view, year, month, dayOfMonth) ->
                onDatePicked.accept(LocalDate.of(year, month + 1, dayOfMonth)),
            seed.getYear(),
            seed.getMonthValue() - 1,
            seed.getDayOfMonth())
        .show();
  }

  public static Button makeDateButton(
      Context context, LocalDate initial, Consumer<LocalDate> onChanged) {
    LocalDate[] holder = {initial == null ? LocalDate.now() : initial};
    MaterialButton btn =
        makeSecondaryButton(
            context, context.getString(R.string.date_button_format, holder[0].toString()), null);
    btn.setOnClickListener(
        v ->
            pickDate(
                context,
                holder[0],
                picked -> {
                  holder[0] = picked;
                  btn.setText(context.getString(R.string.date_button_format, picked.toString()));
                  onChanged.accept(picked);
                }));
    return btn;
  }

  public static void showToast(Context context, String message) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
  }

  public static void showError(Context context, String title, Throwable ex) {
    new MaterialAlertDialogBuilder(context)
        .setTitle(title)
        .setMessage(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage())
        .setPositiveButton(android.R.string.ok, null)
        .show();
  }

  public static void showShareSummaryDialog(Context context, String title, String summary) {
    TextView preview = makeBodyText(context, summary);
    preview.setTypeface(Typeface.MONOSPACE);
    preview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
    int pad = dp(context, 16);
    preview.setPadding(pad, dp(context, 10), pad, dp(context, 4));
    preview.setTextIsSelectable(true);

    new MaterialAlertDialogBuilder(context)
        .setTitle(title)
        .setView(preview)
        .setPositiveButton(
            "Share Sheet",
            (d, w) -> {
              Intent intent = new Intent(Intent.ACTION_SEND);
              intent.setType("text/plain");
              intent.putExtra(Intent.EXTRA_SUBJECT, title);
              intent.putExtra(Intent.EXTRA_TEXT, summary);
              context.startActivity(Intent.createChooser(intent, title));
            })
        .setNeutralButton(
            "Copy Summary",
            (d, w) -> {
              ClipboardManager clipboard =
                  (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
              if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText(title, summary));
                showToast(context, "Copied summary to clipboard");
              }
            })
        .setNegativeButton("Close", null)
        .show();
  }

  public static String formatDurationMillis(long millis) {
    long totalSeconds = Math.max(0L, millis / 1000L);
    long hours = totalSeconds / 3600L;
    long minutes = (totalSeconds % 3600L) / 60L;
    long seconds = totalSeconds % 60L;
    if (hours > 0) {
      return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
    }
    return String.format(Locale.US, "%02d:%02d", minutes, seconds);
  }
}
