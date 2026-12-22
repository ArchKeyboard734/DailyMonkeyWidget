package com.dailybloons.widget;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.os.Parcel;
import android.text.Layout;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RemoteViews;
import android.widget.TextView;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "en-rUS-w400dp-h800dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetCheck {
    private static final int[][] STANDARD = {
        {288,136}, {140,145}, {206,134}, {216,216}, {288,215}, {300,292},
        {110,110}, {180,170}, {250,110}, {270,250}, {200,160}
    };
    private static final int[][] ENLARGED = {
        {289,137}, {136,126}, {194,126}, {210,204}, {287,231}, {303,281},
        {110,110}, {173,159}, {263,111}, {277,264}, {186,147}, {247,168}
    };
    private static final List<Integer> SAMPLES = Arrays.asList(
        384, 6, 388, 303, 247, 294, 4, 101, 128, 244, 286, 187, 172, 8, 147, 129, 53, 256, 92
    );

    private static void layout(View view, int[] size) {
        float density = view.getResources().getDisplayMetrics().density;
        int w = Math.round(size[0] * density);
        int h = Math.round(size[1] * density);
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, w, h);
    }

    private static void inspect(View view, int width, int height, String card) {
        if (view.getVisibility() != View.VISIBLE) return;
        String id = view.getId() == View.NO_ID ? view.getClass().getSimpleName()
                : view.getResources().getResourceEntryName(view.getId());
        String where = card + " " + id;
        assertTrue("Overflow in " + where, view.getRight() <= width + 1
                && view.getBottom() <= height + 1 && view.getLeft() >= -1 && view.getTop() >= -1);
        int availableWidth = view.getWidth() - view.getPaddingLeft() - view.getPaddingRight();
        int availableHeight = view.getHeight() - view.getPaddingTop() - view.getPaddingBottom();
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                inspect(group.getChildAt(i), group.getWidth(), group.getHeight(), card);
            }
        } else if (view instanceof TextView) {
            TextView text = (TextView) view;
            if (text.getText().length() == 0) return;
            Layout lines = text.getLayout();
            assertNotNull(where, lines);
            int last = lines.getLineCount() - 1;
            assertTrue(where, last >= 0 && last < text.getMaxLines());
            assertEquals("Ellipsis in " + where, 0, lines.getEllipsisCount(last));
            assertEquals("Missing text in " + where, text.getText().length(), lines.getLineEnd(last));
            assertTrue("Clipped text in " + where, lines.getLineBottom(last) <= availableHeight + 1);
            assertTrue("Too wide in " + where, lines.getLineWidth(last) <= availableWidth + 2);
        } else if (view instanceof ImageView) {
            ImageView image = (ImageView) view;
            assertNotNull("Missing art in " + where, image.getDrawable());
            // The main tower portrait scales freely. Display labels should fit at native size.
            if (view.getId() == R.id.art) return;
            assertTrue(where, image.getDrawable().getIntrinsicHeight() <= availableHeight + 1);
            assertTrue(where, image.getDrawable().getIntrinsicWidth() <= availableWidth + 1);
        }
    }

    private static void savePreview(View view, String name) throws Exception {
        Bitmap image = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(image));
        try (FileOutputStream stream = new FileOutputStream("build/widget-check/screens/" + name + ".png")) {
            image.compress(Bitmap.CompressFormat.PNG, 100, stream);
        } finally {
            image.recycle();
        }
    }

    private void checkSizes(float fontScale, int[][] sizes) throws Exception {
        RuntimeEnvironment.setFontScale(fontScale);
        Application app = RuntimeEnvironment.getApplication();
        boolean full = "full".equals(System.getProperty("mode"));
        List<JSONObject> catalog = Data.all(app);
        assertEquals(390, catalog.size());
        int count = 0;
        for (int i = 0; i < catalog.size(); i++) {
            if (!full && !SAMPLES.contains(i)) continue;
            JSONObject upgrade = catalog.get(i);
            List<JSONObject> others = Data.alternatives(app, upgrade);
            assertEquals(2, others.size());
            assertFalse(upgrade.getString("brief").isEmpty());
            assertFalse(upgrade.getString("tip").isEmpty());
            for (int[] size : sizes) {
                String key = fontScale + "-" + i + "-" + size[0] + "x" + size[1];
                RemoteViews card = new WidgetCard(app, size[0], size[1]).bind(upgrade, others);
                View view = card.apply(app, new FrameLayout(app));
                layout(view, size);
                inspect(view, view.getWidth(), view.getHeight(), key);
                if (SAMPLES.contains(i)) savePreview(view, key);
                count++;
            }
        }
        System.out.println("Checked " + count + " cards at font scale " + fontScale);
    }

    @Test public void standardText() throws Exception { checkSizes(1f, STANDARD); }
    @Test public void largerText() throws Exception { checkSizes(1.2f, ENLARGED); }

    @Test public void widgetKeepsStatColorAfterParcel() throws Exception {
        RuntimeEnvironment.setFontScale(1f);
        Application app = RuntimeEnvironment.getApplication();
        JSONObject item = Data.all(app).get(256);
        RemoteViews card = new WidgetCard(app, 288, 136).bind(item, Data.alternatives(app, item));
        Parcel parcel = Parcel.obtain();
        try {
            card.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            View received = RemoteViews.CREATOR.createFromParcel(parcel).apply(app, new FrameLayout(app));
            TextView effect = received.findViewById(R.id.inline_effect);
            assertEquals(View.VISIBLE, effect.getVisibility());
            assertEquals("Damage  2\u00a0→\u00a03", effect.getText().toString());
            assertTrue(effect.getText() instanceof Spanned);
            Spanned span = (Spanned) effect.getText();
            int last = span.length() - 1;
            ForegroundColorSpan[] colors = span.getSpans(last, last + 1, ForegroundColorSpan.class);
            assertEquals(1, colors.length);
            assertEquals(Changes.GAIN, colors[0].getForegroundColor());
            assertTrue(effect.getContentDescription().toString().contains("from 2 to 3, improvement"));
        } finally {
            parcel.recycle();
        }
    }

    @Test public void resizeAndOpen() throws Exception {
        RuntimeEnvironment.setFontScale(1f);
        Application app = RuntimeEnvironment.getApplication();
        JSONObject daily = Data.today(app);
        List<JSONObject> others = Data.alternatives(app, daily);
        Method make = DailyWidget.class.getDeclaredMethod("createViews", Context.class, int.class,
                JSONObject.class, List.class, int.class, int.class);
        make.setAccessible(true);

        // Reuse a single host view, just as a launcher can do after a resize.
        View existing = null;
        int[][] steps = {{140,145,0}, {288,136,1}, {300,292,2}, {206,134,1},
                {110,110,0}, {288,215,2}, {216,216,2}, {288,136,1}};
        for (int[] step : steps) {
            RemoteViews card = (RemoteViews) make.invoke(null, app, 1, daily, others, step[0], step[1]);
            Parcel parcel = Parcel.obtain();
            try {
                card.writeToParcel(parcel, 0);
                parcel.setDataPosition(0);
                RemoteViews received = RemoteViews.CREATOR.createFromParcel(parcel);
                if (existing == null) existing = received.apply(app, new FrameLayout(app));
                else received.reapply(app, existing);
            } finally {
                parcel.recycle();
            }
            layout(existing, step);
            assertEquals(daily.getString("path"), existing.findViewById(R.id.path).getContentDescription());
            assertEquals(daily.getString("name"), existing.findViewById(R.id.name).getContentDescription());
            assertEquals(step[2], ((ViewGroup) existing.findViewById(R.id.rows)).getChildCount());
        }
        assertTrue(existing.performClick());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        Intent opened = Shadows.shadowOf(app).getNextStartedActivity();
        assertNotNull(opened);
        assertEquals(MainActivity.class.getName(), opened.getComponent().getClassName());
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class, opened)) {
            View content = controller.setup().get().getWindow().getDecorView();
            ArrayList<View> found = new ArrayList<>();
            content.findViewsWithText(found, daily.getString("tip"), View.FIND_VIEWS_WITH_TEXT);
            assertFalse("Daily tip missing from the lesson", found.isEmpty());
        }
    }
}
