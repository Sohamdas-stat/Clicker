package io.github.sohamdasstat.clicker;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Offline model, shared by Android and plain-Java tests. Every mutation is atomic. */
public final class CounterStore {
    public static final String[] COLORS = {"teal","green","ocean","blue","indigo","purple","plum","rose","brick","amber","slate","navy"};
    public static final class Change {
        public final OffsetDateTime at;
        public final long delta;
        public Change(OffsetDateTime at, long delta) { this.at = at; this.delta = delta; }
    }
    public static final class Daily {
        public final long net, edits;
        public Daily(long net, long edits) { this.net = net; this.edits = edits; }
    }
    public static final class Counter {
        public long id, value, step = 5;
        public String name, color = "blue";
        public boolean advanced;
        public final ArrayList<Change> changes = new ArrayList<>();
        public final TreeMap<LocalDate, Daily> daily = new TreeMap<>();
        Counter(long id, String name, long value) { this.id=id; this.name=name; this.value=value; }
        Counter copy() {
            Counter c=new Counter(id,name,value); c.step=step; c.color=color; c.advanced=advanced;
            c.changes.addAll(changes); c.daily.putAll(daily); return c;
        }
    }
    private final Path file;
    private final Clock clock;
    private TreeMap<Long,Counter> data = new TreeMap<>();
    private long nextId = 1;
    private LocalDate start;

    public CounterStore(Path file) throws IOException { this(file, Clock.systemDefaultZone()); }
    public CounterStore(Path file, Clock clock) throws IOException {
        this.file=file; this.clock=clock; start=LocalDate.now(clock);
        if (Files.exists(file)) {
            try (InputStream in=Files.newInputStream(file)) { load(in); }
        }
    }
    public synchronized LocalDate trackingStart() { return start; }
    public synchronized List<Counter> all() {
        ArrayList<Counter> list=new ArrayList<>(); for(Counter c:data.values()) list.add(c.copy()); return list;
    }
    public synchronized Counter get(long id) {
        Counter c=data.get(id); if(c==null) throw new IllegalArgumentException("Counter not found."); return c.copy();
    }
    public synchronized long create() throws IOException {
        long id=nextId; long following=Math.addExact(id,1);
        TreeMap<Long,Counter> updated=new TreeMap<>(data);
        Set<String> names=new HashSet<>();
        for(Counter card:data.values()) names.add(card.name.trim().toLowerCase(Locale.ROOT));
        int n=1;
        while(names.contains("counter "+n)) n++;
        updated.put(id,new Counter(id,"Counter "+n,0)); commit(updated,following); return id;
    }
    public synchronized void adjust(long id,long delta) throws IOException {
        if(delta==0) throw new IllegalArgumentException("Choose a non-zero amount.");
        Counter c=get(id); c.value=Math.addExact(c.value,delta);
        OffsetDateTime at=OffsetDateTime.now(clock); LocalDate day=at.toLocalDate();
        Daily prior=c.daily.getOrDefault(day,new Daily(0,0));
        c.daily.put(day,new Daily(Math.addExact(prior.net,delta),Math.addExact(prior.edits,1)));
        c.changes.add(new Change(at,delta)); replace(c);
    }
    public synchronized void rename(long id,String name) throws IOException {
        name=name.trim(); if(name.isEmpty()||name.length()>60) throw new IllegalArgumentException("Use a name with 1–60 characters.");
        Counter c=get(id); c.name=name; replace(c);
    }
    public synchronized void color(long id,String color) throws IOException {
        if(!Arrays.asList(COLORS).contains(color)) throw new IllegalArgumentException("Choose one of the available colors.");
        Counter c=get(id); c.color=color; replace(c);
    }
    public synchronized void options(long id,boolean advanced,long step) throws IOException {
        if(step<1) throw new IllegalArgumentException("Enter a positive whole number.");
        Counter c=get(id); c.advanced=advanced; c.step=step; replace(c);
    }
    public synchronized void delete(long id) throws IOException {
        get(id); TreeMap<Long,Counter> updated=new TreeMap<>(data); updated.remove(id); commit(updated,nextId);
    }
    private void replace(Counter c) throws IOException {
        TreeMap<Long,Counter> updated=new TreeMap<>(data); updated.put(c.id,c); commit(updated,nextId);
    }
    private void commit(TreeMap<Long,Counter> updated,long following) throws IOException {
        Path parent=file.toAbsolutePath().getParent(); Files.createDirectories(parent);
        Path temp=Files.createTempFile(parent,"clicker-",".tmp");
        try {
            try(OutputStream out=Files.newOutputStream(temp)) { write(updated,following,out); }
            try { Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException e) { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING); }
            data=updated; nextId=following;
        } finally { Files.deleteIfExists(temp); }
    }
    public synchronized void exportTo(OutputStream output) throws IOException { write(data,nextId,output); }
    private void write(TreeMap<Long,Counter> values,long following,OutputStream output) throws IOException {
        Properties p=new Properties(); p.setProperty("meta.format","clicker-android-1");
        p.setProperty("meta.nextId",Long.toString(following)); p.setProperty("meta.historyStarted",start.toString());
        for(Counter c:values.values()) {
            String id=Long.toString(c.id); p.setProperty(id,Long.toString(c.value));
            p.setProperty("name."+id,c.name); p.setProperty("color."+id,c.color);
            p.setProperty("advanced."+id,Boolean.toString(c.advanced)); p.setProperty("step."+id,Long.toString(c.step));
            for(Map.Entry<LocalDate,Daily> e:c.daily.entrySet())
                p.setProperty("daily."+id+"."+e.getKey(),e.getValue().net+","+e.getValue().edits);
            for(int i=0;i<c.changes.size();i++) {
                Change e=c.changes.get(i); p.setProperty("change."+id+"."+i,e.at+","+e.delta);
            }
        }
        Writer writer=new OutputStreamWriter(output,StandardCharsets.UTF_8); p.store(writer,"Clicker backup"); writer.flush();
    }
    private static final class Loaded {
        TreeMap<Long,Counter> counters=new TreeMap<>(); long next=1; LocalDate start;
    }
    private Loaded parse(InputStream input) throws IOException {
        Properties p=new Properties(); p.load(new InputStreamReader(input,StandardCharsets.UTF_8)); Loaded loaded=new Loaded();
        try {
            loaded.start=LocalDate.parse(p.getProperty("meta.historyStarted",LocalDate.now(clock).toString()));
            for(String key:p.stringPropertyNames()) {
                if(!key.matches("[0-9]+")) continue;
                long id=Long.parseLong(key); if(id<=0) throw new IllegalArgumentException();
                Counter c=new Counter(id,p.getProperty("name."+id,"Counter "+id),Long.parseLong(p.getProperty(key)));
                if(c.name.trim().isEmpty()||c.name.length()>60) throw new IllegalArgumentException();
                c.color=p.getProperty("color."+id,"blue"); if(!Arrays.asList(COLORS).contains(c.color)) c.color="blue";
                c.advanced=Boolean.parseBoolean(p.getProperty("advanced."+id,"false"));
                c.step=Long.parseLong(p.getProperty("step."+id,"5")); if(c.step<1) throw new IllegalArgumentException();
                TreeMap<Integer,Change> ordered=new TreeMap<>();
                for(String k:p.stringPropertyNames()) {
                    String prefix="daily."+id+".";
                    if(k.startsWith(prefix)) {
                        String[] v=p.getProperty(k).split(",",-1); if(v.length!=2) throw new IllegalArgumentException();
                        long edits=Long.parseLong(v[1]); if(edits<0) throw new IllegalArgumentException();
                        c.daily.put(LocalDate.parse(k.substring(prefix.length())),new Daily(Long.parseLong(v[0]),edits));
                    }
                    prefix="history."+id+"."; // Import the Java website's older daily totals.
                    if(k.startsWith(prefix)) {
                        String[] v=p.getProperty(k).split(",",-1); if(v.length!=3) throw new IllegalArgumentException();
                        long added=Long.parseLong(v[0]), removed=Long.parseLong(v[1]), edits=Long.parseLong(v[2]);
                        if(added<0||removed<0||edits<0) throw new IllegalArgumentException();
                        c.daily.putIfAbsent(LocalDate.parse(k.substring(prefix.length())),new Daily(Math.subtractExact(added,removed),edits));
                    }
                    prefix="change."+id+".";
                    if(k.startsWith(prefix)) {
                        String[] v=p.getProperty(k).split(",",-1); if(v.length!=2) throw new IllegalArgumentException();
                        int index=Integer.parseInt(k.substring(prefix.length())); if(index<0) throw new IllegalArgumentException();
                        ordered.put(index,new Change(OffsetDateTime.parse(v[0]),Long.parseLong(v[1])));
                    }
                }
                c.changes.addAll(ordered.values()); loaded.counters.put(id,c); loaded.next=Math.max(loaded.next,Math.addExact(id,1));
            }
            loaded.next=Math.max(loaded.next,Long.parseLong(p.getProperty("meta.nextId","1")));
            if(loaded.counters.isEmpty()&&!p.containsKey("meta.historyStarted")&&!p.containsKey("meta.format"))
                throw new IllegalArgumentException();
        } catch(RuntimeException e) { throw new IOException("This is not a valid Clicker backup.",e); }
        return loaded;
    }
    private void load(InputStream input) throws IOException {
        Loaded loaded=parse(input); data=loaded.counters; nextId=loaded.next; start=loaded.start;
    }
    /** Merge imports; never overwrite a current counter or reuse a deleted ID. */
    public synchronized int importFrom(InputStream input) throws IOException {
        Loaded incoming=parse(input); TreeMap<Long,Counter> updated=new TreeMap<>(data); long following=nextId;
        for(Counter original:incoming.counters.values()) {
            Counter c=original.copy(); c.id=following; following=Math.addExact(following,1); updated.put(c.id,c);
        }
        LocalDate previous=start; if(incoming.start.isBefore(start)) start=incoming.start;
        try { commit(updated,following); } catch(IOException|RuntimeException e) { start=previous; throw e; }
        return incoming.counters.size();
    }
}
