/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.robolectric.shadows.ShadowLooper;

/** Shared Robolectric Native Graphics (Skia) 1080x2400 PNG mockup rendering helpers. */
final class MockupRenderer {

  static final int PHONE_WIDTH_PX = 1080;
  static final int PHONE_HEIGHT_PX = 2400;
  private static final int DIALOG_SCRIM_COLOR = 0x66000000;
  private static final int DIALOG_HORIZONTAL_MARGIN_PX = 48;
  private static final int DIALOG_VERTICAL_MARGIN_PX = 72;
  private static final int PNG_QUALITY = 100;

  private MockupRenderer() {}

  static void captureTab(
      BottomNavigationView nav, int menuId, View contentRoot, int backgroundColor, String fileName)
      throws IOException {
    nav.setSelectedItemId(menuId);
    ShadowLooper.idleMainLooper();
    assertValidPng(renderViewToPng(contentRoot, backgroundColor, fileName));
  }

  static void captureScrolledTab(
      View contentRoot, int backgroundColor, float scrollFraction, String fileName)
      throws IOException {
    layoutAtPhoneSize(contentRoot);
    ScrollView scrollView = findFirstScrollView(contentRoot.findViewById(R.id.tab_container));
    assertNotNull("Expected ScrollView inside tab_container", scrollView);
    View child = scrollView.getChildAt(0);
    int maxScroll = child == null ? 0 : Math.max(0, child.getHeight() - scrollView.getHeight());
    scrollView.scrollTo(0, Math.round(maxScroll * scrollFraction));
    ShadowLooper.idleMainLooper();
    drawFullFrame(contentRoot, backgroundColor, fileName);
  }

  static Path renderViewToPng(View view, int backgroundColor, String fileName) throws IOException {
    layoutAtPhoneSize(view);
    return drawFullFrame(view, backgroundColor, fileName);
  }

  static Path renderDialogOverlayToPng(
      View backdrop, View dialogDecor, int backgroundColor, String fileName) throws IOException {
    layoutAtPhoneSize(backdrop);
    int maxDialogWidth = PHONE_WIDTH_PX - (2 * DIALOG_HORIZONTAL_MARGIN_PX);
    int maxDialogHeight = PHONE_HEIGHT_PX - (2 * DIALOG_VERTICAL_MARGIN_PX);
    dialogDecor.measure(
        View.MeasureSpec.makeMeasureSpec(maxDialogWidth, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(maxDialogHeight, View.MeasureSpec.AT_MOST));
    int dialogWidth = dialogDecor.getMeasuredWidth();
    int dialogHeight = Math.min(maxDialogHeight, dialogDecor.getMeasuredHeight());
    dialogDecor.layout(0, 0, dialogWidth, dialogHeight);
    ShadowLooper.idleMainLooper();

    Bitmap bitmap = Bitmap.createBitmap(PHONE_WIDTH_PX, PHONE_HEIGHT_PX, Bitmap.Config.ARGB_8888);
    try {
      Canvas canvas = new Canvas(bitmap);
      canvas.drawColor(backgroundColor);
      backdrop.draw(canvas);
      canvas.drawColor(DIALOG_SCRIM_COLOR);
      float dx = (PHONE_WIDTH_PX - dialogWidth) / 2.0f;
      float dy = (PHONE_HEIGHT_PX - dialogHeight) / 2.0f;
      canvas.save();
      canvas.translate(dx, dy);
      dialogDecor.draw(canvas);
      canvas.restore();
      return writeBitmapPng(bitmap, fileName);
    } finally {
      bitmap.recycle();
    }
  }

  static void assertValidPng(Path pngPath) throws IOException {
    assertTrue("Expected PNG file to exist: " + pngPath, Files.isRegularFile(pngPath));
    byte[] bytes = Files.readAllBytes(pngPath);
    assertTrue("Expected non-empty PNG file: " + pngPath, bytes.length > 100);
    assertEquals((byte) 0x89, bytes[0]);
    assertEquals((byte) 'P', bytes[1]);
    assertEquals((byte) 'N', bytes[2]);
    assertEquals((byte) 'G', bytes[3]);
  }

  private static Path drawFullFrame(View view, int backgroundColor, String fileName)
      throws IOException {
    Bitmap bitmap = Bitmap.createBitmap(PHONE_WIDTH_PX, PHONE_HEIGHT_PX, Bitmap.Config.ARGB_8888);
    try {
      Canvas canvas = new Canvas(bitmap);
      canvas.drawColor(backgroundColor);
      view.draw(canvas);
      Path outFile = writeBitmapPng(bitmap, fileName);
      assertValidPng(outFile);
      return outFile;
    } finally {
      bitmap.recycle();
    }
  }

  private static void layoutAtPhoneSize(View view) {
    ShadowLooper.idleMainLooper();
    int widthSpec = View.MeasureSpec.makeMeasureSpec(PHONE_WIDTH_PX, View.MeasureSpec.EXACTLY);
    int heightSpec = View.MeasureSpec.makeMeasureSpec(PHONE_HEIGHT_PX, View.MeasureSpec.EXACTLY);
    view.measure(widthSpec, heightSpec);
    view.layout(0, 0, PHONE_WIDTH_PX, PHONE_HEIGHT_PX);
    ShadowLooper.idleMainLooper();
  }

  private static Path writeBitmapPng(Bitmap bitmap, String fileName) throws IOException {
    Path mockupDir = resolveMockupDir();
    Files.createDirectories(mockupDir);
    Path outFile = mockupDir.resolve(fileName);
    assertEquals(PHONE_WIDTH_PX, bitmap.getWidth());
    assertEquals(PHONE_HEIGHT_PX, bitmap.getHeight());
    try (OutputStream out = Files.newOutputStream(outFile)) {
      assertTrue(
          "Failed to compress PNG: " + fileName,
          bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, out));
    }
    return outFile;
  }

  private static Path resolveMockupDir() {
    Path cwd = Paths.get("").toAbsolutePath().normalize();
    Path nestedAndroidApp = cwd.resolve("android-app");
    if (Files.isDirectory(nestedAndroidApp)) {
      return nestedAndroidApp.resolve("build").resolve("mockups");
    }
    return cwd.resolve("build").resolve("mockups");
  }

  private static ScrollView findFirstScrollView(View view) {
    if (view instanceof ScrollView sv) {
      return sv;
    }
    if (view instanceof ViewGroup group) {
      for (int i = 0; i < group.getChildCount(); i++) {
        ScrollView found = findFirstScrollView(group.getChildAt(i));
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }
}
