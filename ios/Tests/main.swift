import Foundation

var ledger = Ledger()
ledger.add()
try ledger.cards[0].adjust(1)
try ledger.cards[0].adjust(-12)
let today = dayKey(Date())
print(today, ledger.cards[0].edits.last!.time)
precondition(ledger.cards[0].totals[today] == -11)
let data = try JSONEncoder().encode(ledger)
var restored = try JSONDecoder().decode(Ledger.self, from: data)
try restored.merge(ledger.backup())
precondition(restored.cards[1].value == -11 && restored.cards[1].edits.count == 2)
do {
  try restored.merge(Data("oops".utf8))
  fatalError()
} catch {}
precondition(restored.cards.count == 2)
if CommandLine.arguments.count == 3 {
  var merged = Ledger()
  try merged.merge(Data(contentsOf: URL(fileURLWithPath: CommandLine.arguments[1])))
  precondition(merged.cards[0].name == "Read: 5" && merged.cards[0].value == -7)
  try merged.cards[0].adjust(3)
  try merged.backup().write(to: URL(fileURLWithPath: CommandLine.arguments[2]))
}
print("Passed")
