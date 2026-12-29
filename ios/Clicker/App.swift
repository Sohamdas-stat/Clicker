import SwiftUI
import UniformTypeIdentifiers

@main struct ClickerApp: App {
  var body: some Scene { WindowGroup { Home() } }
}
struct Backup: FileDocument {
  static var readableContentTypes: [UTType] { [.data] }
  var data: Data
  init(_ data: Data) { self.data = data }
  init(configuration: ReadConfiguration) throws {
    data = configuration.file.regularFileContents ?? Data()
  }
  func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
    FileWrapper(regularFileWithContents: data)
  }
}
let palette = [
  "teal", "green", "ocean", "blue", "indigo", "purple", "plum", "rose", "brick", "amber", "slate",
  "navy",
]
func shade(_ key: String) -> Color {
  let rgb = [
    0x007971, 0x227346, 0x076489, 0x3459c9, 0x4338a4, 0x783fa9, 0x973972, 0xbc3255, 0xad4034,
    0x995508, 0x485e76, 0x1e3558,
  ][palette.firstIndex(of: key) ?? 3]
  return Color(
    red: Double(rgb >> 16) / 255, green: Double(rgb >> 8 & 255) / 255, blue: Double(rgb & 255) / 255
  )
}
func signed(_ n: Int) -> String { n > 0 ? "+\(n)" : String(n) }

struct Home: View {
  @State private var ledger = Ledger()
  @State private var ready = false
  @State private var failure: String?
  @State private var calendar = false
  @State private var importing = false
  @State private var exporting = false
  @State private var pending: Data?
  let file = URL.applicationSupportDirectory.appending(path: "clicker.json")
  func update(_ change: (inout Ledger) throws -> Void) {
    guard ready else { return }
    do {
      var copy = ledger
      try change(&copy)
      try JSONEncoder().encode(copy).write(to: file, options: .atomic)
      ledger = copy
    } catch { failure = error.localizedDescription }
  }
  var body: some View {
    VStack {
      HStack(spacing: 12) {
        Image("Pointer").resizable().frame(width: 36, height: 36).accessibilityHidden(true)
        HStack(alignment: .firstTextBaseline, spacing: 0) {
          (Text("Click") + Text("er").foregroundColor(.indigo)).font(
            .system(size: 33, weight: .bold)
          ).lineLimit(1).minimumScaleFactor(0.6)
          Rectangle().fill(Color.indigo).frame(width: 6, height: 6).padding(.leading, 1)
        }.accessibilityElement(children: .ignore).accessibilityLabel("Clicker")
        Spacer(minLength: 0)
        Button("Calendar", systemImage: "calendar") { calendar = true }
        Button("Add counter", systemImage: "plus") { update { $0.add() } }
          .frame(width: 44, height: 44).foregroundStyle(.white).background(
            shade("slate"), in: RoundedRectangle(cornerRadius: 13))
        Menu {
          Button("Import counters", systemImage: "square.and.arrow.down") { importing = true }
          Button("Export backup", systemImage: "square.and.arrow.up") { exporting = true }
        } label: {
          Image(systemName: "ellipsis.circle")
        }.accessibilityLabel("App options")
      }.labelStyle(.iconOnly).font(.title2).tint(.primary).padding(.vertical, 10)
      ScrollView {
        if ledger.cards.isEmpty {
          Text(ready ? "No counters yet. Add your first counter." : "Counters unavailable")
            .foregroundStyle(.secondary).padding(.top, 60)
        }
        LazyVStack(spacing: 16) {
          ForEach(ledger.cards) { card in
            Card(
              c: card,
              save: { edited in
                update { store in
                  if let i = store.cards.firstIndex(where: { $0.id == edited.id }) {
                    store.cards[i] = edited
                  }
                }
              }, remove: { update { $0.cards.removeAll { $0.id == card.id } } })
          }
        }
      }.scrollDismissesKeyboard(.immediately)
      Link("Prepared by @SohamDas", destination: URL(string: "https://github.com/Sohamdas-stat")!)
        .font(.footnote).foregroundStyle(.secondary).frame(
          maxWidth: .infinity, alignment: .trailing)
    }.padding(.horizontal).background(Color(.systemGroupedBackground)).disabled(!ready)
      .task {
        do {
          try FileManager.default.createDirectory(
            at: file.deletingLastPathComponent(), withIntermediateDirectories: true)
          if FileManager.default.fileExists(atPath: file.path) {
            ledger = try JSONDecoder().decode(Ledger.self, from: Data(contentsOf: file))
          }
          ready = true
        } catch { failure = error.localizedDescription }
      }
      .sheet(isPresented: $calendar) { CalendarSheet(store: ledger) }
      .fileExporter(
        isPresented: $exporting, document: Backup(ledger.backup()), contentType: .data,
        defaultFilename: "Clicker.properties"
      ) { if case .failure(let error) = $0 { failure = error.localizedDescription } }
      .fileImporter(isPresented: $importing, allowedContentTypes: [.data]) { result in
        do {
          let url = try result.get()
          let scoped = url.startAccessingSecurityScopedResource()
          defer { if scoped { url.stopAccessingSecurityScopedResource() } }
          pending = try Data(contentsOf: url, options: .mappedIfSafe)
        } catch { failure = error.localizedDescription }
      }
      .alert(
        "Add imported counters?",
        isPresented: Binding(get: { pending != nil }, set: { if !$0 { pending = nil } }),
        presenting: pending
      ) { data in
        Button("Import") { update { try $0.merge(data) } }
        Button("Cancel", role: .cancel) {}
      } message: { _ in
        Text("Your existing counters will stay. Importing twice creates copies.")
      }
      .alert("Clicker", isPresented: Binding(get: { failure != nil }, set: { _ in failure = nil }))
    {
      Button("OK") {}
    } message: {
      Text(failure ?? "")
    }
  }
}
struct Card: View {
  let c: Counter
  let save: (Counter) -> Void
  let remove: () -> Void
  @State private var amount = ""
  @State private var name = ""
  @State private var renaming = false
  @State private var deleting = false
  @State private var history = false
  @State private var choosingColor = false
  @State private var invalid = false
  @FocusState private var focused: Bool
  func change(_ action: (inout Counter) throws -> Void) {
    var copy = c
    do {
      try action(&copy)
      save(copy)
    } catch { invalid = true }
  }
  func adjust(_ direction: Int) -> some View {
    Button {
      focused = false
      change { card in
        guard let step = card.advanced ? Int(amount) : 1, step > 0 else { throw Problem.limit }
        if card.advanced { card.step = step }
        try card.adjust(direction * (card.advanced ? step : 1))
      }
    } label: {
      Image(systemName: direction > 0 ? "plus" : "minus").font(.title3.bold())
        .frame(maxWidth: .infinity, minHeight: 46).background(
          .black.opacity(0.12), in: RoundedRectangle(cornerRadius: 12))
    }.accessibilityLabel(direction > 0 ? "Increase" : "Decrease")
  }
  var body: some View {
    HStack(spacing: 0) {
      VStack(alignment: .leading, spacing: 14) {
        Text(c.name).font(.title3.bold()).lineLimit(3).minimumScaleFactor(0.7)
        Text(String(c.value)).font(.system(size: 48, weight: .bold, design: .rounded))
          .minimumScaleFactor(0.23).lineLimit(1).contentTransition(.numericText())
      }.padding(14).frame(maxWidth: .infinity, alignment: .leading)
      Rectangle().fill(.white.opacity(0.25)).frame(width: 1)
      VStack(spacing: 6) {
        HStack {
          Spacer()
          Button {
            history = true
          } label: {
            Image(systemName: "clock.arrow.circlepath").frame(width: 44, height: 44)
          }.accessibilityLabel("History")
          Menu {
            Button("Rename counter", systemImage: "pencil") {
              name = c.name
              renaming = true
            }
            Button("Change color", systemImage: "paintpalette") { choosingColor = true }
            Button("Delete counter", systemImage: "trash", role: .destructive) { deleting = true }
          } label: {
            Image(systemName: "ellipsis").frame(width: 44, height: 44)
          }.accessibilityLabel("Counter options")
        }.font(.title3)
        HStack(spacing: 5) {
          adjust(-1)
          if c.advanced {
            TextField("5", text: $amount).focused($focused).keyboardType(.numberPad)
              .multilineTextAlignment(.center).foregroundStyle(.white).frame(
                maxWidth: .infinity, minHeight: 46
              ).background(.black.opacity(0.22), in: RoundedRectangle(cornerRadius: 10))
              .accessibilityLabel(
                "Amount")
          }
          adjust(1)
        }.padding(.horizontal, 7)
        Button {
          focused = false
          change {
            if let n = Int(amount), n > 0 { $0.step = n }
            amount = String($0.step)
            $0.advanced.toggle()
          }
        } label: {
          HStack {
            Text("Advanced")
            Image(systemName: c.advanced ? "switch.2" : "slider.horizontal.3")
          }
          .font(.subheadline.bold()).frame(maxWidth: .infinity, maxHeight: .infinity)
          .background(Color.black.opacity(c.advanced ? 0.22 : 0.07))
          .foregroundStyle(.white)
        }.accessibilityLabel("Advanced").accessibilityValue(c.advanced ? "On" : "Off")
      }.frame(maxWidth: .infinity)
    }.buttonStyle(.plain).foregroundStyle(.white).frame(height: 180)
      .background(shade(c.color)).clipShape(RoundedRectangle(cornerRadius: 21))
      .overlay(RoundedRectangle(cornerRadius: 21).strokeBorder(.black.opacity(0.32), lineWidth: 3))
      .onAppear { amount = String(c.step) }
      .sheet(isPresented: $choosingColor) {
        Swatches(selected: c.color) { key in change { $0.color = key } }
      }
      .sheet(isPresented: $history) { HistorySheet(c: c) }
      .alert("Rename counter", isPresented: $renaming) {
        TextField("Name", text: $name)
        Button("Save") { change { $0.name = name.trimmingCharacters(in: .whitespacesAndNewlines) } }
          .disabled(
            name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || name.utf16.count > 60)
        Button("Cancel", role: .cancel) {}
      }
      .alert("Delete \(c.name)?", isPresented: $deleting) {
        Button("Delete", role: .destructive, action: remove)
        Button("Cancel", role: .cancel) {}
      }
      .alert("Enter a positive whole number within range.", isPresented: $invalid) {
        Button("OK") {}
      }
  }
}
struct HistorySheet: View {
  let c: Counter
  @Environment(\.dismiss) var dismiss
  var body: some View {
    let grouped = Dictionary(grouping: c.edits, by: \.day)
    NavigationStack {
      List {
        if c.totals.isEmpty { Text("No changes yet.") }
        ForEach(c.totals.keys.sorted(by: >), id: \.self) { day in
          let edits = grouped[day] ?? []
          Section(day) {
            ForEach(edits.indices.reversed(), id: \.self) { i in
              LabeledContent(
                String(edits[i].time.dropFirst(11).prefix(8)), value: signed(edits[i].delta))
            }
            if c.counts[day, default: 0] > edits.count {
              LabeledContent(
                "Earlier daily total",
                value: signed(edits.reduce(c.totals[day, default: 0]) { $0 &- $1.delta }))
            }
          }
        }
      }.navigationTitle(c.name + " · History").navigationBarTitleDisplayMode(.inline).toolbar {
        Button("Done") { dismiss() }
      }
    }.presentationDetents([.medium, .large])
  }
}
struct CalendarSheet: View {
  let store: Ledger
  @State private var date = Date()
  @Environment(\.dismiss) var dismiss
  var body: some View {
    let key = dayKey(date)
    NavigationStack {
      List {
        DatePicker("Day", selection: $date, displayedComponents: .date).datePickerStyle(.graphical)
        Section(date.formatted(date: .complete, time: .omitted)) {
          if key < store.start || key > dayKey(Date()) || store.cards.isEmpty {
            Text("No record.")
          } else {
            LabeledContent("Counter", value: "Net change").font(.subheadline.bold())
            ForEach(store.cards) { c in
              LabeledContent(c.name, value: signed(c.totals[key, default: 0]))
            }
          }
        }
      }.navigationTitle("Calendar").navigationBarTitleDisplayMode(.inline).toolbar {
        Button("Done") { dismiss() }
      }
    }.presentationDetents([.fraction(0.83), .large])
  }
}

struct Swatches: View {
  let selected: String
  let select: (String) -> Void
  @Environment(\.dismiss) var dismiss
  var body: some View {
    NavigationStack {
      ScrollView {
        LazyVGrid(
          columns: Array(repeating: GridItem(.flexible(), spacing: 14), count: 3), spacing: 14
        ) {
          ForEach(palette, id: \.self) { key in
            Button {
              select(key)
              dismiss()
            } label: {
              RoundedRectangle(cornerRadius: 13).fill(shade(key)).frame(height: 55).overlay {
                if selected == key {
                  Image(systemName: "checkmark").bold().foregroundStyle(.white)
                }
              }
            }.accessibilityLabel(key.capitalized).accessibilityValue(
              selected == key ? "Selected" : "")
          }
        }.padding()
      }.navigationTitle("Change color").navigationBarTitleDisplayMode(.inline)
        .toolbar { Button("Done") { dismiss() } }
    }.presentationDetents([.height(380), .large])
  }
}
