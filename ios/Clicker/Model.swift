import Foundation

struct Edit: Codable {
  let time: String
  let delta: Int
  var day: String { String(time.prefix(10)) }
}
struct Counter: Codable, Identifiable {
  var id: Int
  var name: String
  var color = "blue"
  var value = 0
  var advanced = false
  var step = 5
  var edits: [Edit] = []
  var totals: [String: Int] = [:]
  var counts: [String: Int] = [:]

  mutating func adjust(_ delta: Int, now: Date = Date()) throws {
    let stamp = now.formatted(
      Date.ISO8601FormatStyle(timeZoneSeparator: .colon, timeZone: .current))
    let key = String(stamp.prefix(10))
    let (v, a) = value.addingReportingOverflow(delta)
    let (n, b) = totals[key, default: 0].addingReportingOverflow(delta)
    let (c, d) = counts[key, default: 0].addingReportingOverflow(1)
    guard !a && !b && !d && delta != 0 else { throw Problem.limit }
    value = v
    totals[key] = n
    counts[key] = c
    edits.append(Edit(time: stamp, delta: delta))
  }
}
enum Problem: LocalizedError {
  case invalid, limit
  var errorDescription: String? {
    self == .limit ? "Choose a smaller whole number." : "This file isn't a valid Clicker backup."
  }
}
func dayKey(_ date: Date) -> String {
  date.formatted(Date.ISO8601FormatStyle(timeZone: .current).year().month().day())
}
struct Ledger: Codable {
  var next = 1
  var start = dayKey(Date())
  var cards: [Counter] = []

  mutating func add() {
    let names = Set(
      cards.map { $0.name.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() })
    var n = 1
    while names.contains("counter " + String(n)) { n += 1 }
    cards.append(Counter(id: next, name: "Counter " + String(n)))
    next += 1
  }
  mutating func merge(_ data: Data) throws {
    guard data.count <= 10_485_760, let text = String(data: data, encoding: .utf8) else {
      throw Problem.invalid
    }
    var fields = [String: String]()
    for line in text.split(whereSeparator: \.isNewline)
    where !line.hasPrefix("#") && !line.hasPrefix("!") {
      guard let split = line.firstIndex(of: "=") else { throw Problem.invalid }
      var value = ""
      var escaped = false
      for char in line[line.index(after: split)...] {
        if escaped {
          value.append(char)
          escaped = false
        } else if char == "\\" {
          escaped = true
        } else {
          value.append(char)
        }
      }
      fields[String(line[..<split])] = value
    }
    let ids = fields.keys.compactMap { Int($0) }.sorted()
    guard !ids.isEmpty || fields["meta.format"] == "clicker-android-1" else {
      throw Problem.invalid
    }
    var copy = self
    if let date = fields["meta.historyStarted"], date.count == 10 { copy.start = min(start, date) }
    let groups = Dictionary(grouping: fields.keys) {
      $0.split(separator: ".").dropFirst().first.map(String.init) ?? ""
    }
    for id in ids {
      let k = String(id)
      guard id > 0, let v = Int(fields[k] ?? ""), let step = Int(fields["step." + k] ?? "5"),
        step > 0
      else { throw Problem.invalid }
      var card = Counter(id: copy.next, name: fields["name." + k] ?? "Counter " + k)
      card.color = fields["color." + k] ?? "blue"
      card.value = v
      card.step = step
      card.advanced = fields["advanced." + k] == "true"
      var ordered = [Int: Edit]()
      for key in groups[k] ?? [] {
        let parts = key.split(separator: ".")
        guard parts.count == 3, let raw = fields[key] else { continue }
        let suffix = String(parts[2])
        let pair = raw.components(separatedBy: ",")
        guard pair.count >= 2, let last = Int(pair.last!) else { throw Problem.invalid }
        switch parts[0] {
        case "change":
          guard let index = Int(suffix), pair[0].count >= 16 else { throw Problem.invalid }
          ordered[index] = Edit(time: pair[0], delta: last)
        case "daily", "history":
          guard let x = Int(pair[0]), last >= 0 else { throw Problem.invalid }
          var net = x
          if parts[0] == "history" {
            guard pair.count == 3, let removed = Int(pair[1]), removed >= 0, x >= 0 else {
              throw Problem.invalid
            }
            net -= removed
          }
          card.totals[suffix] = net
          card.counts[suffix] = last
        default: break
        }
      }
      card.edits = ordered.keys.sorted().compactMap { ordered[$0] }
      copy.cards.append(card)
      copy.next += 1
    }
    self = copy
  }
  func backup() -> Data {
    var lines = [
      "meta.format=clicker-android-1", "meta.historyStarted=" + start, "meta.nextId=\(next)",
    ]
    for c in cards {
      let k = String(c.id)
      let name = c.name.replacingOccurrences(of: "\\", with: "\\\\")
      lines += [
        "\(k)=\(c.value)", "name.\(k)=\(name)", "color.\(k)=\(c.color)",
        "advanced.\(k)=\(c.advanced)", "step.\(k)=\(c.step)",
      ]
      for (day, total) in c.totals {
        lines.append("daily.\(k).\(day)=\(total),\(c.counts[day] ?? 0)")
      }
      for (i, e) in c.edits.enumerated() { lines.append("change.\(k).\(i)=\(e.time),\(e.delta)") }
    }
    return Data(lines.joined(separator: "\n").utf8)
  }
}
