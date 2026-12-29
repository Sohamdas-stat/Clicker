package io.github.sohamdasstat.clicker;

import org.junit.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import static org.junit.Assert.*;

public class CounterStoreTest {
    private Path file;
    private static final Clock CLOCK=Clock.fixed(Instant.parse("2026-12-26T18:00:00Z"),ZoneId.of("America/Detroit"));
    @Before public void setup() throws Exception {file=Files.createTempDirectory("clicker-test-").resolve("data.properties");}
    private CounterStore open() throws IOException{return new CounterStore(file,CLOCK);}
    @Test public void recordsEachChangeAndDailyNetAcrossRestart() throws Exception {
        CounterStore store=open();long id=store.create();store.adjust(id,12);store.adjust(id,-5);store.adjust(id,1);
        CounterStore.Counter c=open().get(id);assertEquals(8,c.value);assertEquals(3,c.changes.size());
        assertEquals(12,c.changes.get(0).delta);assertEquals(-5,c.changes.get(1).delta);
        assertEquals(8,c.daily.get(LocalDate.of(2026,12,26)).net);assertEquals(3,c.daily.get(LocalDate.of(2026,12,26)).edits);
    }
    @Test public void editsAreGroupedInLocalDayAcrossMidnight() throws Exception {
        CounterStore before=new CounterStore(file,Clock.fixed(Instant.parse("2026-12-27T04:59:00Z"),ZoneId.of("America/Detroit")));
        long id=before.create();before.adjust(id,2);
        CounterStore after=new CounterStore(file,Clock.fixed(Instant.parse("2026-12-27T05:01:00Z"),ZoneId.of("America/Detroit")));after.adjust(id,-3);
        assertEquals(2,after.get(id).daily.size());assertEquals(-1,after.get(id).value);
    }
    @Test public void renameColorAndOptionsDoNotCreateHistory() throws Exception {
        CounterStore s=open();long id=s.create();s.rename(id,"Research & reading");s.color(id,"green");s.options(id,true,25);
        CounterStore.Counter c=open().get(id);assertEquals("Research & reading",c.name);assertEquals("green",c.color);
        assertEquals(25,c.step);assertTrue(c.advanced);assertTrue(c.changes.isEmpty());
    }
    @Test public void overflowAndInvalidEditsLeaveSavedStateUntouched() throws Exception {
        CounterStore s=open();long id=s.create();s.adjust(id,Long.MAX_VALUE);byte[] before=Files.readAllBytes(file);
        assertThrows(ArithmeticException.class,()->s.adjust(id,1));assertArrayEquals(before,Files.readAllBytes(file));
        assertThrows(IllegalArgumentException.class,()->s.rename(id,"   "));assertThrows(IllegalArgumentException.class,()->s.options(id,true,0));
        assertArrayEquals(before,Files.readAllBytes(file));
    }
    @Test public void deletedCountersStayDeletedAndIdsNeverReused() throws Exception {
        CounterStore s=open();long id=s.create();s.adjust(id,2);s.delete(id);s=open();assertTrue(s.all().isEmpty());
        long next=s.create();assertTrue(next>id);assertTrue(s.get(next).changes.isEmpty());
    }
    @Test public void snapshotsCannotMutateTheStoredCounter() throws Exception {
        CounterStore s=open();long id=s.create();CounterStore.Counter copy=s.get(id);copy.value=999;copy.name="Wrong";
        assertEquals(0,s.get(id).value);assertEquals("Counter 1",s.get(id).name);
    }
    @Test public void importsWebsiteHistoryAndMergesWithoutOverwriting() throws Exception {
        CounterStore s=open();long existing=s.create();s.adjust(existing,7);
        String legacy="2=10\nname.2=Books\ncolor.2=rose\nmeta.historyStarted=2026-12-20\nhistory.2.2026-12-25=12,2,2\nchange.2.0=2026-12-25T10\\:00\\:00-05\\:00,12\nchange.2.1=2026-12-25T11\\:00\\:00-05\\:00,-2\n";
        assertEquals(1,s.importFrom(new ByteArrayInputStream(legacy.getBytes(StandardCharsets.UTF_8))));
        assertEquals(7,s.get(existing).value);CounterStore.Counter imported=s.all().get(1);
        assertEquals("Books",imported.name);assertEquals(10,imported.value);assertEquals(2,imported.changes.size());
        ByteArrayOutputStream backup=new ByteArrayOutputStream();s.exportTo(backup);
        CounterStore restored=new CounterStore(file.resolveSibling("restored.properties"),CLOCK);restored.importFrom(new ByteArrayInputStream(backup.toByteArray()));
        assertEquals(2,restored.all().size());assertEquals(10,restored.all().get(1).daily.get(LocalDate.of(2026,12,25)).net);
    }
    @Test public void malformedImportIsTransactional() throws Exception {
        CounterStore s=open();s.create();byte[] original=Files.readAllBytes(file);
        assertThrows(IOException.class,()->s.importFrom(new ByteArrayInputStream("1=garbage".getBytes(StandardCharsets.UTF_8))));
        assertArrayEquals(original,Files.readAllBytes(file));
    }
    @Test public void reusesNamesButPreservesIdentityAndPalette() throws Exception {
        CounterStore s=open();
        long first=s.create(), second=s.create();
        s.rename(first,"Reading");
        long third=s.create();
        assertEquals("Counter 1",s.get(third).name);
        s.delete(second);
        long fourth=s.create();
        assertEquals("Counter 2",s.get(fourth).name);
        assertTrue(fourth>third);
        for(String color:CounterStore.COLORS){
            s.color(first,color);
            assertEquals(color,open().get(first).color);
        }
    }
}
