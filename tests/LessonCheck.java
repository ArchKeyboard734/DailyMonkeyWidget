package com.dailybloons.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "en-rUS-w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LessonCheck {
    private static final List<Integer> EXAMPLES = Arrays.asList(0, 6, 14, 17, 47, 72, 92, 104, 119,
            129, 154, 172, 204, 247, 254, 256, 289, 303, 304, 319, 344, 347, 377, 388);

    private final List<String> problems = new ArrayList<>();
    private String current;

    private void inspect(View view, int maxWidth, int maxHeight) {
        if (view.getVisibility() != View.VISIBLE) return;
        if (view.getLeft() < -1 || view.getTop() < -1 || view.getRight() > maxWidth + 1
                || view.getBottom() > maxHeight + 1) {
            problems.add(current + " bounds " + view.getClass().getSimpleName() + " "
                    + view.getTag() + " " + view.getRight() + "/" + maxWidth);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                inspect(group.getChildAt(i), group.getWidth(), group.getHeight());
        }
        if (!(view instanceof TextView)) return;
        TextView text = (TextView) view;
        Layout lines = text.getLayout();
        if (lines == null || lines.getLineCount() == 0) {
            problems.add(current + " missing " + text.getText());
            return;
        }
        int last = lines.getLineCount() - 1;
        if (lines.getLineBottom(last) > view.getHeight() - view.getPaddingTop() - view.getPaddingBottom() + 1
                || lines.getEllipsisCount(last) > 0 || lines.getLineEnd(last) != text.length())
            problems.add(current + " clipped " + text.getText());
        for (int i = 0; i <= last; i++) {
            if (lines.getLineMax(i) > view.getWidth() - view.getPaddingLeft() - view.getPaddingRight() + 2)
                problems.add(current + " width " + text.getText());
        }
        if (view.getTag() instanceof String && ((String) view.getTag()).startsWith("after-") && last > 0)
            problems.add(current + " split value " + text.getText());
    }

    private View layout(MainActivity activity) {
        ScrollView scroll = (ScrollView) ((ViewGroup) activity.findViewById(android.R.id.content)).getChildAt(0);
        float density = activity.getResources().getDisplayMetrics().density;
        int w = Math.round(density * activity.getResources().getConfiguration().screenWidthDp);
        int h = Math.round(density * activity.getResources().getConfiguration().screenHeightDp);
        scroll.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        scroll.layout(0, 0, w, h);
        View page = scroll.getChildAt(0);
        inspect(page, w, page.getHeight());
        return page;
    }

    private void save(View page, String name) throws Exception {
        Bitmap image = Bitmap.createBitmap(page.getWidth(), page.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(LessonViews.PAGE);
        page.draw(canvas);
        try (FileOutputStream stream = new FileOutputStream("build/widget-check/screens/" + name + ".png")) {
            image.compress(Bitmap.CompressFormat.PNG, 100, stream);
        } finally {
            image.recycle();
        }
    }

    private void verifyLessons(String device, float scale) throws Exception {
        RuntimeEnvironment.setFontScale(scale);
        boolean full = "full".equals(System.getProperty("mode"));
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class)) {
            MainActivity activity = controller.setup().get();
            List<JSONObject> items = Data.all(activity);
            Method select = MainActivity.class.getDeclaredMethod("selectDay", LocalDate.class);
            select.setAccessible(true);
            Map<JSONObject, LocalDate> dates = new HashMap<>();
            for (int n = 0; dates.size() < items.size() && n < 780; n++) {
                LocalDate date = LocalDate.now().minusDays(n);
                dates.putIfAbsent(Data.forDay(activity, date), date);
            }
            assertEquals(390, dates.size());
            int checked = 0;
            for (int i = 0; i < items.size(); i++) {
                if (!full && !EXAMPLES.contains(i)) continue;
                JSONObject item = items.get(i);
                select.invoke(activity, dates.get(item));
                current = device + "-" + i;
                View page = layout(activity);
                if (EXAMPLES.contains(i)) save(page, current);
                JSONArray changes = item.getJSONArray("changes");
                for (int j = 0; j < changes.length(); j++) {
                    JSONObject change = changes.getJSONObject(j);
                    TextView value = page.findViewWithTag("after-" + j);
                    assertNotNull(current, value);
                    assertEquals(change.getString("to"), value.getText().toString());
                    assertEquals(Changes.color(change), value.getCurrentTextColor());
                }
                page.findViewWithTag("costs").performClick();
                assertEquals(View.VISIBLE, page.findViewWithTag("breakdown").getVisibility());
                layout(activity);
                if (i == 6 || i == 304 || i == 254) save(page, current + "-prices");
                checked++;
            }
            System.out.println("Checked " + checked + " expanded lessons on " + device);
            assertTrue(problems.subList(0, Math.min(20, problems.size())).toString(), problems.isEmpty());
        }
    }

    @Test public void tierAndPriceRules() throws Exception {
        android.app.Application context = RuntimeEnvironment.getApplication();
        List<JSONObject> items = Data.all(context);
        assertEquals(390, items.size());
        for (JSONObject item : items) {
            String name = item.getString("tower") + " " + item.getString("name");
            List<JSONObject> steps = Data.pathSteps(context, item);
            int tier = item.getInt("tier");
            assertEquals(name, tier, steps.size());
            assertSame(name, item, steps.get(tier - 1));
            String prior = tier == 1 ? "0-0-0" : steps.get(tier - 2).getString("path");
            assertEquals(name, prior, Data.previousPath(item));
            assertTrue(name, item.getInt("baseCost") > 0);
            assertFalse(name, item.getString("detail").trim().isEmpty());
            assertEquals(name, 2, Data.alternatives(context, item).size());
            JSONArray changes = item.getJSONArray("changes");
            assertTrue(name, changes.length() > 0);
            for (int j = 0; j < changes.length(); j++) {
                JSONObject change = changes.getJSONObject(j);
                assertFalse(name, change.getString("label").trim().isEmpty());
                assertFalse(name, change.getString("to").trim().isEmpty());
                assertNotEquals(name, change.optString("from"), change.getString("to"));
                assertTrue(name, Arrays.asList("gain", "loss", "shift").contains(change.optString("tone", "gain")));
            }
        }
        assertEquals("$2,350", Data.totalPrice(context, items.get(6)));
        assertEquals("$2,350", Data.totalPrice(context, items.get(1)));
        assertEquals("$1,900", Data.totalPrice(context, items.get(11)));
        assertEquals("$1,400", Data.totalPrice(context, items.get(256)));
        assertEquals("$5,000+", Data.price(items.get(254)));
        assertTrue(Data.totalPrice(context, items.get(254)).endsWith("+"));
        JSONObject damage = items.get(256).getJSONArray("changes").getJSONObject(0);
        JSONObject reload = items.get(260).getJSONArray("changes").getJSONObject(0);
        JSONObject slower = items.get(92).getJSONArray("changes").getJSONObject(2);
        assertEquals("+50%", Changes.relative(damage));
        assertEquals("−25%", Changes.relative(reload));
        assertEquals(Changes.GAIN, Changes.color(damage));
        assertEquals(Changes.GAIN, Changes.color(reload));
        assertEquals(Changes.LOSS, Changes.color(slower));
        assertEquals("", Changes.relative(slower));
        assertEquals("", Changes.relative(new JSONObject().put("from", "20%").put("to", "40%")));
        assertEquals("", Changes.relative(new JSONObject().put("from", "0").put("to", "4")));
    }

    @Test public void compareRestoreAndReturn() throws Exception {
        RuntimeEnvironment.setFontScale(1f);
        try (ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class)) {
            MainActivity activity = controller.setup().get();
            JSONObject daily = Data.today(activity);
            JSONObject other = Data.alternatives(activity, daily).get(0);
            View page = layout(activity);
            assertTrue(page.findViewWithTag("compare-" + other.getString("path")).performClick());
            assertTrue(activity.getTitle().toString().startsWith(other.getString("name")));
            page = layout(activity);
            assertEquals(View.GONE, page.findViewWithTag("breakdown").getVisibility());
            assertTrue(page.findViewWithTag("costs").performClick());
            activity = controller.recreate().get();
            page = layout(activity);
            assertTrue(activity.getTitle().toString().startsWith(other.getString("name")));
            assertEquals(View.VISIBLE, page.findViewWithTag("breakdown").getVisibility());
            activity.onBackPressed();
            assertFalse(activity.isFinishing());
            assertTrue(activity.getTitle().toString().startsWith(daily.getString("name")));
            page = layout(activity);
            assertEquals(View.GONE, page.findViewWithTag("breakdown").getVisibility());
            ArrayList<View> found = new ArrayList<>();
            page.findViewsWithText(found, daily.getString("tip"), View.FIND_VIEWS_WITH_TEXT);
            assertFalse(found.isEmpty());
            assertTrue(problems.toString(), problems.isEmpty());
        }
    }

    @Test public void phone() throws Exception { verifyLessons("phone", 1f); }

    @Test @Config(qualifiers = "en-rUS-w320dp-h740dp-xhdpi")
    public void narrow() throws Exception { verifyLessons("narrow", 1.3f); }

    @Test @Config(qualifiers = "en-rUS-w820dp-h480dp-land-xhdpi")
    public void landscape() throws Exception { verifyLessons("land", 1f); }
}
