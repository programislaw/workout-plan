import SwiftUI

struct DaysView: View {
    @State private var days: [DaySummary] = []
    @State private var error: String?
    @State private var loading = false

    var body: some View {
        NavigationStack {
            List(days) { d in
                NavigationLink(value: d) {
                    HStack {
                        Text(d.label).font(.headline)
                        Spacer()
                        Text(countText(d.exerciseCount))
                            .font(.subheadline)
                            .foregroundStyle(d.exerciseCount == 0 ? Color.secondary : Color.accentColor)
                    }
                }
            }
            .navigationTitle("Plan tygodniowy")
            .navigationDestination(for: DaySummary.self) { DayDetailView(day: $0) }
            .overlay {
                if loading && days.isEmpty { ProgressView() }
                else if let error, days.isEmpty {
                    ContentUnavailableMessage(text: error) { Task { await load() } }
                }
            }
            .refreshable { await load() }
            .task { await load() }
            // odśwież liczniki po powrocie z ekranu dnia
            .onAppear { Task { await load() } }
        }
    }

    private func load() async {
        loading = true
        defer { loading = false }
        do { days = try await APIClient.shared.days(); error = nil }
        catch { self.error = "Nie można połączyć z serwerem." }
    }

    private func countText(_ n: Int) -> String {
        switch n {
        case 0: return "brak ćwiczeń"
        case 1: return "1 ćwiczenie"
        case 2...4: return "\(n) ćwiczenia"
        default: return "\(n) ćwiczeń"
        }
    }
}

struct ContentUnavailableMessage: View {
    let text: String
    let retry: () -> Void
    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: "wifi.exclamationmark").font(.largeTitle)
            Text(text).multilineTextAlignment(.center)
            Button("Spróbuj ponownie", action: retry).buttonStyle(.borderedProminent)
        }.padding()
    }
}
