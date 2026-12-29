package io.github.sohamdasstat.clicker;

import android.content.Context;
import android.graphics.Bitmap;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.matcher.RootMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ClickerUiTest {
    private Context context;
    @Before public void reset() throws Exception {
        context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        java.nio.file.Files.deleteIfExists(new File(context.getFilesDir(),"clicker.properties").toPath());
    }
    private CounterStore store() throws IOException {return new CounterStore(new File(context.getFilesDir(),"clicker.properties").toPath());}
    private void screenshot(String name) throws Exception {
        Bitmap bitmap=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        if(bitmap!=null)try(OutputStream out=new FileOutputStream(new File(context.getExternalFilesDir(null),name+".png"))){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
    @Test public void addCustomAdjustHistoryCalendarAndRestart() throws Exception {
        try(ActivityScenario<MainActivity> activity=ActivityScenario.launch(MainActivity.class)) {
            onView(withText("No counters yet. Add your first counter.")).check(matches(isDisplayed()));
            onView(withContentDescription("Add counter")).perform(click());
            onView(withContentDescription("Increase Counter 1")).perform(click());assertEquals(1,store().get(1).value);
            onView(withContentDescription("Advanced mode for Counter 1")).perform(click());
            onView(withContentDescription("Amount for Counter 1")).perform(replaceText("12"),closeSoftKeyboard());
            onView(withContentDescription("Decrease Counter 1")).perform(click());assertEquals(-11,store().get(1).value);
            screenshot("advanced");
            onView(withContentDescription("History of Counter 1")).perform(click());
            onView(withText("-12")).check(matches(isDisplayed()));screenshot("history");onView(withText("Close")).perform(click());
            onView(withContentDescription("Calendar")).perform(click());onView(withText("Net change")).perform(scrollTo()).check(matches(isDisplayed()));screenshot("calendar");onView(withText("Close")).perform(click());
            activity.recreate();onView(withContentDescription("Counter 1 value -11")).check(matches(isDisplayed()));
            onView(withContentDescription("Advanced mode for Counter 1")).perform(click());
            onView(withContentDescription("Increase Counter 1")).perform(click());assertEquals(-10,store().get(1).value);
        }
    }
    @Test public void renameColorAndDelete() throws Exception {
        try(ActivityScenario<MainActivity> activity=ActivityScenario.launch(MainActivity.class)) {
            onView(withContentDescription("Add counter")).perform(click());
            onView(withContentDescription("Options for Counter 1")).perform(click());onView(withText("Rename counter")).inRoot(isPlatformPopup()).perform(click());
            onView(withContentDescription("New counter name")).perform(replaceText("Reading"));onView(withText("Save")).inRoot(isDialog()).perform(click());
            assertEquals("Reading",store().get(1).name);
            onView(withContentDescription("Options for Reading")).perform(click());onView(withText("Change color")).inRoot(isPlatformPopup()).perform(click());onView(withContentDescription("green color")).inRoot(isDialog()).perform(click());
            assertEquals("green",store().get(1).color);screenshot("home");
            onView(withContentDescription("Options for Reading")).perform(click());onView(withText("Delete counter")).inRoot(isPlatformPopup()).perform(click());onView(withText("Delete")).inRoot(isDialog()).perform(click());
            assertTrue(store().all().isEmpty());activity.recreate();onView(withText("No counters yet. Add your first counter.")).check(matches(isDisplayed()));
        }
    }
}
