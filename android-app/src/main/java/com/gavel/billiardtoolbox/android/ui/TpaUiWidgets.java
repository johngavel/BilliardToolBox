/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.android.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.gavel.billiardtoolbox.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Shared TPA UI widgets: tactile -/+ ball steppers and collapsible shot-modifier chips + help. */
final class TpaUiWidgets {

  private static final float DISABLED_ALPHA = 0.45f;
  private static final int STEPPER_VALUE_SP = 16;
  private static final int STEPPER_BTN_DP = 48;
  private static final int HELP_BTN_DP = 48;

  private TpaUiWidgets() {}

  static MaterialButton makeSelectableSmallButton(
      Context context, String label, boolean selected, Runnable onClick) {
    MaterialButton btn = UiSupport.makeSmallButton(context, label, v -> onClick.run());
    applySelectableStyle(context, btn, selected);
    return btn;
  }

  static MaterialButton makeDangerSecondaryButton(
      Context context, String label, View.OnClickListener onClick) {
    MaterialButton btn = UiSupport.makeSecondaryButton(context, label, onClick);
    int danger = UiSupport.color(context, R.color.danger_fg);
    btn.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
    btn.setTextColor(danger);
    btn.setStrokeColor(ColorStateList.valueOf(danger));
    btn.setStrokeWidth(Math.max(1, UiSupport.dp(context, 1)));
    return btn;
  }

  static MaterialButton makeCompactStepButton(
      Context context, String symbol, View.OnClickListener click, String description) {
    MaterialButton btn = UiSupport.makeSmallButton(context, symbol, click);
    btn.setPadding(0, 0, 0, 0);
    btn.setInsetLeft(0);
    btn.setInsetRight(0);
    btn.setMinWidth(0);
    btn.setMinimumWidth(0);
    btn.setContentDescription(description);
    return btn;
  }

  static String formatErrorSummary(
      String name, com.gavel.billiardtoolbox.core.model.TpaErrorCounts e) {
    return name
        + " Err ("
        + e.totalErrors()
        + "): M:"
        + e.missErrors()
        + " B:"
        + e.breakErrors()
        + " K:"
        + e.kickErrors()
        + " S:"
        + e.safetyErrors()
        + " P:"
        + e.positionErrors();
  }

  static void addSubSectionHeader(
      Context context, LinearLayout parent, String title, boolean withDivider) {
    if (withDivider) {
      parent.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_MD));
      View divider = new View(context);
      divider.setBackgroundColor(UiSupport.color(context, R.color.card_border));
      parent.addView(
          divider,
          new LinearLayout.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, UiSupport.dp(context, 1))));
      parent.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_SM));
    }
    TextView label = UiSupport.makeMutedText(context, title);
    label.setTypeface(Typeface.DEFAULT_BOLD);
    parent.addView(label);
    parent.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
  }

  static void bindSpinnerSelection(
      android.widget.Spinner spinner, int initialPos, IntConsumer onSelected) {
    spinner.setSelection(Math.max(0, Math.min(spinner.getCount() - 1, initialPos)));
    spinner.setOnItemSelectedListener(
        new android.widget.AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(
              android.widget.AdapterView<?> parent, View view, int pos, long id) {
            onSelected.accept(pos);
          }

          @Override
          public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
  }

  static void applySelectableStyle(Context context, MaterialButton btn, boolean selected) {
    btn.setSelected(selected);
    if (selected) {
      btn.setBackgroundTintList(ColorStateList.valueOf(UiSupport.color(context, R.color.accent)));
      btn.setTextColor(UiSupport.color(context, android.R.color.white));
      btn.setStrokeWidth(0);
    } else {
      btn.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
      btn.setTextColor(UiSupport.color(context, R.color.accent_pill_fg));
      btn.setStrokeColor(ColorStateList.valueOf(UiSupport.color(context, R.color.accent)));
      btn.setStrokeWidth(Math.max(1, UiSupport.dp(context, 1)));
    }
  }

  /** Preserves in-progress combined TPA turn inputs across non-turn-ending Scorekeeper renders. */
  static final class TurnDraft {
    int breakBalls;
    int runBalls;
    int foulPos;
    int eightWinPos;
    int eightLossPos;
    boolean modifiersExpanded;
    final Set<String> selectedModifiers = new HashSet<>();

    void reset() {
      breakBalls = 0;
      runBalls = 0;
      foulPos = 0;
      eightWinPos = 0;
      eightLossPos = 0;
      modifiersExpanded = false;
      selectedModifiers.clear();
    }
  }

  /** Tactile - / [count] / + stepper control supporting optional disabled/greyed-out state. */
  static final class BallStepper {
    private final LinearLayout view;
    private final MaterialButton minusBtn;
    private final MaterialButton plusBtn;
    private final TextView valueText;
    private final int maxValue;
    private final boolean enabled;
    private final IntConsumer onChange;
    private int value;

    BallStepper(Context context, String label, int initial, int maxValue, boolean enabled) {
      this(context, label, initial, maxValue, enabled, null);
    }

    BallStepper(
        Context context,
        String label,
        int initial,
        int maxValue,
        boolean enabled,
        IntConsumer onChange) {
      this.maxValue = Math.max(0, maxValue);
      this.enabled = enabled;
      this.onChange = onChange;
      this.value = Math.max(0, Math.min(this.maxValue, initial));
      this.minusBtn = makeStepButton(context, "-", v -> adjust(-1), "Decrease " + label);
      this.plusBtn = makeStepButton(context, "+", v -> adjust(1), "Increase " + label);
      this.valueText = makeValueView(context);

      LinearLayout row = UiSupport.makeRow(context);
      int btnPx = UiSupport.dp(context, STEPPER_BTN_DP);
      row.addView(
          minusBtn, new LinearLayout.LayoutParams(btnPx, ViewGroup.LayoutParams.WRAP_CONTENT));
      row.addView(valueText, UiSupport.weightedParams(context, 0));
      row.addView(
          plusBtn, new LinearLayout.LayoutParams(btnPx, ViewGroup.LayoutParams.WRAP_CONTENT));

      this.view = UiSupport.makeLabeledField(context, label, row);
      if (!enabled) {
        this.view.setAlpha(DISABLED_ALPHA);
      }
      refresh();
    }

    View view() {
      return view;
    }

    int value() {
      return value;
    }

    private void adjust(int delta) {
      if (!enabled) {
        return;
      }
      int next = Math.max(0, Math.min(maxValue, value + delta));
      if (next != value) {
        value = next;
        refresh();
        if (onChange != null) {
          onChange.accept(value);
        }
      }
    }

    private void refresh() {
      valueText.setText(String.valueOf(value));
      minusBtn.setEnabled(enabled && value > 0);
      plusBtn.setEnabled(enabled && value < maxValue);
    }

    private static MaterialButton makeStepButton(
        Context context, String symbol, View.OnClickListener click, String description) {
      return TpaUiWidgets.makeCompactStepButton(context, symbol, click, description);
    }

    private static TextView makeValueView(Context context) {
      TextView tv = UiSupport.makeBodyText(context, "0");
      tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, STEPPER_VALUE_SP);
      tv.setTypeface(Typeface.DEFAULT_BOLD);
      tv.setGravity(Gravity.CENTER);
      return tv;
    }
  }

  /** Descriptor for one toggleable TPA shot modifier chip. */
  static final class ModifierOption {
    final String key;
    final String label;
    boolean selected;

    ModifierOption(String key, String label, boolean initialSelected) {
      this.key = key;
      this.label = label;
      this.selected = initialSelected;
    }
  }

  /** Collapsible 2-column chip selector for TPA shot modifiers with inline '?' help dialog. */
  static final class ModifierPanel {
    private final Context context;
    private final LinearLayout container;
    private final MaterialButton toggleHeader;
    private final LinearLayout chipsBody;
    private final List<ModifierOption> options;
    private final Consumer<Boolean> onExpandChanged;
    private final BiConsumer<String, Boolean> onSelectionChanged;
    private boolean expanded;

    ModifierPanel(Context context, List<ModifierOption> options) {
      this(context, options, false, null, null);
    }

    ModifierPanel(
        Context context,
        List<ModifierOption> options,
        boolean initialExpanded,
        Consumer<Boolean> onExpandChanged,
        BiConsumer<String, Boolean> onSelectionChanged) {
      this.context = context;
      this.options = List.copyOf(options);
      this.onExpandChanged = onExpandChanged;
      this.onSelectionChanged = onSelectionChanged;
      this.expanded = initialExpanded;
      this.container = UiSupport.makeColumn(context);
      this.toggleHeader = UiSupport.makeSmallButton(context, "", v -> toggleExpanded());
      this.chipsBody = buildChipsGrid();
      this.chipsBody.setVisibility(expanded ? View.VISIBLE : View.GONE);

      LinearLayout headerRow = UiSupport.makeRow(context);
      headerRow.addView(toggleHeader, UiSupport.weightedParams(context, UiSupport.GAP_XS));
      MaterialButton helpBtn =
          UiSupport.makeSmallButton(context, "?", v -> showModifiersHelp(context));
      helpBtn.setContentDescription(context.getString(R.string.tpa_modifiers_help_cd));
      helpBtn.setPadding(0, 0, 0, 0);
      helpBtn.setInsetLeft(0);
      helpBtn.setInsetRight(0);
      int helpPx = UiSupport.dp(context, HELP_BTN_DP);
      headerRow.addView(
          helpBtn, new LinearLayout.LayoutParams(helpPx, ViewGroup.LayoutParams.WRAP_CONTENT));

      container.addView(headerRow);
      container.addView(chipsBody);
      refreshHeaderText();
    }

    View view() {
      return container;
    }

    boolean isSelected(String key) {
      for (ModifierOption option : options) {
        if (option.key.equals(key)) {
          return option.selected;
        }
      }
      return false;
    }

    private void toggleExpanded() {
      expanded = !expanded;
      chipsBody.setVisibility(expanded ? View.VISIBLE : View.GONE);
      refreshHeaderText();
      if (onExpandChanged != null) {
        onExpandChanged.accept(expanded);
      }
    }

    private LinearLayout buildChipsGrid() {
      LinearLayout grid = UiSupport.makeColumn(context);
      grid.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
      for (int i = 0; i < options.size(); i += 2) {
        LinearLayout row = UiSupport.makeRow(context);
        ModifierOption left = options.get(i);
        row.addView(
            makeChipButton(left),
            UiSupport.weightedParams(context, i + 1 < options.size() ? UiSupport.GAP_XS : 0));
        if (i + 1 < options.size()) {
          row.addView(makeChipButton(options.get(i + 1)), UiSupport.weightedParams(context, 0));
        }
        grid.addView(row);
        if (i + 2 < options.size()) {
          grid.addView(UiSupport.verticalSpacer(context, UiSupport.GAP_XS));
        }
      }
      return grid;
    }

    private MaterialButton makeChipButton(ModifierOption opt) {
      MaterialButton chip = UiSupport.makeSmallButton(context, opt.label, null);
      TpaUiWidgets.applySelectableStyle(context, chip, opt.selected);
      chip.setOnClickListener(
          v -> {
            opt.selected = !opt.selected;
            TpaUiWidgets.applySelectableStyle(context, chip, opt.selected);
            refreshHeaderText();
            if (onSelectionChanged != null) {
              onSelectionChanged.accept(opt.key, opt.selected);
            }
          });
      return chip;
    }

    private void refreshHeaderText() {
      List<String> active = new ArrayList<>();
      for (ModifierOption opt : options) {
        if (opt.selected) {
          active.add(opt.label);
        }
      }
      String arrow = expanded ? "\u25B4" : "\u25BE";
      if (active.isEmpty()) {
        toggleHeader.setText(context.getString(R.string.tpa_modifiers_none, arrow));
      } else if (active.size() == 1) {
        toggleHeader.setText(context.getString(R.string.tpa_modifiers_one, active.get(0), arrow));
      } else {
        toggleHeader.setText(
            context
                .getResources()
                .getQuantityString(
                    R.plurals.tpa_modifiers_many, active.size(), active.size(), arrow));
      }
    }
  }

  static MaterialButton makeDangerSmallButton(
      Context context, String label, View.OnClickListener listener) {
    MaterialButton btn = UiSupport.makeSmallButton(context, label, listener);
    int danger = UiSupport.color(context, R.color.danger_fg);
    btn.setTextColor(danger);
    btn.setStrokeColor(ColorStateList.valueOf(danger));
    return btn;
  }

  static void showModifiersHelp(Context context) {
    DialogLifecycleHelper.showTracked(
        context,
        new MaterialAlertDialogBuilder(context)
            .setTitle(R.string.tpa_modifiers_help_title)
            .setMessage(R.string.tpa_modifiers_help_body)
            .setPositiveButton("Got It", null)
            .create());
  }
}
