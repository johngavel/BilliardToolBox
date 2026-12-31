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
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import com.gavel.billiardtoolbox.R;
import com.gavel.billiardtoolbox.core.model.TableSize;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Shared UI styling, date picking, confirmation, clipboard/share, and Material widget helpers. */
public final class UiSupport {

  public static final int GAP_XS = 4;
  public static final int GAP_SM = 6;
  public static final int GAP_MD = 8;
  public static final int GAP_LG = 12;
  public static final int PAD_CARD = 14;
  public static final int PAD_DIALOG = 16;
  public static final int PAD_COMPACT = 10;
  public static final int SP_SMALL = 12;
  public static final int SP_MUTED = 13;
  public static final int SP_BODY = 14;
  public static final int SP_TITLE = 17;
  public static final int SP_SCORE = 22;
  public static final int SP_TPA = 24;
  public static final int SP_CLOCK = 64;
  public static final float DISABLED_ALPHA = 0.45f;

  private static final int PILL_CORNER_DP = 999;
  private static final int MIN_TOUCH_TARGET_DP = 48;
  private static final long MS_PER_SECOND = 1000L;
  private static final long SECONDS_PER_HOUR = 3600L;
  private static final long SECONDS_PER_MINUTE = 60L;
  private static final double TPA_SCALE = 1000.0;
  private static final DateTimeFormatter BACKUP_TS_FORMAT =
      DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US);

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
    int pad = dp(context, PAD_CARD);
    card.setPadding(pad, pad, pad, pad);
    LinearLayout.LayoutParams params =
        new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    params.bottomMargin = dp(context, GAP_LG);
    card.setLayoutParams(params);
    return card;
  }

  public static void applyTintedCard(Context context, View card, int fillColorResId) {
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(color(context, fillColorResId));
    bg.setCornerRadius(dp(context, GAP_LG));
    bg.setStroke(1, color(context, R.color.card_border));
    card.setBackground(bg);
  }

  public static TextView makeSectionTitle(Context context, String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, SP_TITLE);
    tv.setTypeface(Typeface.DEFAULT_BOLD);
    tv.setTextColor(color(context, R.color.text_primary));
    tv.setPadding(0, 0, 0, dp(context, GAP_SM));
    return tv;
  }

  public static TextView makeBodyText(Context context, String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, SP_BODY);
    tv.setTextColor(color(context, R.color.text_primary));
    return tv;
  }

  public static TextView makeMutedText(Context context, String text) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, SP_MUTED);
    tv.setTextColor(color(context, R.color.text_muted));
    return tv;
  }

  public static TextView makePill(Context context, String text, boolean accentStyle) {
    TextView tv = new TextView(context);
    tv.setText(text);
    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, SP_SMALL);
    tv.setTypeface(Typeface.DEFAULT_BOLD);
    if (accentStyle) {
      tv.setBackgroundResource(R.drawable.bg_accent_pill);
      tv.setTextColor(color(context, R.color.accent_pill_fg));
    } else {
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(color(context, R.color.chip_bg));
      bg.setCornerRadius(dp(context, PILL_CORNER_DP));
      tv.setBackground(bg);
      tv.setTextColor(color(context, R.color.chip_fg));
    }
    int h = dp(context, PAD_COMPACT);
    int v = dp(context, GAP_XS);
    tv.setPadding(h, v, h, v);
    return tv;
  }

  public static MaterialButton makePrimaryButton(
      Context context, String text, View.OnClickListener onClick) {
    MaterialButton btn = new MaterialButton(context);
    styleActionButton(btn, context, text, GAP_LG, GAP_SM);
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
    styleActionButton(btn, context, text, PAD_COMPACT, GAP_SM);
    btn.setTextColor(color(context, R.color.accent_pill_fg));
    btn.setStrokeColor(ColorStateList.valueOf(color(context, R.color.accent_text)));
    btn.setOnClickListener(onClick);
    return btn;
  }

  public static MaterialButton makeSmallButton(
      Context context, String text, View.OnClickListener onClick) {
    MaterialButton btn = makeSecondaryButton(context, text, onClick);
    btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, SP_SMALL);
    int h = dp(context, GAP_MD);
    int v = dp(context, GAP_XS);
    btn.setPadding(h, v, h, v);
    return btn;
  }

  private static void styleActionButton(
      MaterialButton btn, Context ctx, String text, int hDp, int vDp) {
    btn.setText(text);
    btn.setAllCaps(false);
    btn.setPadding(dp(ctx, hDp), dp(ctx, vDp), dp(ctx, hDp), dp(ctx, vDp));
    btn.setMinHeight(dp(ctx, MIN_TOUCH_TARGET_DP));
    btn.setMinimumHeight(dp(ctx, MIN_TOUCH_TARGET_DP));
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

  public static View horizontalSpacer(Context context, int widthDp) {
    View spacer = new View(context);
    spacer.setLayoutParams(new LinearLayout.LayoutParams(dp(context, widthDp), 1));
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
    tv.setPadding(0, dp(context, GAP_SM), 0, 0);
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
    DialogLifecycleHelper.showTrackedDialog(
        context,
        new DatePickerDialog(
            context,
            (v, y, m, d) -> onDatePicked.accept(LocalDate.of(y, m + 1, d)),
            seed.getYear(),
            seed.getMonthValue() - 1,
            seed.getDayOfMonth()));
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
    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage())
            .setPositiveButton(android.R.string.ok, null)
            .create());
  }

  public static void confirmDelete(
      Context context, String title, String message, Runnable onConfirm) {
    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Delete", (d, w) -> onConfirm.run())
            .setNegativeButton("Cancel", null)
            .create());
  }

  public static String tableLabel(TableSize tableSize) {
    return tableSize == null ? "Not specified" : tableSize.label();
  }

  public static String formatTpa(double tpa) {
    long scaled = Math.round(Math.max(0.0, tpa) * TPA_SCALE);
    return scaled >= (long) TPA_SCALE ? "1.000" : String.format(Locale.US, ".%03d", scaled);
  }

  public static String timestampedBackupName(Clock clock) {
    return "billiardtoolbox-backup-" + BACKUP_TS_FORMAT.format(ZonedDateTime.now(clock)) + ".json";
  }

  public static void copyToClipboard(Context context, String label, String text) {
    ClipboardManager clipboard =
        (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
    if (clipboard != null) {
      clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
      showToast(context, "Copied to clipboard");
    }
  }

  public static void showShareSummaryDialog(Context context, String title, String summary) {
    TextView preview = makeBodyText(context, summary);
    preview.setTypeface(Typeface.MONOSPACE);
    preview.setTextSize(TypedValue.COMPLEX_UNIT_SP, SP_SMALL);
    int pad = dp(context, PAD_DIALOG);
    preview.setPadding(pad, dp(context, PAD_COMPACT), pad, dp(context, GAP_XS));
    preview.setTextIsSelectable(true);
    ScrollView scroll = new ScrollView(context);
    scroll.addView(preview);

    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton(
                "Share Sheet",
                (d, w) -> {
                  Intent intent = new Intent(Intent.ACTION_SEND);
                  intent.setType("text/plain");
                  intent.putExtra(Intent.EXTRA_SUBJECT, title);
                  intent.putExtra(Intent.EXTRA_TEXT, summary);
                  context.startActivity(Intent.createChooser(intent, title));
                })
            .setNeutralButton("Copy Summary", (d, w) -> copyToClipboard(context, title, summary))
            .setNegativeButton("Close", null)
            .create());
  }

  public static String formatDurationMillis(long millis) {
    long totalSeconds = Math.max(0L, millis / MS_PER_SECOND);
    long hours = totalSeconds / SECONDS_PER_HOUR;
    long minutes = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE;
    long seconds = totalSeconds % SECONDS_PER_MINUTE;
    if (hours > 0) {
      return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
    }
    return String.format(Locale.US, "%02d:%02d", minutes, seconds);
  }
}
